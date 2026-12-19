import base64, hashlib, json, secrets, unittest
from decimal import Decimal
from unittest.mock import patch
from test_starling_site import visit,site
from starling_gateway import TrueLayer
from plaid_demo import PlaidDemo
from urllib.parse import urlsplit,parse_qs

class Providers(unittest.TestCase):
    def test_plaid_configuration(self):
        with patch.dict("os.environ",{"PLAID_API_ID":" alias ","PLAID_API_SECRET":" demo "},clear=True):
            demo=PlaidDemo.configured()
            self.assertEqual((demo.client,demo.secret),("alias","demo"))
            with patch.dict("os.environ",{"PLAID_CLIENT_ID":"original","PLAID_SANDBOX_SECRET":"sandbox"}):
                self.assertEqual(PlaidDemo.configured().client,"original")
        with patch.dict("os.environ",{"PLAID_CLIENT_ID":"client","PLAID_API_SECRET":"other"},clear=True):
            self.assertIsNone(PlaidDemo.configured())

    def test_plaid_file(self):
        import os
        with patch.dict(os.environ,{},clear=True),patch("dotenv.dotenv_values",return_value={
            "PLAID_API_ID":"test","PLAID_API_SECRET":"file-only","UNRELATED":"unused"
        }) as read:
            demo=PlaidDemo.configured(".env")
            self.assertEqual((demo.client,demo.secret),("test","file-only"))
            self.assertNotIn("UNRELATED",os.environ)
            with patch.dict(os.environ,{"PLAID_API_ID":"override"}):
                self.assertIsNone(PlaidDemo.configured(".env"))
            read.assert_called_once_with(".env",interpolate=False)

    def test_disabled(self):
        with patch.object(site,"plaid",None),patch.object(site,"truelayer",None):
            for path in ["/plaid/start","/plaid/balance","/truelayer/start","/truelayer/finish","/truelayer/refresh"]:
                self.assertEqual(visit(path,{})[0],503)
            self.assertEqual(visit("/truelayer/callback")[0],503)

    def test_true_layer(self):
        tl=TrueLayer("client","secret","example.org")
        encode=lambda x:base64.urlsafe_b64encode(x).decode().rstrip("=")
        raw=secrets.token_bytes(32)
        challenge=encode(hashlib.sha256(encode(raw).encode()).digest())
        with patch.object(site,"truelayer",tl),patch.object(site,"gateway",None):
            result=json.loads(visit("/truelayer/start",{"challenge":challenge,"flow":"android-v1"})[1])
            url=urlsplit(result["url"])
            params=parse_qs(url.query)
            self.assertEqual(url.hostname,"auth.truelayer-sandbox.com")
            self.assertEqual(params["scope"],["accounts balance offline_access"])
            self.assertEqual(params["providers"],["uk-cs-mock"])
            self.assertEqual(params["redirect_uri"],["https://example.org/truelayer/callback"])
            query="state="+result["state"]+"&code=demo"
            payload={"state":result["state"],"verifier":encode(raw),"ticket":result["ticket"],"code":"demo"}
            self.assertEqual(visit("/callback",query=query)[0],503)
            self.assertEqual(visit("/truelayer/callback",query=query)[0],200)
            self.assertEqual(visit("/truelayer/finish",dict(payload,verifier=challenge))[0],403)
            with patch("starling_gateway.http.client.HTTPSConnection") as conn:
                resp=conn.return_value.getresponse.return_value
                resp.status=200
                token={"access_token":"fake","refresh_token":"test","expires_in":900,
                       "token_type":"Bearer","scope":"accounts balance offline_access"}
                resp.read.return_value=json.dumps(token).encode()
                status,data=visit("/truelayer/finish",payload)
                self.assertEqual(status,200)
                self.assertNotIn(b"secret",data)
                self.assertEqual(conn.call_args.args[0],"auth.truelayer-sandbox.com")
                self.assertEqual(conn.return_value.request.call_args.args[1],"/connect/token")
                self.assertIn("code_verifier="+encode(raw),conn.return_value.request.call_args.kwargs["body"])
                resp.status=400
                self.assertEqual(visit("/truelayer/finish",payload)[0],403)
                resp.status=200
                del token["refresh_token"]
                resp.read.return_value=json.dumps(token).encode()
                self.assertEqual(json.loads(visit("/truelayer/refresh",{"refresh":"prior"})[1])["refresh_token"],"prior")
                resp.read.return_value=json.dumps(dict(token,scope="accounts balance transactions")).encode()
                self.assertEqual(visit("/truelayer/refresh",{"refresh":"prior"})[0],403)

    def test_plaid(self):
        demo=PlaidDemo("client","test-secret")
        def response(identifier):
            return {"accounts":[{"type":"depository","account_id":identifier,
                "balances":{"current":Decimal("-12.34"),"iso_currency_code":"GBP"}}]}
        with patch.object(site,"plaid",demo),patch.object(demo,"post",side_effect=[
            {"public_token":"public-sandbox-demo"},{"access_token":"access-sandbox-demo"},
            response("checking"),response("checking"),response("unexpected")]) as post:
            self.assertEqual(visit("/plaid/start",{"demo":"US"})[0],400)
            status,body=visit("/plaid/start",{"demo":"UK"})
            self.assertEqual(status,200)
            self.assertNotIn(b"access-sandbox",body)
            self.assertNotIn(b"test-secret",body)
            token=json.loads(body)["token"]
            self.assertEqual(visit("/plaid/balance",{"token":"bad"+token})[0],403)
            result=json.loads(visit("/plaid/balance",{"token":token})[1])
            self.assertEqual(result,{"minor":-1234,"currency":"GBP","account":"checking"})
            self.assertEqual(post.call_args.kwargs["options"]["account_ids"],["checking"])
            self.assertEqual(visit("/plaid/balance",{"token":token})[0],502)
            self.assertEqual(post.call_args_list[0].kwargs["institution_id"],"ins_117181")

if __name__=="__main__":
    unittest.main()
