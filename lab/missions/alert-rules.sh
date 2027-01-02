TITLE="An alert that wakes you only when it matters"
LEVEL="Advanced"
NEEDS=""
TASK="Write rules.yml for Prometheus with the alert HighErrorRate. It fires when more than 5% of the
requests of a job have a status of 5xx, measured over 5 minutes, and this lasts for 10 minutes.
It has the label severity: page and an annotation 'runbook'.
The metric is  http_requests_total{job=\"shop\", status=\"200\"}
The tests are ready. Run them:  promtool test rules tests.yml"
HINT="sum by (job) (rate(http_requests_total{status=~\"5..\"}[5m])) / sum by (job) (rate(http_requests_total[5m])) > 0.05
'for: 10m' stops short peaks from waking you up."
setup() {
  cat > tests.yml <<'Y'
rule_files: [rules.yml]
evaluation_interval: 1m
tests:
  - name: 10 percent errors for a long time
    interval: 1m
    input_series:
      - series: 'http_requests_total{job="shop", status="200"}'
        values: '0+900x40'
      - series: 'http_requests_total{job="shop", status="500"}'
        values: '0+60x40'
      - series: 'http_requests_total{job="shop", status="503"}'
        values: '0+40x40'
    alert_rule_test:
      - eval_time: 5m
        alertname: HighErrorRate
      - eval_time: 30m
        alertname: HighErrorRate
        exp_alerts:
          - exp_labels: {job: shop, severity: page}
  - name: 1 percent errors are normal
    interval: 1m
    input_series:
      - series: 'http_requests_total{job="shop", status="200"}'
        values: '0+990x40'
      - series: 'http_requests_total{job="shop", status="500"}'
        values: '0+10x40'
    alert_rule_test:
      - eval_time: 30m
        alertname: HighErrorRate
  - name: a peak of 4 minutes does not wake anybody
    interval: 1m
    input_series:
      - series: 'http_requests_total{job="shop", status="200"}'
        values: '0+900x40'
      - series: 'http_requests_total{job="shop", status="500"}'
        values: '0+0x10 200+200x3 800+0x26'
    alert_rule_test:
      - eval_time: 15m
        alertname: HighErrorRate
      - eval_time: 25m
        alertname: HighErrorRate
Y
  cp tests.yml /cache/alert-tests.yml
}
check() {
  rm -rf /tmp/al; mkdir /tmp/al; cp rules.yml /tmp/al/ 2>/dev/null; cp /cache/alert-tests.yml /tmp/al/tests.yml
  # The runbook may have any text, so it is checked here and removed for the tests.
  python3 - <<'P' 2>/dev/null
import yaml
d = yaml.safe_load(open("/tmp/al/rules.yml"))
for g in d["groups"]:
    for r in g["rules"]: r.pop("annotations", None)
yaml.safe_dump(d, open("/tmp/al/rules.yml", "w"))
P
  test_that "the rules are valid" promtool check rules rules.yml
  test_that "the alert passes all tests" sh_ok 'cd /tmp/al && promtool test rules tests.yml'
  test_that "there is a runbook" grep -q 'runbook' rules.yml
}
solution() {
  cat > rules.yml <<'Y'
groups:
  - name: shop
    rules:
      - alert: HighErrorRate
        expr: |
          sum by (job) (rate(http_requests_total{status=~"5.."}[5m]))
            / sum by (job) (rate(http_requests_total[5m])) > 0.05
        for: 10m
        labels:
          severity: page
        annotations:
          summary: "{{ $labels.job }}: {{ $value | humanizePercentage }} of requests fail"
          runbook: https://example.com/runbooks/high-error-rate
Y
}
