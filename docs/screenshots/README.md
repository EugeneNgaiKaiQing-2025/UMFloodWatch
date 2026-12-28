# Emulator screenshot index

Updated 28 December 2026. M02–M05 screenshots were refreshed from the successful signed-out Pixel 9 Emulator smoke run in **artifacts/**. The location-permission capture is retained from the earlier emulator permission test because permission was already granted on this run. No production Firebase Console screens or user documents are included. Screens that show an authenticated profile or verification state use synthetic emulator accounts only.

| File | Screen | Data note |
| --- | --- | --- |
| **m01-signed-out-profile.png** | Signed-out Profile entry | Synthetic/local UI state |
| **m01-login.png** | Login dialog | Blank fields |
| **m01-registration-form.png** | Registration form | Blank fields |
| **m01-email-verification.png** | Email verification | Synthetic emulator address shown |
| **m01-authenticated-profile.png** | Authenticated Profile, commute and subscription entry points | Synthetic emulator account, no zone subscriptions |
| **m02-campus-map.png** | Main map | Bundled approximate campus references, all UNKNOWN |
| **m02-location-permission.png** | Location permission flow | Emulator permission prompt |
| **m02-current-location.png** | Map with current-location marker | Emulator-only location |
| **m02-marker-details.png** | Map marker details | Bundled local zone, UNKNOWN |
| **m02-zone-details.png** | Campus zone detail | Local reference, UNKNOWN |
| **m02-landscape-map.png** | Landscape map layout | Emulator UI evidence |
| **m02-offline-map.png** | Offline map/list fallback | Cached/bundled local data |
| **m03-report-incident.png** | Incident form | Empty form; no photo or report submitted |
| **m03-report-submit-visible.png** | Incident form after scroll | Empty form; action visibility check |
| **m03-report-feed.png** | Public report feed | Empty feed; absence is not a safety signal |
| **m04-advisory-weather.png** | Advisory and weather | Open-Meteo display and heuristic disclaimer |
| **m05-alerts.png** | Alerts | Empty feed; absence does not indicate no danger |
| **m05-gate-options.png** | Alternative gates | UNKNOWN candidate status; no safe-route claim |
| **m05-emergency-contacts.png** | Emergency contacts, scrolled to UMMC and 999 | Publicly sourced contact cards, pending operational re-confirmation |

## Screens not captured in this package

The final emulator run refreshed the map, reporting, advisory, alert, route, contact and offline screenshots. The package still does not include a dedicated authenticated edit-profile dialog, commute picker, populated zone-subscription list, map-search result, report-detail screen, or a separate post-guest profile capture. The implementation audit distinguishes these screens from verified functionality.

All screenshots are emulator evidence, not proof of production data or readiness. No screenshot includes a real production user UID, password, or production user document.
