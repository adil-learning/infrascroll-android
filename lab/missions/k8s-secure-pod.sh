TITLE="A pod that passes the strict rules"
LEVEL="Advanced"
NEEDS="k8s"
TASK="The namespace vault accepts only pods that follow the Pod Security Standard 'restricted'.
pod.yaml is refused:   kubectl apply -f pod.yaml
Change pod.yaml until it is accepted and runs. The file system of the container must be read-only too."
HINT="The error message lists every missing setting: runAsNonRoot, allowPrivilegeEscalation, capabilities, seccompProfile.
busybox starts as root, so set runAsUser to another number. Read-only is readOnlyRootFilesystem."
setup() {
  kubectl delete ns vault --ignore-not-found --wait; kubectl create ns vault
  kubectl label ns vault pod-security.kubernetes.io/enforce=restricted
  cat > pod.yaml <<'Y'
apiVersion: v1
kind: Pod
metadata:
  name: worker
  namespace: vault
spec:
  containers:
    - name: worker
      image: busybox:1.37
      command: ["sh", "-c", "echo started as $(id -u); sleep 86400"]
Y
}
check() {
  test_that "the namespace is still strict" sh_ok '[ "$(kubectl get ns vault -o jsonpath="{.metadata.labels.pod-security\.kubernetes\.io/enforce}")" = restricted ]'
  test_that "the pod runs" kubectl -n vault wait pod/worker --for=condition=Ready --timeout=40s
  test_that "it is not root" sh_ok '[ "$(kubectl -n vault exec worker -- id -u)" != 0 ]'
  test_that "it cannot write to its file system" sh_ok 'kubectl -n vault get pod worker >/dev/null && ! kubectl -n vault exec worker -- touch /test'
}
solution() {
  cat >> pod.yaml <<'Y'
      securityContext:
        runAsNonRoot: true
        runAsUser: 1000
        allowPrivilegeEscalation: false
        readOnlyRootFilesystem: true
        capabilities:
          drop: [ALL]
        seccompProfile:
          type: RuntimeDefault
Y
  kubectl apply -f pod.yaml; kubectl -n vault wait pod/worker --for=condition=Ready --timeout=60s
}
