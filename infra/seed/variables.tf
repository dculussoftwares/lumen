variable "project_id" {
  description = "The GCP project that holds Lumen's Firebase, state bucket and CI identities."
  type        = string
}

variable "billing_account" {
  description = "Billing account ID (XXXXXX-XXXXXX). Passed as TF_VAR_billing_account (GitHub secret GCP_BILLING_ACCOUNT)."
  type        = string
  sensitive   = true
}

variable "github_subject_prefix" {
  description = "Start of the GitHub OIDC subject: gh api repos/OWNER/NAME/actions/oidc/customization/sub --jq .sub_claim_prefix (immutable form)."
  type        = string
}

variable "github_repository_id" {
  description = "Numeric ID of the repository (gh api repos/OWNER/NAME --jq .id). Immutable, unlike the name."
  type        = string
}

variable "deploy_environment" {
  description = "GitHub environment whose jobs may use the deploy identity. It only allows the master branch."
  type        = string
  default     = "prod"
}

variable "region" {
  description = "Region of the state bucket."
  type        = string
  default     = "europe-west1"
}

variable "release_environment" {
  description = "GitHub environment whose jobs may use the Play upload identity. It only allows v* tags."
  type        = string
  default     = "release"
}
