terraform {
  required_version = ">= 1.9"

  # State lives in the bucket this module creates (terraform init -backend-config=bucket=$TF_STATE_BUCKET).
  # The very first run is described in infra/README.md.
  backend "gcs" {
    prefix = "seed"
  }

  required_providers {
    google = {
      source  = "hashicorp/google"
      version = "~> 6.0"
    }
  }
}

provider "google" {
  region = var.region

  default_labels = {
    app        = "lumen"
    env        = "prod"
    managed-by = "terraform"
  }
}
