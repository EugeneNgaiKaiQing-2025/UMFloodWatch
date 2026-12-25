# Database schema

## Scope

The team approved the collection structure below for Phase 2 design and validation. Field-level details and transitions remain subject to A/B review. See [Phase 2 review](PHASE2_REVIEW.md) and [integration contract](INTEGRATION_CONTRACT.md).

Document IDs live in the document path. Use Firestore Timestamp for times and GeoPoint for coordinates. Use server timestamps for client-created records and validate against request time. A question mark denotes a required field that may be null.

| Path | Fields |
| --- | --- |
| users/{uid} | name, role, commuteMode, subscribedZoneIds: List<String>, createdAt: Timestamp |
| campus_zones/{zoneId} | name, zoneType, location: GeoPoint, pedestrianStatus, vehicleStatus, isFloodProne: Boolean, latestReportId?, updatedAt: Timestamp, expiresAt: Timestamp? |
| flood_reports/{reportId} | userId, zoneId, incidentType, description, location: GeoPoint, photoPath, reportedSeverity, estimatedWaterLevelCm: Long?, aiSeverity?, aiSummary?, verificationStatus, status, createdAt: Timestamp, updatedAt: Timestamp |
| flood_reports/{reportId}/votes/{uid} | voteType, createdAt: Timestamp |
| public_reports/{reportId} | Proposed fields zoneId, incidentType, reportedSeverity, createdAt: Timestamp, status, publicationStatus |
| alerts/{alertId} | zoneId, reportId?, title, message, severity, sourceType, alternativeZoneId?, isActive: Boolean, createdAt: Timestamp, expiresAt: Timestamp |
| emergency_contacts/{contactId} | departmentName, phoneNumber, description |
| weather_data/{zoneId} | zoneId, rainfallMmLastHour: Double, riskLevel, recordedAt: Timestamp |

All untyped fields are strings. The proposed publicationStatus distinguishes a published projection from an active incident. Confirm this field and the publication process before implementing rules. No private description, identity, exact location or photo is copied to public_reports.

## Values and relationships

- role is self-declared STUDENT, STAFF or VISITOR and never grants authorization. commuteMode is WALKING, DRIVING or MOTORCYCLING.
- zoneType is proposed as GATE, FACULTY, COLLEGE, ROAD or WALKWAY. Pedestrian and vehicle statuses are UNKNOWN, SAFE, CAUTION or UNSAFE. Driving and motorcycling share vehicleStatus pending review.
- incidentType is FLOOD, BLOCKED_ROAD or FALLEN_TREE. reportedSeverity, non-null aiSeverity and alert severity are LOW, MEDIUM or HIGH.
- verificationStatus is PENDING, ANALYZED, REVIEW_REQUIRED or FAILED. Incident status is ACTIVE or RESOLVED. New reports start PENDING and ACTIVE with null AI fields.
- voteType is CONFIRM or CLEARED. A clearance vote is feedback and does not resolve an incident.
- sourceType is COMMUNITY_REPORT or WEATHER_RISK. riskLevel is UNKNOWN, LOW, MEDIUM or HIGH. Validate rainfall units and time windows before mapping.
- References are IDs. Firestore does not enforce foreign keys or cascade deletes. Validate referenced zones and reports in rules or trusted processing as appropriate.

## Access and validation

- Deny by default. Users may read their own profile and update only approved fields. Validate field allowlists, types, lengths, enums and subscription limits. Keep createdAt immutable.
- Anonymous users may read published public information. Proposed reporting and voting require a non-anonymous account with verified email. Check the authentication provider and email verification explicitly.
- A reporter may create a private report for their own UID with a valid zone and matching photo path. Require PENDING, ACTIVE and null AI fields. Reject extra fields and client updates or deletes.
- A user may create one vote at their own UID path for an existing active, published report. Reject overwrites, other UIDs and public vote listing. Validate publication against the public projection. Revocation remains a team decision.
- Clients may read published projections and permitted reference data. They cannot write zone statuses, AI assessments, incident resolution, public projections, alerts, contacts or weather data. Trusted processing must validate inputs and permissions separately.
- Proposed photo path is reports/{uid}/{reportId}/photo.jpg. Storage is not provisioned; real uploads remain blocked until an approved solution exists. Do not publish a report with a failed upload. MIME metadata alone cannot establish image validity.

## Freshness and tests

Missing or expired status is UNKNOWN. Display the last update time. Historical hotspots and AI analysis cannot establish safety. Only verified contacts and coordinates may be used in production. Alert expiry must follow creation, and alternative routes require current evidence.

Test allowed and denied operations with ordinary emulator identities, including anonymous users, cross-user access, forged roles, extra fields, AI field injection, direct resolution, duplicate votes and unpublished reports. Check query constraints against rules and test stale results separately. Candidate indexes are listed in the review and should be confirmed against actual queries.
