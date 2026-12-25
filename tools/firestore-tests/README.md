# Local Firestore rule review

Use Node 24.12 or later and JDK 25 or later for these pinned emulator tools. From this directory run npm install, then npm run test:baseline. The demo project ID prevents access to live resources. The emulator may download its runtime on first use.

The frozen baseline denies all access. The proposed rules implement the local policy. Run npm run test:policy and npm run test:validation to verify it. Review FIRESTORE_SECURITY_REVIEW.md before changing firestore.proposed.rules.

Do not deploy this test configuration. Production rules remain unchanged. The test identities and coordinates are synthetic. Tests use the rules testing library to seed data locally and evaluate ordinary client identities.
## Separate baseline

The baseline uses firebase.baseline.json and the frozen firestore.baseline.rules. The policy suite uses firebase.emulator.json and firestore.proposed.rules. Both use the demo project locally. The baseline does not validate the proposed policy. See ../../docs/FIRESTORE_TEST_DIAGNOSIS.md for the original failure investigation.

Run npm run test:validation for focused validation and private-read isolation checks. Positive controls must succeed before negative checks count as evidence. Local results are baseline 4/4, policy 11/11 and validation 10/10.
