TITLE="It works on the server, but nobody can reach it"
LEVEL="Basic"
NEEDS=""
TASK="The app on web1 answers when you are on the server:  curl http://localhost:8080
From your toolbox it does not:                       curl http://web1:8080
Repair it. The app is started with  sudo /opt/app/start.sh  and its settings are in /opt/app/app.env"
HINT="Look at the address in front of the port: sudo ss -tlnp. 127.0.0.1 can be reached only from the same machine."
setup() { on web1 'sudo bash -s' <<'R'
mkdir -p /opt/app/www; echo 'app is fine' > /opt/app/www/index.html
echo 'BIND=127.0.0.1' > /opt/app/app.env
cat > /opt/app/start.sh <<'C'
#!/bin/bash
pkill -f 'http.server 8080'; sleep 0.5
source /opt/app/app.env
setsid nohup python3 -m http.server 8080 --bind "$BIND" --directory /opt/app/www < /dev/null > /var/log/app.log 2>&1 &
sleep 1
C
chmod +x /opt/app/start.sh; /opt/app/start.sh
R
}
check() {
  test_that "the app answers on the server" on web1 'curl -fs -m 3 http://localhost:8080'
  test_that "the app answers from outside" curl -fs -m 3 http://web1:8080
  test_that "the setting is in the file, so it survives a restart" on web1 '! grep -q "127.0.0.1" /opt/app/app.env'
}
solution() { on web1 'sudo sed -i s/127.0.0.1/0.0.0.0/ /opt/app/app.env; sudo /opt/app/start.sh'; }
