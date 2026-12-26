# Firestore access control proposal

## Status

The tested proposed rules implement the access matrix below. They were deployed to production project umfloodwatch-5b713 after the 25 emulator tests passed. The independent deny-all baseline remains unchanged. Deployment and rollback verification are recorded in [PROGRESS.md](PROGRESS.md).

## Access matrix

| Path | Client reads | Client writes |
| --- | --- | --- |
| users/{uid} | Own non-anonymous profile | Create own validated profile, update permitted fields only |
| campus_zones/{zoneId} | Signed-in users, including guests | None |
| flood_reports/{reportId} | Owner only, with owner-constrained list queries | Verified non-anonymous reporter creates own pending active report only |
| flood_reports/{reportId}/votes/{uid} | None proposed | Verified non-anonymous user creates own vote once for an active published report |
| public_reports/{reportId} | Signed-in users, published records only | None |
| alerts/{alertId} | Signed-in users, active alerts only | None |
| emergency_contacts/{contactId} | Signed-in users | None |
| weather_data/{zoneId} | Signed-in users | None |

Unauthenticated requests are denied. Anonymous authentication permits only the public reference reads above. Confirm whether unverified email accounts may create profiles. Reporting and voting require verified email in this proposal. Check the provider and email_verified claim, not just the presence of a UID.

## Validation to implement and review

- Profile creation must match the authenticated UID, include only schema fields, validate name, role, commute mode and subscription IDs, and use request.time for createdAt. Updates may change name, commuteMode and subscribedZoneIds only. Role is self-declared and never used for authorization. The local proposal permits up to five unique existing zone IDs.
- Report creation must use the caller UID, a valid zone, a private photo path scoped to that UID and report ID, valid types and bounded text. Require PENDING, ACTIVE, null aiSeverity and aiSummary, and server timestamps. Reject extra fields. Deny client updates and deletes.
- Vote creation must match the caller UID path and include only voteType and a server timestamp. Check that the parent is active and the corresponding public projection is published and active. Deny updates and deletes so a second vote cannot overwrite the first. Confirm revocation policy with B.
- A trusted backend owns AI fields, publication, incident resolution, zones, official alerts, contacts and weather. Admin SDK access bypasses Firestore rules and needs separate IAM and validation. No backend is deployed in this phase.
- Public documents must omit private identity, exact location, photo paths and unreviewed descriptions. Private-report and public-report list queries must include a limit of 1–100 and constrain ownership or publicationStatus respectively. Firestore rules cannot filter returned documents.
- Clients must check expiry and timestamps before displaying alerts or zone status. Missing and stale information is UNKNOWN. An AI assessment cannot resolve an incident or establish safety.

## Local review workflow

Run the baseline, policy and validation suites in tools/firestore-tests. Local results are 4/4, 11/11 and 10/10 respectively. The baseline checks frozen deny-all rules. Review changes and rerun the suites before any deployment approval. Do not deploy without explicit approval.

Review field allowlists, types, timestamp handling, cross-user reads, query constraints and overlapping allow statements. Confirm every denial as well as intended success. Photo uploads remain blocked until a storage solution is approved. The Firestore rules cannot prove that an image exists.

References include the [field control guide](https://firebase.google.com/docs/firestore/security/rules-fields) and [rules unit testing guide](https://firebase.google.com/docs/rules/unit-tests).