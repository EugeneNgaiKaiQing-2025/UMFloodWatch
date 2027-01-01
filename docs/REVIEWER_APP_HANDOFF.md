# In-app reviewer workflow

The 1.1.2 candidate includes real-incident and DEMO review. Open **Profile → Review reports** using an appointed, verified UM account.

## Android workflow

- The Pending queue shows recent reports in pages of 20. Open an item to inspect the timestamp, zone, incident type, severity, description and private photo. An expired or missing image is marked unavailable. Photos are held in memory while viewing a report.
- Enter a review reason of 20–500 characters. Real incident approvals require an independently verified HTTPS source. Confirm **Approve and publish** to publish a real incident summary or **Reject report** to leave a private audit record.
- For a synthetic upload, select **DEMO only · simulated incident** in Report Incident. A reviewer must open its private photo before choosing **Approve expired DEMO**. Public displays a fixed TEST ONLY label and an EXPIRED status. The map excludes these submissions even for their uploader, and the decision creates no alert. A rejected DEMO creates only a private review record.
- Both actions require connectivity. The source report must be active, less than 24 hours old, and belong to another account.

## Permissions and storage

| Operation | Behavior |
| --- | --- |
| Fetch pending page | Query recent reports from Firestore and exclude reports with an existing audit record, including earlier CLI approvals. |
| Fetch review photo | The Worker checks the designated role and pending report, derives the owner UID from Firestore and reads the existing private KV object. Reviewer photo responses use `Cache-Control: no-store`. |
| Decide | Firestore rules check the verified UM account and role, reject self-review and enforce a single auditable terminal decision. |

An authorized Firebase operator grants access by setting `reviewer_roles/{firebaseAuthUid}.enabled` to boolean `true`. Set it to `false` to revoke access. A normal account cannot create, grant or update this role. The owner photo and assessment routes keep their own authorization.

Approval commits one audit decision and the same allowlisted public projection used by [Review-Incident.cjs](../tools/shared-demo-review/Review-Incident.cjs). Rejection commits only the audit decision. Firestore rules enforce atomic approval and deny updates to terminal decisions. Both routes share the audit document ID, so a previous CLI publication also blocks a new decision.

No operator credentials are embedded in the APK. Billing and automatic publication remain disabled. Any verified UM email/password account may upload a private photo for its own report without an individual grant.

For a controlled acceptance run, an authorized Firebase operator may set an expiration timestamp on `visitor_demo_uploaders/{firebaseAuthUid}` for one verified Visitor. Firestore reserves two document IDs for that account and those reports must be explicitly flagged DEMO. The Worker verifies the grant, slot, report owner and DEMO flag before allowing photo upload. Formal reporting and Reviewer access require verified UM identity. Only a Reviewer can manually approve a DEMO as an expired public example.

## Acceptance cases

| Case | Expected result |
| --- | --- |
| Reviewer versus UM reporter and Visitor | Only the reviewer can request another user's pending report, photo, or decision. The reporter still has access to their own material. |
| Photo isolation | Correct report photo is visible to the reviewer. Incorrect report ID, expired photo and unauthorized account are tested independently. A public report exposes no photo URL, private AI result, reviewer reason or owner UID. |
| Manual approval | Without confirmation there is no write. An authorized, independently verified approval appears in **Reports → Public** on the same candidate APK used by the reviewer. |
| Manual rejection | The decision and private audit reason persist, the item leaves Pending, and Public has no corresponding record. |
| Race and replay | Two reviewers submitting conflicting decisions, or a retry after a response timeout, leave one terminal decision and the matching public state. |
| Existing Demo data | The expired DEMO example stays expired. Missing photo, stale report and AI-only assessment cannot produce a real active public incident. |
| DEMO approval and rejection | Submit two explicitly flagged synthetic photos from a separate verified uploader over mobile data. Approve one and reject the other. Check the approval's TEST ONLY label and EXPIRED status in Public, absence from Map and Alerts, and absence of the rejected one from Public. |
| Release check | After team implementation and separate deployment approval, verify the same candidate APK on the emulator and a phone over mobile data before replacing the team download. |

Firestore emulator and Worker tests cover unauthorized reads and decisions, manual approval and rejection, conflicting decisions, role revocation and private photo delivery from synthetic fixtures. The live v1.1.2 acceptance used the granted Visitor to submit two DEMOs and the appointed Reviewer to approve one and reject one over Wi-Fi. The same workflow over mobile data remains untested.
