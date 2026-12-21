import base64, hashlib, io, json, secrets, unittest
from unittest.mock import patch
from starling_gateway import Gateway
from starling_site import site_app as site

def visit(path, data=None, query=""):
    payload=json.dumps(data).encode()
    env={"REQUEST_METHOD":"POST" if data is not None else "GET","PATH_INFO":path,
         "QUERY_STRING":query,"CONTENT_TYPE":"application/json",
         "CONTENT_LENGTH":str(len(payload)),"wsgi.input":io.BytesIO(payload)}
    info=[]
    response=b"".join(site.application(env,lambda code,headers: info.extend([int(code[:3]),dict(headers)])))
    assert info[1]["Cache-Control"]=="no-store"
    assert info[1]["X-Robots-Tag"]=="noindex, nofollow"
    return info[0],response

class WebTest(unittest.TestCase):
    def test_no_credentials(self):
        with patch.object(site,"gateway",None):
            for path in ("/","/privacy","/terms","/health"):
                status,body=visit(path)
                self.assertEqual(status,200)
                self.assertNotIn(b"@@",body)
            self.assertEqual(visit("/callback",query="code=example")[0],503)
            self.assertEqual(visit("/start",{})[0],503)
            self.assertEqual(visit("/random")[0],404)
    def test_app_link(self):
        status,data=visit("/.well-known/assetlinks.json")
        self.assertEqual(status,200)
        target=json.loads(data)[0]["target"]
        self.assertEqual(target["package_name"],"org.balanceproof.connect")
        self.assertRegex(target["sha256_cert_fingerprints"][0],r"^([A-F0-9]{2}:){31}[A-F0-9]{2}$")

    def test_configuration_without_storage(self):
        with patch.dict("os.environ",{"STARLING_CLIENT_ID":"pilot","STARLING_CLIENT_SECRET":"dummy",
                                     "DAYBOOK_HOST":"example.invalid"},clear=True):
            self.assertTrue(site.configured())
            self.assertIsNone(site.configured("TRUELAYER"))

    def test_scoped_request_only_accepts_consent_flag(self):
        g=Gateway("example-client","fake-secret","example.invalid")
        start=dict(flow="android-v1",challenge=secrets.token_urlsafe(32),identifiers="yes")
        with patch.object(site,"gateway",g):
            self.assertEqual(visit("/start",start)[0],200)
            self.assertEqual(visit("/start",dict(start,number="00123456"))[0],400)
            self.assertEqual(visit("/start",dict(start,identifiers="invalid"))[0],400)
            self.assertEqual(visit("/finish",dict(state="s",ticket="t",code="c",verifier="v",identifiers="yes"))[0],400)
            with patch.object(g,"tokens",return_value={}) as exchange:
                self.assertEqual(visit("/refresh",dict(refresh="r",identifiers="yes"))[0],200)
                exchange.assert_called_once_with(identifiers=True,grant_type="refresh_token",refresh_token="r")

    def test_browser_handoff(self):
        g=Gateway("example-client","fake-secret","example.invalid")
        verifier=secrets.token_urlsafe(32)
        challenge=base64.urlsafe_b64encode(hashlib.sha256(verifier.encode()).digest()).decode().rstrip("=")
        with patch.object(site,"gateway",g):
            self.assertEqual(visit("/start",{"challenge":challenge})[0],426)
            status,response=visit("/start",{"flow":"android-v1","challenge":challenge})
            self.assertEqual(status,200)
            result=json.loads(response)
            state=result["state"]
            payload={"verifier":verifier,"state":state,"ticket":result["ticket"]}
            self.assertEqual(visit("/finish",payload)[0],400)
            status,page=visit("/callback",query="state="+state+"&code=synthetic-only")
            self.assertEqual(status,200)
            self.assertIn(b"Open Hardbound",page)
            for value in ("synthetic-only","fake-secret",state,result["ticket"]):
                self.assertNotIn(value.encode(),page)
            for invalid in ("state=bad&code=fake","state="+state+"&code=x&code=y",
                            "state="+state+"&code=x&error=denied","state="+state+"&code="):
                self.assertEqual(visit("/callback",query=invalid)[0],400)
            self.assertEqual(visit("/callback",query="state="+state+"&error=declined")[0],200)
            with patch.object(g,"tokens",return_value={"access_token":"test"}):
                self.assertEqual(visit("/finish",dict(payload,code="synthetic-only"))[0],200)
                self.assertEqual(visit("/refresh",{"refresh":"demo"})[0],200)
if __name__=="__main__":
    unittest.main()
