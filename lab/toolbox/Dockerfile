# The computer you work on. It has every tool, so nothing must be installed on your laptop.
FROM docker:29-cli AS docker

FROM ubuntu:24.04
ARG KUBECTL=v1.37.4 HELM=v4.3.3 TERRAFORM=1.17.3 ACTIONLINT=1.7.12 GITLEAKS=8.30.1 PROMETHEUS=3.17.0 TRIVY=0.77.0
RUN apt-get update && apt-get install -y --no-install-recommends \
      ca-certificates curl git groff-base jq less nano vim-tiny tree unzip make rsync openssh-client \
      iproute2 iputils-ping dnsutils netcat-openbsd traceroute tcpdump procps \
      python3 python3-venv python3-pip shellcheck yamllint \
 && rm -rf /var/lib/apt/lists/*
RUN pip install --no-cache-dir --break-system-packages ansible-core awscli boto3 requests pytest
RUN set -eux; cd /tmp; \
    curl -fsSLo /usr/local/bin/kubectl https://dl.k8s.io/release/${KUBECTL}/bin/linux/amd64/kubectl; \
    curl -fsSL https://get.helm.sh/helm-${HELM}-linux-amd64.tar.gz | tar xz --strip-components=1 -C /usr/local/bin linux-amd64/helm; \
    curl -fsSLo tf.zip https://releases.hashicorp.com/terraform/${TERRAFORM}/terraform_${TERRAFORM}_linux_amd64.zip; \
    unzip -q tf.zip terraform -d /usr/local/bin; \
    curl -fsSL https://github.com/rhysd/actionlint/releases/download/v${ACTIONLINT}/actionlint_${ACTIONLINT}_linux_amd64.tar.gz | tar xz -C /usr/local/bin actionlint; \
    curl -fsSL https://github.com/gitleaks/gitleaks/releases/download/v${GITLEAKS}/gitleaks_${GITLEAKS}_linux_x64.tar.gz | tar xz -C /usr/local/bin gitleaks; \
    curl -fsSL https://github.com/aquasecurity/trivy/releases/download/v${TRIVY}/trivy_${TRIVY}_Linux-64bit.tar.gz | tar xz -C /usr/local/bin trivy; \
    curl -fsSL https://github.com/prometheus/prometheus/releases/download/v${PROMETHEUS}/prometheus-${PROMETHEUS}.linux-amd64.tar.gz \
      | tar xz --strip-components=1 -C /usr/local/bin prometheus-${PROMETHEUS}.linux-amd64/promtool; \
    chmod +x /usr/local/bin/*; rm -rf /tmp/*
COPY --from=docker /usr/local/bin/docker /usr/local/bin/docker
COPY --from=docker /usr/local/libexec/docker/cli-plugins /usr/local/libexec/docker/cli-plugins
COPY entrypoint.sh /entrypoint.sh
ENV ANSIBLE_HOST_KEY_CHECKING=False ANSIBLE_NOCOLOR=1 ANSIBLE_PYTHON_INTERPRETER=auto_silent PYTHONWARNINGS=ignore EDITOR=nano TRIVY_CACHE_DIR=/cache/trivy \
    AWS_ACCESS_KEY_ID=lab AWS_SECRET_ACCESS_KEY=lab AWS_DEFAULT_REGION=eu-central-1 AWS_ENDPOINT_URL=http://aws:5000 AWS_PAGER= \
    KUBECONFIG=/cache/kubeconfig DOCKER_HOST=tcp://docker:2375
WORKDIR /work
ENTRYPOINT ["bash", "/entrypoint.sh"]
