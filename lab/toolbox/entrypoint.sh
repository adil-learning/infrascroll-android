#!/bin/bash
# Makes one SSH key for the lab servers. It exists only inside Docker.
set -eu
[ -f /keys/id_ed25519 ] || ssh-keygen -q -t ed25519 -N '' -C lab -f /keys/id_ed25519
mkdir -p /root/.ssh && cp /keys/id_ed25519* /root/.ssh/ && chmod 600 /root/.ssh/id_ed25519
cat > /root/.ssh/config <<'C'
Host web1 web2
  User student
  StrictHostKeyChecking no
  UserKnownHostsFile /dev/null
  LogLevel ERROR
C
git config --global user.name "Lab Student"
git config --global user.email "student@example.com"
git config --global init.defaultBranch main
git config --global --add safe.directory '*'
echo "PS1='\[\e[1;32m\]lab\[\e[0m\]:\w\$ '" >> /root/.bashrc
exec sleep infinity
