"""Disposable backend only, with SMTP pointed at 127.0.0.1:10255 and no TLS/auth."""
import email
import re
import socketserver
import threading
import uuid
from e2e_api import BASE, request

assert BASE.startswith(("http://127.0.0.1:", "http://localhost:"))
messages = []

class Mailbox(socketserver.StreamRequestHandler):
    def handle(self):
        self.wfile.write(b"220 localhost\r\n")
        while line := self.rfile.readline():
            if line.startswith(b"DATA"):
                self.wfile.write(b"354 go ahead\r\n")
                data = b"".join(iter_until_dot(self.rfile))
                messages.append(email.message_from_bytes(data).get_payload(decode=True).decode())
            elif line.startswith(b"QUIT"):
                self.wfile.write(b"221 bye\r\n")
                break
            self.wfile.write(b"250 OK\r\n")

def iter_until_dot(stream):
    for line in stream:
        if line == b".\r\n":
            break
        yield line

socketserver.TCPServer.allow_reuse_address = True
with socketserver.TCPServer(("127.0.0.1",10255),Mailbox) as server:
    threading.Thread(target=server.serve_forever,daemon=True).start()
    address = uuid.uuid4().hex + "@example.test"
    credentials = {"email":address,"password":uuid.uuid4().hex}
    status, account = request("POST","/auth/register",dict(credentials,name="Email QA"))
    assert status == 200 and not account["user"]["emailVerified"]
    token = account["token"]
    for action, path in [("resend-verification","verify-email"), ("forgot-password","reset-password")]:
        assert request("POST","/auth/"+action,{"email":address},token)[0]==200
        link = re.search(path+r"\?token=([a-f0-9-]+)",messages[-1]).group(1)
        payload = {"token":link,"password":uuid.uuid4().hex}
        assert request("POST","/auth/"+path,payload)[0]==200
        replay = request("POST","/auth/"+path,payload)[0]
        assert replay == 401, (path,replay)
        if path=="verify-email":
            assert request("GET","/users/me",token=token)[1]["emailVerified"]
    assert request("GET","/users/me",token=token)[0]==401
    assert request("POST","/auth/refresh",{"refreshToken":token})[0]==400
    assert request("POST","/auth/login",credentials)[0]==401
    status, result = request("POST","/auth/login",dict(credentials,password=payload["password"]))
    assert status==200
    assert request("DELETE","/users/me",token=result["token"])[0]==200
    server.shutdown()
    print("Email verification, password reset, replay prevention and token revocation passed")
