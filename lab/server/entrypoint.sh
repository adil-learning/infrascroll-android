#!/bin/bash
set -eu
until [ -f /keys/id_ed25519.pub ]; do sleep 1; done
install -d -m 700 -o student -g student /home/student/.ssh
install -m 600 -o student -g student /keys/id_ed25519.pub /home/student/.ssh/authorized_keys
exec /usr/sbin/sshd -D -e
