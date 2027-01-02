TITLE="The wrong address"
LEVEL="Basic"
NEEDS=""
TASK="On web1,  curl http://api.lab/  fails, but the service runs on web2 and is healthy.
Repair the name, so that web1 reaches the service. Do not write a fixed address of a
container into your command: the name api.lab must work."
HINT="Compare 'getent hosts api.lab' with 'getent hosts web2'. Which file is asked before DNS?
/etc/hosts is special in a container: sed -i cannot replace it. Copy it, change the copy and write it back with: sudo tee /etc/hosts < copy"
setup() {
on web2 'sudo bash -s' <<'R'
pkill nginx || true; sleep 1; rm -f /etc/nginx/conf.d/*
printf 'server {\n  listen 80;\n  return 200 "api ok\\n";\n}\n' > /etc/nginx/conf.d/api.conf; nginx
R
on web1 'sudo bash -s' <<'R'
grep -v api.lab /etc/hosts > /tmp/h; echo '10.99.99.99 api.lab' >> /tmp/h; cat /tmp/h > /etc/hosts
R
}
check() {
  test_that "the name leads to web2" on web1 '[ "$(getent hosts api.lab | cut -d" " -f1)" = "$(getent hosts web2 | cut -d" " -f1)" ]'
  test_that "the service answers by its name" on web1 'curl -fs -m 4 http://api.lab/ | grep -q "api ok"'
  test_that "there is only one entry for the name" on web1 '[ $(grep -c api.lab /etc/hosts) = 1 ]'
}
solution() { on web1 'IP=$(getent hosts web2 | cut -d" " -f1); sed "s/^.* api.lab/$IP api.lab/" /etc/hosts > /tmp/new; sudo tee /etc/hosts < /tmp/new'; }
