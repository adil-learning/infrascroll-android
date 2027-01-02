#!/bin/bash
# InfraLab: practise on real systems on your own computer. Start with: bash lab/lab.sh help
set -u
cd "$(dirname "$0")" || exit 1
export MSYS_NO_PATHCONV=1 COMPOSE_PROFILES='*'
mkdir -p work
DONE=work/.done; touch "$DONE"

say() { printf '%s\n' "$*"; }
die() { say "$*" >&2; exit 1; }
dc() { docker compose "$@"; }
need_docker() { docker info >/dev/null 2>&1 || die "Docker is not running. Open Docker Desktop, wait until it says 'running', and try again."; }
inside() { dc exec -T toolbox bash /lab/run.sh "$@"; }
mission() { [ -n "${1:-}" ] && [ -f "missions/$1.sh" ] || die "Unknown mission '${1:-}'. See: bash lab/lab.sh list"; }
value() { sed -n "s/^$2=['\"]\(.*\)['\"]\$/\1/p" "missions/$1.sh" | head -1; }

up() { # up [part...]: the basis always, other parts only when a mission needs them
  need_docker
  say "Starting: toolbox web1 web2 $*  (the first time takes some minutes)"
  dc up -d --build --quiet-pull toolbox web1 web2 "$@" >/tmp/infralab.log 2>&1 || { tail -20 /tmp/infralab.log; die "Start failed."; }
  local i part
  # Parts that this mission does not use only cost memory.
  for part in aws docker k8s; do case " $* " in *" $part "*) ;; *) dc stop "$part" >/dev/null 2>&1 ;; esac; done
  for i in $(seq 1 30); do dc exec -T toolbox bash -c 'ssh -o ConnectTimeout=2 web1 true && ssh -o ConnectTimeout=2 web2 true' >/dev/null 2>&1 && break; sleep 1; done
  for part in "$@"; do
    for i in $(seq 1 60); do
      case $part in
        k8s) dc exec -T k8s sh -c 'kubectl get nodes 2>/dev/null | grep -q " Ready" && kubectl get sa default' >/dev/null 2>&1 && break ;;
        docker) dc exec -T toolbox docker version >/dev/null 2>&1 && break ;;
        aws) dc exec -T toolbox curl -fs http://aws:5000/moto-api/ >/dev/null 2>&1 && break ;;
      esac
      [ "$i" = 60 ] && die "$part did not become ready. Look at: docker compose -f lab/compose.yaml logs $part"
      sleep 2
    done
  done
}
# New servers for each mission, so that nothing from the last one is left.
fresh() { dc rm -sf web1 web2 >/dev/null 2>&1; }
start() { mission "$1"; need_docker; fresh; local n; n=$(value "$1" NEEDS); up $n; inside setup "$1" || die "Setup failed."; inside text "$1"
  say "Your files: lab/work/$1"; say "Work here:  bash lab/lab.sh shell"; say "Then:       bash lab/lab.sh check $1"; }
check() { mission "$1"; need_docker; if inside check "$1"; then grep -qx "$1" "$DONE" || echo "$1" >> "$DONE"; else return 1; fi; }

cmd=${1:-help}; [ $# -gt 0 ] && shift
case $cmd in
  doctor)
    need_docker; say "✓ Docker is running"
    mem=$(docker info --format '{{.MemTotal}}'); gb=$((mem / 1000000000))
    [ "$gb" -ge 6 ] && say "✓ Docker may use $gb GB of memory" || say "! Docker has only $gb GB. Kubernetes missions need about 4 GB."
    free=$(df -Pk . | awk 'NR==2 {print int($4/1000000)}')
    [ "$free" -ge 10 ] && say "✓ $free GB of disk free" || say "! Only $free GB free. Keep 10 GB free." ;;
  up) up "$@" && say "Ready. Next: bash lab/lab.sh list" ;;
  list)
    for f in missions/*.sh; do id=$(basename "$f" .sh); mark=' '; grep -qx "$id" "$DONE" && mark='✓'; printf '%s %-20s %-12s %s\n' "$mark" "$id" "$(value "$id" LEVEL)" "$(value "$id" TITLE)"; done
    say; say "$(wc -l < "$DONE") of $(ls missions | wc -l) done" ;;
  start|reset) start "${1:-}" ;;
  check) check "${1:-}" ;;
  task) mission "${1:-}"; inside text "$1" ;;
  hint) mission "${1:-}"; inside hint "$1" ;;
  solution) mission "${1:-}"; say "One possible solution. Try the hint first."; say; inside show "$1" ;;
  shell) need_docker; dc exec toolbox bash ;;
  down) need_docker; dc stop >/dev/null 2>&1; say "Stopped. Your files and your ticks are kept. If you were in the middle of a mission, begin with: reset NAME" ;;
  destroy) need_docker; dc down -v --rmi local >/dev/null 2>&1; say "Containers and lab data removed. lab/work is kept." ;;
  selftest) # proves that each mission is broken at first and that its solution works
    bad=0
    for id in ${*:-$(ls missions | sed 's/\.sh$//')}; do
      fresh; up $(value "$id" NEEDS) >/dev/null
      inside setup "$id" >/tmp/st.log 2>&1 || { say "✗ $id: setup failed"; tail -5 /tmp/st.log; bad=1; continue; }
      if inside check "$id" >/tmp/st.log 2>&1; then say "✗ $id: passes without any work"; bad=1; continue; fi
      inside solution "$id" >/tmp/st2.log 2>&1 || { say "✗ $id: solution failed"; tail -8 /tmp/st2.log; bad=1; continue; }
      if inside check "$id" >/tmp/st.log 2>&1; then say "✓ $id"; else say "✗ $id: not solved by its solution"; cat /tmp/st.log; bad=1; fi
    done; exit $bad ;;
  *) cat <<'H'
InfraLab: broken systems for you to repair.

  bash lab/lab.sh doctor          is my computer ready?
  bash lab/lab.sh list            all missions, and what you have done
  bash lab/lab.sh start NAME      build the broken system and read the task
  bash lab/lab.sh shell           go in and work (exit to leave)
  bash lab/lab.sh check NAME      did I solve it?
  bash lab/lab.sh hint NAME       a push in the right direction
  bash lab/lab.sh solution NAME   one possible solution
  bash lab/lab.sh reset NAME      start the mission again from the beginning
  bash lab/lab.sh down            stop everything and free the memory
  bash lab/lab.sh destroy         remove the lab from Docker
H
  ;;
esac
