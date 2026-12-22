// Static site for lumen.dculus.com, served from Cloudflare Workers static assets (wrangler.jsonc).
// Pages are built as files (privacy.html); Cloudflare serves them at clean URLs (/privacy). The Play listing and the
// app link to /privacy, so keep that address.
import { defineConfig } from "astro/config";
import sitemap from "@astrojs/sitemap";

export default defineConfig({
  site: "https://lumen.dculus.com",
  trailingSlash: "never",
  build: { format: "file" },
  integrations: [sitemap()],
});
