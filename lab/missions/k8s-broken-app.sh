TITLE="Three faults in one Deployment"
LEVEL="Intermediate"
NEEDS="k8s"
TASK="The Deployment 'orders' in the namespace orders never becomes ready. The file orders.yaml is in
your folder. Repair it there and apply it, until both pods are ready.
There are three faults, one behind the other. Use describe, events and logs, and do not guess."
HINT="1. Pending: what does the scheduler say in the events? 2. The image: read the exact name in the error.
3. CreateContainerConfigError: which object is missing, or which key has another name? kubectl -n orders get configmap settings -o yaml"
setup() {
  kubectl delete ns orders --ignore-not-found --wait; kubectl create ns orders
  kubectl -n orders create configmap settings --from-literal=LOG_LEVEL=info
  cat > orders.yaml <<'Y'
apiVersion: apps/v1
kind: Deployment
metadata:
  name: orders
  namespace: orders
spec:
  replicas: 2
  selector:
    matchLabels:
      app: orders
  template:
    metadata:
      labels:
        app: orders
    spec:
      containers:
        - name: orders
          image: nginx:1.29-alpin
          resources:
            requests:
              cpu: "64"
              memory: 32Mi
          env:
            - name: LOG_LEVEL
              valueFrom:
                configMapKeyRef:
                  name: settings
                  key: loglevel
          readinessProbe:
            httpGet:
              path: /
              port: 80
Y
  kubectl apply -f orders.yaml
}
check() {
  test_that "both pods are ready" kubectl -n orders rollout status deploy/orders --timeout=40s
  test_that "there is still a CPU request" sh_ok 'kubectl -n orders get deploy orders -o json | jq -e ".spec.template.spec.containers[0].resources.requests.cpu != null"'
  test_that "the setting arrives in the container" sh_ok 'kubectl -n orders exec deploy/orders -- printenv LOG_LEVEL | grep -qx info'
  test_that "the readiness probe is still there" sh_ok 'kubectl -n orders get deploy orders -o json | jq -e ".spec.template.spec.containers[0].readinessProbe != null"'
  test_that "your file is the same as the cluster" kubectl diff -f orders.yaml
}
solution() {
  sed -i 's/cpu: "64"/cpu: 50m/; s/1.29-alpin$/1.29-alpine/; s/key: loglevel/key: LOG_LEVEL/' orders.yaml
  kubectl apply -f orders.yaml; kubectl -n orders rollout status deploy/orders --timeout=90s
}
