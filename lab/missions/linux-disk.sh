TITLE="The log that eats the disk"
LEVEL="Basic"
NEEDS=""
TASK="web1 is running out of disk space. Something under /var/lib uses far too much.
Find the biggest file and make it empty. The program 'collector' writes to this file
and must NOT be stopped or restarted: customers are using it."
HINT="du -xh /var/lib | sort -h | tail shows the big folders.
If you delete the file, the program keeps it open and the space is not free. Which command sets the size of a file to 0?"
setup() { on web1 'sudo bash -s' <<'R'
pkill -f /opt/collector.sh || true
mkdir -p /var/lib/collector/spool
head -c 300M /dev/zero > /var/lib/collector/spool/events.log
cat > /opt/collector.sh <<'C'
#!/bin/bash
exec >> /var/lib/collector/spool/events.log
while true; do echo "$(date +%T) event"; sleep 2; done
C
setsid nohup bash /opt/collector.sh < /dev/null > /dev/null 2>&1 &
sleep 1; pgrep -f /opt/collector.sh | head -1 > /root/collector.pid
R
}
check() {
  test_that "the file is small again" on web1 'test $(sudo stat -c %s /var/lib/collector/spool/events.log) -lt 1000000'
  test_that "the program was never restarted" on web1 'sudo kill -0 $(sudo cat /root/collector.pid)'
  test_that "no deleted file still uses space" on web1 '! sudo ls -l /proc/$(sudo cat /root/collector.pid)/fd | grep -q deleted'
}
solution() {
  on web1 'sudo du -ah /var/lib | sort -h | tail -5; sudo truncate -s 0 /var/lib/collector/spool/events.log'
}
