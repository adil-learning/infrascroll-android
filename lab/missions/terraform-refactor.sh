TITLE="Clean up the code without destroying anything"
LEVEL="Advanced"
NEEDS=""
TASK="main.tf has three almost equal blocks: local_file.dev, local_file.test and local_file.prod.
Turn them into ONE resource local_file.env with for_each over dev, test and prod.
No file may be destroyed or created again: imagine these were databases.
The plan before your apply must say: 0 to add, 0 to change, 0 to destroy."
HINT="for_each = toset([\"dev\", \"test\", \"prod\"]) and each.key. Without help, Terraform would delete three and create three.
A 'moved' block tells it that local_file.dev is now local_file.env[\"dev\"]. Then apply."
setup() {
  export TF_PLUGIN_CACHE_DIR=/cache/tf; mkdir -p $TF_PLUGIN_CACHE_DIR
  {
    printf 'terraform {\n  required_providers {\n    local = {\n      source  = "hashicorp/local"\n      version = "~> 2.5"\n    }\n  }\n}\n'
    for e in dev test prod; do printf '\nresource "local_file" "%s" {\n  filename        = "${path.module}/envs/%s.txt"\n  content         = "environment %s\\n"\n  file_permission = "0644"\n}\n' $e $e $e; done
  } > main.tf
  terraform init -input=false; terraform apply -auto-approve
  for e in dev test prod; do stat -c %i envs/$e.txt; done > /cache/inodes
}
check() {
  test_that "there is one resource with three instances" sh_ok '[ "$(terraform state list | sort | tr "\n" " ")" = "local_file.env[\"dev\"] local_file.env[\"prod\"] local_file.env[\"test\"] " ]'
  test_that "plan reports no changes" terraform plan -detailed-exitcode -input=false
  test_that "the files were never created again" sh_ok 'for e in dev test prod; do stat -c %i envs/$e.txt; done | cmp - /cache/inodes'
  test_that "the code is formatted" terraform fmt -check
}
solution() {
  cat > main.tf <<'H'
terraform {
  required_providers {
    local = {
      source  = "hashicorp/local"
      version = "~> 2.5"
    }
  }
}

resource "local_file" "env" {
  for_each        = toset(["dev", "test", "prod"])
  filename        = "${path.module}/envs/${each.key}.txt"
  content         = "environment ${each.key}\n"
  file_permission = "0644"
}

moved {
  from = local_file.dev
  to   = local_file.env["dev"]
}

moved {
  from = local_file.test
  to   = local_file.env["test"]
}

moved {
  from = local_file.prod
  to   = local_file.env["prod"]
}
H
  terraform apply -auto-approve
}
