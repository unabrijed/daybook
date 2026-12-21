"""Public pages and stateless sandbox token exchange."""
import base64, hashlib
import html
import json
import os
import time
import urllib.parse
from collections import deque
from http import HTTPStatus
from pathlib import Path

from starling_gateway import Gateway, TrueLayer, KEY
from plaid_demo import PlaidDemo

def configured(prefix="STARLING",kind=Gateway):
    client=os.getenv(prefix+"_CLIENT_ID","").strip()
    secret=os.getenv(prefix+"_CLIENT_SECRET","").strip()
    host=os.getenv("DAYBOOK_HOST") or os.getenv("VERCEL_PROJECT_PRODUCTION_URL")
    return kind(client,secret,host) if client and secret and host else None

gateway=configured()
truelayer=configured("TRUELAYER",TrueLayer)
plaid=PlaidDemo.configured(None if os.getenv("VERCEL") else Path(__file__).resolve().parents[1]/".env")
template=Path(__file__).with_name("index.html").read_text()
script=Path(__file__).with_name("preview.js").read_text()
return_script=Path(__file__).with_name("return.js").read_text()
asset_links=json.loads(Path(__file__).with_name("assetlinks.json").read_text())
def script_hash(source):
    return base64.b64encode(hashlib.sha256(source.encode()).digest()).decode()
digest=script_hash(script)
return_digest=script_hash(return_script)
calls=deque()
pages={
    "/": ("Hardbound balance demo", "Explore 30 days of fictional balances in the Hardbound browser demo. Your Android journal stays on your phone.", "Balance preview"),
    "/privacy": ("Your log stays on your phone.", "This sandbox uses simulated bank accounts. Do not use real account details or credentials here.", "Privacy"),
    "/terms": ("For testing only.", "Use fictional accounts and test balances. This independent pilot offers no payments, financial advice or guarantee of a balance.", "Pilot terms"),
    "ok": ("Return to Hardbound", "Open the app on this phone and unlock it to finish. If the button does not open Hardbound, check that you have the latest pilot installed.", "Bank connection"),
    "error": ("Connection incomplete.", "Return to the Android app to restart the connection. This can happen when approval is declined or the request expires.", "Bank connection"),
    "waiting": ("Setup in progress.", "The UK bank connection is not enabled yet. Try the SimpleFIN sample account or the offline demo in the Android app.", "Bank connection"),
}
def render(key):
    heading,description,tag=pages[key]
    show="home" if key=="/" else "privacy" if key=="/privacy" else "terms" if key=="/terms" else "result"
    return template.replace("@@PAGE@@",show).replace("@@TITLE@@",heading).replace("@@TAG@@",tag).replace(
        "@@COPY@@",html.escape(description)).replace("@@BRAND@@",html.escape(os.environ.get("PILOT_NAME") or "Hardbound")).replace(
        "@@HIDE@@","hidden" if key=="/" else "").replace(
        "@@PLAID@@","Configured" if plaid else "Setup pending").replace(
        "@@TRUE@@","Configured" if truelayer else "Access pending").replace(
        "@@STAR@@","Configured" if gateway else "Setup pending").replace(
        "@@SCRIPT@@","<script>"+script+"</script>" if key=="/" else
        '<script>'+return_script+'</script>' if key=="ok" else "")

def valid_callback(query):
    if len(query)>8192:
        return False
    params=urllib.parse.parse_qs(query,keep_blank_values=True,max_num_fields=12)
    if any(len(values)!=1 for values in params.values()) or not KEY.fullmatch(params["state"][0]):
        return False
    if ("code" in params)==("error" in params):
        return False
    value=params.get("error",params.get("code"))[0]
    return 1<=len(value)<=4096 and value.isascii() and all(33<=ord(c)<=126 for c in value)

