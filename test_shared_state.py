import base64, hashlib, secrets, shutil, subprocess, tempfile, time, unittest
from pathlib import Path
from unittest.mock import patch
from redis import Redis
from starling_gateway import TrueLayer

class DistributedApproval(unittest.TestCase):
    @unittest.skipUnless(shutil.which("redis-server"), "requires local redis-server")
    def test_cross_instance(self):
        with tempfile.TemporaryDirectory(dir="/tmp") as temp:
            path=str(Path(temp)/"state.sock")
            process=subprocess.Popen(["redis-server","--port","0","--unixsocket",path,
                "--unixsocketperm","700","--save","","--appendonly","no","--dir",temp],
                stdout=subprocess.DEVNULL)
            try:
                for i in range(100):
                    if Path(path).is_socket():
                        break
                    time.sleep(.02)
                def instance():
                    return TrueLayer("demo","fixture","example.invalid",Redis(unix_socket_path=path))
                raw=secrets.token_bytes(32)
                encode=lambda data:base64.urlsafe_b64encode(data).decode().rstrip("=")
                state=instance().start(encode(hashlib.sha256(raw).digest()))["state"]
                query="code=fixture&state="+state
                self.assertTrue(instance().callback(query))
                with self.assertRaises(ValueError):
                    instance().callback(query)
                app=instance()
                self.assertTrue(0<app.store.ttl(app.namespace+state)<=300)
                with patch.object(app,"tokens",return_value={"ok":True}):
                    self.assertTrue(app.finish(state,encode(raw))["ok"])
                with self.assertRaises(KeyError):
                    instance().finish(state,encode(raw))
            finally:
                process.terminate()
                process.wait(timeout=5)
