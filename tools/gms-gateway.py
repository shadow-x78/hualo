#!/usr/bin/env python3
import argparse
import html
import secrets
import shlex
import subprocess
import time
import urllib.parse
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer


class Gateway:
    def __init__(self, adb, serial, package):
        self.adb = adb
        self.serial = serial
        self.package = package

    def adb_run(self, args, timeout=10):
        return subprocess.run(
            [self.adb, "-s", self.serial, *args],
            stdout=subprocess.PIPE,
            stderr=subprocess.PIPE,
            timeout=timeout
        )

    def screencap(self):
        return subprocess.check_output(
            [self.adb, "-s", self.serial, "exec-out", "screencap", "-p"],
            timeout=15
        )

    def tap(self, x, y):
        self.adb_run(["shell", "input", "tap", str(x), str(y)])

    def key(self, code):
        self.adb_run(["shell", "input", "keyevent", str(code)])

    def text(self, value):
        self.adb_run(["shell", "input", "text " + shlex.quote(value.replace(" ", "%s"))])

    def start(self, package):
        self.adb_run(["shell", "monkey", "-p", package, "-c", "android.intent.category.LAUNCHER", "1"], 20)


class Handler(BaseHTTPRequestHandler):
    gateway = None
    token = ""

    def log_message(self, format, *args):
        pass

    def allowed(self, query):
        supplied = query.get("token", [""])[0]
        return secrets.compare_digest(supplied, self.token)

    def page(self):
        return f"""<!doctype html>
<html><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<style>
body{{margin:0;background:#08110f;color:#d9f4eb;font:14px system-ui,sans-serif}}
header{{padding:10px;display:flex;gap:8px;align-items:center;flex-wrap:wrap}}
img{{width:100%;height:auto;display:block;background:#000}}
button,input{{font:inherit;padding:8px 10px;border-radius:8px;border:1px solid #24443b;background:#10231e;color:#d9f4eb}}
button{{background:#56e0b0;color:#052019;border:0}}
#bar{{padding:10px}}
</style></head><body>
<header>
<strong>Hualo GMS gateway</strong>
<button onclick="key(4)">Back</button>
<button onclick="key(3)">Home</button>
<button onclick="key(66)">Enter</button>
<input id="pid" placeholder="package" value="{html.escape(self.gateway.package or '')}">
<button onclick="startApp()">Open app</button>
</header>
<div id="bar"><input id="txt" placeholder="text"> <button onclick="sendText()">Send text</button></div>
<img id="screen" src="/stream?token={self.token}" alt="GMS device screen">
<script>
const token={self.token!r};
const img=document.getElementById('screen');
img.addEventListener('click',e=>{{
  const r=img.getBoundingClientRect();
  const x=Math.round((e.clientX-r.left)*img.naturalWidth/r.width);
  const y=Math.round((e.clientY-r.top)*img.naturalHeight/r.height);
  fetch(`/tap?token=${{token}}&x=${{x}}&y=${{y}}`);
}});
function key(c){{fetch(`/key?token=${{token}}&code=${{c}}`);}}
function sendText(){{
  const value=document.getElementById('txt').value;
  if(!value)return;
  fetch(`/text?token=${{token}}&value=${{encodeURIComponent(value)}}`);
}}
function startApp(){{
  const value=document.getElementById('pid').value.trim();
  if(!value)return;
  fetch(`/start?token=${{token}}&package=${{encodeURIComponent(value)}}`);
}}
</script>
</body></html>"""

    def do_GET(self):
        parsed = urllib.parse.urlparse(self.path)
        query = urllib.parse.parse_qs(parsed.query)
        if not self.allowed(query):
            self.send_error(401)
            return
        if parsed.path == "/":
            body = self.page().encode("utf-8")
            self.send_response(200)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)
            return
        if parsed.path == "/snapshot":
            data = self.gateway.screencap()
            self.send_response(200)
            self.send_header("Content-Type", "image/png")
            self.send_header("Content-Length", str(len(data)))
            self.end_headers()
            self.wfile.write(data)
            return
        if parsed.path == "/stream":
            self.send_response(200)
            self.send_header("Content-Type", "multipart/x-mixed-replace; boundary=frame")
            self.end_headers()
            try:
                while True:
                    data = self.gateway.screencap()
                    self.wfile.write(b"--frame\r\n")
                    self.wfile.write(b"Content-Type: image/png\r\n")
                    self.wfile.write(b"Content-Length: " + str(len(data)).encode() + b"\r\n\r\n")
                    self.wfile.write(data)
                    self.wfile.write(b"\r\n")
                    self.wfile.flush()
                    time.sleep(0.15)
            except (BrokenPipeError, ConnectionResetError, subprocess.SubprocessError):
                pass
            return
        if parsed.path == "/tap":
            try:
                x = int(query.get("x", ["0"])[0])
                y = int(query.get("y", ["0"])[0])
            except ValueError:
                self.send_error(400)
                return
            if not (0 <= x <= 20000 and 0 <= y <= 20000):
                self.send_error(400)
                return
            self.gateway.tap(x, y)
            self.send_response(204)
            self.end_headers()
            return
        if parsed.path == "/key":
            code = query.get("code", [""])[0]
            if not code.isdigit():
                self.send_error(400)
                return
            self.gateway.key(code)
            self.send_response(204)
            self.end_headers()
            return
        if parsed.path == "/text":
            value = query.get("value", [""])[0]
            if not value or len(value) > 200 or "\n" in value or "\r" in value:
                self.send_error(400)
                return
            self.gateway.text(value)
            self.send_response(204)
            self.end_headers()
            return
        if parsed.path == "/start":
            package = query.get("package", [""])[0]
            if not package.replace(".", "").replace("_", "").isalnum():
                self.send_error(400)
                return
            self.gateway.start(package)
            self.send_response(204)
            self.end_headers()
            return
        self.send_error(404)


def main():
    parser = argparse.ArgumentParser(description="Hualo GMS gateway")
    parser.add_argument("--adb", default="adb")
    parser.add_argument("--serial", required=True)
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=8099)
    parser.add_argument("--token", default="")
    parser.add_argument("--package", default="")
    args = parser.parse_args()

    token = args.token or secrets.token_urlsafe(24)
    Handler.gateway = Gateway(args.adb, args.serial, args.package)
    Handler.token = token
    server = ThreadingHTTPServer((args.host, args.port), Handler)
    print(f"http://{args.host}:{args.port}/?token={token}")
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()


if __name__ == "__main__":
    main()
