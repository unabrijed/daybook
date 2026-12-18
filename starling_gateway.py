import base64
import hashlib
import http.client
import json
import re
import secrets
import time
import urllib.parse as url

SCOPES = {"account-list:read", "balance:read"}
KEY = re.compile(r"[a-zA-Z0-9_-]{43}")

class Gateway:
    authorization_url = "https://oauth-sandbox.starlingbank.com/"
    token_host = "api-sandbox.starlingbank.com"
    token_path = "/oauth/access-token"
    callback_path = "/callback"
    scopes = SCOPES
    extras = {}
    def __init__(self, client, secret, host, store=None):
        if not client or not secret or not re.fullmatch(r"[a-z0-9.-]+", host):
            raise ValueError("Starling sandbox client, secret and HTTPS hostname required")
        self.client, self.secret = client, secret
        self.redirect = "https://" + host + self.callback_path
        self.waiting = {}
        self.store = store
        self.namespace = "daybook:" + hashlib.sha256(self.redirect.encode()).hexdigest() + ":"

    def lookup(self, state):
        if not KEY.fullmatch(state):
            raise KeyError()
        if self.store is None:
            return self.waiting[state]
        raw=self.store.get(self.namespace+state)
        if raw is None:
            raise KeyError()
        return json.loads(raw)

    def update(self, state, before, after):
        if self.store is None:
            if after is None:
                del self.waiting[state]
            else:
                self.waiting[state]=after
            return
        # Compare and swap prevents repeated callbacks or concurrent token exchanges.
        key=self.namespace+state
        if before is None:
            if not self.store.set(key,json.dumps(after),ex=300,nx=True):
                raise ValueError()
            return
        script="""
        if redis.call('GET',KEYS[1]) ~= ARGV[1] then return 0 end
        if ARGV[2] == '' then return redis.call('DEL',KEYS[1]) end
        redis.call('SET',KEYS[1],ARGV[2],'KEEPTTL')
        return 1
        """
        if not self.store.eval(script,1,key,json.dumps(before),json.dumps(after) if after else ""):
            raise ValueError()


    def expire(self):
        self.waiting = {k:v for k,v in self.waiting.items() if v[0] > time.monotonic()}

    def start(self, challenge):
        self.expire()
        if not KEY.fullmatch(challenge) or len(self.waiting) >= 512:
            raise ValueError()
        state = secrets.token_urlsafe(32)
        self.update(state,None,(0 if self.store else time.monotonic()+300,challenge,None))
        params = dict(client_id=self.client, response_type="code", state=state,
                      scope=" ".join(sorted(self.scopes)), redirect_uri=self.redirect, **self.extras)
        return {"url":self.authorization_url+"?" + url.urlencode(params, quote_via=url.quote),
                "state": state}

    def callback(self, query):
        self.expire()
        params = url.parse_qs(query, max_num_fields=10)
        if any(len(values)!=1 for values in params.values()):
            raise ValueError()
        state = params["state"][0]
        expires, challenge, previous = self.lookup(state)
        if previous is not None:
            raise ValueError()
        code = "" if "error" in params else params["code"][0]
        self.update(state,(expires,challenge,None),(expires,challenge,code))
        return bool(code)

    def finish(self, state, verifier):
        self.expire()
        expires, challenge, code = self.lookup(state)
        if not KEY.fullmatch(verifier):
            raise ValueError()
        actual = hashlib.sha256(base64.urlsafe_b64decode(verifier+"=")).digest()
        if not secrets.compare_digest(base64.urlsafe_b64encode(actual).decode().rstrip("="), challenge):
            raise ValueError()
        if code is None:
            return None
        self.update(state,(expires,challenge,code),None)
        if not code:
            raise PermissionError()
        return self.tokens(grant_type="authorization_code", code=code, redirect_uri=self.redirect)

    def tokens(self, **params):
        body = url.urlencode(dict(params,client_id=self.client,client_secret=self.secret))
        conn = http.client.HTTPSConnection(self.token_host,timeout=15)
        try:
            conn.request("POST",self.token_path,body=body,headers={
                "Content-Type":"application/x-www-form-urlencoded","Accept":"application/json",
                "User-Agent":"BalanceLogger-Sandbox/1.0"})
            resp = conn.getresponse()
            if resp.status!=200:
                raise PermissionError()
            data = json.loads(resp.read(65536))
        finally:
            conn.close()
        if self.token_host=="auth.truelayer-sandbox.com":
            # Refresh responses may omit unchanged fields.
            if "refresh_token" in params:
                data.setdefault("refresh_token",params["refresh_token"])
            granted=set(data.get("scope","").split())
            if granted and (not {"accounts","balance"} <= granted or not granted <= self.scopes):
                raise PermissionError()
        elif set(data["scope"].split()) != self.scopes:
            raise PermissionError()
        if data["token_type"].lower()!="bearer":
            raise PermissionError()
        if not (isinstance(data["expires_in"],int) and data["expires_in"]>0):
            raise ValueError()
        if not all(isinstance(data[k],str) and data[k] for k in ("access_token","refresh_token")):
            raise ValueError()
        return {k:data[k] for k in ("access_token","refresh_token","expires_in")}

class TrueLayer(Gateway):
    authorization_url = "https://auth.truelayer-sandbox.com/"
    token_host = "auth.truelayer-sandbox.com"
    token_path = "/connect/token"
    callback_path = "/truelayer/callback"
    scopes = {"accounts","balance","offline_access"}
    extras = {"providers":"uk-cs-mock"}
