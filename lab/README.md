# InfraLab

Broken systems for you to repair, on your own computer. Everything runs in Docker, costs nothing and needs no cloud account.

## Start

You need Docker Desktop and Git Bash. Use the folder of this project.

```bash
bash lab/lab.sh doctor
bash lab/lab.sh list
bash lab/lab.sh start linux-permissions
bash lab/lab.sh shell
```

The first start downloads the tools and can take 10 to 20 minutes. Later it takes seconds.

Work inside the shell, leave it with `exit`, and then:

```bash
bash lab/lab.sh check linux-permissions
```

| Command | What it does |
|---|---|
| `hint NAME` | a push in the right direction |
| `solution NAME` | one possible solution |
| `reset NAME` | the mission from the beginning |
| `down` | stop everything and free the memory |
| `destroy` | remove the lab from Docker |

## What is inside

| Part | What it is | Runs |
|---|---|---|
| `toolbox` | your workplace with kubectl, Helm, Terraform, Ansible, the AWS command line and more | always |
| `web1`, `web2` | two Linux servers with SSH | always |
| `aws` | a free simulation of AWS (Moto) | only for the AWS missions |
| `docker` | a separate Docker, so your own containers are safe | only for the Docker missions |
| `k8s` | a real Kubernetes cluster (k3s) | only for the Kubernetes missions |

Your files are in `lab/work`. Git ignores this folder.

No port is opened on your computer. The passwords and keys here are made for practice: never use them anywhere else.

## For the one who changes a mission

`bash lab/lab.sh selftest NAME` proves that a mission is broken at the start and that its solution works.
