TITLE="A client for an unreliable service"
LEVEL="Advanced"
NEEDS=""
TASK="client.py has one function: get_orders(url). The service sometimes answers 503 and sometimes
hangs. Improve the function:
  - It tries again after 503 or a timeout, at most 4 attempts in total, and waits longer each time.
  - Each attempt waits at most 1 second for an answer.
  - It does NOT try again after 404: it raises an exception at once.
  - After 4 failed attempts it raises an exception.
Run the tests yourself:  pytest -q"
HINT="requests.get(url, timeout=1). Catch requests.Timeout and requests.ConnectionError. response.raise_for_status() raises for 4xx and 5xx.
time.sleep(0.1 * 2 ** attempt) waits 0.1, 0.2, 0.4 seconds."
setup() {
  cat > client.py <<'P'
import requests


def get_orders(url):
    return requests.get(url).json()
P
  cat > test_client.py <<'P'
import threading
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

import pytest

from client import get_orders


def serve(answers):
    """Starts a small server that gives these answers one after another."""
    seen = []

    class Handler(BaseHTTPRequestHandler):
        def do_GET(self):
            answer = answers[min(len(seen), len(answers) - 1)]
            seen.append(time.time())
            if answer == "hang":
                time.sleep(3)
                return
            self.send_response(answer)
            self.end_headers()
            self.wfile.write(b"[1, 2]")

        def log_message(self, *args):
            pass

    server = ThreadingHTTPServer(("127.0.0.1", 0), Handler)
    server.daemon_threads = True
    threading.Thread(target=server.serve_forever, daemon=True).start()
    return f"http://127.0.0.1:{server.server_port}", seen


def test_normal_answer():
    url, seen = serve([200])
    assert get_orders(url) == [1, 2]
    assert len(seen) == 1


def test_tries_again_after_503():
    url, seen = serve([503, 503, 200])
    assert get_orders(url) == [1, 2]
    assert seen[2] - seen[1] > seen[1] - seen[0]


def test_does_not_hang():
    url, _ = serve(["hang", 200])
    start = time.time()
    assert get_orders(url) == [1, 2]
    assert time.time() - start < 2.5


def test_404_is_final():
    url, seen = serve([404])
    with pytest.raises(Exception):
        get_orders(url)
    assert len(seen) == 1


def test_gives_up():
    url, seen = serve([503])
    with pytest.raises(Exception):
        get_orders(url)
    assert len(seen) == 4
P
  cp test_client.py /cache/test_client.py
}
check() {
  rm -rf /tmp/pt; mkdir /tmp/pt; cp client.py /cache/test_client.py /tmp/pt/
  for t in normal_answer tries_again_after_503 does_not_hang 404_is_final gives_up; do
    test_that "test $t" sh_ok "cd /tmp/pt && timeout 25 pytest -q -p no:cacheprovider -k $t"
  done
}
solution() { cat > client.py <<'P'
import time

import requests

ATTEMPTS = 4


def get_orders(url):
    for attempt in range(ATTEMPTS):
        try:
            response = requests.get(url, timeout=1)
            if response.status_code != 503:
                response.raise_for_status()
                return response.json()
        except (requests.Timeout, requests.ConnectionError):
            pass
        if attempt < ATTEMPTS - 1:
            time.sleep(0.1 * 2 ** attempt)
    raise RuntimeError(f"{url} did not answer after {ATTEMPTS} attempts")
P
}
