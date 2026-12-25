# Integration contract

## Ownership

Developer A owns project setup, shared models, M01 authentication/profile, M02 map and M03 reporting. Developer B owns M04 AI/advisory, M05 alerts/navigation and trusted backend processing. Both review shared schema and navigation changes.

## Shared identifiers and flow

- Pass zoneId and reportId as document IDs between screens and repositories. Avoid passing private report contents through navigation.
- A creates a report ID, then uploads a photo to the agreed private path once storage is authorized and available. A writes the report with PENDING verification and ACTIVE status only after upload succeeds.
- B validates the report and photo in a trusted environment. Any AI result is an assessment. It cannot resolve an incident or independently mark a zone safe.
- Trusted processing publishes a minimal public projection after review. A uses public_reports for shared lists and map indicators and reads private reports only for their owner.
- A records a CONFIRM or CLEARED vote under the current user's UID. B or an authorized review process determines resolution independently.
- B produces alerts with zoneId, optional reportId and optional alternativeZoneId. A manages the user's subscribedZoneIds. Subscription changes alone do not send notifications.

## Read and display rules

Use the shared field names and enums in [DATABASE_SCHEMA.md](DATABASE_SCHEMA.md). Preserve timestamps and distinguish missing, stale and unknown data. Do not infer safety from an empty query, a historical hotspot or an AI result. Use only verified contacts. Alternatives are suggestions and require current supporting conditions.

Queries must match security rules. Prefer bounded public queries ordered by createdAt. If proximity is computed from zone centers, describe the candidate set and avoid claiming a global nearest result. Keep private coordinates and reporter identities out of public data.

## Review items

Confirm publicationStatus values, vote revocation, email verification requirements, vehicle status sharing and the trusted resolution workflow with both developers. Agree on navigation parameter names and notification subscription mapping before implementing M05. Storage, Maps billing and backend deployment remain outside the current authorization.

## Verification

Test serialization, null fields, time handling, role spoofing, access isolation, stale data and duplicate events using local emulators where possible. Verify rules and queries together. Record actual runtime and performance results separately. No M01–M05 feature implementation is included in this contract.
