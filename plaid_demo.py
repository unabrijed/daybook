"""Plaid synthetic UK demo only. Never accept a bank, product, user or API URL from Android."""
import base64
import hashlib
import http.client
import json
import os
import ssl
import sys
import time
from collections import deque
from decimal import Decimal

class PlaidDemo:
    @classmethod
    def configured(cls,env_file=None):
        pairs=(("PLAID_CLIENT_ID","PLAID_SANDBOX_SECRET"),("PLAID_API_ID","PLAID_API_SECRET"))
        values=os.environ
        # Never combine credentials from different sources or naming conventions.
        if env_file and not any(key in values for pair in pairs for key in pair):
            from dotenv import dotenv_values
            values=dotenv_values(env_file,interpolate=False)
        for pair in pairs:
            client,secret=((values.get(key) or "").strip() for key in pair)
            if client and secret:
                return cls(client,secret)
        return None

    def __init__(self,client,secret):
        from cryptography.fernet import Fernet
        self.client,self.secret=client,secret
        # Domain-separated authenticated wrapping. Rotating the sandbox secret invalidates handles.
        key=hashlib.sha256(b"daybook/plaid/sandbox/v1\0"+secret.encode()).digest()
        self.box=Fernet(base64.urlsafe_b64encode(key))
        self.starts=deque()

    def post(self,path,**params):
        context=ssl.create_default_context()
        # Some python.org macOS installs have no OpenSSL CA bundle configured.
        if (sys.platform=="darwin" and not context.get_ca_certs()
                and "SSL_CERT_FILE" not in os.environ and "SSL_CERT_DIR" not in os.environ):
            context.load_verify_locations(cafile="/etc/ssl/cert.pem")
        conn=http.client.HTTPSConnection("sandbox.plaid.com",timeout=6,context=context)
        try:
            conn.request("POST",path,body=json.dumps(params),headers={
                "Content-Type":"application/json","Plaid-Version":"2020-09-14",
                "PLAID-CLIENT-ID":self.client,"PLAID-SECRET":self.secret})
            response=conn.getresponse()
            if response.status!=200:
                raise OSError("Plaid sandbox request failed")
            raw=response.read(524289)
            if len(raw)>524288:
                raise OSError()
            return json.loads(raw,parse_float=Decimal)
        finally:
            conn.close()

    def start(self):
        now=time.monotonic()
        while self.starts and self.starts[0]<now-3600:
            self.starts.popleft()
        if len(self.starts)>=20:
            raise OverflowError()
        self.starts.append(now)
        result=self.post("/sandbox/public_token/create",institution_id="ins_117181",
            initial_products=["auth"])
        public=result["public_token"]
        if not public.startswith("public-sandbox-"):
            raise PermissionError()
        access=self.post("/item/public_token/exchange",public_token=public)["access_token"]
        if not access.startswith("access-sandbox-"):
            raise PermissionError()
        try:
            item=self.read(access)
            token=self.box.encrypt(json.dumps([access,item["account"],item["currency"]]).encode())
            return dict(item,token=token.decode())
        except Exception:
            self.post("/item/remove",access_token=access)
            raise

    def balance(self,token):
        from cryptography.fernet import InvalidToken
        if not 1<=len(token)<=4096:
            raise ValueError()
        try:
            access,account,currency=json.loads(self.box.decrypt(token.encode()))
        except InvalidToken:
            raise PermissionError() from None
        return self.read(access,account,currency)

    def read(self,access,account=None,currency=None):
        data=self.post("/accounts/balance/get",access_token=access,
            **({"options":{"account_ids":[account]}} if account else {}))
        for row in data["accounts"]:
            if row["type"]!="depository" or (account and row["account_id"]!=account):
                continue
            balances=row["balances"]
            unit=balances.get("iso_currency_code")
            value=balances.get("current")
            if unit not in ("GBP","USD","EUR") or (currency and unit!=currency):
                continue
            if type(value) not in (Decimal,int) or not (-10**15<value<10**15):
                continue
            minor=value*100
            if int(minor)!=minor:
                raise ValueError()
            return {"account":row["account_id"],"currency":unit,"minor":int(minor)}
        raise OSError("No supported sandbox account")
