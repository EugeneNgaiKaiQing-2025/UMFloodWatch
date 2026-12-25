# Shared Java models

The eight data classes are implemented in `com.um.floodwatch.model` and match the field names in [Database schema](DATABASE_SCHEMA.md). The collection structure is approved and field details still require A/B review.

| Model | Document path |
| --- | --- |
| User | users/{uid} |
| CampusZone | campus_zones/{zoneId} |
| FloodReport | flood_reports/{reportId} |
| Vote | flood_reports/{reportId}/votes/{uid} |
| PublicReport | public_reports/{reportId} |
| Alert | alerts/{alertId} |
| EmergencyContact | emergency_contacts/{contactId} |
| WeatherData | weather_data/{zoneId} |

All classes have public no-argument constructors and public writable fields. Document IDs come from snapshots. Strings represent the shared values listed in the schema. Timestamp and GeoPoint use the Firebase SDK types. Nullable water depth uses Long, rainfall uses Double, and boolean fields use Boolean. Required values are validated at the write boundary.

Create timestamps using FieldValue.serverTimestamp() in a write map. A FieldValue cannot be assigned directly to a Timestamp field. Preserve createdAt on updates and handle pending local snapshots.

The JVM tests exercise the Firebase SDK's internal CustomClassMapper for all eight classes, including null and populated optional fields. This internal API may need adjustment on a Firebase SDK upgrade. The tests do not establish a live Android network round trip. Review the schema and navigation with A/B before changing shared fields.