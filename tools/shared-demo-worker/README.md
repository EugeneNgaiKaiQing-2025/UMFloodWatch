# Shared Demo Worker

This is the private photo and Gemma 4 analysis Worker used by the shared Demo. It checks a verified UM Firebase identity, the staging allowlist and Firestore report ownership before reading or accepting a private asset. It writes sanitized JPEGs and assessment records to private KV with 24-hour retention. It exposes no publication operation.

Install Node.js 22 or later, then run from this folder:

```text
npm ci
node --test
npx --yes wrangler@4.177.0 deploy --dry-run --config wrangler.json
```

Tests use synthetic photos and mock Firebase, KV and Workers AI. The default Wrangler config is for the offline bundle check. For a separately authorized Cloudflare Workers Free environment, copy `wrangler.local.example.json` to the ignored `wrangler.local.json`. Set the real project ID and the private KV namespace IDs locally. Populate the allowlist with SHA-256 hashes of the normalized test email addresses via a Cloudflare secret named `STAGING_TESTER_EMAIL_HASHES`. Hash normalized addresses by trimming, lowercasing, and encoding as UTF-8. Only enable uploads after verifying the allowlist and HTTPS endpoint. Deployments require an authorized Cloudflare login. Keep all environment-specific configuration outside Git.

The three JPEGs in `fixtures/` are synthetic classifier test images. They contain no actual campus incident.
