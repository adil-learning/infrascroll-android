TITLE="The final incident: the shop is down"
LEVEL="Advanced"
NEEDS=""
TASK="08:12. The shop http://web2/ shows an error. Nobody knows what was changed last night.
  web2  nginx, the entry. It passes requests to the app on web1.
  web1  the app /opt/shop/app.py, started with  sudo /opt/shop/start.sh
        It reads /opt/shop/settings.json and writes orders to /var/lib/shop/orders.log
Bring it back, so that http://web2/ says 'order saved' every time. There are four faults.
Then write postmortem.md in your folder with the headings: Impact, Timeline, Causes, Actions."
HINT="Go from outside to inside and read a log at every step: curl, /var/log/nginx/error.log on web2, ss -tlnp and /var/log/shop.log on web1.
After each repair, test again and read the NEW error. The app runs as the user shop."
setup() {
on web1 'sudo bash -s' <<'R'
pkill -f /opt/shop/app.py || true; pkill -f 'http.server 8080' || true
id shop 2>/dev/null || useradd -r shop
mkdir -p /opt/shop /var/lib/shop; rm -rf /var/lib/shop/*
cat > /opt/shop/app.py <<'C'
import json
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

settings = json.load(open("/opt/shop/settings.json"))


class Shop(BaseHTTPRequestHandler):
    def do_GET(self):
        try:
            with open("/var/lib/shop/orders.log", "a") as orders:
                orders.write("order\n")
            code, text = 200, "order saved\n"
        except OSError as error:
            code, text = 500, f"cannot save: {error}\n"
        self.send_response(code)
        self.end_headers()
        self.wfile.write(text.encode())


print("starting on port", settings["port"], flush=True)
ThreadingHTTPServer((settings["bind"], settings["port"]), Shop).serve_forever()
C
printf '{\n  "bind": "0.0.0.0",\n  "port": 8081,\n}\n' > /opt/shop/settings.json
cat > /opt/shop/start.sh <<'C'
#!/bin/bash
pkill -f /opt/shop/app.py; sleep 0.5
setsid nohup su shop -s /bin/bash -c 'python3 /opt/shop/app.py' < /dev/null > /var/log/shop.log 2>&1 &
sleep 1
C
chmod 755 /opt/shop/start.sh; touch /var/lib/shop/orders.log; chown -R root:root /var/lib/shop; chmod 755 /var/lib/shop
/opt/shop/start.sh
R
on web2 'sudo bash -s' <<'R'
pkill nginx || true; sleep 1; rm -f /etc/nginx/conf.d/*
printf 'server {\n    listen 80;\n    location / {\n        proxy_pass http://web1:8080;\n        proxy_connect_timeout 2s;\n    }\n    location = / {\n        return 503;\n    }\n}\n' > /etc/nginx/conf.d/shop.conf; nginx
R
}
check() {
  for i in 1 2 3; do test_that "visit $i: order saved" sh_ok 'curl -fs -m 5 http://web2/ | grep -q "order saved"'; done
  test_that "the orders are in the file" on web1 'sudo test $(sudo wc -l < /var/lib/shop/orders.log) -ge 3'
  test_that "the app does not run as root" on web1 'ps -eo user=,args= | grep "python3 /opt/shop/app.py" | grep -v grep | grep -q ^shop'
  test_that "the folder is not open for everybody" on web1 '[ -z "$(sudo find /var/lib/shop -perm -o+w)" ]'
  for h in Impact Timeline Causes Actions; do test_that "the postmortem has the part $h" grep -qiE "^#+ *$h" postmortem.md; done
}
solution() {
  on web1 'sudo bash -c "printf \"{\\\"bind\\\": \\\"0.0.0.0\\\", \\\"port\\\": 8080}\n\" > /opt/shop/settings.json; chown -R shop: /var/lib/shop; /opt/shop/start.sh"'
  on web2 "sudo sed -i '/location = \\/ {/,/}/d' /etc/nginx/conf.d/shop.conf; sudo nginx -t && sudo nginx -s reload"; sleep 1
  printf '# Impact\nNo orders for 20 minutes.\n\n# Timeline\n08:12 alert, 08:32 repaired.\n\n# Causes\nFour changes without a review.\n\n# Actions\nConfiguration in Git, a check before every start.\n' > postmortem.md
}
