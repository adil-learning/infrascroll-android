TITLE="Two web servers with one playbook"
LEVEL="Intermediate"
NEEDS=""
TASK="Write site.yml for the servers in inventory.ini. After
   ansible-playbook -i inventory.ini site.yml
  - /var/www/shop/index.html on BOTH servers says: 'Hello from web1' or 'Hello from web2',
    made from a template with the name of the host;
  - nginx serves it on port 80;
  - a second run changes nothing (changed=0);
  - nginx is reloaded only when its configuration changed (handler)."
HINT="Modules: ansible.builtin.file, template, copy, command. Use become: true.
{{ inventory_hostname }} is the name of the host. Starting nginx without systemd: a command task with
'creates: /run/nginx.pid' runs only when that file does not exist."
setup() {
  printf '[web]\nweb1\nweb2\n' > inventory.ini
  for h in web1 web2; do on $h 'sudo pkill nginx; sleep 0.5; sudo rm -rf /var/www/shop /etc/nginx/conf.d/* /run/nginx.pid; true'; done
}
check() {
  test_that "the playbook runs without errors" ansible-playbook -i inventory.ini site.yml
  for h in web1 web2; do test_that "$h says hello with its own name" sh_ok "curl -fs -m 5 http://$h/ | grep -q 'Hello from $h'"; done
  test_that "a second run changes nothing" sh_ok 'ansible-playbook -i inventory.ini site.yml > /tmp/run2 && ! grep -qE "changed=[1-9]" /tmp/run2'
  test_that "a template is used" sh_ok 'grep -rq inventory_hostname . && grep -q "template:" -r .'
  test_that "a handler is used" sh_ok 'grep -rq "handlers:" . && grep -rq "notify:" .'
}
solution() {
  mkdir -p templates
  echo '<h1>Hello from {{ inventory_hostname }}</h1>' > templates/index.html.j2
  printf 'server {\n    listen 80;\n    root /var/www/shop;\n}\n' > shop.conf
  cat > site.yml <<'Y'
- name: Web servers
  hosts: web
  become: true
  tasks:
    - name: Create the web folder
      ansible.builtin.file:
        path: /var/www/shop
        state: directory
        mode: "0755"
    - name: Write the page
      ansible.builtin.template:
        src: index.html.j2
        dest: /var/www/shop/index.html
        mode: "0644"
    - name: Configure nginx
      ansible.builtin.copy:
        src: shop.conf
        dest: /etc/nginx/conf.d/shop.conf
        mode: "0644"
      notify: Reload nginx
    - name: Start nginx if it is not running
      ansible.builtin.command:
        cmd: nginx
        creates: /run/nginx.pid
  handlers:
    - name: Reload nginx
      ansible.builtin.command: nginx -s reload
      changed_when: true
Y
  ansible-playbook -i inventory.ini site.yml
}
