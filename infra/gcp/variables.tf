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
