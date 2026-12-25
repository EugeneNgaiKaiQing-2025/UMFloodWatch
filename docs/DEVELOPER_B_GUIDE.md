# Developer B onboarding

## Scope and readiness

Developer B owns M04 AI/advisory and M05 alerts/navigation. Begin with student-authored design and synthetic fixtures. The shared schema is a reviewed collection design; field details and navigation still need A/B agreement. The eight shared Java models and local proposed rules are implemented. Production still denies access. The Phase 2B documents are local and uncommitted, so a fresh clone of main will not contain them until reviewed and shared through an approved team channel.

## Clone and open

1. Obtain access to the private repository from its owner. Authenticate with your own GitHub account. Never share a token or add one to a remote URL.
2. In PowerShell, choose a new directory and run

~~~powershell
git clone https://github.com/EugeneNgaiKaiQing-2025/UMFloodWatch.git
cd UMFloodWatch
git status --short --branch
git remote -v
~~~

3. Open the cloned root in Android Studio. Use the Gradle wrapper, Android SDK 35, a compatible JDK 21 for Gradle 8.9, and Java 17 language compatibility. Install the Android SDK platform 35 and required build tools. Create an emulator with API 26 or later. Let Gradle sync finish. Keep the single app module, Java, XML, Material and View Binding.
4. Run `.\gradlew.bat :app:assembleDebug` and launch the debug app on the emulator. Record actual results and any environment errors.

## Firebase configuration

The Android application ID is `com.um.floodwatch`. The team Firebase project is `umfloodwatch-5b713` on Spark. Ask the project owner for authorized access and the matching Android configuration file through a secure channel. Place `google-services.json` in `app/` and confirm it is ignored by Git. Keep `local.properties` local to the Android SDK installation. Do not add service-account keys, AI secrets, tokens or credentials to the APK or Git. Do not enable billing, provision services or deploy rules.

Production Firestore currently denies client access. Use synthetic fixtures for independent work. For local rule tests use `tools/firestore-tests` only after the Phase 2B files have been reviewed and shared. Follow its README for Node and JDK requirements. Never point tests at production.

## Branch workflow

Update the base with `git switch main` and `git pull --ff-only origin main`. Create a personal branch such as `git switch -c dev-b/m04-m05-design`. Check `git status` and review diffs before any commit. Coordinate shared schema and navigation changes with A. Use small reviewed commits and a pull request when authorized. Do not force push or include local configuration. Keep unreviewed Phase 2B changes local until approved for sharing.

## Shared contracts and expected fields

See [Database schema](DATABASE_SCHEMA.md), [Shared models](SHARED_MODELS.md) and [Integration contract](INTEGRATION_CONTRACT.md). IDs come from document paths unless listed as fields. Field values below are proposals where marked in the schema.

| Consumer | Input | Expected output or ownership |
| --- | --- | --- |
| M04 photo assessment | `flood_reports/{reportId}`, userId, zoneId, incidentType, photoPath, location, reportedSeverity, timestamps | Trusted processing may set verificationStatus, aiSeverity and aiSummary. Never expose private photos, identity or exact location in public projections. |
| M04 weather | `weather_data/{zoneId}`, rainfallMmLastHour, riskLevel, recordedAt | Advisory display with source time and UNKNOWN for missing or stale data. Weather ingestion and warning publication need a trusted owner. |
| M05 alerts | `alerts/{alertId}`, zoneId, reportId?, title, message, severity, sourceType, alternativeZoneId?, isActive, createdAt, expiresAt | Display eligible alerts with expiry checks. Official alerts are published by trusted processing. |
| M05 alternatives | `campus_zones/{zoneId}`, location, pedestrianStatus, vehicleStatus, updatedAt, expiresAt?; user commuteMode | Route suggestions require current evidence and approved routing data. Never claim a route is safe from a stale or AI-only status. |
| M05 contacts | `emergency_contacts/{contactId}`, departmentName, phoneNumber, description | Display only verified contact records. Verification source and refresh ownership remain open. |
| Shared context | `public_reports/{reportId}`, zoneId, incidentType, reportedSeverity, createdAt, status, publicationStatus; `users/{uid}.subscribedZoneIds` | Public projection excludes private data. Subscriptions alone do not deliver notifications. |

Shared values include LOW/MEDIUM/HIGH severity, PENDING/ANALYZED/REVIEW_REQUIRED/FAILED verification, ACTIVE/RESOLVED incident status, UNKNOWN/SAFE/CAUTION/UNSAFE zone status, and COMMUNITY_REPORT/WEATHER_RISK alert sources. Check the schema for the complete proposed values.

## Integration boundaries

A owns authentication/profile, map, reports and shared models. B owns advisory, alerts and navigation. Pass reportId and zoneId through navigation, not private report contents. Agree on argument names and publicationStatus with A before integration. A submits a PENDING, ACTIVE private report with null AI fields after an authorized photo upload. Trusted processing validates inputs and publishes a minimal public projection after review. AI assessment and clearance votes cannot resolve an incident or establish zone safety. Resolution requires an authorized review.

Use synthetic fixtures to exercise missing, stale, failed, pending and active states. Do not put privileged backend credentials or an AI provider key in the app. Client code cannot write official alerts, zone status or AI results.

## Known limitations and outstanding dependencies

- Java mapper tests and local policy tests pass. Production rules remain deny-all; trusted backend work and approved deployment are still required.
- Photo storage and upload authorization are not provisioned. Trusted processing, publication and human resolution authority are not implemented.
- Notification delivery, token ownership and subscription mapping need a design. Routing data, verified contacts and weather sources need validation.
- A/B must agree on field details, publication values, query constraints and navigation arguments. Real integration and production deployment require separate review and authorization.
- No Phase 3 work is authorized by this guide.
