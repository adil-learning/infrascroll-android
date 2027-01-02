TITLE="The Service that finds nobody"
LEVEL="Basic"
NEEDS="k8s"
TASK="In the namespace shop, the pods of 'web' are running, but the Service 'web' does not answer:
   kubectl -n shop run test --rm -it --image=busybox:1.37 --restart=Never -- wget -qO- -T 3 http://web
Find the two faults and repair the SERVICE, not the Deployment."
HINT="kubectl -n shop get endpointslices. An empty list means that the selector does not match the labels of the pods: kubectl -n shop get pods --show-labels
Then compare targetPort with the port of the container. nginx listens on 80."
setup() {
  kubectl delete ns shop --ignore-not-found --wait; kubectl create ns shop
  kubectl -n shop apply -f - <<'Y'
apiVersion: apps/v1
kind: Deployment
metadata: {name: web}
spec:
  replicas: 2
  selector: {matchLabels: {app: web}}
  template:
    metadata: {labels: {app: web}}
    spec: {containers: [{name: nginx, image: "nginx:1.29-alpine", ports: [{containerPort: 80}]}]}
---
apiVersion: v1
kind: Service
metadata: {name: web}
spec: {selector: {app: website}, ports: [{port: 80, targetPort: 8080}]}
Y
  kubectl -n shop rollout status deploy/web --timeout=120s
  kubectl -n shop get deploy web -o jsonpath='{.metadata.uid} {.metadata.generation}' > /cache/web-uid
}
check() {
  test_that "the Service has two ready pods" sh_ok '[ $(kubectl -n shop get endpointslices -l kubernetes.io/service-name=web -o json | jq "[.items[].endpoints[]? | select(.conditions.ready)] | length") = 2 ]'
  test_that "the Service answers" sh_ok 'kubectl -n shop delete pod probe --ignore-not-found >/dev/null; kubectl -n shop run probe --rm -i --image=busybox:1.37 --restart=Never --quiet -- wget -qO- -T 4 http://web | grep -q nginx'
  test_that "the Deployment was not changed" sh_ok '[ "$(kubectl -n shop get deploy web -o jsonpath="{.metadata.uid} {.metadata.generation}")" = "$(cat /cache/web-uid)" ]'
}
solution() { kubectl -n shop patch service web -p '{"spec":{"selector":{"app":"web"},"ports":[{"port":80,"targetPort":80}]}}'; sleep 2; }
