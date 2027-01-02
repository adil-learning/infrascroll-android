TITLE="Read a log with Python"
LEVEL="Intermediate"
NEEDS=""
TASK="Write report.py. It reads the file access.log and prints JSON:
   {\"requests\": 1000, \"errors\": 37, \"error_rate\": 3.7, \"top_path\": \"/cart\"}
  - errors: lines with a status of 500 or more
  - error_rate: in percent, with one decimal
  - top_path: the path with the most errors
  - Lines that are damaged are ignored and do not stop the program.
The file name comes as an argument:  python3 report.py access.log"
HINT="Loop over the file line by line. A line looks like: 10.0.0.5 GET /cart 500 0.123
Use try/except around the conversion, collections.Counter for the paths, and json.dumps for the output."
setup() { python3 - <<'P'
import random
random.seed(7)
with open("access.log", "w") as f:
    for i in range(1200):
        p = random.choice(["/", "/cart", "/login", "/search"])
        bad = random.random() < (0.12 if p == "/cart" else 0.01)
        f.write(f"10.0.0.{i % 250} GET {p} {random.choice([500, 503]) if bad else 200} {random.random():.3f}\n")
        if i % 300 == 7: f.write("### broken line\n\n")
P
}
check() {
  cat > /tmp/expect.py <<'P'
import json, subprocess, sys, collections
def truth(path):
    n = 0; c = collections.Counter()
    for line in open(path):
        a = line.split()
        if len(a) == 5 and a[3].isdigit():
            n += 1
            if int(a[3]) >= 500: c[a[2]] += 1
    e = sum(c.values()); return {"requests": n, "errors": e, "error_rate": round(100 * e / n, 1) if n else 0, "top_path": c.most_common(1)[0][0] if c else None}
r = subprocess.run([sys.executable, "report.py", sys.argv[1]], capture_output=True, text=True)
got = json.loads(r.stdout); want = truth(sys.argv[1]); key = sys.argv[2]
sys.exit(0 if got.get(key) == want[key] else 1)
P
  printf '1.1.1.1 GET /a 500 0.1\n1.1.1.1 GET /a 200 0.1\n1.1.1.1 GET /b 499 0.1\nx\n' > /tmp/small.log
  test_that "it prints valid JSON with the number of requests" python3 /tmp/expect.py access.log requests
  test_that "the errors are right" python3 /tmp/expect.py access.log errors
  test_that "the error rate is right" python3 /tmp/expect.py access.log error_rate
  test_that "the path with the most errors is right" python3 /tmp/expect.py access.log top_path
  test_that "it also works with another file" sh_ok 'python3 /tmp/expect.py /tmp/small.log errors && python3 /tmp/expect.py /tmp/small.log error_rate'
}
solution() { cat > report.py <<'P'
import json
import sys
from collections import Counter

requests, errors = 0, Counter()
with open(sys.argv[1]) as log:
    for line in log:
        try:
            _ip, _method, path, status, _time = line.split()
            status = int(status)
        except ValueError:
            continue
        requests += 1
        if status >= 500:
            errors[path] += 1

total = sum(errors.values())
print(json.dumps({
    "requests": requests,
    "errors": total,
    "error_rate": round(100 * total / requests, 1) if requests else 0,
    "top_path": errors.most_common(1)[0][0] if errors else None,
}))
P
}
