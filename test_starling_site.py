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
    def test_browser_handoff(self):
        g=Gateway("example-client","fake-secret","example.invalid")
        encode=lambda x:base64.urlsafe_b64encode(x).decode().rstrip("=")
        raw=secrets.token_bytes(32)
        with patch.object(site,"gateway",g):
            status,response=visit("/start",{"challenge":encode(hashlib.sha256(raw).digest())})
            self.assertEqual(status,200)
            state=json.loads(response)["state"]
            payload={"verifier":encode(raw),"state":state}
            self.assertEqual(visit("/finish",payload)[0],409)
            status,page=visit("/callback",query="state="+state+"&code=synthetic-only")
            self.assertEqual(status,200)
            self.assertNotIn(b"synthetic-only",page)
            self.assertNotIn(b"fake-secret",page)
            with patch.object(g,"tokens",return_value={"access_token":"test"}):
                self.assertEqual(visit("/finish",payload)[0],200)
                self.assertEqual(visit("/finish",payload)[0],400)
                self.assertEqual(visit("/refresh",{"refresh":"demo"})[0],200)
            self.assertEqual(visit("/callback",query="state=bad&code=fake")[0],400)
if __name__=="__main__":
    unittest.main()
