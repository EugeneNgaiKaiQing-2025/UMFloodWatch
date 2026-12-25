# UM FloodWatch · WIA2007

## Working preferences

- Communicate with the user in Chinese. Keep source code and technical documentation in English.
- Prioritize direct project execution and permitted file modifications. Keep explanations concise and avoid repetitive tutorials or academic-policy discussions.
- Avoid unnecessary confirmation requests. Request authorization for pushes, production deployments, billing changes and other actions outside the approved scope.
- Run relevant builds and tests automatically. Diagnose and resolve errors proactively, and report genuine blockers with actual results.
- Maintain accurate AI usage records with actual prompts, changes, verification and outstanding tests. Never fabricate tests or human contributions.
- Avoid redundant documentation and preserve teammate contributions. Check Git status before changes and review shared schema and navigation changes with A/B.

## Architecture and ownership

Keep Java, XML, Material, View Binding and one app module. Kotlin DSL is for Gradle only. Use lightweight ViewModels and repositories as needed.

Developer A owns setup, shared models, M01 authentication/profile, M02 map and M03 reporting. Developer B owns M04 AI and M05 alerts/navigation.

Target SDG 13.1. Never present demo, stale, missing or AI-only data as confirmed safe. Keep assessment separate from incident resolution.

## Verification and boundaries

Run gradlew.bat :app:assembleDebug on Windows or ./gradlew :app:assembleDebug on Unix, plus relevant tests. Stay in the requested phase.

Never enable billing or deploy without approval. Keep credentials outside Git and privileged secrets out of the APK. Do not push to GitHub without explicit approval.