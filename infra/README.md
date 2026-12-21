# Lumen infrastructure

Terraform for the Google Cloud project `lumen-status-saver` (Firebase Analytics and Crashlytics).
Applied by `.github/workflows/infra.yml`: plan on pull requests, apply on merge to `master`.

| Module | Holds |
|---|---|
| `seed` | Project, billing link, state bucket, keyless GitHub login, CI identities |
| `gcp` | Firebase, the Android app, restrictions of its API key |

Managed elsewhere: the website (`dculus-infra`), the GitHub environments and the Play upload identity (Vesper repo).

GitHub needs one secret, `GCP_BILLING_ACCOUNT`. Public values are in `prod.env` and the `terraform.tfvars` files.

## app/google-services.json

After changing the Android app, regenerate and commit it:

    cd infra/gcp && terraform output -raw google_services_json | base64 --decode > ../../app/google-services.json

## Run from a laptop

    export GOOGLE_OAUTH_ACCESS_TOKEN=$(gcloud auth print-access-token)
    export TF_VAR_billing_account=<billing account ID>   # seed only
    terraform init -backend-config=bucket=lumen-status-saver-tfstate
    terraform plan

## First run (already done)

The bucket holding the state is created by `seed`, so the first run used a local backend
(`backend_override.tf` with `backend "local" {}`), imported the console-created project
(`terraform import google_project.this lumen-status-saver`), applied, then moved the state with
`terraform init -migrate-state`. `gcp` imported the existing Firebase project the same way.

## Manual steps (no Terraform resource)

- Google Analytics: Firebase console, Project settings, Integrations, Google Analytics, Enable.