def endpoint(env):
    path=env["PATH_INFO"]
    method=env["REQUEST_METHOD"]
    if method in ("GET","HEAD"):
        if path in ("/","/privacy","/terms"):
            return 200,render(path)
        if path=="/.well-known/assetlinks.json":
            return 200,asset_links
        if path=="/health":
            return 200,{"ok":True,"revision":os.getenv("VERCEL_GIT_COMMIT_SHA","local")[:12],"starlingConfigured":gateway is not None,
                "trueLayerConfigured":truelayer is not None,"plaidConfigured":plaid is not None}
        if path in ("/callback","/truelayer/callback") and method=="GET":
            provider=truelayer if path.startswith("/truelayer/") else gateway
            if provider is None:
                return 503,render("waiting")
            try:
                query=env.get("QUERY_STRING","")
                if valid_callback(query):
                    return 200,render("ok")
            except (ValueError,KeyError,TypeError):
                pass
            return 400,render("error")
        return 404,{}
    if method!="POST":
        return 404,{}
    if path in ("/plaid/start","/plaid/balance"):
        provider=plaid
    else:
        provider=gateway
        if path.startswith("/truelayer/"):
            provider=truelayer
            path=path[len("/truelayer"):]
        if path not in {"/start","/finish","/refresh"}:
            return 404,{}
    if provider is None:
        return 503,{"error":"setup_pending"}
    now=time.monotonic()
    while calls and calls[0] < now-60:
        calls.popleft()
    if len(calls)>=60:
        return 429,{}
    calls.append(now)
    if env.get("CONTENT_TYPE","").split(";")[0].lower()!="application/json":
        return 415,{}
    try:
        n=int(env.get("CONTENT_LENGTH") or 0)
        if not 1<=n<=32768:
            return 413,{}
        args=json.loads(env["wsgi.input"].read(n))
        if type(args)!=dict or not all(type(v)==str for v in args.values()):
            raise ValueError()
        if path=="/plaid/start":
            if args!={"demo":"UK"}:
                return 400,{}
            return 200,provider.start()
        if path=="/plaid/balance":
            return 200,provider.balance(args["token"])
        if path=="/start":
            if args.get("flow")!="android-v1":
                return 426,{"error":"update_android_pilot"}
            if args.keys()-{"challenge","flow","identifiers"} or args.get("identifiers","no") not in ("yes","no"):
                return 400,{}
            return 200,provider.start(args["challenge"],identifiers=args.get("identifiers")=="yes")
        if path=="/finish":
            if set(args)!={"state","verifier","ticket","code"}:
                return 400,{}
            return 200,provider.finish(args["state"],args["verifier"],args["ticket"],args["code"])
        if (args.keys()-{"refresh","identifiers"} or args.get("identifiers","no") not in ("yes","no")
                or not 1<=len(args["refresh"])<=8192):
            raise ValueError()
        return 200,provider.tokens(identifiers=args.get("identifiers")=="yes",
                                   grant_type="refresh_token",refresh_token=args["refresh"])
    except OverflowError:
        return 429,{}
    except PermissionError:
        return 403,{}
    except (KeyError,ValueError,TypeError,RecursionError):
        return 400,{}
    except Exception:
        return 502,{}

def application(env, start_response):
    try:
        code,data=endpoint(env)
    except Exception:
        code,data=502,{}

    page=isinstance(data,str)
    body=(data if page else json.dumps(data)).encode()
    allowed_script=return_digest if env["PATH_INFO"] in ("/callback","/truelayer/callback") else digest
    headers=[
        ("Content-Type","text/html; charset=utf-8" if page else "application/json"),
        ("Content-Length",str(len(body))),
        ("Cache-Control","no-store"),("X-Robots-Tag","noindex, nofollow"),
        ("X-Content-Type-Options","nosniff"),("Referrer-Policy","no-referrer"),
        ("Permissions-Policy","camera=(), microphone=(), geolocation=()"),
        ("Content-Security-Policy","default-src 'none'; script-src 'sha256-"+allowed_script+"'; style-src 'unsafe-inline'; img-src data:; frame-ancestors 'none'; base-uri 'none'; form-action 'none'"),
    ]
    start_response(str(code)+" "+HTTPStatus(code).phrase,headers)
    return [b"" if env["REQUEST_METHOD"]=="HEAD" else body]
