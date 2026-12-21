# The website (site/) on Cloudflare Workers static assets, at lumen.dculus.com.
#
# The dculus.com zone and its other records are managed in dculus-infra and never here: this module only holds Lumen's
# own resources, and prevent_destroy makes a plan that would delete one fail.
#
# Terraform owns the Worker and its custom domain (which creates the DNS record and certificate);
# .github/workflows/web.yml uploads the site (wrangler deploy) as new versions of the Worker.

# Both already existed (first created from dculus-infra).
import {
  to = cloudflare_worker.web
  id = "${var.account_id}/929bf484f6f743699668656baeb8eb76"
}

import {
  to = cloudflare_workers_custom_domain.web
  id = "${var.account_id}/493e11c3269316e1982a5286cfa485890a761688"
}

resource "cloudflare_worker" "web" {
  account_id = var.account_id
  name       = var.web_worker_name

  # Served only on the custom domain, not on *.workers.dev. Matches workers_dev = false in site/wrangler.jsonc.
  subdomain = {
    enabled          = false
    previews_enabled = false
  }

  lifecycle {
    prevent_destroy = true
  }
}

resource "cloudflare_workers_custom_domain" "web" {
  account_id = var.account_id
  zone_id    = var.zone_id
  zone_name  = var.zone_name
  hostname   = var.web_hostname
  service    = cloudflare_worker.web.name

  lifecycle {
    prevent_destroy = true
  }
}
