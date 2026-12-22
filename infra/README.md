# Lumen infrastructure

Terraform for the Google Cloud project `lumen-status-saver` (Firebase Analytics and Crashlytics) and the website.
Applied by `.github/workflows/infra.yml`: plan on pull requests, apply on merge to `master`.

| Module | Holds |
|---|---|
| `seed` | Project, billing link, state bucket, keyless GitHub login, CI identities |
| `gcp` | Firebase, the Android app, restrictions of its API key, budget alert |
| `cloudflare` | The website's Worker and its custom domain |

Managed elsewhere: the `dculus.com` zone (`dculus-infra`), the GitHub environments (below), and the Play Console permissions of the upload identity
(by hand).

Public values are in `prod.env` and the `terraform.tfvars` files. Added by hand in GitHub:

| Name | Where | For |
|---|---|---|
| `GCP_BILLING_ACCOUNT` | repository secret | `seed`, `gcp` |
| `CLOUDFLARE_API_TOKEN` | `prod` secret | `cloudflare` apply, website deploy |
| `CLOUDFLARE_API_TOKEN_READ` | repository secret | `cloudflare` plan (skipped without it) |

GitHub environments, set in the repository settings. The cloud identities trust them, so keep these limits:

| Environment | Deploys from |
|---|---|
| `prod` | the `master` branch only |
| `release` | `v*` tags only |

## app/google-services.json

After changing the Android app, regenerate and commit it:

    cd infra/gcp && terraform output -raw google_services_json | base64 --decode > ../../app/google-services.json

## Run from a laptop

    export GOOGLE_OAUTH_ACCESS_TOKEN=$(gcloud auth print-access-token)
    export TF_VAR_billing_account=<billing account ID>   # seed and gcp
    terraform init -backend-config=bucket=lumen-status-saver-tfstate
    terraform plan

## First run (already done)

The bucket holding the state is created by `seed`, so the first run used a local backend
(`backend_override.tf` with `backend "local" {}`), imported the console-created project
(`terraform import google_project.this lumen-status-saver`), applied, then moved the state with
`terraform init -migrate-state`. `gcp` imported the existing Firebase project the same way.

## Manual steps (no Terraform resource)

- Google Analytics: Firebase console, Project settings, Integrations, Google Analytics, Enable.
- Website statistics: ids in `site/src/lib/site.ts`. GA4 web stream "Lumen website" is in the app's own property
  (`lumen-status-saver`, 571207883). OpenPanel project `lumen` (website and app, `stats/Stats.java`) is at <https://analytics.dculus.com>; its `/_e` route on
  lumen.dculus.com is in dculus-infra (`stacks/global-cloudflare/analytics.tf`).
