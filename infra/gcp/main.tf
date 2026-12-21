# Firebase for the Android app: Analytics and Crashlytics only (no Auth, Firestore or Functions).
# Linking Google Analytics is a one-time manual step (infra/README.md): Terraform has no resource for it.

locals {
  # The APIs the app's key may call.
  api_key_targets = [
    "firebaseinstallations.googleapis.com",
    "firebaseremoteconfig.googleapis.com",
  ]

  # Google stores fingerprints as lowercase hex without colons; tfvars keep the readable AA:BB:... form.
  sha1 = [for f in var.sha1_fingerprints : lower(replace(f, ":", ""))]
}

resource "google_project_service" "base" {
  for_each = toset(concat(local.api_key_targets, [
    "firebase.googleapis.com",
    "apikeys.googleapis.com",
    "firebasecrashlytics.googleapis.com",
    "billingbudgets.googleapis.com",
  ]))

  service            = each.value
  disable_on_destroy = false
}

# The project had Firebase added in the console before it was managed here.
resource "google_firebase_project" "this" {
  provider = google-beta
  project  = var.project_id

  depends_on = [google_project_service.base]
}

resource "google_firebase_android_app" "app" {
  provider = google-beta

  project      = google_firebase_project.this.project
  display_name = "Lumen"
  package_name = var.package_name

  deletion_policy = "ABANDON"
}

data "google_firebase_android_app_config" "app" {
  provider = google-beta

  project = var.project_id
  app_id  = google_firebase_android_app.app.app_id
}

# The key in google-services.json: Firebase creates it with the app. It is public (it ships in the APK and this repo),
# so it only works from builds of this package signed with one of these certificates, and only for these APIs.
import {
  to = google_apikeys_key.android
  id = "projects/${var.project_id}/locations/global/keys/ec7e6f54-bc00-41b7-8cbe-5529daa8719e"
}

resource "google_apikeys_key" "android" {
  name         = "ec7e6f54-bc00-41b7-8cbe-5529daa8719e"
  display_name = "Android key (auto created by Firebase)"

  restrictions {
    android_key_restrictions {
      dynamic "allowed_applications" {
        for_each = local.sha1
        content {
          package_name     = var.package_name
          sha1_fingerprint = allowed_applications.value
        }
      }
    }

    dynamic "api_targets" {
      for_each = local.api_key_targets
      content {
        service = api_targets.value
      }
    }
  }

  depends_on = [google_project_service.base, google_firebase_android_app.app]
}

# Budget alert on the project: emails the billing account's administrators.
data "google_project" "this" {
  project_id = var.project_id
}

resource "google_billing_budget" "project" {
  billing_account = var.billing_account
  display_name    = "Lumen budget"

  budget_filter {
    projects = ["projects/${data.google_project.this.number}"]
  }

  amount {
    specified_amount {
      # currency_code omitted: the Budgets API uses the billing account's currency.
      units = tostring(var.budget_amount)
    }
  }

  dynamic "threshold_rules" {
    for_each = [0.5, 0.9, 1.0]
    content {
      threshold_percent = threshold_rules.value
    }
  }

  depends_on = [google_project_service.base]
}
