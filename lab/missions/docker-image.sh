TITLE="From a bad image to a good one"
LEVEL="Intermediate"
NEEDS="docker"
TASK="The Dockerfile in this folder works, but the image is far too big and runs as root.
Improve it. Build it with the name shop:2 .
  - The image is smaller than 120 MB.
  - The program does not run as root.
  - A change in app.py does not install the packages again (order of the layers).
  - The file secret.txt is not in the image.
  - The app still answers on port 8000 with 'shop ok'."
HINT="Use a small base such as python:3.13-alpine. Copy requirements.txt and install BEFORE you copy the code.
USER sets the user. A file named .dockerignore keeps files out of the build."
setup() {
  docker rm -f shop >/dev/null 2>&1 || true; docker rmi -f shop:2 >/dev/null 2>&1 || true
  echo 'bottle==0.13.4' > requirements.txt; echo 'do not ship me' > secret.txt
  cat > app.py <<'P'
from bottle import route, run


@route("/")
def home():
    return "shop ok\n"


run(host="0.0.0.0", port=8000)
P
  cat > Dockerfile <<'D'
FROM python:3.13
WORKDIR /app
COPY . .
RUN pip install -r requirements.txt
CMD python app.py
D
}
check() {
  test_that "the image shop:2 exists" docker image inspect shop:2
  test_that "it is smaller than 120 MB" sh_ok '[ $(docker image inspect shop:2 --format "{{.Size}}") -lt 120000000 ]'
  test_that "it does not run as root" sh_ok '[ "$(docker run --rm --entrypoint id shop:2 -u)" != 0 ]'
  test_that "secret.txt is not inside" sh_ok 'docker run --rm --entrypoint sh shop:2 -c "! find / -name secret.txt 2>/dev/null | grep ."'
  docker rm -f shop >/dev/null 2>&1; docker run -d --name shop -p 8000:8000 shop:2 >/dev/null 2>&1; sleep 3
  test_that "the app answers" sh_ok 'curl -fs -m 5 http://docker:8000/ | grep -q "shop ok"'
  rm -rf /tmp/ctx; cp -r . /tmp/ctx; echo '# changed' >> /tmp/ctx/app.py
  test_that "changing the code does not install the packages again" sh_ok 'docker image inspect shop:2 && docker build --progress=plain /tmp/ctx 2>&1 | grep -A3 "RUN pip" | grep -q CACHED'
}
solution() {
  cat > Dockerfile <<'D'
FROM python:3.13-alpine
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY app.py .
USER 1000
EXPOSE 8000
CMD ["python", "app.py"]
D
  echo secret.txt > .dockerignore
  docker build -t shop:2 .
}
