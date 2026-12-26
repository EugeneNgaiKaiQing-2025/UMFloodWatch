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

## Phase 2B readiness review

The collection contract, Java models and tested security policy are available for independent M04 and M05 design against synthetic fixtures. A/B review remains pending. The reviewed rules are deployed to production project umfloodwatch-5b713. No M04 or M05 code is included.

| Consumer | Reads or writes | Boundary |
| --- | --- | --- |
| M03 / A | Creates flood_reports and votes | Private report contains userId and exact location. Publish only after trusted review. |
| M04 / B | Reads private reports in trusted processing and weather_data by zoneId | Set verificationStatus and nullable AI fields after validation. An AI result cannot set incident status or authoritative zone status. |
| Trusted review / B | Writes public_reports, updates incident status and approved zone status | Keep publicationStatus separate from ACTIVE or RESOLVED. Review and authorization are required for resolution. |
| M05 / B | Reads alerts, campus_zones and emergency_contacts | Use zoneId, optional reportId and alternativeZoneId. Check expiry and supporting status before suggesting an alternative. |
| M01 / A | Updates users/{uid}.subscribedZoneIds | Subscription storage alone does not deliver notifications. B needs an agreed delivery and token ownership design. |

Report submission starts with a preallocated report ID and an authorized private photo upload. After upload succeeds, A creates an ACTIVE, PENDING report with null AI fields. B validates the photo and processes it idempotently. A trusted publisher creates a minimal public projection after review. A CLEARED vote is feedback and cannot resolve the incident.

Unresolved dependencies include photo storage and upload authorization, the trusted processing and publication service, the human resolution authority, notification delivery and device token handling, and verified route and contact data. The local policy uses PUBLISHED for public projections, requires a limit of 1–100 on private and public report lists, and permits up to five unique existing zone subscriptions. Confirm these choices and navigation arguments with A/B before integrating. A/B review remains pending.

## Phase 3 · Shared UI and navigation

MainActivity hosts Map, Reports, Report Incident, Alerts and Profile Fragments in a single container. WorkspaceDestination owns the item IDs and factory mapping. FragmentManager retains destinations and restores selection; Back returns to Map from another top-level destination. The preview action buttons only navigate between destinations.

Shared Material 3 resources provide day/night colours, typography, spacing, responsive cards and a SafetyStatusBadge. The badge defaults to Unknown. Callers must validate source freshness and authority before choosing another status. Preview artwork is decorative and contains no live campus data.

Pass reportId and zoneId for future child destinations. Agree on argument keys, child back-stack behavior and ownership before adding detail flows. A owns shared UI and M01–M03; B owns M04 advisory and M05 alerts/navigation content. The separate AlertsFragment is a placeholder for B. No Firebase business logic is included in the preview.
