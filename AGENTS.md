# UM FloodWatch · WIA2007
Use Chinese for development guidance. Keep Java, XML, Material, View Binding and one app module. Kotlin DSL is for Gradle only. Use lightweight ViewModels and repositories as features require them.
Developer A owns setup, shared models, M01 auth/profile, M02 map, M03 reporting. Developer B owns M04 AI and M05 alerts/navigation. Review shared schema and navigation changes with both. Preserve existing work.
Target SDG 13.1. Never present demo, stale, missing or AI-only data as confirmed safe. Keep assessment separate from incident resolution.
Respect UM Level 2 AI limits. Explain suggestions, review student code and record exact prompts, changes, verification and outstanding tests in AI_USAGE_LOG.md. Do not complete assessed features independently or invent evidence.
Never enable billing or deploy without approval. Keep credentials outside Git. Do not place service account keys or AI secrets in the APK.
Stay in the requested phase. Check git status before changes. Run gradlew.bat :app:assembleDebug on Windows or ./gradlew :app:assembleDebug on Unix. Report actual results and distinguish environment failures from code errors.

Read docs/PROJECT_CONTEXT.md and docs/PROGRESS.md for the current handover. The Phase 2 collection structure is approved for design and validation. Field details and navigation in docs/DATABASE_SCHEMA.md and docs/INTEGRATION_CONTRACT.md still need A/B review. Keep technical documentation and source code in English, and explain development work in Chinese. Do not commit or push without authorization.
