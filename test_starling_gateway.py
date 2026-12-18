import unittest, base64, hashlib, secrets, urllib.parse, json
from unittest.mock import patch
from starling_gateway import Gateway

class OAuthTest(unittest.TestCase):
    def setUp(self):
        self.app=Gateway("pilot","dummy-secret","pilot.invalid")
        self.raw=secrets.token_bytes(32)
        enc=lambda b:base64.urlsafe_b64encode(b).decode().rstrip("=")
        self.verifier=enc(self.raw)
        self.start=self.app.start(enc(hashlib.sha256(self.raw).digest()))
        self.state=self.start["state"]

    def test_exchange(self):
        self.assertNotIn("dummy-secret",self.start["url"])
        params=urllib.parse.parse_qs(urllib.parse.urlsplit(self.start["url"]).query)
        self.assertEqual(params["scope"],["account-list:read balance:read"])
        self.assertIsNone(self.app.finish(self.state,self.verifier))
        self.assertTrue(self.app.callback("code=example&state="+self.state))
        with self.assertRaises(ValueError):
            self.app.finish(self.state,secrets.token_urlsafe(32))
        with patch.object(self.app,"tokens",return_value={"ok":True}) as mock:
            self.assertTrue(self.app.finish(self.state,self.verifier)["ok"])
            mock.assert_called_once_with(grant_type="authorization_code",code="example",
                                         redirect_uri="https://pilot.invalid/callback")
        with self.assertRaises(KeyError):
            self.app.finish(self.state,self.verifier)

    def test_denial(self):
        with self.assertRaises(KeyError):
            self.app.callback("code=x&state=wrong")
        self.assertFalse(self.app.callback("error=access_denied&state="+self.state))
        with self.assertRaises(PermissionError):
            self.app.finish(self.state,self.verifier)
    def test_expiry(self):
        with patch("starling_gateway.time.monotonic",return_value=10**14):
            with self.assertRaises(KeyError):
                self.app.callback("code=x&state="+self.state)
    def test_refresh(self):
        with patch("starling_gateway.http.client.HTTPSConnection") as client:
            response=client.return_value.getresponse.return_value
            response.status=200
            data=dict(scope="balance:read account-list:read",token_type="Bearer",
                      access_token="fake-access",refresh_token="fake-refresh",expires_in=3600)
            response.read.return_value=json.dumps(data)
            self.assertEqual(self.app.tokens(grant_type="refresh_token",refresh_token="old")["refresh_token"],"fake-refresh")
            self.assertEqual(client.call_args.args[0],"api-sandbox.starlingbank.com")
            data["scope"]+=" payee:write"
            response.read.return_value=json.dumps(data)
            with self.assertRaises(PermissionError):
                self.app.tokens(grant_type="refresh_token",refresh_token="old")

if __name__=="__main__": unittest.main()
