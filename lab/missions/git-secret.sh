TITLE="A password in the history"
LEVEL="Advanced"
NEEDS=""
TASK="In the repository 'api', somebody committed config.env with a password. A later commit
deleted the file, but the password is still in the history. The repository was not pushed yet.
  1. Remove the file from the WHOLE history. Keep all other commits and files.
  2. Make sure that config.env cannot be committed again by accident.
In real life you would also do one more thing, first of all: change the password."
HINT="gitleaks git shows where the secret is. 'git rebase -i --root' can edit an old commit, or use
git filter-branch --index-filter 'git rm --cached --ignore-unmatch config.env' HEAD
Old commits stay in the reflog and in refs/original until you clean them."
setup() {
  git init -q api; cd api
  echo "v1" > app.py; git add .; git commit -qm "Start api"
  # Not a real token. It is put together here so that scanners leave this file alone.
  local fake=ghp; fake+=_9fK2mQ7xLw3Zr8TnVb5Yc1HdJs4PaGe6UiRo
  echo "DB_PASSWORD=$fake" > config.env; echo "v2" > app.py; git add .; git commit -qm "Add database"
  git rm -q config.env; git commit -qm "Remove config"
  echo "v3" > app.py; git add .; git commit -qm "Improve api"
}
check() {
  cd api || return
  test_that "no commit contains the password" sh_ok '[ -z "$(git log --all --format=%h -S 9fK2mQ7x)" ]'
  test_that "the secret scanner finds nothing" gitleaks git --no-banner .
  test_that "the other work is still there" sh_ok '[ "$(cat app.py)" = v3 ] && git log --format=%s | grep -qx "Improve api" && git log --format=%s | grep -qx "Start api"'
  test_that "config.env is ignored" git check-ignore -q config.env
}
solution() {
  cd api
  FILTER_BRANCH_SQUELCH_WARNING=1 git filter-branch -f --index-filter 'git rm -q --cached --ignore-unmatch config.env' HEAD
  git for-each-ref --format='%(refname)' refs/original | xargs -n1 git update-ref -d
  git reflog expire --expire=now --all; git gc -q --prune=now
  echo config.env > .gitignore; git add .gitignore; git commit -qm "Ignore local settings"
}
