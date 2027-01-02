TITLE="The web server does not start"
LEVEL="Intermediate"
NEEDS=""
TASK="nginx on web1 does not start after a change last night. Repair it so that
http://web1/ shows the text 'Welcome to the shop'.
There is more than one problem. This server has no systemd: use 'sudo nginx' to start
and 'sudo nginx -s reload' to reload."
HINT="'sudo nginx -t' names the file and the line. Repair one thing, and test again.
When it runs but says 403, look at the permissions on the way to the file, and at /var/log/nginx/error.log."
setup() { on web1 'sudo bash -s' <<'R'
pkill nginx || true; sleep 1
rm -f /etc/nginx/sites-enabled/* /etc/nginx/conf.d/*; rm -rf /srv/shop; mkdir -p /srv/shop
echo 'Welcome to the shop' > /srv/shop/index.html; chmod 700 /srv/shop
cat > /etc/nginx/conf.d/shop.conf <<'C'
server {
    listen 80
    root /srv/shopp;
    index index.html;
}
C
R
}
check() {
  test_that "the configuration is valid" on web1 'sudo nginx -t'
  test_that "the page is shown" sh_ok 'curl -fs -m 5 http://web1/ | grep -q "Welcome to the shop"'
  test_that "the web server does not run as root for visitors" on web1 'ps -o user= -C nginx | grep -q www-data'
}
solution() {
  on web1 "sudo sed -i 's/listen 80\$/listen 80;/; s/shopp/shop/' /etc/nginx/conf.d/shop.conf; sudo chmod 755 /srv/shop; sudo nginx -t && sudo nginx"
}
