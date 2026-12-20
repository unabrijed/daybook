import unittest, secrets, urllib.parse, json, time
from unittest.mock import patch
from starling_gateway import Gateway, TrueLayer, challenge_for

class OAuthTest(unittest.TestCase):
    def setUp(self):
        self.app=Gateway("pilot","dummy-secret","pilot.invalid")
        self.verifier=secrets.token_urlsafe(32)
        self.start=self.app.start(challenge_for(self.verifier))
        self.state=self.start["state"]
        self.ticket=self.start["ticket"]

    def test_stateless_exchange(self):
        link=self.start["url"]
        for private in ("dummy-secret",self.ticket,self.verifier):
            self.assertNotIn(private,link)
        params=urllib.parse.parse_qs(urllib.parse.urlsplit(link).query)
        self.assertEqual(params["scope"],["account-list:read balance:read"])
        self.assertEqual(params["code_challenge_method"],["S256"])
        self.assertEqual(params["code_challenge"],[challenge_for(self.verifier)])
        other=Gateway("pilot","dummy-secret","pilot.invalid")
        with patch.object(other,"tokens",return_value={"ok":True}) as mock:
            self.assertTrue(other.finish(self.state,self.verifier,self.ticket,"example")["ok"])
            mock.assert_called_once_with(grant_type="authorization_code",code="example",
                redirect_uri="https://pilot.invalid/callback",code_verifier=self.verifier)

    def test_optional_scope_bound_to_starling_approval(self):
        challenge=challenge_for(self.verifier)
        start=self.app.start(challenge,identifiers=True)
        params=urllib.parse.parse_qs(urllib.parse.urlsplit(start["url"]).query)
        self.assertEqual(params["scope"],["account-identifier:read account-list:read balance:read"])
        with patch.object(self.app,"tokens") as exchange:
            self.app.finish(start["state"],self.verifier,start["ticket"],"code")
            self.assertTrue(exchange.call_args.kwargs["identifiers"])
        other=TrueLayer("pilot","dummy-secret","pilot.invalid")
        with self.assertRaises(ValueError):
            other.start(challenge,identifiers=True)

    def test_wrong_phone_or_ticket(self):
        with patch.object(self.app,"tokens") as send:
            for state,verifier,ticket in [
                (self.state,secrets.token_urlsafe(32),self.ticket),
                (secrets.token_urlsafe(32),self.verifier,self.ticket),
                (self.state,self.verifier,"invalid")
            ]:
                with self.assertRaises(PermissionError):
                    self.app.finish(state,verifier,ticket,"code")
            send.assert_not_called()

    def test_binding(self):
        for other in (TrueLayer("pilot","dummy-secret","pilot.invalid"),
                      Gateway("pilot","dummy-secret","other.invalid"),
                      Gateway("other","dummy-secret","pilot.invalid")):
            with self.assertRaises(PermissionError):
                other.finish(self.state,self.verifier,self.ticket,"code")

    def test_expiry(self):
        with patch("time.time",return_value=time.time()+301):
            with self.assertRaises(PermissionError):
                self.app.finish(self.state,self.verifier,self.ticket,"code")

    def test_refresh(self):
        with patch("starling_gateway.http.client.HTTPSConnection") as client:
            response=client.return_value.getresponse.return_value
            response.status=200
            data=dict(scope="balance:read account-list:read",token_type="Bearer",
                      access_token="fake-access",refresh_token="fake-refresh",expires_in=3600)
            response.read.return_value=json.dumps(data)
            self.assertEqual(self.app.tokens(grant_type="refresh_token",refresh_token="old")["refresh_token"],"fake-refresh")
            self.assertEqual(client.call_args.args[0],"api-sandbox.starlingbank.com")
            with self.assertRaises(PermissionError):
                self.app.tokens(identifiers=True,grant_type="refresh_token",refresh_token="old")
            data["scope"]+=" account-identifier:read"
            response.read.return_value=json.dumps(data)
            with self.assertRaises(PermissionError):
                self.app.tokens(grant_type="refresh_token",refresh_token="old")
            self.assertTrue(self.app.tokens(identifiers=True,grant_type="refresh_token",refresh_token="old")["identifiers"])
            data["scope"]+=" payee:write"
            response.read.return_value=json.dumps(data)
            with self.assertRaises(PermissionError):
                self.app.tokens(grant_type="refresh_token",refresh_token="old")

if __name__=="__main__": unittest.main()
