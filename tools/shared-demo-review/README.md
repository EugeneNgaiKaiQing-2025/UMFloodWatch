# Manual incident reviewer

Run the tool from a computer with Node.js 22 or later, local Firebase CLI credentials and the intended project's Firestore IAM access. The tool uses the existing CLI session. It creates a public summary and a private review record together, after explicit confirmation.

```powershell
npm ci --prefix tools/firestore-tests
node tools/firestore-tests/node_modules/firebase-tools/lib/bin/firebase.js login
$env:UMFLOODWATCH_FIREBASE_PROJECT = 'your-authorized-project-id'
node tools/shared-demo-review/Review-Incident.cjs
```

Enter the document ID from Firestore `flood_reports`, check the displayed zone, type and time, and provide the review reason and HTTPS verification source. The tool requires `PUBLISH <report-id>` before writing. The resulting summary is visible in **Reports → Public**.

For a simulated and test-marked record, append `--demo` and confirm with `PUBLISH DEMO <report-id>`. Its public status is **EXPIRED** and its label includes **TEST ONLY**. Images and analysis stay in private storage. Expire genuine published summaries through the authorized operator workflow when they become stale.

Only run a publish confirmation on a project and report that you are authorized to publish.

## Manual community vote tally

Use the reviewed incident ID once a real, active incident is already in **Reports → Public**. Use the same CLI setup above with Firestore read/write access and `firebaseauth.users.get`.

```powershell
node tools/shared-demo-review/Tally-Votes.cjs REPORT_ID
node tools/shared-demo-review/Tally-Votes.cjs REPORT_ID --apply
```

The first command previews the counts. The second previews again and requires `TALLY REPORT_ID`. The write updates the existing public summary's community counts and status, which the existing APK displays. The report owner, Visitor accounts, and disabled or unverified accounts are excluded. The tool checks voters' current verified UM email and password-provider status in Firebase Authentication. It accepts up to 100 vote documents per incident and rejects expired, unpublished or synthetic reports. Community feedback does not resolve a report or establish road safety.

The staging check used synthetic votes in the Firestore emulator with simulated Auth lookup responses. Production Firebase had no eligible active public incidents for an end-to-end check.
