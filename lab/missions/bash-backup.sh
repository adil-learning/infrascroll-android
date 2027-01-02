TITLE="A backup script you can trust"
LEVEL="Advanced"
NEEDS=""
TASK="Write backup.sh in this folder. It is called like this:
   ./backup.sh SOURCE TARGET
  - It writes TARGET/backup-DATE-TIME.tar.gz with everything in SOURCE.
  - It keeps only the newest 3 backups in TARGET and deletes older ones.
  - It works with spaces in names.
  - If SOURCE does not exist, it prints an error to stderr and ends with a code that is not 0,
    and it leaves no half-finished file behind."
HINT="Start with: #!/bin/bash and set -euo pipefail. Put quotes around every variable.
Write to a temporary name and use mv at the end. 'ls -1t ... | tail -n +4' lists all but the newest three.
Two backups in the same second need different names: date +%Y%m%d-%H%M%S-%N"
setup() { mkdir -p "data/my files"; echo hello > "data/my files/a b.txt"; echo x > data/c.txt; }
check() {
  rm -rf /tmp/bk; mkdir -p "/tmp/bk/the target"
  test_that "backup.sh exists and can be started" test -x backup.sh
  test_that "it makes a backup" ./backup.sh data "/tmp/bk/the target"
  test_that "files with spaces are inside" sh_ok 'tar tzf "$(ls "/tmp/bk/the target"/backup-*.tar.gz | head -1)" | grep -q "my files/a b.txt"'
  for _ in 1 2 3 4; do ./backup.sh data "/tmp/bk/the target" >/dev/null 2>&1; sleep 0.1; done
  test_that "only the newest 3 are kept" sh_ok '[ $(ls "/tmp/bk/the target" | wc -l) = 3 ]'
  test_that "a missing source is an error" sh_ok '! ./backup.sh /does/not/exist "/tmp/bk/the target" 2>/tmp/err && [ -s /tmp/err ]'
  test_that "an error leaves nothing behind and deletes nothing" sh_ok '[ $(ls "/tmp/bk/the target" | wc -l) = 3 ]'
  test_that "shellcheck has no complaints" shellcheck backup.sh
}
solution() {
  cat > backup.sh <<'C'
#!/bin/bash
set -euo pipefail
src=${1:?usage: backup.sh SOURCE TARGET} target=${2:?usage: backup.sh SOURCE TARGET}
[ -d "$src" ] || { echo "Source not found: $src" >&2; exit 1; }
tmp=$(mktemp "$target/.tmp-XXXXXX")
trap 'rm -f "$tmp"' EXIT
tar czf "$tmp" -C "$src" .
mv "$tmp" "$target/backup-$(date +%Y%m%d-%H%M%S-%N).tar.gz"
find "$target" -name 'backup-*.tar.gz' | sort -r | tail -n +4 | while IFS= read -r old; do rm -- "$old"; done
C
  chmod +x backup.sh
}
