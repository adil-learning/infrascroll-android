TITLE="One chart for test and production"
LEVEL="Advanced"
NEEDS="k8s"
TASK="The chart in ./shop has fixed values in its templates. Change it, so that
  - replicas, image tag and message come from values,
  - values.yaml has the values for test: 1 replica, tag 1.29-alpine, message 'hello test',
  - values-prod.yaml has only the differences: 3 replicas and message 'hello prod'.
Then install both:
  helm upgrade --install shop-test ./shop -n shop-test --create-namespace
  helm upgrade --install shop-prod ./shop -n shop-prod --create-namespace -f values-prod.yaml"
HINT="In a template write {{ .Values.replicas }}. 'helm template ./shop' shows the result without a cluster, and 'helm lint ./shop' finds mistakes.
Text values are safer with: {{ .Values.message | quote }}"
setup() {
  for e in test prod; do helm uninstall shop-$e -n shop-$e || true; kubectl delete ns shop-$e --ignore-not-found --wait; done
  mkdir -p shop/templates
  printf 'apiVersion: v2\nname: shop\nversion: 0.1.0\n' > shop/Chart.yaml; echo '{}' > shop/values.yaml
  cat > shop/templates/shop.yaml <<'Y'
apiVersion: v1
kind: ConfigMap
metadata:
  name: shop
data:
  message: "hello"
---
apiVersion: apps/v1
kind: Deployment
metadata:
  name: shop
spec:
  replicas: 1
  selector:
    matchLabels:
      app: shop
  template:
    metadata:
      labels:
        app: shop
    spec:
      containers:
        - name: shop
          image: "nginx:1.29-alpine"
Y
}
check() {
  test_that "the chart has no mistakes" helm lint ./shop
  for e in "test 1" "prod 3"; do set -- $e; export e=$1 n=$2
    test_that "$1: $2 ready" sh_ok 'kubectl -n shop-$e rollout status deploy/shop --timeout=40s && [ "$(kubectl -n shop-$e get deploy shop -o jsonpath="{.status.readyReplicas}")" = $n ]'
    test_that "$1: the right message" sh_ok '[ "$(kubectl -n shop-$e get cm shop -o jsonpath="{.data.message}")" = "hello $e" ]'
  done
  test_that "the image tag can be changed from outside" sh_ok 'helm template ./shop --set tag=9.9 --set image.tag=9.9 | grep -q "nginx:9.9"'
  test_that "values-prod.yaml does not repeat the tag" sh_ok '[ -s values-prod.yaml ] && ! grep -q alpine values-prod.yaml'
}
solution() {
  sed -i 's/message: "hello"/message: {{ .Values.message | quote }}/; s/replicas: 1/replicas: {{ .Values.replicas }}/; s/nginx:1.29-alpine/nginx:{{ .Values.tag }}/' shop/templates/shop.yaml
  printf 'replicas: 1\ntag: 1.29-alpine\nmessage: hello test\n' > shop/values.yaml
  printf 'replicas: 3\nmessage: hello prod\n' > values-prod.yaml
  helm upgrade --install shop-test ./shop -n shop-test --create-namespace --wait
  helm upgrade --install shop-prod ./shop -n shop-prod --create-namespace -f values-prod.yaml --wait
}
