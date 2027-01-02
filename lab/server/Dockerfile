# A small Linux server that you reach with SSH, like a virtual machine in a company.
FROM ubuntu:24.04
RUN apt-get update && apt-get install -y --no-install-recommends \
      openssh-server sudo python3 curl nginx iproute2 procps lsof less nano cron \
 && rm -rf /var/lib/apt/lists/* && rm -f /etc/nginx/sites-enabled/default \
 && mkdir -p /run/sshd && useradd -m -s /bin/bash student \
 && echo 'student ALL=(ALL) NOPASSWD:ALL' > /etc/sudoers.d/student
COPY entrypoint.sh /entrypoint.sh
CMD ["bash", "/entrypoint.sh"]
