TITLE="Close the network around the database"
LEVEL="Advanced"
NEEDS="k8s"
TASK="In the namespace bank run the pods db, api and visitor. Today everybody can reach db on port 80.
Write policy.yaml with NetworkPolicies, and apply it, so that
  - no pod in the namespace accepts traffic by default,
  - only pods with the label app=api reach db, and only on port 80."
HINT="A policy with an empty podSelector {} and policyTypes [Ingress] and no rules denies everything.
A second policy selects app=db and allows from a podSelector app=api."
setup() {
  kubectl delete ns bank --ignore-not-found --wait; kubectl create ns bank
  kubectl -n bank run db --image=nginx:1.29-alpine --labels app=db --port 80 --expose
  for p in api visitor; do kubectl -n bank run $p --image=busybox:1.37 --labels app=$p -- sleep 86400; done
  kubectl -n bank wait pod --all --for=condition=Ready --timeout=120s
}
get_db() { kubectl -n bank exec "$1" -- wget -qO- -T 3 http://db; }
check() {
  sleep 3; export -f get_db
  test_that "api reaches db" get_db api
  test_that "visitor does not reach db" sh_ok '! get_db visitor'
  test_that "there is a policy for all pods that allows nothing" sh_ok 'kubectl -n bank get netpol -o json | jq -e "[.items[] | select((.spec.podSelector == {}) and ((.spec.ingress // []) | length == 0))] | length >= 1"'
  test_that "only port 80 is open" sh_ok 'kubectl -n bank get netpol -o json | jq -e "[.items[].spec.ingress[]? | .ports[]?.port] | length > 0 and all(. == 80)"'
  test_that "policy.yaml is applied as it is" kubectl diff -n bank -f policy.yaml
}
solution() {
  cat > policy.yaml <<'Y'
apiVersion: networking.k8s.io/v1
kind: NetworkPolicy
metadata:
  name: deny-all
  namespace: bank
spec:
  podSelector: {}
  policyTypes: [Ingress]
---
apiVersion: networking.k8s.io/v1
kind: NetworkPolicy
metadata:
  name: api-to-db
  namespace: bank
spec:
  podSelector:
    matchLabels:
      app: db
  policyTypes: [Ingress]
  ingress:
    - from:
        - podSelector:
            matchLabels:
              app: api
      ports:
        - port: 80
Y
  kubectl apply -f policy.yaml; sleep 3
}
