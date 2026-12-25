# Firestore test diagnosis

## Configuration and scope

The CLI loads `firebase.emulator.json`, which points to `firestore.proposed.rules`. The test helper explicitly reads that same file and uploads its contents to the local demo project `demo-umfloodwatch`. The emulator permission-denied messages refer to the deny-all rule at line 7. At the initial review there was no permissive policy implementation to debug. The mock contexts supply a UID and a password provider with email_verified=true, or an anonymous provider for guests. They do not verify real Firebase Auth sign-in.

The baseline now uses its own frozen `firestore.baseline.rules` and `firebase.baseline.json`. This preserves the baseline when students later change the proposed policy. The proposed suite continues to load the proposed file. Both are local only.

## Six failing cases

| Case | First failing operation | Diagnosis and student review |
| --- | --- | --- |
| Owner updates profile | update users/alice commuteMode=DRIVING | Correct owner UID, existing seeded document and permitted value. No update rule exists. Review changed-field allowlist, immutable createdAt/role and type/enum checks. |
| Guest reads public data | get campus_zones/zone1 | Anonymous mock has a UID and anonymous provider. All reads are denied. Review signed-in public reference reads and published-only projection reads. Later assertions in this test were not reached on failure. |
| Verified reporter creates report | create flood_reports/report2 | Mock UID alice matches userId; photo path contains uid and report ID. Fixture has GeoPoint, null AI fields, PENDING/ACTIVE and server timestamps. No create rule exists. Review exact fields, types, reference to zone and request.time. |
| Private report ownership | get flood_reports/report1 as alice | Bob's denied read passes first. Seeded userId is alice, but owner reads are denied too. Review owner-only reads and constrained queries. |
| One vote | create flood_reports/report1/votes/bob | Bob is verified and path UID matches; parent and public projection are seeded active and published. All writes are denied. Review create-only access, parent/publication checks and server time. Duplicate and forged checks are not reached until creation succeeds. |
| Own profile creation | create users/bob | Verified bob owns the path; fields match the profile fixture. All creates are denied. Review required/allowed keys, types, enum values and server-created time. |

## Fixture review

The fixture paths match the schema. Profiles use strings and a list, report coordinates use GeoPoint, times use Timestamp or serverTimestamp(), and nullable AI fields are explicitly null. The seeded zone has only a name. It is sufficient for existence checks but is not a complete CampusZone; expand it if reviewed rules need other zone fields. publicationStatus=PUBLISHED is an assumption requiring A/B confirmation. The test suite checks representative cases, not every type, time, query or invalid value.

Neither baseline passes nor the five passing policy tests establish that a restrictive policy works. A deny-all rule trivially passes negative-only tests. Some multi-assertion tests stop at the first failure, so later checks are not executed. Add focused positive and negative cases when reviewing student-authored rules, including invalid types, extra keys, timestamps, missing references, list queries and expired or unpublished records. Keep existing expectations.

## Targeted rule review

Start with the profile owner. Compare request.auth.uid with the path UID, then distinguish create from update. For update, review the affected keys against name, commuteMode and subscribedZoneIds and validate the resulting document. For create, check the exact required keys and request.time. Never use a self-declared role as authorization. The server timestamp transform is evaluated as request.time in rules. Next review public reads, then report creation and vote creation separately. Check overlapping matches for any unintended grants. Do not deploy these local files.

## Current result

The proposed policy now implements the reviewed access paths. Baseline 4/4, policy 11/11 and validation 10/10. Earlier sections describe the initial failure investigation.

## Implementation result

The proposed policy now implements the reviewed access paths. Local emulator results are baseline 4/4, policy 11/11 and validation 10/10. Earlier sections describe the initial failure investigation.
