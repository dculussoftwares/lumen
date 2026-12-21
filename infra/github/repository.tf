# The `prod` and `release` environments of this repository. Repository settings and rulesets are not managed here.
#
# Writing needs a credential with Administration and Environments: the apply job mints a GitHub App token for it.
# Plans only read, so GITHUB_TOKEN is enough there. Secrets are added by hand and never go through Terraform.
# prevent_destroy: deleting an environment deletes its secrets.

import {
  to = github_repository_environment.prod
  id = "${var.repository}:prod"
}

import {
  to = github_repository_environment_deployment_policy.prod_master
  id = "${var.repository}:prod:71853616"
}

import {
  to = github_repository_environment.release
  id = "${var.repository}:release"
}

import {
  to = github_repository_environment_deployment_policy.release_tags
  id = "${var.repository}:release:71853618"
}

# Infra applies and the website deploy (web.yml) run here; it holds CLOUDFLARE_API_TOKEN (the edit token). GCP only
# lets jobs in this environment use the deploy identity (infra/seed). Only master.
resource "github_repository_environment" "prod" {
  repository  = var.repository
  environment = "prod"

  deployment_branch_policy {
    protected_branches     = false
    custom_branch_policies = true
  }

  lifecycle {
    prevent_destroy = true
  }
}

resource "github_repository_environment_deployment_policy" "prod_master" {
  repository     = var.repository
  environment    = github_repository_environment.prod.environment
  branch_pattern = "master"
}

# The Play upload job runs here. Only v* tags.
resource "github_repository_environment" "release" {
  repository  = var.repository
  environment = "release"

  deployment_branch_policy {
    protected_branches     = false
    custom_branch_policies = true
  }

  lifecycle {
    prevent_destroy = true
  }
}

resource "github_repository_environment_deployment_policy" "release_tags" {
  repository  = var.repository
  environment = github_repository_environment.release.environment
  tag_pattern = "v*"
}
