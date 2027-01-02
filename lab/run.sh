#!/bin/bash
# Runs one part of a mission inside the toolbox: run.sh setup|check|solution|text MISSION
set -u
action=$1 id=$2
W=/work/$id
CHECKS=0 FAILED=0
on() { local host=$1; shift; ssh "$host" "$@"; }
# test_that "what should be true" command...
test_that() {
  local what=$1; shift
  CHECKS=$((CHECKS + 1))
  if "$@" >/tmp/out 2>&1; then echo "  ✓ $what"; else echo "  ✗ $what"; FAILED=$((FAILED + 1)); fi
}
sh_ok() { bash -c "$1"; }
# The k3s file points at 127.0.0.1, so make a copy that works from here.
if [ -f /kube/raw ]; then sed 's/127.0.0.1/k8s/' /kube/raw > /cache/kubeconfig; export KUBECONFIG=/cache/kubeconfig; fi
# shellcheck disable=SC1090
source "/lab/missions/$id.sh"
case $action in
  text) echo; echo "$TITLE"; echo; echo "$TASK"; echo ;;
  hint) echo "$HINT" ;;
  needs) echo "$NEEDS" ;;
  show) declare -f solution | sed '1,2d;$d;s/^    //' ;;
  setup) mkdir -p "$W"; find "$W" -mindepth 1 -delete; cd "$W" && set -e && setup >/dev/null ;;
  solution) cd "$W" && set -e && solution ;;
  check)
    cd "$W" || exit 1
    # Windows editors may save CRLF line endings, which break scripts on Linux.
    grep -rlI $'\r' . --exclude-dir=.git 2>/dev/null | while read -r f; do sed -i 's/\r$//' "$f"; echo "  (fixed Windows line endings in $f)"; done
    check
    echo
    if [ "$FAILED" = 0 ]; then echo "  Mission complete: $CHECKS of $CHECKS."; else echo "  $((CHECKS - FAILED)) of $CHECKS. Keep going."; exit 1; fi ;;
esac
