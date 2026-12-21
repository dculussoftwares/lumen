variable "project_id" {
  description = "The GCP project (created by infra/seed)."
  type        = string
}

variable "package_name" {
  description = "Android application ID."
  type        = string
}

variable "sha1_fingerprints" {
  description = "SHA-1 certificate fingerprints allowed to use the app's API key: Play app signing, upload and local debug. Public values."
  type        = list(string)
}

variable "billing_account" {
  description = "Billing account ID for the budget alert. Passed as TF_VAR_billing_account."
  type        = string
  sensitive   = true
}

variable "budget_amount" {
  description = "Monthly budget (whole units of the billing account currency, INR) that alerts at 50%, 90% and 100%."
  type        = number
  default     = 100
}
