TITLE="A shared folder for the team"
LEVEL="Basic"
NEEDS=""
TASK="On web1, the users anna and ben are in the group devs. Both must be able to
create files in /srv/project AND change the files of each other.
Today ben cannot change the files of anna. Other users must not see the folder.

Go to the server with:   ssh web1
Do not use chmod 777."
HINT="New files belong to the private group of their creator. Which bit on a folder passes on the group of the folder?
And which umask or default ACL lets the group write? /etc/profile.d or 'setfacl -d' (package acl) can help.
The check creates new files with umask 002, so the folder itself is what matters."
setup() { on web1 'sudo bash -s' <<'R'
getent group devs || groupadd devs
for u in anna ben; do id $u >/dev/null 2>&1 || useradd -m $u; usermod -aG devs $u; done
id guest >/dev/null 2>&1 || useradd -m guest
rm -rf /srv/project; mkdir -p /srv/project; chown anna:anna /srv/project; chmod 755 /srv/project
su anna -c 'echo plan > /srv/project/plan.txt'
R
}
check() {
  on web1 'sudo rm -f /srv/project/new-*'
  test_that "anna can create a file" on web1 "sudo su anna -c 'umask 002; echo one > /srv/project/new-a'"
  test_that "ben can change this new file" on web1 "sudo su ben -c 'echo two >> /srv/project/new-a'"
  test_that "ben can change the old file plan.txt" on web1 "sudo su ben -c 'echo more >> /srv/project/plan.txt'"
  test_that "other users cannot look inside" on web1 "! sudo su guest -c 'ls /srv/project'"
}
solution() {
  on web1 'sudo chgrp -R devs /srv/project && sudo chmod 2770 /srv/project && sudo chmod g+w /srv/project/plan.txt'
}
