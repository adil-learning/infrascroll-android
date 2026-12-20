package com.infrascroll.app.data

import com.infrascroll.app.model.CardType
import com.infrascroll.app.model.Difficulty
import com.infrascroll.app.model.InterviewPillar
import com.infrascroll.app.model.LearningCard
import com.infrascroll.app.model.SubjectTrack

object SeedCurriculum {
    fun getInitialCards(): List<LearningCard> = listOf(
        LearningCard(
            id = "hcp_01",
            subject = SubjectTrack.HCP_TERRAFORM,
            type = CardType.PRODUCTION_FIRE,
            difficulty = Difficulty.SENIOR_ENGINEER,
            pillar = InterviewPillar.HCP_GOVERNANCE,
            hookTitle = "HCP Run Stuck in 'Plan Queued' During Prod Hotfix",
            contextScenario = "Your team triggered an urgent security patch in the prod-core-net workspace on HCP Terraform, but the run has been stuck in Pending/Queued for 18 minutes with no active apply visible.",
            codeSnippet = """
                # Workspace: prod-core-net (VCS-driven)
                # Execution Mode: Remote
                # Agent Pool: azure-private-pool-01
            """.trimIndent(),
            options = listOf(
                "Delete the state file lock in Azure Blob Storage manually",
                "Check if an earlier run is holding the workspace lock, or if HCP Agents in azure-private-pool-01 are offline",
                "Run terraform force-unlock from your local laptop CLI",
                "Switch Execution Mode from Remote to Local immediately"
            ),
            correctOptionIndex = 1,
            seniorResolution = "In HCP Terraform with Remote Execution and Private Agent Pools, runs queue either because a blocking run holds the workspace lock or all self-hosted agents in the pool are offline/exhausted. Cancel or discard the blocking run in HCP or scale the agent pool.",
            interviewerNote = "Tests whether you understand HCP Terraform's execution model and how private agent pools behave in enterprise networks."
        ),
        LearningCard(
            id = "hcp_02",
            subject = SubjectTrack.HCP_TERRAFORM,
            type = CardType.CONCEPT_PULSE,
            difficulty = Difficulty.SENIOR_ENGINEER,
            pillar = InterviewPillar.HCP_GOVERNANCE,
            hookTitle = "Run Tasks vs. Sentinel/OPA: When to Use Which?",
            contextScenario = "Security requires scanning Terraform plan JSON with an external webhook and blocking any Public IP creation unless tagged approved-by-secops.",
            codeSnippet = """
                Plan -> [Post-Plan Run Task] -> [Policy Check: Sentinel/OPA] -> Apply
            """.trimIndent(),
            options = listOf(
                "Use Sentinel for external webhooks and Run Tasks for HCL tag rules",
                "Use Run Tasks for external API checks and Sentinel/OPA for native policy-as-code on plan/state data",
                "Use lifecycle preconditions inside every resource block instead",
                "Run both inside GitHub Actions before terraform init"
            ),
            correctOptionIndex = 1,
            seniorResolution = "Run Tasks integrate external scanners/webhooks at run phases, while Sentinel and OPA evaluate native policy logic directly against plan, config, and state data inside HCP.",
            interviewerNote = "Distinguishes external guardrail integrations from native policy-as-code enforcement."
        ),
        LearningCard(
            id = "hcp_03",
            subject = SubjectTrack.HCP_TERRAFORM,
            type = CardType.INTERVIEW_TRAP,
            difficulty = Difficulty.PRINCIPAL_ARCHITECT,
            pillar = InterviewPillar.CICD_AUTOMATION,
            hookTitle = "Zero-Secret Azure Auth in HCP Terraform",
            contextScenario = "Auditors flagged static ARM_CLIENT_SECRET variables stored in HCP Variable Sets. How do you eliminate static Azure Service Principal secrets completely?",
            codeSnippet = """
                TFC_AZURE_PROVIDER_AUTH = "true"
                TFC_AZURE_RUN_CLIENT_ID = "00000000-0000-0000-0000-000000000000"
            """.trimIndent(),
            options = listOf(
                "Rotate the client secret every 30 days in a pipeline",
                "Use OIDC Workload Identity Federation between HCP Terraform and Entra ID with TFC_AZURE_PROVIDER_AUTH=true",
                "Store the secret in terraform.tfvars encrypted with git-crypt",
                "Use a Managed Identity on a developer laptop"
            ),
            correctOptionIndex = 1,
            seniorResolution = "Configure federated credentials in Entra ID trusting HCP Terraform's OIDC issuer and subject claim so runs mint short-lived tokens per phase without static secrets.",
            interviewerNote = "OIDC workload identity across HCP, GitHub Actions, GitLab CI, and Azure DevOps is a staple cloud-platform question."
        ),
        LearningCard(
            id = "az_01",
            subject = SubjectTrack.AZURE_TERRAFORM,
            type = CardType.CODE_BUG_HUNT,
            difficulty = Difficulty.SENIOR_ENGINEER,
            pillar = InterviewPillar.AZURE_ARCHITECTURE,
            hookTitle = "Subnet NSG Drift in AzureRM Modules",
            contextScenario = "Applies keep overwriting subnet security associations when separate modules or Azure policies touch the same subnet.",
            codeSnippet = """
                resource "azurerm_subnet" "aks" {
                  name                 = "snet-aks-nodes"
                  resource_group_name  = azurerm_resource_group.net.name
                  virtual_network_name = azurerm_virtual_network.hub.name
                  address_prefixes     = ["10.240.0.0/22"]
                }
            """.trimIndent(),
            options = listOf(
                "Change address_prefixes to a single string",
                "Keep association management consistent and avoid mixing inline and standalone subnet association resources",
                "Add depends_on = [azurerm_virtual_network.hub]",
                "Disable state locking for subnets"
            ),
            correctOptionIndex = 1,
            seniorResolution = "Mixing inline and standalone association resources or conflicting automation causes ARM resource updates to fight each other. Standardize on one ownership boundary per attribute.",
            interviewerNote = "Highlights provider-specific ARM semantics vs. granular APIs."
        ),
        LearningCard(
            id = "az_02",
            subject = SubjectTrack.AZURE_TERRAFORM,
            type = CardType.PRODUCTION_FIRE,
            difficulty = Difficulty.SENIOR_ENGINEER,
            pillar = InterviewPillar.STATE_AND_RECOVERY,
            hookTitle = "Refactoring Key Vault Secrets Without Destroy Collisions",
            contextScenario = "You are refactoring standalone azurerm_key_vault_secret resources into a for_each map without triggering soft-delete name collisions.",
            codeSnippet = """
                # Old: azurerm_key_vault_secret.db_conn
                # New: azurerm_key_vault_secret.this["db_conn"]
            """.trimIndent(),
            options = listOf(
                "Apply -target one secret at a time",
                "Use declarative moved blocks in HCL so state addresses refactor in place",
                "Purge soft-deleted secrets first",
                "Delete state and recreate the vault"
            ),
            correctOptionIndex = 1,
            seniorResolution = "Declarative moved blocks refactor state addresses in code review and apply cleanly across environments without manual CLI state surgery.",
            interviewerNote = "Tests safe refactoring and awareness of Azure soft-delete constraints."
        ),
        LearningCard(
            id = "az_03",
            subject = SubjectTrack.AZURE_TERRAFORM,
            type = CardType.CONCEPT_PULSE,
            difficulty = Difficulty.ASSOCIATE_REFRESH,
            pillar = InterviewPillar.AZURE_ARCHITECTURE,
            hookTitle = "Azure Storage Backend With Shared Keys Disabled",
            contextScenario = "Security disabled Shared Access Keys on your Terraform state storage account, and terraform init returns 403 AuthorizationFailure.",
            codeSnippet = """
                terraform {
                  backend "azurerm" {
                    resource_group_name  = "rg-tfstate-prod"
                    storage_account_name = "sttfstateprod001"
                    container_name       = "tfstate"
                    key                  = "aks.tfstate"
                  }
                }
            """.trimIndent(),
            options = listOf(
                "Re-enable storage account keys in the portal",
                "Enable Entra ID RBAC auth (use_azuread_auth = true) and grant Storage Blob Data Contributor",
                "Embed a SAS token in backend.tf",
                "Move state to a local file on the runner"
            ),
            correctOptionIndex = 1,
            seniorResolution = "When shared keys are disabled, authenticate the azurerm backend via Entra ID RBAC with Storage Blob Data Contributor on the state container.",
            interviewerNote = "Common enterprise Azure landing-zone requirement."
        ),
        LearningCard(
            id = "cicd_01",
            subject = SubjectTrack.AZURE_DEVOPS,
            type = CardType.PRODUCTION_FIRE,
            difficulty = Difficulty.SENIOR_ENGINEER,
            pillar = InterviewPillar.CICD_AUTOMATION,
            hookTitle = "Apply Stage Diverged From Approved Plan",
            contextScenario = "Stage 1 ran terraform plan, a reviewer approved, and Stage 2 ran terraform apply -auto-approve on a separate runner—destroying an unexpected resource.",
            codeSnippet = """
                # Stage 1: terraform plan
                # Stage 2: terraform apply -auto-approve
            """.trimIndent(),
            options = listOf(
                "Save a plan artifact (terraform plan -out=tfplan) and apply that exact plan file in Stage 2",
                "Run terraform refresh right before apply",
                "Pass -lock=false in Stage 2",
                "Increase the agent timeout"
            ),
            correctOptionIndex = 0,
            seniorResolution = "Always persist and pass the reviewed plan file (-out=tfplan) into apply so approvals bind to the exact diff that was inspected.",
            interviewerNote = "Core CI/CD safety invariant across Azure DevOps, GitHub Actions, GitLab CI, and Jenkins."
        ),
        LearningCard(
            id = "net_01",
            subject = SubjectTrack.NETWORKING,
            type = CardType.PRODUCTION_FIRE,
            difficulty = Difficulty.SENIOR_ENGINEER,
            pillar = InterviewPillar.LINUX_AND_NET,
            hookTitle = "Private Endpoint Still Resolving Public IP",
            contextScenario = "After deploying a Private DNS Zone and Private Endpoint with Terraform, a Linux VM in the spoke VNet still resolves the public endpoint IP.",
            codeSnippet = """
                resource "azurerm_private_dns_zone" "sql" {
                  name                = "privatelink.database.windows.net"
                  resource_group_name = azurerm_resource_group.dns.name
                }
            """.trimIndent(),
            options = listOf(
                "Restart systemd-resolved on the VM",
                "Link the Private DNS Zone to the VNet (and verify DNS forwarding)",
                "Attach a public IP to the VM NIC",
                "Expand the subnet to /16"
            ),
            correctOptionIndex = 1,
            seniorResolution = "Private DNS zones must be linked to the relevant VNets (and integrated with any hub/on-prem DNS forwarders) before clients resolve private link IPs.",
            interviewerNote = "Connects Terraform IaC directly to DNS and VNet plumbing."
        ),
        LearningCard(
            id = "lnx_01",
            subject = SubjectTrack.LINUX,
            type = CardType.PRODUCTION_FIRE,
            difficulty = Difficulty.SENIOR_ENGINEER,
            pillar = InterviewPillar.LINUX_AND_NET,
            hookTitle = "Runner Fails TLS Verify Behind Proxy",
            contextScenario = "A Linux Jenkins or GitLab runner behind SSL inspection fails terraform init with x509: certificate signed by unknown authority.",
            codeSnippet = """
                tls: failed to verify certificate: x509: certificate signed by unknown authority
            """.trimIndent(),
            options = listOf(
                "Set TF_SKIP_PROVIDER_VERIFY=1",
                "Install the corporate root CA into the Linux trust store and refresh CA certificates",
                "Chmod 777 ~/.terraform.d",
                "Disable TLS on the registry"
            ),
            correctOptionIndex = 1,
            seniorResolution = "Add the enterprise root CA to the OS certificate bundle and update trust stores so Go/Terraform and CLI tools trust the proxy.",
            interviewerNote = "Practical Linux runner operations question."
        )
    )
}
