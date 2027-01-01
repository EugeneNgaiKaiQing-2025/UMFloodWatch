# Shared Demo Worker

This is the private photo and Gemma 4 analysis Worker used by the shared Demo. Verified Firebase email/password accounts, including Visitors, can upload and read photos for formal reports they own. A verified Visitor can also use their two reserved DEMO report slots while their individual Firestore grant is active. The Worker writes sanitized JPEGs and assessment records to private KV with 24-hour retention. The appointed UM Reviewer handles publication through Firestore.

Install Node.js 22 or later, then run from this folder:

```text
npm ci
node --test
npx --yes wrangler@4.177.0 deploy --dry-run --config wrangler.json
```

Tests use synthetic photos and mock Firebase, KV and Workers AI. The default Wrangler config is for the offline bundle check. For a separately authorized Cloudflare Workers Free environment, copy `wrangler.local.example.json` to the ignored `wrangler.local.json`. Set the real project ID and the private KV namespace IDs locally. Verify the HTTPS endpoint, ownership checks and disabled automatic publication when enabling uploads. Deployments require an authorized Cloudflare login. Keep environment-specific configuration outside Git.

The three JPEGs in `fixtures/` are synthetic classifier test images. They contain no actual campus incident.

The existing Worker implementation supports v1.1.4 photo and analysis access. The Android app and Firestore handle the Public deadline and Reviewer withdrawal. [Public report lifecycle](../../docs/INTEGRATION_CONTRACT.md#public-report-lifecycle-in-v114)
