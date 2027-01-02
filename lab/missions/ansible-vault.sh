TITLE="A secret that may live in Git"
LEVEL="Advanced"
NEEDS=""
TASK="The playbook deploy.yml writes a database password to /etc/shop.env on web1.
The password stands in plain text in secrets.yml, and the log of the run shows it.
  1. Encrypt secrets.yml with Ansible Vault. The vault password is in the file /work/ansible-vault/.vault-pass
  2. Make sure the password never appears in the output, not even with --diff.
  3. /etc/shop.env may be read only by root (0600).
Run:  ansible-playbook -i inventory.ini --vault-password-file .vault-pass deploy.yml"
HINT="ansible-vault encrypt --vault-password-file .vault-pass secrets.yml
A task has the setting no_log: true. The module copy has the setting mode."
setup() {
  printf 'web1\n' > inventory.ini; echo lab-vault > .vault-pass; chmod 600 .vault-pass 2>/dev/null || true
  echo 'db_password: winter-is-blue-42' > secrets.yml
  cat > deploy.yml <<'Y'
- name: Configure the shop
  hosts: web1
  become: true
  vars_files:
    - secrets.yml
  tasks:
    - name: Write the settings
      ansible.builtin.copy:
        content: "DB_PASSWORD={{ db_password }}\n"
        dest: /etc/shop.env
Y
  on web1 'sudo rm -f /etc/shop.env'
}
check() {
  chmod -x .vault-pass 2>/dev/null; cp .vault-pass /tmp/vp; chmod 600 /tmp/vp
  test_that "secrets.yml is encrypted" sh_ok 'head -1 secrets.yml | grep -q "^\$ANSIBLE_VAULT"'
  on web1 'sudo rm -f /etc/shop.env'
  test_that "the playbook works with the vault" sh_ok 'ansible-playbook -i inventory.ini --vault-password-file /tmp/vp --diff -vvv deploy.yml > /tmp/vault.log 2>&1'
  test_that "the password is not in the output" sh_ok '[ -s /tmp/vault.log ] && ! grep -q winter-is-blue /tmp/vault.log'
  test_that "the server has the right password" on web1 'sudo grep -qx DB_PASSWORD=winter-is-blue-42 /etc/shop.env'
  test_that "only root can read it" on web1 '[ "$(sudo stat -c "%a %U" /etc/shop.env)" = "600 root" ]'
}
solution() {
  cp .vault-pass /tmp/vp; chmod 600 /tmp/vp
  ansible-vault encrypt --vault-password-file /tmp/vp secrets.yml
  printf '        mode: "0600"\n      no_log: true\n' >> deploy.yml
}
