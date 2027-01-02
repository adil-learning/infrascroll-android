TITLE="Harden SSH"
LEVEL="Intermediate"
NEEDS=""
TASK="An audit found problems on web2. Change the SSH server so that
  1. nobody can log in with a password,
  2. root cannot log in at all,
  3. only the user student may connect.
You must still be able to log in. Test before you reload:  sudo sshd -t
Reload without systemd:  sudo pkill -HUP -o sshd"
HINT="Put your own file in /etc/ssh/sshd_config.d/. For most settings the FIRST value that sshd reads wins, and files are read in the order of their names.
'sudo sshd -T' shows the settings that really count. One file there may already say something you do not want."
setup() { on web2 'sudo bash -s' <<'R'
rm -f /etc/ssh/sshd_config.d/*
printf 'PasswordAuthentication yes\nPermitRootLogin yes\n' > /etc/ssh/sshd_config.d/10-old.conf
pkill -HUP -o sshd
R
sleep 1; }
check() {
  test_that "you can still log in" on web2 true
  test_that "no login with a password" on web2 'sudo sshd -T | grep -qx "passwordauthentication no"'
  test_that "no login as root" on web2 'sudo sshd -T | grep -qx "permitrootlogin no"'
  test_that "only student may connect" on web2 'sudo sshd -T | grep -qx "allowusers student"'
  test_that "the running server uses it" sh_ok '! ssh -v -o PubkeyAuthentication=no -o BatchMode=yes web2 true 2>&1 | grep "can continue" | tail -1 | grep -q password'
}
solution() {
  on web2 'printf "PasswordAuthentication no\nPermitRootLogin no\nAllowUsers student\n" | sudo tee /etc/ssh/sshd_config.d/00-secure.conf; sudo sshd -t && sudo pkill -HUP -o sshd'
  sleep 1
}
