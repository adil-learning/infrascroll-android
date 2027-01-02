TITLE="Bring back the lost work"
LEVEL="Intermediate"
NEEDS=""
TASK="A colleague typed 'git reset --hard' in the repository 'shop' and lost the commit
'Add payment'. It was never pushed. Bring it back on the branch main.
The commit that came after the accident must stay too."
HINT="Git keeps every place where HEAD has been for a while: git reflog.
Find the lost commit and add it to main with cherry-pick."
setup() {
  git init -q shop; cd shop
  echo start > app.txt; git add .; git commit -qm "Start shop"
  echo "pay()" > payment.txt; git add .; git commit -qm "Add payment"
  git reset -q --hard HEAD~1
  echo "help" > help.txt; git add .; git commit -qm "Add help page"
}
check() {
  cd shop || return
  test_that "payment.txt is back" grep -q 'pay()' payment.txt
  test_that "the commit 'Add payment' is on main" sh_ok 'git log main --format=%s | grep -qx "Add payment"'
  test_that "the newer commit is still there" sh_ok 'git log main --format=%s | grep -qx "Add help page"'
  test_that "nothing is left uncommitted" sh_ok '[ -z "$(git status --porcelain)" ]'
}
solution() { cd shop; git cherry-pick "$(git reflog --format='%h %gs' | grep 'commit: Add payment' | cut -d' ' -f1)"; }
