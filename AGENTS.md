# UM FloodWatch · WIA2007

## Current ownership and working style

- The user now owns M01–M05. The earlier Developer A/Developer B division is historical only. Preserve teammate work and contribution records, and do not wait for Developer B.
- Communicate with the user in Chinese. Keep Java, XML, identifiers, comments, and technical documentation in English.
- Prioritize direct execution for the currently authorized phases. Avoid repetitive planning and unnecessary confirmation requests.
- Record actual AI assistance, source changes, test results, and unresolved work accurately. Never invent human contributions, production data, or verification evidence.

## Architecture and safety

- Keep Java, XML, Material Design 3, View Binding, one Android app module, lightweight MVVM, repositories, and the existing dependency versions unless a necessary change is justified. Kotlin DSL is for Gradle only.
- Target SDG 13.1. Never present demo, stale, missing, approximate, or AI-only information as confirmed safe. Keep AI assessment separate from human/trusted incident resolution.
- Keep the project at RM0. Do not activate billing, add payment methods, use paid products, or deploy/modify production Firebase resources without explicit approval.
- Keep API secrets, service-account credentials, auth tokens, personal data, production backups, and private photos out of Git and the APK.
- Preserve all existing Phase 2B–5 work and Git history. Do not push or merge without authorization. Never force-push.

## Verification

- Check Git status before edits. Run both `gradlew.bat :app:assembleProductionDebug :app:assembleDevelopmentDebug` on Windows (or the corresponding `./gradlew` tasks on Unix) and relevant unit, emulator, rules, UI, and lint checks. Use the development flavor for local Emulator testing. Distinguish test results from unverified external-service behavior.
- Read `docs/PROJECT_CONTEXT.md`, `docs/PROGRESS.md`, `docs/DATABASE_SCHEMA.md`, and `docs/INTEGRATION_CONTRACT.md` before changing shared contracts.
