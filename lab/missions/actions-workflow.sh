TITLE="Repair and secure a GitHub Actions workflow"
LEVEL="Intermediate"
NEEDS=""
TASK="Repair .github/workflows/ci.yml in this folder:
  - 'actionlint' must report no mistakes.
  - The job deploy runs only after the job test was successful, and only on the branch main.
  - The workflow token has only the right to read the code (permissions).
  - Every job has a time limit.
  - The title of the pull request must not be able to run commands (script injection).
Test it here:  actionlint"
HINT="needs: test, and if: github.ref == 'refs/heads/main'. At the top: permissions: with contents: read. In each job: timeout-minutes.
Never write \${{ github.event.pull_request.title }} inside run. Put it into env and use \"\$TITLE\"."
setup() {
  git init -q . ; mkdir -p .github/workflows
  cat > .github/workflows/ci.yml <<'Y'
name: CI
on:
  push:
  pull_request:
jobs:
  test:
    runs-on: ubuntu-latst
    steps:
      - uses: actions/checkout@v7
      - run: echo "Testing ${{ github.event.pull_request.title }}"
      - run: make test
  deploy:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v7
      - run: ./deploy.sh ${{ needs.test.outputs.version }}
Y
}
check() {
  python3 - <<'P' > /tmp/wf.json 2>/dev/null
import json, yaml
print(json.dumps(yaml.safe_load(open(".github/workflows/ci.yml")), default=str))
P
  test_that "actionlint finds nothing" actionlint
  test_that "deploy waits for test" jq -e '.jobs.deploy.needs | (. == "test" or . == ["test"])' /tmp/wf.json
  test_that "deploy runs only on main" sh_ok 'jq -r ".jobs.deploy.if" /tmp/wf.json | grep -qE "github.ref(_name)? == .(refs/heads/)?main."'
  test_that "the token can only read the code" jq -e '.permissions == {"contents":"read"}' /tmp/wf.json
  test_that "both jobs have a time limit" jq -e '[.jobs[]."timeout-minutes"] | length == 2 and all(. != null and . <= 60)' /tmp/wf.json
  test_that "the title is not part of a command" sh_ok '! jq -r ".jobs[].steps[].run // empty" /tmp/wf.json | grep -q "github.event" && grep -q "pull_request.title" .github/workflows/ci.yml'
}
solution() {
  cat > .github/workflows/ci.yml <<'Y'
name: CI
on:
  push:
  pull_request:
permissions:
  contents: read
jobs:
  test:
    runs-on: ubuntu-latest
    timeout-minutes: 10
    steps:
      - uses: actions/checkout@v7
      - run: echo "Testing $TITLE"
        env:
          TITLE: ${{ github.event.pull_request.title }}
      - run: make test
  deploy:
    needs: test
    if: github.ref == 'refs/heads/main'
    runs-on: ubuntu-latest
    timeout-minutes: 15
    steps:
      - uses: actions/checkout@v7
      - run: ./deploy.sh
Y
}
