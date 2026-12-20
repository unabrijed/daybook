import base64
import hashlib
import http.client
import json
import re
import secrets
import urllib.parse as url

from cryptography.fernet import Fernet, InvalidToken

SCOPES = {"account-list:read", "balance:read"}
IDENTIFIER_SCOPE = "account-identifier:read"
KEY = re.compile(r"[a-zA-Z0-9_-]{43}")
APPROVAL_SECONDS = 300

def challenge_for(verifier):
    if not KEY.fullmatch(verifier):
        raise ValueError()
    digest = hashlib.sha256(verifier.encode("ascii")).digest()
    return base64.urlsafe_b64encode(digest).decode().rstrip("=")

class Gateway:
    authorization_url = "https://oauth-sandbox.starlingbank.com/"
    token_host = "api-sandbox.starlingbank.com"
    token_path = "/oauth/access-token"
    callback_path = "/callback"
    scopes = SCOPES
    extras = {}

    def __init__(self, client, secret, host):
        if not client or not secret or not re.fullmatch(r"[a-z0-9.-]+", host):
            raise ValueError("Sandbox client, secret and HTTPS hostname required")
        self.client, self.secret = client, secret
        self.redirect = "https://" + host + self.callback_path
        # This ticket stays with the app, outside the browser and the callback URL.
        context = json.dumps(["daybook/mobile/v1",self.redirect,client,secret]).encode()
        self.tickets = Fernet(base64.urlsafe_b64encode(hashlib.sha256(context).digest()))

    def start(self, challenge, identifiers=False):
        if not KEY.fullmatch(challenge) or (identifiers and self.scopes != SCOPES):
            raise ValueError()
        state = secrets.token_urlsafe(32)
        scopes = self.scopes | {IDENTIFIER_SCOPE} if identifiers else self.scopes
        # Keep the existing ticket format for balance-only clients.
        claims = [state,challenge] + ([IDENTIFIER_SCOPE] if identifiers else [])
        ticket = self.tickets.encrypt(json.dumps(claims).encode()).decode()
        params = dict(client_id=self.client, response_type="code", state=state,
                      code_challenge=challenge, code_challenge_method="S256",
                      scope=" ".join(sorted(scopes)), redirect_uri=self.redirect, **self.extras)
        return {"url":self.authorization_url+"?" + url.urlencode(params, quote_via=url.quote),
                "state":state, "ticket":ticket}

    def finish(self, state, verifier, ticket, code):
        if (not KEY.fullmatch(state) or not 1 <= len(ticket) <= 1024
                or not re.fullmatch(r"[!-~]{1,4096}",code)):
            raise ValueError()
        try:
            expected,challenge,*extra = json.loads(self.tickets.decrypt(ticket.encode(),ttl=APPROVAL_SECONDS))
        except InvalidToken:
            raise PermissionError() from None
        if not (secrets.compare_digest(expected,state)
                and secrets.compare_digest(challenge,challenge_for(verifier))):
            raise PermissionError()
        # The app consumes its pending request once. The issuer enforces single-use codes.
        params=dict(grant_type="authorization_code", code=code, code_verifier=verifier,
                    redirect_uri=self.redirect)
        if extra:
            if extra != [IDENTIFIER_SCOPE]:
                raise PermissionError()
            return self.tokens(identifiers=True,**params)
        return self.tokens(**params)

    def tokens(self, *, identifiers=False, **params):
        if identifiers and self.scopes != SCOPES:
            raise ValueError()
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
        elif set(data["scope"].split()) != (self.scopes | {IDENTIFIER_SCOPE} if identifiers else self.scopes):
            raise PermissionError()
        if data["token_type"].lower()!="bearer":
            raise PermissionError()
        if not (isinstance(data["expires_in"],int) and data["expires_in"]>0):
            raise ValueError()
        if not all(isinstance(data[k],str) and data[k] for k in ("access_token","refresh_token")):
            raise ValueError()
        result={k:data[k] for k in ("access_token","refresh_token","expires_in")}
        if identifiers:
            result["identifiers"]=True
        return result

class TrueLayer(Gateway):
    authorization_url = "https://auth.truelayer-sandbox.com/"
    token_host = "auth.truelayer-sandbox.com"
    token_path = "/connect/token"
    callback_path = "/truelayer/callback"
    scopes = {"accounts","balance","offline_access"}
    extras = {"providers":"uk-cs-mock"}
