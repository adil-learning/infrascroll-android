TITLE="502 Bad Gateway"
LEVEL="Intermediate"
NEEDS=""
TASK="Users open http://web2/ . nginx on web2 passes the request to the app on web1.
They see '502 Bad Gateway'. Find out why, and repair it on the proxy, not on the app.
The app must also see the real address of the user in the header X-Forwarded-For."
HINT="502 means: the proxy is fine, but the server behind it is not reachable. /var/log/nginx/error.log on web2 shows the address it tried.
On which port does the app really listen? ssh web1 sudo ss -tlnp"
setup() { on web1 'sudo bash -s' <<'R'
pkill -f /opt/echo.py || true
cat > /opt/echo.py <<'C'
from http.server import *
class H(BaseHTTPRequestHandler):
    def do_GET(s):
        s.send_response(200); s.end_headers()
        s.wfile.write(f"shop ok, client={s.headers.get('X-Forwarded-For')}\n".encode())
    def log_message(s, *a): pass
ThreadingHTTPServer(("0.0.0.0", 9000), H).serve_forever()
C
setsid nohup python3 /opt/echo.py < /dev/null > /dev/null 2>&1 &
R
on web2 'sudo bash -s' <<'R'
pkill nginx || true; sleep 1
cat > /etc/nginx/conf.d/shop.conf <<'C'
server {
    listen 80;
    location / {
        proxy_pass http://web1:8000;
    }
}
C
nginx
R
}
check() {
  test_that "the page works through the proxy" sh_ok 'curl -fs -m 5 http://web2/ | grep -q "shop ok"'
  test_that "the app sees the address of the user" sh_ok 'curl -fs -m 5 http://web2/ | grep -qE "client=[0-9]+\."'
  test_that "the app still listens on its own port" curl -fs -m 5 http://web1:9000/
}
solution() {
  on web2 "sudo sed -i 's#proxy_pass .*#proxy_pass http://web1:9000;\n        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;#' /etc/nginx/conf.d/shop.conf; sudo nginx -t && sudo nginx -s reload"
  sleep 1
}
