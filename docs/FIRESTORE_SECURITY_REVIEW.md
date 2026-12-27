# Firestore access control proposal

## Status

An earlier version of the proposed rules implementing the access matrix below was deployed to production project umfloodwatch-5b713 after 25 emulator tests passed. The independent deny-all baseline remains unchanged. During M03 integration work, the local proposal added an owner-only `get` for an existing vote so the report owner can show whether they already voted. The local proposal also binds new profile roles to exact Auth email domains, allows unverified owners to recover basic profile fields, requires verified email for subscriptions, and limits report/vote writes to verified UM student/staff domains. It differs from production and has not been deployed. Do not deploy it without a separate rules review and approval. Earlier deployment and rollback verification are recorded in [PROGRESS.md](PROGRESS.md).

## Access matrix

| Path | Client reads | Client writes |
| --- | --- | --- |
| users/{uid} | Own password-authenticated profile | Create own domain-bound profile; permitted name/commute updates; verified email for subscriptions |
| campus_zones/{zoneId} | Signed-in users, including guests | None |
| flood_reports/{reportId} | Owner only, with owner-constrained list queries | Verified UM student/staff on exact domains creates own pending active report only |
| flood_reports/{reportId}/votes/{uid} | Owner-only `get` for an existing vote; no list | Verified UM student/staff creates own vote once for an active published report |
| public_reports/{reportId} | Signed-in users, published records only | None |
| alerts/{alertId} | Signed-in users, active alerts only | None |
| emergency_contacts/{contactId} | Signed-in users | None |
| weather_data/{zoneId} | Signed-in users | None |

Unauthenticated requests are denied. Anonymous authentication permits only the public reference reads above. Unverified password users may create/recover their own profile and update permitted name/commute fields. Subscription updates require verified email. Report/vote writes require password provider, email_verified == true, and an exact UM student/staff domain. New role metadata is domain-bound and client-immutable.

## Validation to implement and review

- Profile creation must match the authenticated UID, include only schema fields, validate name, role, commute mode and subscription IDs, and use request.time for createdAt. Updates may change name, commuteMode and subscribedZoneIds only. Role is descriptive profile metadata, never an authority claim, and new values must match the Auth email domain. The local proposal permits up to five unique existing zone IDs.
- Report creation must use the caller UID, a valid zone, a private photo path scoped to that UID and report ID, valid types and bounded text. Require PENDING, ACTIVE, null aiSeverity and aiSummary, and server timestamps. Reject extra fields. Deny client updates and deletes.
- Vote creation must match the caller UID path and include only voteType and a server timestamp. Check that the parent is active and the corresponding public projection is published and active. Deny updates and deletes so a second vote cannot overwrite the first. Confirm revocation policy with B.
- A trusted backend owns AI fields, publication, incident resolution, zones, official alerts, contacts and weather. Admin SDK access bypasses Firestore rules and needs separate IAM and validation. No backend is deployed in this phase.
- Public documents must omit private identity, exact location, photo paths and unreviewed descriptions. Private-report and public-report list queries must include a limit of 1–100 and constrain ownership or publicationStatus respectively. Firestore rules cannot filter returned documents.
- Clients must check expiry and timestamps before displaying alerts or zone status. Missing and stale information is UNKNOWN. An AI assessment cannot resolve an incident or establish safety.

## Local review workflow

Run the baseline, policy and validation suites in tools/firestore-tests. Latest local results are 4/4, 11/11 and 11/11 respectively, with M03 vote-read coverage in a separate 1/1 emulator integration. The baseline checks frozen deny-all rules. Review changes and rerun the suites before any deployment approval. Do not deploy without explicit approval.

Review field allowlists, types, timestamp handling, cross-user reads, query constraints and overlapping allow statements. Confirm every denial as well as intended success. Photo uploads remain blocked until a storage solution is approved. The Firestore rules cannot prove that an image exists.

References include the [field control guide](https://firebase.google.com/docs/firestore/security/rules-fields) and [rules unit testing guide](https://firebase.google.com/docs/rules/unit-tests).

## M01 identity refinement review · 27 December 2026

The local proposed rules now bind new `users/{uid}.role` values to the authenticated email domain. Unverified password users can recover an owned profile and update name/commute fields. Subscription updates require a verified email. Report creation and votes require a verified password identity on exactly `siswa.um.edu.my` or `um.edu.my`. Anonymous guests cannot persist subscriptions. Stored role fields do not grant privileges. Existing profiles are preserved without migration. These additions are local only and remain absent from the previously deployed production rules.

Current emulator results are baseline 4/4, proposed policy 11/11 and validation 11/11. M01–M04 Auth/Firestore integrations passed 4/4. Production deployment remains a separate review and approval step.
