TITLE="The stack that forgets everything"
LEVEL="Advanced"
NEEDS="docker"
TASK="compose.yaml starts a small counter app and Redis. It has three faults:
  - The app starts before Redis is ready.
  - The counter is at zero again after 'docker compose down' and 'up'.
  - Redis is open to the outside on port 6379.
Repair compose.yaml and start the stack:  docker compose up -d
The app is at http://docker:8080 and counts every visit."
HINT="Redis: a named volume on /data and the command 'redis-server --appendonly yes'.
A healthcheck with 'redis-cli ping' and, in the app, depends_on with condition: service_healthy.
Containers in one Compose project reach each other without 'ports'."
setup() {
  docker compose down -v >/dev/null 2>&1 || true; docker rm -f shop >/dev/null 2>&1 || true
  cat > compose.yaml <<'Y'
services:
  app:
    image: python:3.13-alpine
    command: python /app/app.py
    ports:
      - "8080:8080"
    configs:
      - source: code
        target: /app/app.py
    depends_on:
      - redis
  redis:
    image: redis:8-alpine
    ports:
      - "6379:6379"

configs:
  code:
    content: |
      import socket
      from http.server import BaseHTTPRequestHandler, HTTPServer

      class Counter(BaseHTTPRequestHandler):
          def do_GET(self):
              with socket.create_connection(("redis", 6379)) as redis:
                  redis.sendall(b"INCR visits\r\n")
                  count = redis.recv(64).decode().strip().lstrip(":")
              self.send_response(200)
              self.end_headers()
              self.wfile.write(f"visits={count}\n".encode())

      HTTPServer(("", 8080), Counter).serve_forever()
Y
}
visits() { curl -fs -m 5 --retry 8 --retry-delay 1 --retry-all-errors http://docker:8080/ | cut -d= -f2; }
check() {
  test_that "compose.yaml is valid" docker compose config -q
  test_that "the app waits until Redis is healthy" sh_ok 'docker compose config --format json | jq -e ".services.app.depends_on.redis.condition == \"service_healthy\" and .services.redis.healthcheck != null"'
  test_that "Redis has no published port" sh_ok 'docker compose config --format json | jq -e "(.services.redis.ports // []) | length == 0"'
  docker compose up -d >/dev/null 2>&1; local before after; before=$(visits); before=$(visits); sleep 1.2
  docker compose down >/dev/null 2>&1; docker compose up -d >/dev/null 2>&1; after=$(visits)
  test_that "the counter goes on after down and up ($before, then $after)" test "${after:-0}" -gt "${before:-0}"
}
solution() {
  python3 - <<'P'
text = open("compose.yaml").read()
text = text.replace("""    depends_on:
      - redis
""", """    depends_on:
      redis:
        condition: service_healthy
""").replace("""    ports:
      - "6379:6379"
""", """    command: redis-server --appendonly yes
    volumes:
      - redis-data:/data
    healthcheck:
      test: ["CMD", "redis-cli", "ping"]
      interval: 2s
      retries: 10
""") + "\nvolumes:\n  redis-data:\n"
open("compose.yaml", "w").write(text)
P
  docker compose up -d
}
