TITLE="Somebody changed it by hand"
LEVEL="Intermediate"
NEEDS=""
TASK="The folder holds a Terraform project that is already applied. Somebody edited the file
site/app.conf by hand, and deleted site/motd.txt.
  1. Find out what is different, without changing anything.
  2. The new number of workers (8) was right: take it into the code.
  3. Everything else must be as the code says.
At the end, 'terraform plan' must report no changes."
HINT="terraform plan shows the differences. For local files, Terraform sees a changed file as deleted and wants to create it again.
Look at the file itself: cat site/app.conf. Change the variable in main.tf, then apply."
setup() {
  export TF_PLUGIN_CACHE_DIR=/cache/tf; mkdir -p $TF_PLUGIN_CACHE_DIR
  cat > main.tf <<'H'
terraform {
  required_providers {
    local = {
      source  = "hashicorp/local"
      version = "~> 2.5"
    }
  }
}

variable "workers" {
  type    = number
  default = 4
}

resource "local_file" "app" {
  filename        = "${path.module}/site/app.conf"
  content         = "workers=${var.workers}\ndebug=false\n"
  file_permission = "0644"
}

resource "local_file" "motd" {
  filename        = "${path.module}/site/motd.txt"
  content         = "Welcome\n"
  file_permission = "0644"
}
H
  terraform init -input=false; terraform apply -auto-approve
  printf 'workers=8\ndebug=true\n' > site/app.conf; rm site/motd.txt
}
check() {
  test_that "the real file has 8 workers and no debug" sh_ok '[ "$(cat site/app.conf)" = "$(printf "workers=8\ndebug=false")" ]'
  test_that "motd.txt is back" grep -qx Welcome site/motd.txt
  test_that "the code says 8 workers" sh_ok 'echo var.workers | terraform console | grep -qx 8'
  test_that "plan reports no changes" terraform plan -detailed-exitcode -input=false
}
solution() { sed -i 's/default = 4/default = 8/' main.tf; terraform apply -auto-approve; }
