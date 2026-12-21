# The foundation: the project, the Terraform state bucket and keyless GitHub login.
# Applied once by a person (infra/README.md, "First run"), then by GitHub Actions. No service-account keys exist.

# Created in the Firebase console, then imported. No organization.
resource "google_project" "this" {
  name            = "Lumen Status Saver"
  project_id      = var.project_id
  billing_account = var.billing_account
  deletion_policy = "PREVENT"
}

resource "google_project_service" "seed" {
  for_each = toset([
    "serviceusage.googleapis.com",
    "cloudresourcemanager.googleapis.com",
    "cloudbilling.googleapis.com",
    "iam.googleapis.com",
    "iamcredentials.googleapis.com",
    "sts.googleapis.com",
    "storage.googleapis.com",
    "androidpublisher.googleapis.com", # Play upload from the release workflow
  ])

  project            = google_project.this.project_id
  service            = each.value
  disable_on_destroy = false
}

# Terraform state (prefixes seed/, gcp/). Versioned, so a bad apply can be rolled back.
resource "google_storage_bucket" "tfstate" {
  project                     = google_project.this.project_id
  name                        = "${var.project_id}-tfstate"
  location                    = var.region
  uniform_bucket_level_access = true
  public_access_prevention    = "enforced"
  force_destroy               = false

  versioning {
    enabled = true
  }

  lifecycle_rule {
    condition {
      num_newer_versions = 20
      with_state         = "ARCHIVED"
    }
    action {
      type = "Delete"
    }
  }

  lifecycle {
    prevent_destroy = true
  }

  depends_on = [google_project_service.seed]
}

# Applies on merge to master. Owner of this one project.
resource "google_service_account" "deploy" {
  project      = google_project.this.project_id
  account_id   = "tf-deploy"
  display_name = "Terraform apply (GitHub Actions, environment ${var.deploy_environment})"

  depends_on = [google_project_service.seed]
}

resource "google_project_iam_member" "deploy_owner" {
  project = google_project.this.project_id
  role    = "roles/owner"
  member  = "serviceAccount:${google_service_account.deploy.email}"
}

# Plans on pull requests. Read-only.
resource "google_service_account" "plan" {
  project      = google_project.this.project_id
  account_id   = "tf-plan"
  display_name = "Terraform plan, read-only (GitHub Actions, pull requests)"

  depends_on = [google_project_service.seed]
}

resource "google_project_iam_member" "plan" {
  for_each = toset([
    "roles/viewer",
    "roles/iam.securityReviewer",
    "roles/serviceusage.serviceUsageConsumer",
    "roles/firebase.viewer",
    "roles/serviceusage.apiKeysViewer",
    "roles/storage.objectViewer",
  ])

  project = google_project.this.project_id
  role    = each.value
  member  = "serviceAccount:${google_service_account.plan.email}"
}

# Bucket metadata and IAM, not part of the predefined viewer roles.
resource "google_project_iam_custom_role" "plan_bucket_reader" {
  project     = google_project.this.project_id
  role_id     = "planBucketReader"
  title       = "Plan: read bucket metadata"
  permissions = ["storage.buckets.get", "storage.buckets.getIamPolicy"]

  depends_on = [google_project_service.seed]
}

resource "google_project_iam_member" "plan_bucket_reader" {
  project = google_project.this.project_id
  role    = google_project_iam_custom_role.plan_bucket_reader.name
  member  = "serviceAccount:${google_service_account.plan.email}"
}

# Keyless login from GitHub Actions (Workload Identity Federation).
resource "google_iam_workload_identity_pool" "github" {
  project                   = google_project.this.project_id
  workload_identity_pool_id = "github"
  display_name              = "GitHub Actions"

  depends_on = [google_project_service.seed]
}

resource "google_iam_workload_identity_pool_provider" "github" {
  project                            = google_project.this.project_id
  workload_identity_pool_id          = google_iam_workload_identity_pool.github.workload_identity_pool_id
  workload_identity_pool_provider_id = "github"
  display_name                       = "GitHub OIDC"

  attribute_mapping = {
    "google.subject"          = "assertion.sub"
    "attribute.repository_id" = "assertion.repository_id"
  }

  attribute_condition = "assertion.repository_id == \"${var.github_repository_id}\""

  oidc {
    issuer_uri = "https://token.actions.githubusercontent.com"
  }
}

# Deploy: only jobs in the GitHub environment.
resource "google_service_account_iam_member" "wif_deploy" {
  service_account_id = google_service_account.deploy.name
  role               = "roles/iam.workloadIdentityUser"
  member             = "principal://iam.googleapis.com/${google_iam_workload_identity_pool.github.name}/subject/${var.github_subject_prefix}:environment:${var.deploy_environment}"
}

# Plan: any job of this repository. Fork pull requests get no OIDC token.
resource "google_service_account_iam_member" "wif_plan" {
  service_account_id = google_service_account.plan.name
  role               = "roles/iam.workloadIdentityUser"
  member             = "principalSet://iam.googleapis.com/${google_iam_workload_identity_pool.github.name}/attribute.repository_id/${var.github_repository_id}"
}

# Play upload: only jobs in the GitHub environment `release` (v* tags only, infra/github). The account has no GCP
# roles; its Play permissions are granted in Play Console (Users and permissions), which Terraform can't do.
resource "google_service_account" "play" {
  project      = google_project.this.project_id
  account_id   = "play-publisher"
  display_name = "Play upload (GitHub Actions, environment ${var.release_environment})"

  depends_on = [google_project_service.seed]
}

resource "google_service_account_iam_member" "wif_play" {
  service_account_id = google_service_account.play.name
  role               = "roles/iam.workloadIdentityUser"
  member             = "principal://iam.googleapis.com/${google_iam_workload_identity_pool.github.name}/subject/${var.github_subject_prefix}:environment:${var.release_environment}"
}

# Budgets live on the billing account, not the project. The account is shared with other projects. A person applies
# these: the CI identities can't grant themselves access to it.
resource "google_billing_account_iam_member" "deploy" {
  for_each = toset(["roles/billing.costsManager", "roles/billing.viewer"])

  billing_account_id = var.billing_account
  role               = each.value
  member             = "serviceAccount:${google_service_account.deploy.email}"
}

resource "google_billing_account_iam_member" "plan" {
  billing_account_id = var.billing_account
  role               = "roles/billing.viewer"
  member             = "serviceAccount:${google_service_account.plan.email}"
}
