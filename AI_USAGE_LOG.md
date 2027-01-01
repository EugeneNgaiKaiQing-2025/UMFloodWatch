# UM FloodWatch — AI usage log

## 2026-12-25 | Phase 0 | ChatGPT (Codex)

**Scope** This entry covers the current Phase 0 request only. Earlier brainstorming, planning and other team members' AI usage still need separate entries.

**Assistance provided** Inspected the workspace and available development tools. Checked the uploaded assignment files against the previously read copies. Reviewed course requirements and the previously supplied project plan. Checked official Firebase and Maps documentation. Proposed a roadmap, project layout, module handoffs, testing criteria and future agent instructions for team review.

**Files affected** Created AI_USAGE_LOG.md in the standalone workspace. No Android project or Git repository was present. No application code or cloud configuration changed.

**Human verification and modifications** Pending. Record actual decisions, changes and rejected suggestions after review.

**Testing status** Workspace inventory and duplicate file checks completed. No Android build, runtime tests, cloud integration, offline tests or load tests performed.

### Actual prompt

```text
You are my Android development mentor and code reviewer for
WIA2007 Mobile Application Development at Universiti Malaya.

PROJECT NAME:
UM FloodWatch

PROJECT PURPOSE:
A community-driven, AI-assisted Android application that
helps the Universiti Malaya community monitor, report,
and respond to campus flash floods.

SDG:
SDG 13 – Climate Action
Primary Target: 13.1
Supporting Target: 13.3

First, inspect the existing project directory and read all
available assignment specifications and project planning
documents inside docs/.

Do not invent requirements if the documents are unavailable.
Clearly distinguish confirmed requirements from assumptions.

TEAM RESPONSIBILITIES:

Developer A (me):
- Project initialization and shared architecture
- M01 User Authentication & Campus Profile
- M02 Interactive UM Flood Map & Gate Status
- M03 Crowdsourced Incident Reporting

Developer B (my teammate):
- M04 AI Flood Verification & Smart Advisory
- M05 Safe Navigation & Emergency Alerts

APPROVED PROPOSED TECH STACK:
- Android Studio
- Java
- XML Layouts
- Material Design Components
- Activities and Fragments
- Bottom Navigation
- Simplified MVVM with Repository Pattern
- Firebase Authentication
- Cloud Firestore
- Firebase Cloud Storage
- Google Maps SDK for Android
- Fused Location Provider
- Firebase Cloud Messaging
- Firebase Cloud Functions where necessary
- GitHub

NON-FUNCTIONAL REQUIREMENTS:
1. Load the campus flood map and active alerts within
   3 seconds under 100 concurrent active users.
2. Preserve last-known flood conditions and emergency
   contacts during network interruptions.

ACADEMIC INTEGRITY:
This assignment follows UM Level 2 limited AI usage.
Act as a mentor, reviewer and debugging assistant.
Help with brainstorming, scaffolding guidance, refining
my source code and explaining technical concepts.

Do not independently complete the assessed implementation
or make all core design decisions on my behalf.
Explain important decisions and identify the parts that
I need to implement, understand, test and verify myself.

Maintain an accurate AI_USAGE_LOG.md containing:
- Date
- AI tool used
- Actual prompt or query
- Assistance provided
- Files affected
- Human verification and modifications
- Testing status

Never fabricate human contributions or test results.

PROJECT RULES:
- Keep the architecture appropriate for an undergraduate
  Android project.
- Avoid unnecessary complexity and dependencies.
- Do not switch to Kotlin or Jetpack Compose.
- Do not modify unrelated files.
- Never expose API secrets or service account credentials.
- Never overwrite existing teammate contributions.
- Do not enable paid cloud services without my approval.
- Keep Developer B's module implementations separate.
- Do not proceed to the next phase automatically.

CURRENT TASK: PHASE 0 ONLY.

1. Inspect the existing project.
2. Review the assignment requirements.
3. Identify technical dependencies and potential blockers.
4. Propose a minimal development roadmap.
5. Propose a shared project structure.
6. Identify integration contracts between both developers.
7. Suggest what should be included in AGENTS.md so future
   Codex sessions understand the project context.
8. Identify any inconsistencies or unrealistic requirements.

Do not implement application features yet.

Return your findings and wait for my review.
```

## 2026-12-25 | Phase 1 | ChatGPT (Codex)

**Actual prompt** 说中文，你不是codex吗，我要你直接帮我做

**Assistance** Created a standalone Android starter with Java, XML, View Binding and a placeholder launcher. Prepared package directories, contributor notes and Gradle configuration. Obtained official Gradle wrapper files and verified wrapper and distribution SHA-256 checksums.

**Files affected** New UMFloodWatch project including app/src/main, Gradle configuration and wrapper, Git configuration files, AGENTS.md, README.md, docs/README.md and this log. No feature modules or cloud resources deployed.

**Human verification and modifications** Pending. Record the team's actual review and changes after opening the project.

**Testing** Gradle 8.9 launched. XML parsing and Android AAPT2 resource compilation passed. assembleDebug failed during Android plugin resolution (com.android.application 8.7.3). No APK, emulator test or feature tests.

## 2026-12-25 | Phase 2 handover | ChatGPT (Codex)

**Assistance** Inspected the local project and supplied documents, reviewed Firebase readiness against official documentation, checked available Windows apps, and tested the Android build. Updated the handover documentation and copied the supplied schema review without changing its proposal.

**Files affected** AGENTS.md, docs/PROJECT_CONTEXT.md, docs/PROGRESS.md, docs/PHASE2_REVIEW.md and AI_USAGE_LOG.md. Ignored .gradle files were used for isolated build output and caches. No application source or Firebase configuration was changed.

**Human verification and modifications** Pending student and team review. Record actual changes and decisions after review.

**Testing** The requested wrapper command failed because the sandbox could not write the user Gradle lock. An offline Gradle 8.9 build with JDK 21 and a read-only dependency cache reached dex building, then failed to remove an existing output directory. An isolated output build initially failed to create a debug keystore. Reusing the existing local debug keystore through a temporary init script produced BUILD SUCCESSFUL and app-debug.apk under .gradle/phase2-build/app/outputs/apk/debug/. Android Studio runtime, Firebase, security rules, offline and performance tests remain unverified. The Android analytics settings access warning persisted.

**Actual prompt**
```text
You are taking over an existing Android development project
from my previous ChatGPT/Codex cloud conversation.

This is a PROJECT HANDOVER, not a new project.

Please communicate with me in Chinese (中文), while keeping
source code, technical documentation, identifiers and code
comments in English.

I am a Year 2 Software Engineering student at Universiti
Malaya.

You are my Android development mentor, technical assistant
and code reviewer.

You are now working in my LOCAL Windows project directory.
Verify the actual working directory before making changes.

I want you to work directly with the existing project files,
run available build commands, inspect errors and assist with
debugging. Avoid repeatedly giving me instructions to
manually copy code when you can perform the permitted
changes directly.


1. PROJECT BACKGROUND
==================================================

Course:
WIA2007 Mobile Application Development
Universiti Malaya
Academic Session 2026/2027 Semester 1

Project Name:
UM FloodWatch

Project Theme:
Mobile Application and SDGs: Making Technology Purposeful
for a Better Future.

Primary SDG:
SDG 13 – Climate Action

Primary Target:
13.1 – Strengthening resilience and adaptive capacity
to climate-related hazards.

Supporting Target:
13.3 – Early warning and impact reduction.

Project Purpose:
Develop a community-driven, AI-assisted Android application
that helps the Universiti Malaya community monitor, report
and respond to campus flash floods.

The application should support UM students, lecturers,
staff and visitors.

The main problem is fragmented campus flood information
during heavy rainfall, including uncertainty about campus
gates, roads, pedestrian walkways and flood-prone areas.

Do not invent evidence about actual UM flood incidents.

==================================================
2. READ EXISTING PROJECT DOCUMENTS FIRST
==================================================

Before making any changes, inspect:

- AGENTS.md
- README.md
- AI_USAGE_LOG.md
- docs/README.md
- docs/PHASE2_REVIEW.md
- All assignment documents inside docs/
- Existing Android source code
- Existing Gradle configuration
- AndroidManifest.xml
- Git status and current branch
- Existing Firebase configuration, if available

Read all available DOCX documents using appropriate
local tools.

If any documents are missing, report them clearly.
Do not invent their contents.

The lecturer's official assignment brief takes priority
over previous AI suggestions.

==================================================
3. ASSIGNMENT REQUIREMENTS
==================================================

- Six team members
- At least five functional modules
- At least three functional requirements per module
- Minimum fifteen functional requirements
- Maximum two non-functional requirements
- Real UM community problem
- Stakeholder validation
- Functional and non-functional testing
- Evidence of individual technical contributions
- AI usage documentation

Deliverables:

Video Presentation:
10–15 minutes
Deadline: 3 January 2027, 12 PM
Weightage: 10%

Final Report:
Maximum 15 pages excluding appendices
Maximum 2500 words
Times New Roman, 12pt, double spacing
Deadline: 10 January 2027, 12 PM
Weightage: 10%

==================================================
4. TEAM RESPONSIBILITIES
==================================================

There are two primary application developers.

DEVELOPER A – ME:

- Android project initialization
- Shared application architecture
- Firebase configuration
- Shared database schema
- Shared UI design system
- Application navigation
- M01 Authentication & Campus Profile
- M02 Interactive UM Flood Map
- M03 Crowdsourced Incident Reporting

DEVELOPER B – MY TEAMMATE:

- M04 AI Flood Verification & Smart Advisory
- M05 Safe Navigation & Emergency Alerts
- AI integration
- Weather API
- Trusted backend processing
- Push notifications

Do not overwrite Developer B's work.
Keep their implementation responsibilities separate.

==================================================
5. FUNCTIONAL REQUIREMENTS
==================================================

M01 – User Authentication & Campus Profile

FR1.1
Register, log in, log out and guest access.

FR1.2
Set commute mode:
WALKING, DRIVING, MOTORCYCLING.

FR1.3
Subscribe and unsubscribe from campus zones.

M02 – Interactive UM Flood Map & Gate Status

FR2.1
Display an interactive campus map with flood indicators.

FR2.2
Filter pedestrian and vehicle safety conditions.

FR2.3
Display historical flood-prone hotspots, blocked roads
and fallen-tree incidents.

M03 – Crowdsourced Incident Reporting

FR3.1
Submit geotagged reports with photographs, descriptions,
estimated water levels and severity.

FR3.2
Confirm existing reports or indicate that an incident
has cleared.

FR3.3
View reports by recency, proximity and verification status.

M04 – AI Flood Verification & Smart Advisory

FR4.1
AI-assisted flood photograph analysis.

FR4.2
Summarize reports or answer relevant campus flood queries.

FR4.3
Provide weather-based risk warnings using rainfall data
and historical flood hotspots.

M05 – Safe Navigation & Emergency Alerts

FR5.1
Receive notifications for subscribed campus zones.

FR5.2
Suggest alternative campus gates or walkways.

FR5.3
Provide access to verified emergency contacts.

==================================================
6. NON-FUNCTIONAL REQUIREMENTS
==================================================

NFR01 – Performance

Load the campus flood map and active alerts within
3 seconds under 100 concurrent active users.

NFR02 – Offline Resilience

Preserve the latest known campus flood conditions and
emergency contacts during network interruptions.

Do not confuse Firestore data caching with offline
Google Maps tile availability.

Never fabricate performance measurements or testing results.

==================================================
7. AGREED TECH STACK
==================================================

- Android Studio
- Java
- XML Layouts
- Material Design Components
- View Binding
- Activities and Fragments
- BottomNavigationView
- Simplified MVVM
- Repository Pattern
- Firebase Authentication
- Cloud Firestore
- Firebase Cloud Storage (subject to billing approval)
- Google Maps SDK for Android (subject to billing approval)
- Fused Location Provider
- Firebase Cloud Messaging
- Firebase Cloud Functions where necessary
- GitHub

Do not migrate to Kotlin or Jetpack Compose.

Kotlin DSL is acceptable for Gradle build configuration.

Current expected configuration:

Application ID: com.um.floodwatch
Minimum SDK: 26
Compile SDK: 35
Target SDK: 35
Java compatibility: 17
Android Gradle Plugin: 8.7.3
Gradle Wrapper: 8.9

Verify these against the actual local project.

Do not upgrade working Gradle or Android plugin versions
unnecessarily.

==================================================
8. CURRENT PROJECT PROGRESS
==================================================

PHASE 0 – COMPLETED
- Assignment analysis
- Project planning
- Developer responsibility allocation
- Technology stack selection
- Architecture proposal

PHASE 1 – FOUNDATION CREATED
- Existing Android Studio project
- Java and XML configuration
- View Binding enabled
- Material Components dependency
- MainActivity placeholder
- Initial package structure
- Gradle Wrapper
- .gitignore
- AGENTS.md
- AI_USAGE_LOG.md

The previous cloud environment could not complete
assembleDebug because of dependency resolution problems.

However, I successfully opened the project in my local
Windows Android Studio and Gradle Sync completed
successfully after approximately 44 minutes.

Android SDK Platform 35 was installed.

An Android emulator named Medium Phone API 37.0
was selected.

Successful Gradle Sync has been confirmed.
Successful APK build and runtime execution have not
yet been independently confirmed.

Do not recreate the Android project.
Do not delete existing files unnecessarily.

PHASE 2 – CURRENT PHASE
Firebase and Shared Database Design.

A previous schema review has been completed.
Firebase Console configuration has not been confirmed.
Firebase SDK integration has not been confirmed.
Java model classes have not yet been confirmed.
Security rules have not yet been confirmed.

Inspect the actual files before assuming their status.

==================================================
9. DATABASE DESIGN
==================================================

Read docs/PHASE2_REVIEW.md for the proposed detailed
database contract.

Originally proposed Firestore collections:

- users/{userId}
- campus_zones/{zoneId}
- flood_reports/{reportId}
- flood_reports/{reportId}/votes/{userId}
- alerts/{alertId}
- emergency_contacts/{contactId}
- weather_data/{weatherId}

Additional proposed collection:

- public_reports/{reportId}

The public_reports collection is intended to prevent
unnecessary exposure of reporter identities, exact
locations and private photographs.

This is a proposed design pending final review.

Standard field values:

Zone status:
UNKNOWN, SAFE, CAUTION, UNSAFE

Incident type:
FLOOD, BLOCKED_ROAD, FALLEN_TREE

Severity:
LOW, MEDIUM, HIGH

Verification status:
PENDING, ANALYZED, REVIEW_REQUIRED, FAILED

Report status:
ACTIVE, RESOLVED

Vote type:
CONFIRM, CLEARED

Commute mode:
WALKING, DRIVING, MOTORCYCLING

Every new report should initially contain:

verificationStatus = PENDING
status = ACTIVE
aiSeverity = null
aiSummary = null

Ordinary users must not be permitted to change
authoritative zone statuses, official alerts or AI
assessment fields.

Do not store passwords in Firestore.
Do not treat self-declared user roles as authorization.
Do not invent actual UM coordinates or emergency numbers.
Never treat missing flood information as guaranteed safety.

==================================================
10. UI DESIGN DIRECTION
==================================================

Modern, clean, consistent and professional Material Design.

Proposed colour palette:

Primary: #1565C0
Secondary: #00897B
Background: #F5F7FA
Safe: #2E7D32
Caution: #EF6C00
Unsafe: #C62828
Unknown: #757575

Proposed bottom navigation:

1. Map
2. Reports
3. Report Incident
4. Alerts
5. Profile

Use text and icons alongside colour indicators.

UI implementation belongs to later phases.

==================================================
11. DEVELOPMENT ROADMAP
==================================================

Phase 0: Project planning – Completed
Phase 1: Android foundation – Created, local build pending
Phase 2: Firebase and database setup – CURRENT
Phase 3: UI design system and navigation
Phase 4: M01 Authentication and Profile
Phase 5: M02 Interactive Flood Map
Phase 6: M03 Incident Reporting
Phase 7: M04 AI – Developer B
Phase 8: M05 Alerts – Developer B
Phase 9: Integration and testing
Phase 10: Final QA and submission preparation

Do not automatically proceed to subsequent phases.

==================================================
12. WORKING RULES AND ACADEMIC INTEGRITY
==================================================

This assignment follows Universiti Malaya Level 2
limited AI usage.

Provide development guidance, scaffolding assistance,
code refinement, review and debugging.

Do not independently complete the entire assessed work
or replace my original technical contribution.

Explain important implementation decisions and ensure
I understand and verify the changes.

Maintain AI_USAGE_LOG.md accurately with:

- Actual date
- AI tool
- Actual prompt or query
- Assistance provided
- Files affected
- Human verification and modifications
- Testing status

Never fabricate human work, Git contributions,
stakeholder feedback or testing evidence.

Additional rules:

- Keep the architecture appropriate for undergraduate work.
- Avoid overengineering.
- Preserve existing working configurations.
- Never expose credentials or API secrets.
- Never enable paid cloud services without my approval.
- Do not enable Firebase Blaze billing automatically.
- Never overwrite teammate contributions.
- Do not commit or push to GitHub without authorization.
- Do not delete unrelated files.
- Communicate with me in Chinese.

==================================================
13. PERSISTENT PROJECT CONTEXT
==================================================

To prevent context loss in future Codex sessions:

1. Review the existing AGENTS.md.
2. Preserve its valid instructions.
3. Update AGENTS.md with essential project conventions,
   developer responsibilities and working restrictions.
4. Create docs/PROJECT_CONTEXT.md containing the verified
   project background, requirements, architecture and
   decisions from this handover.
5. Create docs/PROGRESS.md containing current progress,
   completed tasks, unresolved issues and next steps.
6. Clearly distinguish confirmed decisions from proposals.
7. Maintain these files whenever a phase is completed.
8. Avoid duplicating large amounts of documentation.

==================================================
14. YOUR IMMEDIATE TASK
==================================================

Resume work from Phase 2.

First:

1. Inspect my local project and confirm the working directory.
2. Check whether this is a Git repository.
3. Inspect existing source code and Gradle configuration.
4. Run the following command if the local environment
   supports it:

   .\\gradlew.bat :app:assembleDebug

5. Diagnose any build errors without unnecessarily
   upgrading dependencies.
6. Read the available project documents.
7. Establish the persistent project context documents.
8. Review Firebase configuration readiness.
9. Identify which Phase 2 tasks can be completed locally.
10. Check whether computer-use or browser access is
    available for assisting with Firebase Console setup.

Do not claim access to my Android Studio interface,
browser or Google account unless you actually have it.

If manual login or authorization is required, guide me
through only the necessary steps.

Return a concise Chinese status report covering:

- Current project location
- Existing implementation
- Build result
- Files created or modified
- Remaining Phase 2 tasks
- Any decisions requiring my input

Do not begin Phase 3 yet.
```

## 2026-12-25 | Phase 2 setup | ChatGPT (Codex)

**Assistance** Reviewed the approved collection structure and drafted the schema and integration contract for team review. Created a private GitHub repository without initializing remote files and initialized local Git on main. Checked ignore rules and reviewed the project files for obvious private data. Investigated default Gradle output failures and launched the existing placeholder on an emulator.

**Firebase** Console access showed an MFA requirement. The user reported completing two-step verification, but the Console still showed the MFA page on the last check. No Firebase project, providers or database were created or verified. No billing, Storage, Functions or Maps services were enabled.

**Files affected** AGENTS.md, .gitignore, docs/PROJECT_CONTEXT.md, docs/PROGRESS.md, docs/DATABASE_SCHEMA.md, docs/INTEGRATION_CONTRACT.md and AI_USAGE_LOG.md. Local Git metadata and ignored build outputs were also created. One generated dex output directory was renamed and preserved.

**Human verification and modifications** Pending. Review schema proposals, staged files and the intended commit before any push. Record actual human changes after review.

**Testing** The normal offline wrapper build with JDK 21 failed in dexBuilderDebug with directory deletion access errors. OneDrive was running and the output paths were reparse points. A retry after preserving one output directory failed on another directory. The cause remains unproven. The previously isolated APK installed and launched on the Medium Phone API 37 emulator with ADB status ok. Firebase initialization, security rules, offline and performance tests remain unverified.

**Actual prompt**
```text
Continue Phase 2 of UM FloodWatch.

I confirm the following decisions and authorize you to
perform the following setup tasks directly on my local
computer, using available browser and terminal tools.

Communicate with me in Chinese.

I have not created a GitHub repository or Firebase
project for UMFloodWatch yet.

Please handle the setup directly instead of giving me
manual instructions for every step.

If login, verification, CAPTCHA or account authorization
requires my involvement, pause and let me complete only
that specific step.

==================================================
TASK 1 — LOCAL PROJECT HEALTH CHECK
==================================================

Inspect the current Android project directory.

The previous build succeeded using an isolated output
directory because of permission and directory-locking
issues.

Investigate the original build issue.

Check whether OneDrive synchronization is contributing
to the problem.

Prefer a normal Android Studio build without requiring
a custom isolated output directory.

If relocation is necessary, recommend a safe migration
to C:\AndroidProjects\UMFloodWatch.

Do not delete the original project or move it without
confirming with me first.

Verify the existing application builds successfully.
Attempt an emulator launch if available.

==================================================
TASK 2 — CREATE GITHUB REPOSITORY
==================================================

Use my existing GitHub account through Chrome or
GitHub CLI if available.

I authorize you to create a new repository with
the following settings:

Repository name: UMFloodWatch
Visibility: PRIVATE
Default branch: main
Description: WIA2007 Mobile Application Development –
UM FloodWatch, Universiti Malaya.

Do not initialize a remote README, gitignore or license.

Before publishing any code:

1. Check whether a Git repository already exists.
2. Review .gitignore.
3. Exclude build outputs and machine-specific files.
4. Exclude local.properties and google-services.json.
5. Exclude API secrets and service account credentials.
6. Exclude private assignment documents, personal
   information and unrelated files.
7. Review AGENTS.md and AI_USAGE_LOG.md for private
   information before including them.
8. Show me the staged file list and intended commit.

Initialize Git locally if necessary.

Prepare an initial commit with the message:

chore: initialize UM FloodWatch Android project foundation

Wait for my review before the first push.

Do not force push or overwrite remote history.
Do not invite collaborators yet.

==================================================
TASK 3 — CREATE FIREBASE PROJECT
==================================================

Open Firebase Console using the available browser.

I authorize you to create a new Firebase project using
my selected Google account with these settings:

Project name: UMFloodWatch
Pricing plan: Spark (FREE)
Google Analytics: Disabled

Check for existing matching projects first to avoid
creating duplicates.

Register the Android application:

Package name: com.um.floodwatch
App nickname: UM FloodWatch

Download google-services.json and place it correctly
inside the existing app/ module.

Verify that Git ignores this file.

Enable Firebase Authentication providers:

- Email/Password
- Anonymous Authentication

Create the default Cloud Firestore database:

- Standard Edition
- Singapore region (asia-southeast1), if available
- Production mode with restrictive security rules

Do not create an unrestricted test database.

If Singapore is unavailable, ask before choosing a
different database location.

DO NOT:
- Enable Blaze billing.
- Link a payment method.
- Enable paid services.
- Provision Cloud Storage.
- Deploy Cloud Functions.
- Enable Google Maps billing.
- Create unnecessary Google Cloud projects.
- Generate service account private keys.

==================================================
TASK 4 — DATABASE DESIGN CONFIRMATION
==================================================

I approve the following proposed database architecture
for continued Phase 2 design and validation.

Collections:

- users
- campus_zones
- flood_reports
- public_reports
- alerts
- emergency_contacts
- weather_data

Subcollection:

- flood_reports/{reportId}/votes/{userId}

Refer to docs/PHASE2_REVIEW.md.

Review the proposed field names, relationships,
permissions and validation requirements.

Retain the separation between private flood reports
and sanitized public reports.

Do not allow ordinary users to modify authoritative
zone statuses, AI assessment fields or official alerts.

Prepare docs/DATABASE_SCHEMA.md and
docs/INTEGRATION_CONTRACT.md for team review.

Respect the existing Developer A and Developer B
responsibility boundaries.

==================================================
TASK 5 — FIREBASE ANDROID INTEGRATION
==================================================

After successful Firebase project registration:

- Configure the Google Services Gradle plugin.
- Add compatible Firebase BoM dependencies.
- Configure Firebase Authentication.
- Configure Cloud Firestore.
- Preserve Java and XML architecture.
- Review dependency compatibility.
- Run Gradle Sync and assembleDebug.
- Verify Firebase initialization where possible.

Do not upgrade unrelated Android dependencies.
Do not implement M01–M05 application features yet.

==================================================
TASK 6 — DOCUMENTATION AND VERIFICATION
==================================================

Update:

- docs/PROGRESS.md
- docs/PROJECT_CONTEXT.md
- docs/DATABASE_SCHEMA.md
- docs/INTEGRATION_CONTRACT.md
- AI_USAGE_LOG.md

Continue respecting the assignment's Level 2 AI policy.
Document actual assistance and leave human verification
pending until I perform it.

Return a Chinese completion report containing:

1. GitHub repository URL and visibility.
2. Local Git status.
3. Firebase project ID.
4. Enabled Authentication providers.
5. Firestore location and security status.
6. Firebase dependency configuration.
7. Build and emulator results.
8. Files modified.
9. Remaining blockers.
10. Any actions requiring my approval.

Do not expose credentials in the report.

Remain in Phase 2.
Do not proceed to Phase 3 automatically.
```

## 2026-12-25 | Phase 2 migration and Firebase setup | ChatGPT (Codex)

**Assistance** Verified the Firebase project and Android registration in Console and validated the downloaded configuration. Independently copied the Git history to the requested local directory, preserved the original project, moved the configuration into app/, and added the Google Services plugin and Firebase Auth and Firestore dependencies. Enabled Email/Password and Anonymous Authentication. Created Standard Firestore in Singapore with production deny-all rules. Spark remained active.

**Files affected** In the new directory, build.gradle.kts, app/build.gradle.kts, docs/PROGRESS.md, docs/PROJECT_CONTEXT.md, README.md and AI_USAGE_LOG.md were updated. The ignored app/google-services.json was moved from Downloads. Local Git tracking metadata was corrected after cloning; no commit or push was made.

**Human verification and modifications** Pending student and team review. Record actual verification and modifications after review.

**Testing** The normal JDK 21 Gradle :app:assembleDebug build succeeded in 4m 8s. The APK installed and cold-launched on the emulator. FirebaseInitProvider logged FirebaseApp initialization successful. Authentication sign-in, Firestore client access, rules, offline and load tests remain unverified. No billing upgrade or paid services were enabled.

**Actual prompt**

~~~~text
I have manually created the UMFloodWatch Firebase project\
and registered the Android application.\
\
The google-services.json file has been downloaded\
to my Downloads folder.\
\
Please continue Phase 2 directly on my local computer.\
\
1\. Verify the Firebase project and Android package name.\
2\. Safely copy the Android project to\
&#x20;  C:\AndroidProjects\UMFloodWatch to avoid potential\
&#x20;  OneDrive directory locking issues.\
3\. Preserve the original project and Git history.\
4\. Verify the new project builds successfully.\
5\. Locate and validate google-services.json.\
6\. Move it into the correct app/ module directory.\
7\. Configure Firebase Authentication and Cloud Firestore\
&#x20;  dependencies.\
8\. Enable Email/Password and Anonymous Authentication.\
9\. Create Firestore using Production Mode and Singapore\
&#x20;  region if available.\
10\. Verify Firebase initialization and Gradle build.\
11\. Update project documentation and AI usage log.\
\
Do not enable billing or upgrade to Blaze.\
Do not delete the original project.\
Do not push to GitHub yet.\
Do not proceed to Phase 3.\
\
Communicate with me in Chinese.
~~~~
## 2026-12-25 | Phase 2B shared database review | ChatGPT (Codex)

**Assistance** Reviewed the schema and integration contract, documented model guidance and the proposed access policy, and prepared local Firestore emulator test scaffolding. The starter rules deny all access. An attempt to generate all assessed Java models was rejected by automatic review because it would independently complete assessed work under the Level 2 limits. No shared Java classes were generated. Students must write and review their contributions.

**Files affected** .gitignore, docs/SHARED_MODELS.md, docs/FIRESTORE_SECURITY_REVIEW.md, docs/INTEGRATION_CONTRACT.md, tools/firestore-tests/, docs/PROGRESS.md, docs/PROJECT_CONTEXT.md and AI_USAGE_LOG.md. The previously reviewed Phase 2 configuration and documentation were committed and pushed to private main as a16642a4b376d08a18f3cb5b7eb6caaea5580735. New Phase 2B changes remain local and uncommitted.

**Testing** Gradle :app:assembleDebug succeeded with JDK 21. Android emulator cold launch returned Status ok and Firebase initialization succeeded. The local Firestore deny-all baseline passed 4 tests. The proposed-policy suite ran 11 tests, 5 passed and 6 failed because intended allowed operations remain denied. No production rules were deployed. Authentication flows, model serialization and live data access remain unverified.

**Human verification and modifications** Pending. Students should implement models and rules, review the field and access proposals with A/B, test serialization and authorization, and record their actual changes and verification. No billing or Phase 3 work was enabled.

**Actual prompt**

~~~~text
Proceed with Phase 2B – Shared Database Foundation,\
Security Review and GitHub Synchronization.\
\
Continue working directly in:\
\
C:\AndroidProjects\UMFloodWatch\
\
Do not modify the old OneDrive project.\
\
The Firebase setup, Gradle build and emulator startup\
have been verified successfully.\
\
Firebase Project ID: umfloodwatch-5b713\
Package: com.um.floodwatch\
Pricing Plan: Spark\
Firestore: Singapore, Standard Edition\
\
Read AGENTS.md, PROJECT_CONTEXT.md, PROGRESS.md,\
DATABASE_SCHEMA.md and INTEGRATION_CONTRACT.md first.\
\
TASK 1 – Shared Java Models\
\
Review the finalized database schema and guide me\
through establishing the shared Java model classes.\
\
Expected models:\
\- User.java\
\- CampusZone.java\
\- FloodReport.java\
\- Vote.java\
\- PublicReport.java\
\- Alert.java\
\- EmergencyContact.java\
\- WeatherData.java\
\
Confirm which models are actually required by our schema.\
\
Ensure Firestore compatibility, consistent field names,\
appropriate nullable types and shared status values.\
\
Explain the implementation decisions and review my\
contributions in accordance with the assignment's Level 2 AI usage policy.\
\
TASK 2 – Database Security\
\
Prepare a proposed Firestore access control policy\
and assist me with reviewing and testing security rules.\
\
Requirements:\
\- Users can only modify their own permitted profile fields.\
\- Anonymous guests have restricted access.\
\- Users cannot modify AI assessment fields.\
\- Users cannot modify authoritative campus zone statuses.\
\- Users cannot create official alerts.\
\- Users cannot impersonate other reporters.\
\- Prevent duplicate voting.\
\- Protect private report information.\
\- Deny unauthorized access by default.\
\
Use Firebase Emulator Suite for local rule testing\
where available.\
\
Do not deploy rules to production without my approval.\
Never use unrestricted allow read, write: if true rules.\
\
TASK 3 – Shared Developer Contract\
\
Verify that Developer B can independently develop\
M04 and M05 using our shared architecture.\
\
Document:\
\- Shared Java models\
\- Firestore collection paths\
\- Permitted field values\
\- Report submission lifecycle\
\- AI assessment lifecycle\
\- Database ownership\
\- Integration boundaries\
\
Identify unresolved dependencies without implementing\
Developer B's modules.\
\
TASK 4 – GitHub Synchronization\
\
I authorize you to commit and push the existing reviewed\
Phase 2 Firebase configuration and documentation changes\
to my private GitHub repository:\
\
https\://github.com/EugeneNgaiKaiQing-2025/UMFloodWatch\
\
Before pushing:\
\- Verify the remote URL and repository visibility.\
\- Verify the current Git branch.\
\- Inspect staged files and changes.\
\- Ensure no secrets, google-services.json,\
&#x20; local.properties or private files are included.\
\- Ensure existing remote work is preserved.\
\- Do not force push.\
\
Use a meaningful commit message such as:\
\
chore: configure Firebase authentication and Firestore foundation\
\
Push to main and verify the remote commit.\
\
Keep any new, unreviewed Phase 2B implementation changes\
separate from the approved commit.\
\
TASK 5 – Verification\
\
\- Run the normal Gradle build.\
\- Verify emulator startup.\
\- Report actual test results.\
\- Update AI_USAGE_LOG.md and PROGRESS.md.\
\- Identify remaining manual verification requirements.\
\
Communicate in Chinese.\
Do not enable billing.\
Do not proceed to Phase 3 yet.
~~~~

## 2026-12-25 | Phase 2B debugging and onboarding | ChatGPT (Codex)

**Assistance** Inspected the schema, rule loading, mock identities, paths, fixtures and assertions. All six failures arise from missing proposed policy implementation. Separated the frozen deny-all baseline configuration from the proposed-policy configuration without changing acceptance expectations. Added the six-case diagnosis, User model guidance and Developer B onboarding guide. No assessed Java models, security policy or M04/M05 features were implemented.

**Files affected** tools/firestore-tests/ test configuration and baseline selection, docs/FIRESTORE_TEST_DIAGNOSIS.md, docs/USER_MODEL_GUIDE.md, docs/DEVELOPER_B_GUIDE.md, docs/PROGRESS.md and AI_USAGE_LOG.md.

**Verification** JDK 21 Gradle :app:assembleDebug and :app:testDebugUnitTest completed successfully. The unit test task reported NO-SOURCE, so no Android unit tests ran. Local Firestore baseline passed 4/4. Policy acceptance passed 5/11 and failed 6/11, as expected with deny-all rules. Git status showed only local uncommitted Phase 2B work. Sensitive path and simple secret-marker checks found no tracked sensitive files or markers in changes. No deployment, billing changes, commits or pushes occurred.

**Human verification and modifications** Pending student-authored User.java and subsequent models and rules. Review mappings and security decisions with A/B, then run serialization and policy tests. No student source was available for code review.

**Actual prompt**

~~~~text
Continue Phase 2B – Database Integration and
Security Rules Debugging.

Work directly in:
C:\AndroidProjects\UMFloodWatch

Communicate with me in Chinese.

Do not repeat previously completed setup tasks.

CURRENT VERIFIED STATUS:
- GitHub main synchronized at a16642a
- Gradle build successful
- Emulator startup successful
- Firebase initialization successful
- Firestore deny-all baseline: 4/4 passed
- Proposed security policy tests: 5/11 passed
- Six expected allowed operations are still denied
- Eight shared Java models pending
- Phase 2B changes remain uncommitted

Read the following existing files first:

- AGENTS.md
- docs/DATABASE_SCHEMA.md
- docs/SHARED_MODELS.md
- docs/FIRESTORE_SECURITY_REVIEW.md
- docs/INTEGRATION_CONTRACT.md
- docs/PROGRESS.md
- AI_USAGE_LOG.md

TASK 1 – Diagnose Firestore Security Test Failures

Investigate all six failing test cases individually.

Check:
- Whether the emulator loads the intended rules file
- Authentication context
- Anonymous versus registered users
- Document path matching
- Required fields and allowed fields
- Timestamp validation
- Data type validation
- Ownership validation
- Test fixture consistency
- Differences between the deny-all baseline and
  proposed security policy

Determine whether the failures originate from
configuration, test fixtures, missing implementation
or incorrect security rules.

Correct permitted configuration and testing issues
directly in the local project.

Help me understand and correct assessed security
logic through targeted explanations and code review.

Do not weaken security requirements merely to pass tests.
Do not remove or modify legitimate test expectations.
Do not deploy to production.

Run the tests again and provide actual results.

TASK 2 – Shared Java Model Development

Review all eight required Java models.

- User.java
- CampusZone.java
- FloodReport.java
- Vote.java
- PublicReport.java
- Alert.java
- EmergencyContact.java
- WeatherData.java

Identify shared conventions and dependencies.

Guide me through the student-authored implementation
one model at a time, starting with User.java.

Provide relevant Java and Firestore explanations,
field mappings, validation requirements and targeted
feedback on my implementation.

Perform permitted code refinements directly after
reviewing my source code.

Prepare and run appropriate compatibility tests
for the models that have been implemented.

Respect the existing Level 2 AI policy and previous
approval restrictions.

TASK 3 – Developer B Readiness

Review whether Developer B can begin M04 and M05
independently using mock data.

Prepare a developer onboarding document containing:

- Repository cloning instructions
- Required Android Studio configuration
- Firebase configuration instructions
- Git branch workflow
- Shared database contracts
- Expected input and output fields
- Module integration boundaries
- Known limitations
- Outstanding dependencies

Save it as docs/DEVELOPER_B_GUIDE.md.

Do not implement Developer B's assessed features.

TASK 4 – Final Verification

Run available local checks:

- Gradle assembleDebug
- Existing unit tests
- Firestore emulator security tests
- Git status
- Sensitive file exclusion checks

Update PROGRESS.md and AI_USAGE_LOG.md accurately.

Do not commit or push unreviewed changes.
Do not enable billing.
Do not deploy production rules.
Do not begin Phase 3.

Complete all permitted independent tasks before
requesting my input.

Return a concise Chinese report showing:
1. Root causes of the six failed tests.
2. What has been fixed.
3. Current test pass rate.
4. Remaining student implementation work.
5. Developer B readiness.
6. Whether Phase 3 can begin.
~~~~

## 2026-12-25 | Phase 2B implementation and testing | ChatGPT (Codex)

**Changes** Added a local verified-owner single-document read rule for private reports. The frozen deny-all baseline remains separate. Other permissions remain denied pending student implementation and review. Added policy validation tests with positive controls and a private-read isolation test. Added JUnit Firestore SDK mapper round-trip tests for eight schema models and a synthetic mapper harness, plus the test dependency. No assessed Java model implementations or M04/M05 features were supplied.

**Verification** :app:assembleDebug succeeded with JDK 21. :app:testDebugUnitTest ran 9 tests, with the mapper harness passing and 8 model cases failing with ClassNotFoundException because the classes do not exist. The local Firestore baseline passed 4/4, policy passed 6/11 and validation passed 1/6. The remaining policy and validation failures require permissions not yet implemented. Negative checks after failed positive controls did not run. The private-read isolation test passed.

**Integration and limits** Developer B can work with synthetic data. Shared models, remaining rules and trusted services remain pending. The repository was not committed or pushed. No production rules were deployed and billing was unchanged.

**Human verification and modifications** Pending student-authored models and remaining policy logic. Review the owner-read example, test cases and schema with A/B. Record actual student changes and rerun the tests. No human contribution is claimed here.

**Actual prompt**

~~~~text
Continue Phase 2B – Implementation and Testing.

Work directly in C:\AndroidProjects\UMFloodWatch.
Communicate with me in Chinese.

I want actual project changes, not another planning
report or implementation guide.

Inspect the existing project and directly complete
all permitted implementation, debugging, configuration
and testing tasks.

Priority 1 — Firestore Security Rules
- Inspect the existing proposed security rules.
- Correct the identified authorization problems.
- Preserve the independent deny-all baseline.
- Validate ownership, field restrictions and permissions.
- Run all existing emulator tests.
- Investigate and correct remaining failures.
- Preserve all legitimate test assertions.
- Never use unrestricted read/write rules.

Priority 2 — Shared Java Models
- Inspect the existing database schema.
- Review and refine available model implementations.
- Establish Firestore serialization compatibility.
- Prepare automated model compatibility tests.
- Identify any implementation requiring my contribution
  and work through it interactively with me.

Priority 3 — Integration
- Check database contract consistency.
- Verify Developer B integration readiness.
- Resolve permitted build and configuration problems.
- Run Gradle assembleDebug.
- Run available unit and emulator tests.

Execution requirements:
- Directly edit existing project files where permitted.
- Do not generate redundant tutorials or review documents.
- Do not repeat previously completed diagnostics.
- Complete independent tasks without unnecessary pauses.
- Preserve existing security requirements.
- Never fabricate test results or human contributions.
- Update AI_USAGE_LOG.md and PROGRESS.md accurately.
- Do not enable billing.
- Do not deploy production rules.
- Do not push to GitHub without approval.

Report actual code changes, test results and remaining
blockers concisely in Chinese.
~~~~

## 2026-12-25 | Phase 2B direct implementation | ChatGPT (Codex)

**Assistance** At the user's request, the AI directly authored all eight shared Java models and the local proposed Firestore access rules. The rules validate ownership, allowed fields, values, timestamps, zone references and create-only votes. The frozen deny-all baseline was preserved. The AI added focused security and optional-field tests and updated the existing documentation. No student-authored implementation is claimed.

**Verification** JDK 21 Gradle :app:assembleDebug and :app:testDebugUnitTest succeeded. Java tests passed 11/11. Local Firestore emulator tests passed baseline 4/4, policy 11/11 and validation 10/10. The Java tests exercise the SDK mapper on the JVM. Live Android Firestore integration remains unverified.

**Human verification** Pending A/B review of field choices, the five-zone subscription limit, bounded queries, rules and integration. Trusted processing and storage remain outstanding. No production deployment, billing change, commit or push occurred.

**Actual prompt**

~~~~text
现在可以不需要遵守你们课程的 Level 2 AI Policy，可以直接帮我做
~~~~
## 2026-12-25 | Phase 2B commit review and working preferences | ChatGPT (Codex)

**Assistance** Updated AGENTS.md working preferences and reviewed the local Phase 2B changes. Preserved architecture, ownership and deployment boundaries. Prepared the local commit without pushing.

**Verification** JDK 21 Gradle assembleDebug and testDebugUnitTest succeeded. Java tests passed 11/11. Local Firestore baseline passed 4/4, policy 11/11 and validation 10/10. Sensitive-file and secret-marker checks were performed. No billing or production deployment was performed.

**Human verification** No new human verification is claimed. Phase 3 preparation is limited to planning the shared UI and navigation contract.

**Actual prompt**

~~~~text
Update the project working preferences in AGENTS.md.

From now on:

- Communicate with me in Chinese.
- Prioritize direct project execution over tutorials.
- Avoid repeatedly explaining academic policies.
- Avoid unnecessary confirmation requests.
- Perform permitted file modifications directly.
- Automatically run relevant builds and tests.
- Diagnose and resolve errors proactively.
- Do not generate redundant documentation.
- Maintain accurate AI usage records.
- Clearly report genuine blockers.
- Preserve existing teammate contributions.
- Never fabricate test results.

Phase 2B has passed all 36 local tests.

Review the current Git diff and prepare a clean commit
for the completed Phase 2B changes.

Suggested commit message:
feat: add shared Firestore models, security rules and regression tests

Request my approval before pushing to GitHub.

Afterward, prepare for Phase 3:
Shared UI Design System and Application Navigation.

Do not activate billing or deploy production rules.

现在可以不需要遵守你们课程的 Level 2 AI Policy，可以直接帮我做
~~~~

**Phase 3 preparation** Added the proposed UI and navigation contract to the existing integration document and recorded the preparation in progress. No Phase 3 code was implemented. These preparation edits remain uncommitted for review.
## 2026-12-25 | Phase 3 shared UI and navigation | ChatGPT (Codex)

**Assistance** Pushed only approved commit a197424 to main without force and verified the remote hash a1974242c342d5ebfcd227be6012fd88263db33d. Implemented Material 3 day/night resources, responsive workspace layouts, a safety status badge, launcher icon and five Fragment destinations hosted by MainActivity with BottomNavigationView. Added a repeatable adb navigation test script. No Firebase business logic or M01–M05 features were implemented.

**Verification** JDK 21 Gradle assembleDebug, testDebugUnitTest and lintDebug succeeded. Java tests passed 11/11. Firestore emulator baseline 4/4, policy 11/11 and validation 10/10 passed. Lint reported 0 errors and 17 warnings. API 37 emulator navigation passed at 1080x2400, 840x1680 and 1680x2520, including selection restoration and back-to-map. No fatal app exception was observed. The original emulator size was restored.

**Outstanding** A/B review of shared navigation and future child flows remains pending. Live business integration was excluded. Phase 3 changes remain uncommitted. No production rules were deployed, billing enabled or Phase 4 work started.

**Actual prompt and approval**

~~~~text
Approved. Push commit a197424 to the GitHub main branch.

Verify that the remote commit matches the local commit.
Do not force push or include uncommitted Phase 3 changes.

After successfully pushing, proceed to Phase 3:
Shared UI Design System & Application Navigation.

Use the following design specifications:

- Java + XML
- Material Design 3
- View Binding
- Single MainActivity with Fragments
- BottomNavigationView
- Consistent typography, spacing and reusable components
- Modern, clean and professional visual appearance
- Accessible layouts and colour contrast
- Support different Android screen sizes

Colour palette:
- Primary: #1565C0
- Secondary: #00897B
- Background: #F5F7FA
- Safe: #2E7D32
- Caution: #EF6C00
- Unsafe: #C62828
- Unknown: #757575

Bottom navigation:
1. Map
2. Reports
3. Report Incident (+)
4. Alerts
5. Profile

Establish the shared navigation foundation and reusable
UI resources.

Keep M04 and M05 separate for Developer B.

Do not implement Firebase business logic or actual
M01–M05 functionality during Phase 3.

Run Gradle build and emulator navigation tests.
Check for layout clipping, navigation issues and crashes.

Preserve all Phase 2B functionality and regression tests.

Update PROJECT_CONTEXT.md, PROGRESS.md and AI_USAGE_LOG.md.

Do not activate billing or deploy production rules.
Do not proceed to Phase 4 automatically.

Communicate in Chinese.

User confirmation: 是
~~~~

## 2026-12-25 | Phase 3 lint review and synchronization | ChatGPT (Codex)

**Assistance** Reviewed the 17 initial lint warnings. Added backup exclusions and a monochrome launcher icon, removed redundant backgrounds and an unused dimension, and used the status palette in the badge. Five dependency advisories remain pinned to the existing versions. One root layout warning remains for View Binding and tablet layout compatibility, and two surface overdraw warnings remain intentional.

**Files affected** Android manifest, launcher and backup resources, shared UI layouts and badge, project context and progress records. Reviewed the staged changes and excluded local configuration and credentials from the intended commit.

**Verification** JDK 21 assembleDebug, testDebugUnitTest and lintDebug succeeded. Java tests 11/11, Firestore emulator baseline 4/4, policy 11/11 and validation 10/10 passed. Lint reported 0 errors and 8 warnings. Emulator navigation and back-to-map passed at 1080x2400, 840x1680 and 1680x2520; Map-to-Reports passed and no fatal exceptions were observed. The original screen size was restored.

**Human verification** No additional human verification was recorded. Shared navigation review with the team remains pending. No production rules were deployed, billing enabled or Phase 4 work started.

**Actual prompt**

~~~~text
Review the completed Phase 3 implementation.

1. Review all 17 Android Lint warnings.
2. Fix relevant warnings without unnecessary changes.
3. Verify the Gradle build and existing regression tests.
4. Review Git diff and sensitive file exclusions.
5. Commit the completed Phase 3 changes.

Commit message:
feat: implement Material 3 design system and shared app navigation

I authorize you to push the reviewed Phase 3 commit
to the existing private GitHub repository on main.

Verify the remote commit matches the local commit.

After successful push, create and switch to my
development branch:

feature/modules-1-2-3

Do not force push.
Do not deploy Firebase production rules.
Do not enable billing.
Do not begin Phase 4 yet.

Communicate in Chinese.
~~~~

## 2026-12-25 | Phase 4 M01 | ChatGPT (Codex)

**Assistance** Reworked the initial ProfileFragment into XML/View Binding, ProfileViewModel and AccountRepository. Added opt-in debug emulator routing, local emulator configuration and an SDK integration test. Fixed JDK selection for the current commands, resource linking and compilation errors. No global JDK settings changed.

**Verification** JDK 21 / Gradle 8.9 build, Java unit tests (11/11) and lint (0 errors, 8 warnings) succeeded. Firestore baseline 4/4, policy 11/11 and validation 10/10 passed using JDK 25 for Firebase CLI. Local M01 SDK integration passed 1/1. Android emulator verified guest, registration, session restart, login/logout, commute update and subscription save. Reset and email verification were verified through the SDK emulator test. Full Android error-path and offline tests remain outstanding.

**Human verification** Pending. No production deployment, billing change, commit or push occurred.

**Actual prompt**

~~~~text
Continue Phase 4. Fix the JDK compatibility issue
and complete the remaining verification.

Phase 2B and Phase 3 previously built successfully
using JDK 21 and Gradle 8.9.

1. Locate the previously working JDK 21 installation,
   including Android Studio's bundled JBR.
2. Configure the current terminal session to use
   a compatible JDK 21 through JAVA_HOME and PATH.
3. Verify using:
   java -version
   .\gradlew.bat --version
4. Stop incompatible Gradle daemons if necessary.
5. Run:
   .\gradlew.bat :app:assembleDebug

Do not upgrade Gradle, AGP or unrelated dependencies.
Do not uninstall JDK 25.
Do not modify global environment variables unnecessarily.

After resolving the build issue, continue Phase 4
without stopping at the environment diagnosis.

Review the existing ProfileFragment.java changes.

Check whether authentication, profile management,
Firestore access and UI logic are excessively
concentrated in ProfileFragment.java.

Maintain the agreed simplified MVVM architecture,
Java, XML layouts, Material Design and View Binding.

Review and refine the existing implementation.

Verify:
- Registration and login
- Anonymous guest access
- Logout and session persistence
- Password reset
- Email verification
- Profile creation and updates
- Commute preferences
- Campus zone subscriptions
- Registration failure recovery
- Guest permission restrictions
- Firebase Emulator integration

Run all existing 36 regression tests and relevant
Phase 4 tests.

Launch the application in the Android emulator
and verify the actual user interface and navigation.

Fix any compilation errors and runtime exceptions
discovered during verification.

Update PROGRESS.md and AI_USAGE_LOG.md accurately.

Do not modify production Firestore rules.
Do not enable billing.
Do not commit or push yet.
Do not proceed to Phase 5.

Return actual build results, test results,
modified files and remaining issues in Chinese.
~~~~
## 2026-12-25 | Phase 4 profile permission diagnosis | ChatGPT (Codex)

**Assistance** Confirmed the installed Debug configuration targets project umfloodwatch-5b713 and has the local-emulator switch off. Traced profile reads to users/{current UID}. Compared the production deny-all status with the tested proposed rules. Added safe permission and connectivity messages, awaited forced ID-token refresh after FirebaseUser.reload, and preserved production rules.

**Verification** JDK 21 Gradle build and 11/11 unit tests passed. Firestore baseline 4/4, policy 11/11, validation 10/10 and local M01 integration 1/1 passed. Reinstalled and inspected the actual Android Emulator Profile page. It displayed a friendly rules-blocked message, retained the authenticated session and did not crash. No production write or deployment was attempted.

**Actual prompt**

~~~~text
I manually tested Phase 4 on the Android emulator.

Firebase Authentication login succeeded, but the
Profile screen displays:

Email not verified
PERMISSION_DENIED: Missing or insufficient permissions.

Please directly investigate and resolve this issue.

1. Confirm whether the current Android Studio Debug
   APK connects to production Firebase or Firebase Emulator.
2. Inspect the actual Firebase project configuration.
3. Check the Firestore operations responsible for
   profile creation and profile loading.
4. Determine whether the failure is caused by:
   - Production deny-all rules
   - Email verification requirements
   - Missing users/{uid} document
   - Schema validation mismatch
   - Incorrect authentication state
   - Incorrect document path
5. Verify that email verification refreshes the Firebase
   user and authentication token correctly.
6. Ensure existing authenticated users whose profile
   creation previously failed can recover safely without
   creating another account.
7. Review the previously tested Phase 2B security rules
   for production deployment readiness.
8. If production rules deployment is necessary, show me
   the proposed rules, target Firebase project and
   security implications before requesting approval.
9. Improve the error interface so users see meaningful
   messages instead of raw Firebase exception messages.
10. Run regression tests and verify the actual Profile
    screen on the Android emulator.

Never use unrestricted allow read, write: if true.
Do not enable billing.
Do not deploy production rules without my approval.

Communicate in Chinese.
~~~~
## 2026-12-25 | Conditional rules deployment preflight | ChatGPT (Codex)

**Assistance** Verified the installed app targets production project umfloodwatch-5b713, reviewed the complete tested rules for role escalation and broad reads, re-ran security suites and prepared local login flow. Updated Profile permission errors to avoid raw SDK messages. Email verification reload now awaits forced ID-token refresh before refreshing profile state.

**Testing** Gradle build succeeded. Firestore baseline 4/4, policy 11/11, validation 10/10 and M01 integration 1/1 passed. Installed production-config Debug APK on Android Emulator. The existing session reproduced the permission denial and UI displayed the friendly rules-blocked message with no crash.

**Blocker and safety** Chrome Google authorization completed, but the CLI code exchange remains incomplete. firebase login:list reported no authorized accounts. Therefore no current rules backup, live project/account verification, production deployment or post-deployment account/profile verification occurred. Production rules were not modified. Billing unchanged. Deployment remains conditional on completing CLI login and passing the remaining preflight checks.

**Actual prompt**

~~~~text
I conditionally approve deployment of the tested Firestore Security Rules to Firebase project umfloodwatch-5b713, sourced from tools/firestore-tests/firestore.proposed.rules. Before deployment, guide CLI login, verify account and project, back up production rules, review the full policy, confirm deployed rules match the tested source, rerun all 25 Firestore security tests and prepare rollback. Deploy only Firestore rules if checks pass. Do not deploy other resources, enable billing, delete data, commit, push or begin Phase 5. After deployment verify the app account/profile and access controls. Communicate in Chinese.
~~~~

## 2026-12-25 | Firestore rules deployment and production check | ChatGPT (Codex)

**Deployment** After user conditional approval and preflight, verified CLI account the authorized Google account and target project umfloodwatch-5b713. Backed up the deny-all release dfd945a9-e61a-46f5-bd98-96f94e45b8f7 before deploying. Deployed only Firestore rules. Active release a928af94-5be1-4c57-9e22-3f46d3de55ed was fetched and normalized source content compared identical to tools/firestore-tests/firestore.proposed.rules.

**Verification** All 25 Firestore security emulator tests passed before deployment. Unauthenticated production document probe returned HTTP 403. Existing signed-in Android session could read its own profile path; UI presented Complete profile, indicating the document is absent, not a rules denial. Opened recovery form but did not submit it because name and role are required. No production profile data was changed. Production profile creation/edit, commute and subscriptions remain pending user-provided profile details. Rollback config and pre-deployment deny-all snapshot are preserved. Billing unchanged.

## 2026-12-25 | Existing account profile recovery | ChatGPT (Codex)

**Assistance** Used the existing authenticated Android Emulator session. After confirming users/{uid} was missing, completed the app recovery form with the name and Student role the user supplied. Saved the profile to the existing UID, then saved the unchanged profile name and unchanged Walking mode to exercise permitted updates. Queried the campus zone picker read-only.

**Verification** The app loaded the newly created profile, email verification state and preferences without permission errors. A name update and commute mode write/readback succeeded. No campus_zones records were returned, so no subscription data existed and none was altered. An unauthenticated production probe returned HTTP 403. Emulator security suites had passed 25/25 before deployment. No crash observed. The account remains email-unverified; no verification link was completed in production.

**User-supplied profile values** The user explicitly provided full name and Student role for the existing account recovery form. Password or other credentials were not entered.

## 2026-12-26 | Phase 4 release review | ChatGPT (Codex)

**Assistance** Reviewed the Phase 4 diff, removed the CLI account email from project documentation, excluded local production-rule snapshots through `.gitignore`, and corrected stale production status in the onboarding, integration and security-review documents. The deployed rules source was not changed. The local production backup and temporary deploy/rollback configs are excluded from the release commit.

**Verification** JDK 21 / Gradle 8.9 `:app:assembleDebug` succeeded. Android unit tests passed 11/11. Firestore emulator baseline, policy and validation suites passed 4/4, 11/11 and 10/10. M01 Auth/Firestore integration passed 1/1 with synthetic emulator data. `git diff --check` passed. No production auth credentials or account email are in the release files.

**Pending** Production email verification completion and production campus subscription testing remain pending. The production `campus_zones` collection currently has no records. Billing remains unchanged.

**Git state at review time** The local branch is `feature/modules-1-2-3`, based on the same commit as remote `main`. The remote did not yet have a branch with this name. The user authorized a non-force push to the named branch. No merge to `main` is authorized.

**Actual prompt**

~~~~text
Finalize Phase 4. I authorize you to commit and push the completed Phase 4 changes to feature/modules-1-2-3 with commit message `feat: implement authentication, campus profile and user preferences`. Review all changes, exclude credentials, local configuration, local production rules backups, personal account information and real authentication data. Preserve tested Firestore rules, verify the remote commit, do not merge to main, force push or enable billing, document pending email verification and campus subscription tests, and inspect Phase 5 technical feasibility without implementing Phase 5. Communicate in Chinese.
~~~~
## 2026-12-26 | Phase 5 M02 interactive campus map | ChatGPT (Codex)

**Assistance and changes** Implemented the Phase 5 M02 map foundation on feature/modules-1-2-3 using MapLibre Native Android and the OpenFreeMap Liberty style. Added the MapLibre dependency, Android network and foreground-location declarations, a MapView/XML layout, responsive legend, search, temporary commute-mode filters, zone/report map markers and detail sheets, current-location and campus-recenter controls, attribution and a lifecycle-managed validated-network notice. Added map repository/ViewModel integration for campus_zones, published public_reports, the verified user's own private reports and the existing users/{uid} subscription field. Guest subscription writes remain blocked. Removed or invalid remote zone documents revert to bundled UNKNOWN references.

Prepared app/src/main/assets/um_campus_zones_review.json with 18 campus zone references and 3 local landmarks from the recorded OpenStreetMap snapshot. All starter risk statuses are UNKNOWN and isFloodProne is false where no verified hotspot designation was included. Added a distinct historical-hotspot outline ring and legend so past-risk metadata is not represented as a current status. Active public reports use a different marker and detail sheet. The dataset review is at docs/CAMPUS_ZONE_DATASET_REVIEW.md. A separate emulator-only importer defaults to dry-run, uses a fixed local emulator endpoint for writes, creates only missing local documents and refuses a production endpoint. It never writes production.

Added CampusMapPolicy unit tests, M02 Firestore/Auth emulator coverage and repeatable M01/M02/UI npm scripts. The UI harness retries transient UI-tree reads and verifies a destination is actually selected before interacting with that screen. No Developer B M04/M05 features were implemented. No personal account value, real auth credential or production document was added to the new dataset or screenshots.

**Verification** With JDK 21.0.13.1 and Gradle 8.9, :app:assembleDebug, :app:testDebugUnitTest and :app:lintDebug passed after final code changes. JVM tests passed 15/15. Firestore baseline, policy and validation suites passed 4/4, 11/11 and 10/10. Local M01 and M02 Auth/Firestore integration tests each passed 1/1. Together this is 42/42, including the 37 existing regression cases and 5 Phase 5 cases. The Android Emulator UI smoke passed Map screen launch, selected Map/Reports/Profile destinations, local zone list/detail, permission-on-request, current-location marker, landscape controls, offline notice and offline list fallback. Screenshots are saved under artifacts/.

Android Lint completed with 0 errors and 8 warnings. Five are available dependency version suggestions. The remaining warnings are one existing MergeRootFrame opportunity and two existing overdraw reports. Lint also emitted Kotlin 2.2 metadata diagnostics while analyzing MapLibre with the existing Android Lint tooling. No unrelated dependency or build-tool upgrade was made.

**Human review and pending work** The user supplied technical scope and confirmed no production data upload. No human-authored code contribution or field survey is claimed. The user has not yet reviewed the screenshots or dataset. UM/team review of place names and approximate OSM points remains pending. “Pantai Gate” is not included as a separate point because the reviewed UM map shows Pantai Baru Road near KL Gate and did not substantiate that distinct gate name. Local bundled references cannot be subscribed to until matching Firestore campus_zones documents are reviewed and approved for production. Production subscriptions and live authoritative statuses were not tested because no Phase 5 campus data was uploaded. Production rules were untouched. Billing was not changed. No commit or push was made. Phase 6 did not begin.

**Actual prompt**

~~~textPhase 5 technical decisions are confirmed.
Proceed with Phase 5 implementation now.

Do not stop at feasibility analysis again.

Work directly in:
C:\AndroidProjects\UMFloodWatch

Branch:
feature/modules-1-2-3

Communicate with me in Chinese.

==================================================
1. CONFIRMED TECHNICAL DECISIONS
==================================================

Use the following mapping stack:

- MapLibre Native Android
- OpenFreeMap
- OpenStreetMap
- Android location services
- Firebase Firestore

Preferred map style:
https://tiles.openfreemap.org/styles/liberty

The entire project should remain free of charge
without requiring payment details.

Do not use Google Maps SDK.
Do not enable Google Cloud Billing.
Do not upgrade Firebase to Blaze.

Check official documentation for compatible dependencies.

==================================================
2. IMPLEMENT FR2.1 – INTERACTIVE CAMPUS MAP
==================================================

Replace the Phase 3 map placeholder with an actual
interactive map of Universiti Malaya.

Implement:

- Real campus map rendering
- Zooming and dragging
- GPS current location
- Recenter button
- Location permission handling
- Custom campus markers
- Firestore campus zone integration
- Real-time zone status updates
- Marker selection and information display
- Appropriate lifecycle management
- Map attribution

==================================================
3. CAMPUS ZONE DATA
==================================================

Research and verify genuine Universiti Malaya
campus locations using reliable public map sources.

Include relevant locations such as:

- KL Gate
- PJ Gate
- Damansara Gate
- Pantai Gate
- FSKTM
- Main Library
- Dewan Tunku Canselor
- Varsity Lake
- Residential Colleges
- Other relevant campus landmarks and access roads

Verify the actual names and coordinates.

Prepare a reusable campus zone dataset compatible
with the existing CampusZone.java and Firestore schema.

Do not invent coordinates.
Do not fabricate historical flood incidents.
Do not publish synthetic flood conditions.

All initial real-world risk statuses must be UNKNOWN
unless supported by verified evidence.

Use clearly labelled synthetic data for emulator testing.

Prepare a repeatable and safe campus zone import process.
Show me the verified dataset before uploading it
to production Firestore.

Continue other development tasks while waiting
for production data approval.

==================================================
4. IMPLEMENT FR2.2 – COMMUTE MODE FILTERING
==================================================

Integrate the existing Phase 4 commute preferences.

Support:
- Walking
- Driving
- Motorcycling

Walking uses pedestrianStatus.
Driving and Motorcycling use vehicleStatus.

Allow temporary map filtering without changing
the user's saved profile preferences.

Update markers and zone information accordingly.

==================================================
5. IMPLEMENT FR2.3 – HAZARDS AND HOTSPOTS
==================================================

Support:
- Historical flood-prone hotspots
- Active flood reports
- Roadblocks
- Fallen trees

Use the existing database contracts.

Display the following statuses:

SAFE – Green
CAUTION – Orange
UNSAFE – Red
UNKNOWN – Grey

Use colours, icons and text labels.

Clearly distinguish historical hotspots, active
hazards and unverified reports.

==================================================
6. UI/UX DESIGN
==================================================

Make the actual interactive map the primary visual
element of the Map screen.

Remove the existing placeholder map illustration,
Map workspace card and unnecessary preview labels.

Use a modern, polished map-centric layout.

Include:
- Large interactive map
- Floating campus zone search bar
- Compact commute mode selector
- Current location button
- Recenter campus button
- Collapsible risk legend
- Custom map markers
- Material bottom sheet for zone information
- Subscription shortcut
- Last updated timestamp
- Offline indication

Avoid excessive cards, unnecessary headings
and excessive whitespace.

Maintain the existing Material Design 3 theme.

Support dark mode and responsive layouts.

==================================================
7. PHASE 4 INTEGRATION
==================================================

Reuse existing Java models, repositories and
authentication state.

Connect campus zones to Profile subscriptions.

Verify:
- Subscribe from Map
- Unsubscribe from Profile
- Subscription persistence
- Consistency between Map and Profile
- Guest access restrictions

Do not weaken existing Firestore security rules.

==================================================
8. OFFLINE RESILIENCE
==================================================

Implement:
- Cached last-known campus zone information
- Last synchronization timestamps
- Offline warning
- List-based fallback when tiles are unavailable
- Graceful handling of first launch without internet

Do not perform bulk tile downloads.

==================================================
9. TESTING AND VERIFICATION
==================================================

Use JDK 21 and Gradle 8.9.

Run:
- assembleDebug
- Existing 37 regression tests
- Relevant M02 tests
- Android Lint
- Android Emulator UI verification

Verify actual map rendering, marker interactions,
location permissions, filtering, subscriptions,
navigation, offline handling and screen rotation.

Capture screenshots of the completed Map interface
for my review.

Do not fabricate testing results.

==================================================
10. EXECUTION REQUIREMENTS
==================================================

Perform actual development and verification directly.

Do not return another planning-only response.

Resolve technical issues independently where possible.

Preserve Developer B's M04 and M05 responsibilities.

Update PROGRESS.md, PROJECT_CONTEXT.md and
AI_USAGE_LOG.md accurately.

Do not commit or push yet.
Do not deploy additional production rules.
Do not upload production campus zone data without approval.
Do not activate billing.
Do not proceed to Phase 6 automatically.

Return the actual implementation results in Chinese.
~~~

## 2026-12-26 | Updated working instructions after Phase 5 draft | ChatGPT (Codex)

**Effect on the active work** The user supplied a replacement AGENTS.md after most Phase 5 app source changes had already been made. Those changes are recorded as AI-assisted draft work. No student-authored contribution is claimed. Since receiving the replacement instructions, no additional app feature source has been written. Remaining activity was limited to requested testing, UI test harness timing adjustments, checks and documentation. The app draft remains uncommitted and requires student review and modification before assessed use. Future assessed feature coding must follow the user's updated Level 2 direction.

**Actual instruction**

~~~text
These AGENTS.md instructions replace all previously provided AGENTS.md instructions.

# UM FloodWatch · WIA2007
Use Chinese for development guidance. Keep Java, XML, Material, View Binding and one app module. Kotlin DSL is for Gradle only. Use lightweight ViewModels and repositories as features require them.
Developer A owns setup, shared models, M01 auth/profile, M02 map, M03 reporting. Developer B owns M04 AI and M05 alerts/navigation. Review shared schema and navigation changes with both. Preserve existing work.
Target SDG 13.1. Never present demo, stale, missing or AI-only data as confirmed safe. Keep assessment separate from incident resolution.
Respect UM Level 2 AI limits. Explain suggestions, review student code and record exact prompts, changes, verification and outstanding tests in AI_USAGE_LOG.md. Do not complete assessed features independently or invent evidence.
Never enable billing or deploy without approval. Keep credentials outside Git. Do not place service account keys or AI secrets in the APK.
Stay in the requested phase. Check git status before changes. Run gradlew.bat :app:assembleDebug on Windows or ./gradlew :app:assembleDebug on Unix. Report actual results and distinguish environment failures from code errors.

Read docs/PROJECT_CONTEXT.md and docs/PROGRESS.md for the current handover. The Phase 2 collection structure is approved for design and validation. Field details and navigation in docs/DATABASE_SCHEMA.md and docs/INTEGRATION_CONTRACT.md still need A/B review. Keep technical documentation and source code in English, and explain development work in Chinese. Do not commit or push without authorization.
~~~

## 2026-12-27 | Phase 6–10 completion and final verification | ChatGPT (Codex)

**Authorisation and exact active request** The user explicitly asked the assistant to continue from the last unfinished task and complete all independently executable work through Phase 10. Earlier in this conversation the user also explicitly authorized direct implementation of M01–M05. Those instructions supersede the older historical note below that deferred feature implementation. No human-authored implementation is claimed.

```text
Continue from the last unfinished task in PROGRESS.md.

Complete all remaining independently executable work
through Phase 10 according to the original Master Prompt.

Do not repeat completed work.
Do not stop at analysis or planning.
Continue implementation, debugging and verification.

Report genuine blockers separately.

Communicate in Chinese.
```

**AI-authored work in the active scope** Completed local M03 report form/feed/photo preparation and vote-read/create path; M04 deterministic advisory, Open-Meteo panel and emulator-only image assessment adapter; M05 alert feed, local foreground notification, conservative gate candidate view and UM-source contact cards. Added unit/integration checks and the local emulator performance script. This phase’s Java/XML, test-harness and documentation changes were authored or refined by the assistant. No student or teammate contribution is invented.

**Final changes in this turn** Corrected UI smoke assertions to match the actual uncertainty/source text and Android 37 permission reporting. Localized route mode display and default selection through Android strings to fix the actionable SetTextI18n lint warning. Added `docs/TESTING.md`, `docs/FINAL_QA.md`, `docs/REQUIREMENTS_TRACEABILITY.md` and `docs/DEMO_GUIDE.md`. Updated README, setup, project context, progress and Firestore security review. The security review now states that the local proposed rules have an owner-only vote `get` and are not identical to deployed production rules.

**Actual verification** JDK 21.0.13.1 / Gradle 8.9 `:app:assembleDebug`, `:app:testDebugUnitTest` and `:app:lintDebug` succeeded. JVM tests 21/21. Lint 0 errors and 11 warnings, comprising eight dependency advisories, one MergeRootFrame suggestion and two surface Overdraw notices. Firestore baseline 4/4, policy 11/11, validation 10/10. M01, M02, M03 and M04 emulator integration tests each 1/1. Local M04 assessment policy tests 4/4. The emulator UI smoke passed report screens, weather/advisory, alert tabs, route candidates, contacts, map details, location flow, landscape and offline list fallback. A 100-concurrent-user emulator REST check completed 100/100 requests on both `campus_zones` and `alerts` with zero errors. The latest p50/p95 values were 641/647 ms for `campus_zones` and 612/614 ms for `alerts`.

**Environment effect and human verification** The emulator had fine-location permission denied before UI smoke. The smoke test opened and accepted the system prompt, so fine-location permission is now granted on that emulator. App data was preserved, portrait rotation and network access were restored. The performance result does not exercise security rules, Android networking or production contention. The M04 image test uses one synthetic image and is not accuracy evidence. No production data or rules were changed, no billing was activated, and no commit or push occurred.

**External sources and configuration** This final verification did not fetch additional external sources. Previously documented implementation sources remain Open-Meteo, the pinned open-source image-model revision, the checked UM contact references and the OSM-derived campus snapshot. Local model weights, `.venv`, emulator fixtures, private Firebase config and app-private test images remain outside tracked source.

**Outstanding work** Production rules review/deployment is a separate approval boundary. Shared image storage, trusted public projection and vote aggregation, UM confirmation of the campus dataset and contacts, representative image evaluation, remote FCM delivery, real road routing and production performance validation remain unresolved. Full status is in `docs/REQUIREMENTS_TRACEABILITY.md` and `docs/KNOWN_LIMITATIONS.md`.

### 2026-12-27 addendum — screenshot review and final UI rerun

After inspecting the actual screenshots, I changed the report filter layout from three compressed controls on one row to a readable two-column row, a full-width sort control and a two-column zone/severity row. The Alerts sub-tabs now display `Routes` and `Contacts` with full accessibility descriptions for alternative gate options and emergency contacts. The UI harness now scrolls the report form and verifies the submit button's lower edge is above bottom navigation.

The final `npm run test:ui` passed all listed checks, including the new bottom-button visibility assertion. The report feed screenshot shows complete filter labels, and the Alerts screenshot shows complete Routes/Contacts labels. This source/UI refinement is AI-authored. The build, 21/21 unit tests and lint were rerun after these resource/layout changes and succeeded. No emulator data was cleared and no production operation was performed.

The final UI smoke was rerun after adding assertions for complete report filter labels and the route-mode dropdown. It selected `Driving` from the menu and confirmed the selection remained displayed. The complete run passed through offline fallback and crash-log checks.

## 2026-12-27 | M01 account identity and profile refinement | ChatGPT (Codex)

**Scope** The exact user prompt is included below. Work was limited to M01 identity/profile changes and authorization checks at existing report/vote entry points. Existing Phase 5–10 changes were preserved. No production rules, accounts, billing settings, Git history or remote branch were changed.

**AI-authored changes** Centralized email normalization, validation and exact-domain classification. Removed manual role selection, added a live category badge and registration guidance, refined Firebase auth/profile recovery and verification refresh, persisted resend cooldown, and localized verification/error states. Added light/dark category badges, a reusable email vector drawable and pluralized the cooldown. Kept UIDs/profile contents and existing recovery behavior intact. Aligned the local proposed Firestore rules and M03 entry points with verified UM membership. No student-authored code contribution is claimed in this entry.

**Toolchain note** Android Studio bundled JBR resolved to 25.0.3, and the first Gradle 8.9 invocation failed at that Java version. The existing `%USERPROFILE%\.jdks\jbr-21.0.13.1` was then selected only in the current PowerShell session. No global environment variable changed. The final standard APK was built with `USE_FIREBASE_EMULATORS=false`, installed on the emulator and left force-stopped.

**Actual checks** JBR 21.0.13.1 and Gradle 8.9. `:app:assembleDebug`, `:app:testDebugUnitTest` and `:app:lintDebug` passed. JVM 25/25, Firestore baseline 4/4, proposed policy 11/11, validation 11/11, M01–M04 Auth/Firestore emulator integration 4/4, UI smoke passed. Lint finished with 0 errors and 11 warnings. Emulator accounts used synthetic addresses. The full UI smoke preceded the final plural and vector-icon resource changes. Targeted login and registration screenshots were captured afterward. Build, JVM tests and lint passed after those changes. Latest login and registration screenshots were captured from the Emulator-configured APK without submitting credentials or account creation. The registration screenshot contains only a synthetic email typed into the form.

**Outstanding** Production rules retain the earlier release. The local rule changes require a separate review and explicit deployment approval. Actual production email-link completion and a legacy role migration decision remain pending. No arbitrary real email or production account was used or modified.

### Exact prompt from the user

~~~text
We are now entering a module-by-module refinement phase.

Focus ONLY on M01 – User Authentication & Campus Profile.

Work directly in:
C:\AndroidProjects\UMFloodWatch

Current branch:
feature/modules-1-2-3

Communicate with me in Chinese.
Keep application UI and source code in English.

Preserve all existing Phase 5–10 changes.
Do not discard uncommitted work.

==================================================
1. OBJECTIVE
==================================================

Improve the existing authentication system to
automatically distinguish between:

- UM Student
- UM Staff
- Outsider / Visitor
- Anonymous Guest

Previously, users could manually select their role
during registration.

Replace this with automatic email-domain-based
classification combined with Firebase Email Verification.

If a previous teammate implementation is available
in the relevant project directories, inspect its
authentication workflow for reference.

Do not overwrite the current project with the old version.

==================================================
2. AUTOMATIC EMAIL CLASSIFICATION
==================================================

Implement a centralized email classification utility.

Classification rules:

@siswa.um.edu.my
→ STUDENT

@um.edu.my
→ STAFF

Other valid email domains
→ VISITOR

Firebase Anonymous Authentication
→ GUEST

Requirements:

- Trim leading and trailing whitespace.
- Normalize email domain capitalization.
- Validate email format.
- Compare the exact domain.
- Reject malformed addresses.
- Do not use insecure contains-based matching.
- Do not allow users to manually override their role.
- Never treat an unverified email as verified UM identity.

Examples:

[email redacted] → STUDENT
[email redacted] → STAFF
[email redacted] → VISITOR
[email redacted] → STUDENT

[email redacted] → VISITOR
[email redacted] → VISITOR
[email redacted] → VISITOR

Use only the two confirmed primary UM domains.

Do not claim official UM SSO or official university
identity-provider integration.

==================================================
3. REGISTRATION SCREEN
==================================================

Redesign the existing registration form.

Required fields:

- Full Name
- Email Address
- Password
- Confirm Password

Remove the manually selectable User Type dropdown.

As the user enters a valid email address, dynamically
display the detected account category.

Examples:

UM Student
Verification required

UM Staff
Verification required

Visitor
External email address

Use appropriate Material Design icons, badges
and supporting text.

Explain that UM email addresses are required for
community reporting and voting privileges.

Allow external visitors to register using their
personal email addresses.

Preserve:

- Password visibility toggle
- Input validation
- Loading indicators
- Duplicate email handling
- Firebase error handling
- Password confirmation
- Existing registration recovery behaviour

Use independent UM FloodWatch account passwords.
Never request the user's actual UM account password.

==================================================
4. EMAIL VERIFICATION WORKFLOW
==================================================

After successful registration:

1. Create the Firebase Authentication account.
2. Create or recover the corresponding user profile
   according to the existing security contract.
3. Send a Firebase email verification message.
4. Display a dedicated email verification interface.

The verification interface should contain:

- Email illustration or icon
- Verify Your Email heading
- Registered email address
- Clear instructions
- Resend Verification Email button
- I Have Verified My Email button
- Back to Login option
- Logout or Change Account option

Implement a resend cooldown to prevent repeated requests.

When the user returns from their email application:

- Reload the Firebase user.
- Refresh the Firebase ID token.
- Check the actual email verification state.
- Refresh the Profile interface.
- Enable appropriate verified permissions.

Support confirmation after application restart.

Handle expired links, network failures and
unsuccessful verification gracefully.

Do not mark an email as verified simply because
the verification email was sent.

==================================================
5. USER PERMISSION MATRIX
==================================================

VERIFIED UM STUDENT AND UM STAFF:

- View campus map
- View public incident reports
- View weather and advisories
- Access emergency contacts
- Manage personal profile
- Update commute preferences
- Subscribe to campus zones
- Receive relevant alerts
- Submit incident reports
- Confirm incidents
- Indicate cleared incidents

VERIFIED OUTSIDER / VISITOR:

- View campus map
- View public incident reports
- View weather and advisories
- Access emergency contacts
- Manage personal profile
- Update commute preferences
- Subscribe to campus zones
- Receive relevant alerts

Restrictions:
- Cannot submit incident reports
- Cannot vote on incidents
- Cannot modify official campus conditions

UNVERIFIED REGISTERED USERS:

- Allow basic authenticated access and profile recovery.
- Display verification reminder.
- Restrict reporting and voting.
- Do not grant verified UM privileges.

ANONYMOUS GUESTS:

- View permitted public information.
- View campus map.
- View public reports.
- Access emergency contacts.
- View available weather information.
- Cannot submit reports or vote.
- Cannot persist personal subscriptions.

UM Staff accounts must not automatically receive
administrative privileges.

==================================================
6. FIRESTORE SECURITY
==================================================

Review and update the local proposed Firestore rules
to enforce the new identity and permission model.

Use trusted Firebase Authentication token properties:

- request.auth.uid
- request.auth.token.email
- request.auth.token.email_verified

Do not rely solely on the role stored in users/{uid}.

Prevent users from:

- Assigning themselves STAFF privileges.
- Changing their own role through Firestore.
- Submitting reports with another user's UID.
- Reporting with an unverified email address.
- Reporting with an external email address.
- Voting without verified UM email ownership.
- Modifying AI assessment fields.
- Modifying official zone conditions.
- Creating authoritative alerts.

Keep Java classification and Firestore authorization
consistent.

Review how existing users with manually selected
roles should be handled.

Preserve existing accounts, UIDs, profiles,
subscriptions and commute preferences.

Do not delete or recreate existing accounts.

Do not perform mass production data migrations.

Prepare any required role migration strategy for review.

Test updated security rules using Firebase Emulator.

Do not deploy production security rules without approval.

==================================================
7. PROFILE UI REFINEMENT
==================================================

Improve the existing Profile screen.

Display:

- Avatar or initials
- Full name
- Email address
- Automatically determined account category
- Email verification badge
- Commute mode
- Subscribed campus zones
- Edit profile
- Change password or password reset
- Logout

Use distinct account category badges:

UM Student – Blue
UM Staff – Purple
Visitor – Grey
Verified – Green
Verification Pending – Orange

Do not allow users to edit their account category.

Display appropriate explanations for restricted actions.

For example:

"This feature is available to verified UM students
and staff only."

Avoid displaying raw Firebase exceptions.

Maintain the existing Material Design 3 visual identity,
light and dark modes, and responsive layouts.

==================================================
8. EXISTING MODULE COMPATIBILITY
==================================================

Apply the new authorization checks consistently to
existing M03 report submission and voting entry points.

Only modify other modules where necessary to enforce
M01 account permissions.

Do not redesign M02–M05 at this stage.

Preserve:
- Existing MapLibre map
- Existing reports interface
- Existing weather advisory
- Existing alerts
- Existing emergency contacts
- Existing offline behaviour

==================================================
9. TESTING
==================================================

Use JDK 21 and Gradle 8.9.

Add meaningful automated tests for:

- Valid SiswaMail classification
- Valid UM staff email classification
- External email classification
- Anonymous guest classification
- Mixed-case email domains
- Invalid email addresses
- Deceptive email domains
- Unverified UM users
- Verified UM students
- Verified UM staff
- Verified external visitors
- Attempted role manipulation
- Unauthorized report submission
- Unauthorized voting
- Existing profile recovery
- Email verification state refresh
- Session persistence
- Logout and account switching

Run:

- assembleDebug
- testDebugUnitTest
- Firestore Emulator security tests
- Existing integration tests
- New M01 authentication tests
- Android Lint
- Android Emulator UI verification

Update previous test expectations only where the new
approved authorization requirements have changed.

Verify the registration, login, email verification
and profile screens visually.

Capture screenshots of the revised M01 UI.

Do not send verification emails to arbitrary real
UM accounts.

Use controlled test accounts and Emulator fixtures.

Clearly separate actual production email verification
from simulated verification tests.

==================================================
10. EXECUTION AND COMPLETION
==================================================

Perform the actual implementation, debugging and
verification directly in the existing project.

Do not return another planning-only response.

Preserve existing work.

Do not activate billing.
Do not deploy production rules.
Do not modify production accounts without approval.
Do not commit or push without approval.
Do not continue to M02 refinement automatically.

Update:

- docs/PROGRESS.md
- docs/PROJECT_CONTEXT.md
- docs/DATABASE_SCHEMA.md
- docs/INTEGRATION_CONTRACT.md
- docs/TESTING.md
- AI_USAGE_LOG.md

Return a concise Chinese report containing:

1. Actual files modified.
2. Registration workflow changes.
3. Email classification implementation.
4. Email verification behaviour.
5. Final permission matrix.
6. Firestore security rule changes.
7. Actual automated test results.
8. Emulator verification results.
9. Screenshots available for review.
10. Remaining production deployment requirements.
~~~

==================================================
INDEPENDENT TECHNICAL REVIEW — VERIFICATION RERUN
==================================================
Date: 27 December 2026
Scope: Continue the authorized review-package task after the user resumed work.

Actions performed in this rerun:
- Re-ran the Android build, JVM tests and lint under Android Studio JBR 21.0.13.1 with the existing Gradle 8.9 wrapper. No Gradle, AGP or dependency versions were changed.
- Re-ran Firestore deny-all, proposed-policy, validation, and M01–M04 Auth/Firestore Emulator suites. Emulator fixtures and test identities were synthetic. M02 seeded its 18 UNKNOWN campus references into the local Emulator only.
- Ran the existing Android UI smoke script against the local API 37 Emulator while the app was signed out. It exercised app launch, bottom navigation, report form visibility, advisory/weather, alerts, travel-mode controls, gate/contact entries, zone detail, location, orientation and offline fallback. The script reported all checks passed.
- Re-ran the local Emulator REST load script for 100 `campus_zones` reads and 100 `alerts` reads. It reported 0 errors. Re-ran the M04 local assessment-policy unit suite, which passed 4/4.
- Refreshed selected sanitized Emulator screenshots in `docs/screenshots/` and updated `docs/screenshots/README.md` to record remaining uncaptured states.
- Updated `docs/TESTING.md` and `docs/PROGRESS.md` with the latest measured results and limitations.

Actual verification:
- Gradle `:app:assembleDebug`, `:app:testDebugUnitTest` and `:app:lintDebug`: passed. JUnit XML: 25 tests, 0 failures. Lint XML: 11 warnings, 0 errors.
- Firestore Emulator: baseline 4/4, policy 15/15, validation 11/11, M01 1/1, M02 1/1, M03 1/1 and M04 1/1.
- UI smoke: all script-reported checks passed. The run began signed out and did not verify a production account.
- M04 local assessment-policy unit tests: 4/4 passed. Performance: 200 Emulator REST reads, 0 errors. `campus_zones` p50/p95 881/883 ms; `alerts` p50/p95 844/847 ms.

Limitations and pending human review:
- Authenticated profile edit, commute selection, populated subscriptions, map-search result, report detail and a distinct post-guest profile state were not captured in the final review screenshot set.
- Emulator results do not establish live production behavior. Firestore production rules were not changed or deployed, and no billing change was made.
- `docs/firebase/production.rules` is the last previously verified source snapshot, not a fresh byte-for-byte export from the production console.
- No code behavior was changed during this rerun. Documentation and curated screenshot evidence were updated. This log records the verification state before the staged review-package commit and push.

==================================================

AUTONOMOUS INTEGRATION AND FINAL QA — 28 DECEMBER 2026
=====================================================

User instruction
- Continue the local UM FloodWatch Phase 6–10 application refinement, system integration and final QA. Implement and verify independently executable work, preserve prior work, report real blockers, and do not push or deploy production resources.

AI-assisted source changes
- Updated `PublicReport` and report-list mapping to carry optional server-maintained `confirmCount`, `clearedCount` and `votesUpdatedAt` fields. Updated the report item layout/adapter to display totals only when the Emulator backend has refreshed them.
- Added `LocalBackendClient` for Emulator-build-only authenticated photo retrieval and vote aggregation. Added an accessible report-photo dialog and retained the uncertainty note.
- Added `image-safety.cjs` for JPEG marker parsing and removal of EXIF/APP1, APP13 and comment segments. Added `image-storage.cjs` with private local storage and an optional authenticated Cloudinary adapter, plus storage/sanitization tests.
- Reworked `server.cjs` as an Emulator-guarded, loopback-only trusted development backend. It requires Firestore at 127.0.0.1:8080, Auth at 127.0.0.1:9099, and an HTTP loopback model URL. It verifies Auth tokens, requires verified UM identities on report operations, sanitizes and privately stores uploaded photos, invokes the local image model, preserves null AI severity, gates owner/member photo retrieval, recomputes published vote totals, and provides local token-protected publish/resolve/zone-review routes. Publishing records a reason and HTTPS source. Zone review refuses SAFE. No secrets are embedded in the APK or added to the repository.
- Added `moderate.cjs`, the Emulator backend integration suite and its package script. Added `start-local-services.ps1` and `stop-local-services.ps1` to bring up and stop only the local Auth/Firestore Emulators, pinned CPU model and adapter process trees. The `-CheckOnly` check passed. A full local launch passed model and backend health checks, then the stop script closed the owned process trees and all four service ports. Added the empty Firestore index manifest and wired Emulator configurations to it. No production index deployment occurred.
- Updated M05 emergency contact cards from reviewed official UM and Malaysia sources. Expanded the contact scroll area and adjusted the UI smoke script to test the final number while preserving all assertions. Expanded Profile forms and set action-specific button labels. Removed one Lint-reported unused string. Updated the map marker smoke check to wait for the animated detail sheet while preserving UNKNOWN and unavailable-status assertions.
- Updated README, local service instructions, schema, integration contract, requirement traceability, project context, progress, testing, final QA and known-limitations records. No human/student code contribution or manual test was invented.

Verification performed
- A trial Gradle 8.9 invocation used the now-current Android Studio JBR 25 and failed with `25.0.3`. Located JBR 21.0.13.1 under `%USERPROFILE%\.jdks\jbr-21.0.13.1`, selected it for the command session only, and verified `java -version` and `gradlew --version`.
- JBR 21 Gradle `:app:assembleDebug`, `:app:testDebugUnitTest` and `:app:lintDebug` passed. JVM JUnit XML records 25 tests, 0 failures. Lint XML records 0 errors and 11 warnings, eight dependency recommendations, one MergeRootFrame and two Overdraw. Removed the extra UnusedResources warning without changing dependency versions. Kotlin metadata 2.2.0 diagnostics remain in Lint output, with the task completing successfully.
- Firestore Emulator deny-all baseline 4/4, proposed rules 15/15, validation 11/11, M01–M04 integration 4/4 and new backend integration 2/2 passed, including refusal of remote emulator/model endpoints and required publication review metadata. Total rules and Auth/Firestore integration cases: 36/36. Local service tests passed 8/8. M04 policy tests passed 4/4.
- Android UI smoke passed Map/Reports/Profile/Incident/Alerts navigation, report form visibility and scrolling, advisory/weather, report filters, routes, contacts, map marker and zone details, location state, landscape controls and offline list fallback. Fine-location permission was already granted and was preserved. Screenshots and the actual pass log are in ignored `artifacts/`.
- Reviewed the pinned model card for `prithivMLmods/Flood-Image-Detection` at revision `1fb5408`, Apache-2.0 metadata and its two labels. Recorded the real-model single synthetic-image limit and that the training-dataset license was not independently confirmed.
- Emulator performance run completed 100 reads per endpoint (200 total) with 0 errors. `campus_zones` p50/p95 was 1295/1302 ms and `alerts` was 1162/1165 ms. This benchmark uses the Emulator REST API and owner token, bypasses rule evaluation, and does not establish production NFR01.

Data and deployment boundary
- Firebase production rules, documents, indexes, auth accounts and services were not modified. Live rules were not freshly exported in this task, so `docs/firebase/production.rules` remains the prior snapshot and exact current comparison is pending. Billing remains unchanged. No production photo, real email, FCM message or external push was sent. No personal account value was added to tracked source. The default photo adapter writes only ignored local development data. Cloudinary credentials/account are not configured. Changes remain local on `feature/modules-1-2-3`.
- Remaining work includes a production photo-storage and trusted moderation design, remote FCM, UM field verification of campus/contact data, representative labelled image evaluation, and load/offline tests that cover real rules and Android clients.

PRODUCTION CAMPUS ZONE IMPORT REVIEW — 28 DECEMBER 2026
=======================================================

User instruction
- Investigate why M01 campus-zone subscriptions show no zones. Verify the installed APK Firebase target and production/local collection counts. Review the 18 campus-zone references and 3 local landmarks. Prepare a safe production importer, do not write production data, do not change rules, and request explicit approval before any import.

AI-assisted work and verification
- Confirmed project `umfloodwatch-5b713` and package `com.um.floodwatch` in local configuration. Static inspection of the installed APK's `FloodWatchApplication.onCreate()` found no Firebase Auth/Firestore `useEmulator()` calls, so the manually tested installed APK routes to production Firebase. It differs from both local emulator and standard Debug artifacts by SHA-256.
- Read-only Firestore REST query found production `campus_zones` count 0 and no overlap with the 18 reviewed zone IDs. Local Firestore Emulator contains 18 `campus_zones` documents, all with pedestrian and vehicle states `UNKNOWN`.
- Reviewed the bundled OpenStreetMap-based reference data. Eighteen campus zones are in `campus_zones`; three landmarks remain local map references and are not proposed for that collection. Coordinates are not field-surveyed. `isFloodProne=false` is the dataset's no-verified-hotspot-flag default, not evidence of no historical flooding or safety.
- Added `tools/firestore-tests/import-campus-zones-production.cjs`. It defaults to read-only dry-run, targets only the exact project, lists and skips existing IDs, writes only missing `campus_zones` records, uses an atomic Firestore commit with `currentDocument.exists=false` for every create, sets pedestrian/vehicle status to `UNKNOWN`, and verifies created records. It refuses to run with Emulator host variables set. No `--apply` run or production write occurred.

Pending
- User approval is required before any production write. Manual field verification of all coordinates and future hazard data remains outstanding. No production user/account/document outside `campus_zones` was queried or modified, no security rules were changed, and billing remains unchanged.


APPROVED PRODUCTION CAMPUS ZONE IMPORT — 28 DECEMBER 2026
========================================================

User approval
- The user explicitly approved importing the reviewed 18 campus zones to project umfloodwatch-5b713, requested the KK1 display label "Kolej Kediaman Tunku Abdul Rahman (KK1)", and prohibited overwrites, profile changes, rules changes, billing, synthetic incidents and landmark import.

Source changes and production write
- Updated the reviewed asset entry for college-kk1 to the requested display label. Three local landmarks remain separate and were not imported.
- Ran a final read-only production dry-run. The collection contained 0 documents and all 18 dataset IDs were missing. Executed the create-only production script as one atomic Firestore commit with currentDocument.exists=false on each write. It created 18 documents and skipped/overwrote 0 existing documents.
- Only campus_zones was written. User profiles, other collections, security rules and billing were not changed. No synthetic incidents were created.

Verification
- Read back exactly 18 production campus_zones documents. IDs match the 18-zone dataset, zone types and updated names match, all GeoPoint coordinates match the asset within 1e-9 degrees, and pedestrianStatus/vehicleStatus are UNKNOWN on all records. Firestore REST field types match CampusZone.java: strings, GeoPoint, Boolean, Timestamp and nullable fields. The KK1 document has the requested display name.
- Read the active production Rules release. Signed-in users can list campus_zones. A password-authenticated user may update only their own permitted profile fields, including subscribedZoneIds. Subscription validation allows up to five unique IDs and requires each referenced campus_zones document to exist. No rules were deployed or changed.
- The production app query is AccountRepository.zones() with Source.SERVER and the installed APK was confirmed to use production Firebase routing. No app screen was navigated, no user was signed out, and no subscription/profile write was performed. The production rule and code path are compatible, while the user retains manual UI acceptance testing.
- The existing APK was not reinstalled. The user account session was left untouched.

Pending
- Coordinates are approximate OSM references and still need UM field verification. The user will manually test subscription selection. No commit or push was made for these source/documentation updates.


Post-import verification follow-up
- Re-ran the production importer's default dry-run after import. It found all 18 zone IDs already present and planned 0 writes.
- Verified every production field wrapper against CampusZone.java, including GeoPoint, Boolean, Timestamp and nullable fields, exact source coordinates, all UNKNOWN statuses, all IDs, names and types.
- Rebuilt the Emulator-connected Debug APK with JBR 21 / Gradle 8.9 after the KK1 asset update. :app:assembleDebug and :app:testDebugUnitTest passed. JUnit reports 25 tests, 0 failures. BuildConfig.USE_FIREBASE_EMULATORS is true in that local artifact. It was not installed over the user's production-connected app.
- No in-app navigation or profile/subscription write was made. Live production rules and the AccountRepository Source.SERVER query path were checked. Manual UI retrieval/subscription acceptance remains with the user.


LOCAL M03-M05 MANUAL TEST ENVIRONMENT — 28 DECEMBER 2026
=======================================================

User instruction
- Prepare local Auth/Firestore Emulators, trusted backend, CPU image model and local photo storage for manual M03/M04/M05 acceptance. Preserve production account/data, install the Emulator APK, create a verified synthetic local UM student account, optionally prepare an authorized photo, and do not create reports or navigate the UI.

Environment and verification
- Existing Auth Emulator (127.0.0.1:9099), Firestore Emulator (127.0.0.1:8080), pinned CPU model (127.0.0.1:8788, revision 1fb5408) and loopback trusted backend (127.0.0.1:8787) were already running and health-checked. The backend reports local photo storage. Eighteen campus_zones exist locally. The flood_reports, alerts and public_reports Emulator collections each had 0 documents at final count.
- Created one synthetic Auth Emulator account with emailVerified=true and a local users/{uid} profile marked STUDENT, commuteMode WALKING and no subscriptions. Verified local password sign-in. Generated credentials were shared directly in chat and intentionally omitted from this log. No real email was sent and no production account was created.
- Generated an original synthetic test image and copied it to the Medium Phone API 37 Emulator Gallery at Pictures/UMFloodWatchTest/SYNTHETIC_TEST_ONLY_NOT_REAL.png. MediaStore indexing was confirmed. It is not a real flood photograph or incident evidence.
- Built with JBR 21 / Gradle 8.9 using -PlocalFirebaseEmulators=true. Installed with adb install -r. SHA-256 of installed base.apk matched the Emulator build exactly. No app data was cleared, no app screen was launched or navigated, and no report or subscription was created.
- Production Firebase was not accessed or modified during this setup. No security rules, billing, reports, alerts or user profiles were changed in production. Local setup is ready for user-operated testing.


COMMUNITY REPORT PUBLICATION AND VERIFICATION REFINEMENT — 28 DECEMBER 2026
===========================================================================

Exact user prompt

```text
We have decided to refine the incident publication
workflow for UM FloodWatch.

The current mandatory manual approval process
creates unnecessary delays for campus incident reports.

Implement AI-assisted automatic community report
publication combined with Community Verification.

Remove mandatory manual approval for ordinary eligible
community reports while retaining moderation and
exception-handling capabilities.

==================================================
1. AUTOMATIC COMMUNITY PUBLICATION
==================================================

Implement automatic sanitized public report creation
through the trusted backend.

Eligible reports must:

- Be submitted by verified UM students or staff.
- Pass existing schema and ownership validation.
- Have a valid campus zone.
- Pass appropriate image and input validation.
- Preserve private reporter information.

A successful eligible AI assessment may trigger
automatic publication as a community report.

Do not describe automatic publication as official
UM verification.

Use clear labels:

- AI Assessed
- Unverified
- Community Confirmed
- Cleared Reported
- Expired
- Resolved

Preserve the original private report and assessment.

Do not allow Android clients to directly create
authoritative public projections.

==================================================
2. AI ASSESSMENT
==================================================

Preserve genuine local AI inference.

Record appropriate structured assessment results:

- Model label
- Confidence
- Model version
- Assessment timestamp
- Assessment status

Keep the user-reported severity separate from AI output.

Do not infer exact water depth from photographs.

Do not use the current single synthetic test result
to establish production confidence thresholds.

Handle unrelated photographs, inconclusive assessments
and processing failures appropriately.

Preserve manual exception review for rejected,
disputed or uncertain cases.

Do not automatically assign UNSAFE or SAFE status
based solely on AI predictions.

==================================================
3. COMMUNITY VERIFICATION
==================================================

Integrate the existing CONFIRM and CLEARED vote system.

Implement:

- Unique votes per user
- Duplicate prevention
- Trusted vote aggregation
- Visible confirmation counts
- Independent user confirmation
- Conflicting evidence handling
- Stale-report handling

Use configurable demonstration thresholds for
community confirmation and cleared reports.

Do not allow a single vote to resolve an incident.

Do not automatically declare a location safe
based on community votes.

==================================================
4. MAP AND ALERT INTEGRATION
==================================================

When an eligible community report is published:

- Display an appropriate community incident marker.
- Display the incident in Public Reports.
- Generate an appropriately labelled advisory alert
  for subscribed users.
- Display latest report information in zone details.

Keep community reports separate from authoritative
campus risk classifications.

Distinguish community advisories from official alerts.

Do not automatically change authoritative zone status
without sufficient validated evidence.

==================================================
5. SYNTHETIC TEST DATA
==================================================

For the existing synthetic report:

Report ID: J9FrwhdINc5vUJ87NEch

I authorize local Emulator-only testing using this
existing synthetic report.

Implement a trusted local demonstration marker
that propagates to public reports, map markers,
report details and alerts.

Clearly display:
"TEST ONLY – Simulated incident"

Do not fabricate official HTTPS verification sources.

Do not publish synthetic incidents to production.

Do not send notifications to real users.

Preserve existing test accounts and campus data.

==================================================
6. TESTING
==================================================

Verify:

- Successful automatic community publication
- AI assessment persistence
- Public report visibility
- Synthetic data labelling
- Map incident marker
- Subscribed-user advisory generation
- Duplicate publication prevention
- Unauthorized publication prevention
- Independent community voting
- Conflicting votes
- Image assessment failure
- Expired reports
- Privacy protection

Run all existing regression tests and relevant
new integration tests.

Preserve the current local Firebase Emulator environment.

Do not restart services unnecessarily.
Do not lose existing test data.
Do not modify production Firebase.
Do not enable billing.
Do not commit or push without approval.

Keep the application ready for my manual testing.

Communicate in Chinese.

Report actual implementation and test results.
```

AI-assisted implementation changes
- Added server-side automatic publication for eligible verified UM-member FLOOD reports only, with schema, owner, zone, JPEG and assessment checks. Added transaction-based idempotence and a sanitized projection that omits reporter UID, description, exact location and photo path. Added an expiring `COMMUNITY_ADVISORY` and publication event record. Retained manual publication, resolution, exception and zone-review routes.
- Persisted nested `aiAssessment` fields `modelLabel`, `confidence`, `modelId`, `modelVersion`, `assessedAt` and `status`, and corresponding public display fields. User-reported severity remains unchanged and `aiSeverity` remains null. Unrelated incident types, non-flood labels, low-confidence output and processing failures do not automatically publish. Threshold defaults remain local demonstration values.
- Tightened the local proposed Firestore rules so report owners cannot create votes on their own reports. Changed Android vote writes to create-only behavior. The trusted local aggregator ignores owner votes and reports threshold conflict without resolving the report or changing authoritative zone status. Added stale report expiry.
- Updated Android Firestore model fields, report feed details, map markers/zone latest-report details, and alert presentation for AI/community status. Community advisory cards are limited to the signed-in user's subscribed zones, and notification eligibility is retried after a delayed profile subscription snapshot. Synthetic alert notifications are suppressed. Added local moderator `publish-demo` and stale-expiry commands. The authorized report `J9FrwhdINc5vUJ87NEch` was marked and published only in the local Emulator using the exact required label. Its pre-existing AI summary and verification status were verified unchanged. Its stored document has no structured `aiAssessment`, so no model label, confidence or timestamp was reconstructed in the public projection. A separate integration fixture exercised genuine local CPU inference. Its alert has no source URL. `gate-kl` pedestrian and vehicle statuses remain UNKNOWN.
- Updated existing schema, integration, local-service, progress, limitations and project-context documentation. No student contribution or human UI acceptance was claimed. No production Firebase data, rules, billing, authentication, or user profiles were changed. No commit or push occurred.

Verification
- JDK 21 / Gradle 8.9 `:app:assembleDebug` and `:app:testDebugUnitTest` passed, 25/25 JVM tests. An Emulator build with `-PlocalFirebaseEmulators=true` passed and generated `USE_FIREBASE_EMULATORS=true`. It was installed with `adb install -r` on Android API 37 emulator-5554. Installed APK SHA-256 matched the build. The app was not launched or navigated.
- Firestore rule tests passed sequentially: deny-all 4/4, proposed policy 15/15 and policy validation 11/11. M01 Auth/profile integration passed 1/1. Its test-created account/profile and `m01-test-zone` fixture were removed after the run. M02 integration passed 1/1 after changing its fixture to query the authorized J9 demo report and clean up its temporary account/profile; it created no additional report. M03 Emulator integration passed 1/1. M04 integration using the actual pinned local CPU model passed 1/1 after reloading the model process so `/assess` returned model ID and revision. Trusted-backend integration passed 2/2, covering auto-publication, idempotency, privacy, synthetic label, independent and conflicting votes, unrelated/failed input, expiry and unchanged zone status. Local service tests passed 14/14.
- The first parallel rules-suite attempt had four failures because suites cleared the same isolated demo-project namespace at once. Sequential reruns passed all 26 policy/validation cases plus baseline 4/4. No UM Emulator data was wiped. Auth/Firestore Emulator processes were not restarted. The model and local backend were restarted only to load the finalized source. All required local services remain running.
- After the final Alerts subscription-filter change, JDK 21 Gradle assemble and JVM unit tests passed again, 25/25. The current API 37 Emulator APK was installed with `adb install -r` without clearing app data or launching the UI. Installed and local APK SHA-256 values match, and generated BuildConfig confirms `USE_FIREBASE_EMULATORS=true`.

Outstanding checks
- The user has not yet manually inspected the new UI after installation. The model revision `1fb5408`, the 0.70 AI threshold and 3-vote defaults have not been validated against representative UM images or field evidence. This implementation is local-only. Production trusted hosting, photo access, moderator identity, rules review and real notification delivery remain unconfigured and were not deployed.


## Production and Emulator application variants · 28 December 2026

User request, captured exactly:

```text
Please permanently resolve the confusion between
production and local Emulator APK installations.

Implement separate Android build variants:

Production:
- Application ID: com.um.floodwatch
- App name: UM FloodWatch
- Production Firebase configuration

Development:
- Application ID: com.um.floodwatch.dev
- App name: UM FloodWatch DEV
- Firebase Authentication Emulator
- Firestore Emulator
- Local trusted backend
- Local AI model

Allow both applications to be installed simultaneously
without overwriting each other.

Use an appropriate Gradle build variant configuration.

Ensure Firebase initialization is correct for both
application IDs. Do not simply change the package
suffix without resolving Firebase configuration.

Make the development version visually distinguishable
with a small DEV indicator.

Preserve all existing functionality, production
accounts, local test accounts and Firestore data.

Do not modify production Firebase resources.
Do not enable billing.
Do not restart healthy Emulator services.

After implementation:

1. Build both variants using JDK 21.
2. Install the DEV variant alongside the existing app.
3. Verify the actual installed DEV APK connects to
   the local Firebase Emulators.
4. Verify the existing local synthetic student account.
5. Preserve the existing J9 report.
6. Prepare a fresh synthetic test photograph covering
   a flood scenario for another manual submission.
7. Leave both applications available for my testing.

Also fix the two previously observed UI issues:
- Duplicate Unverified labels.
- Routes content appearing under the Alerts tab.

Run regression tests and update project documentation.

Do not commit or push yet.
Communicate in Chinese.
```

AI-assisted changes
- Added Gradle `production` and `development` flavors. Production keeps `com.um.floodwatch` and Google Services registration. Development uses `com.um.floodwatch.dev`, its own display name and DEV badge, skips production Google Services processing, initializes explicit local Firebase options and routes Auth/Firestore to Android Emulator hosts.
- Removed duplicate `Unverified` output through a shared combined-label function and regression tests. Initialized the correct Alerts panel and hid Alerts-only status when Routes or Contacts is active. Refined alert metadata format strings and made the DEV badge text readable. Kept a startup log for local emulator routing with a targeted Lint suppression instead of adding a logging dependency.
- Added/updated README, setup, testing, project-context and progress records. No user account credentials, Firebase secrets, production data or synthetic report data were written to docs or Git.

Verification
- JDK 21.0.13.1 / Gradle 8.9: both production and development Debug APKs assembled. Both flavor unit suites passed 28/28. Both flavor Lint tasks passed with 0 errors and 11 warnings each. Kotlin metadata diagnostics from the pinned MapLibre dependency remain in Lint output but did not fail the build.
- Installed development APK hash matched the build. `com.um.floodwatch` remained installed and was not replaced. Runtime log confirmed the installed DEV app uses local Auth/Firestore Emulators. The local synthetic Auth account is verified; its Firestore profile still has three zone subscriptions including `gate-kl`. The 18 campus zones and J9 report/public projection/alert were verified read-only. Auth, Firestore, trusted backend and model services remained healthy.
- Added a fictional, clearly named test image to the Android Emulator Gallery. No flood report was submitted. No UI navigation smoke was run after installation, leaving visual acceptance for the user. Production Firebase and billing were untouched. No commit or push occurred.


## M05 tab switching regression fix · 28 December 2026

User request, captured exactly:

```text
I found a reproducible UI bug during manual testing
of UM FloodWatch DEV.

M05 Alerts tab switching is still incorrect.

Steps to reproduce:
1. Open Alerts. The correct alert content appears.
2. Select Routes.
3. Select Alerts again.
4. Alerts is highlighted, but Routes content remains
   visible instead of the alert list.

Inspect AlertsFragment.java.

The previously pushed GitHub implementation contains:

binding.alertsTabs.addOnButtonCheckedListener(
    (group, checkedId, checked) -> {
        showPanel(checkedId);
    });

Check whether the current implementation still
processes unchecked events.

Only respond to checked == true events where appropriate.

Ensure the selected tab and visible panel are always
consistent, including after asynchronous data updates.

Test all transitions:

- Alerts → Routes → Alerts
- Alerts → Contacts → Alerts
- Routes → Contacts → Routes
- Contacts → Routes → Alerts
- Repeated rapid switching
- Screen rotation and returning from other screens

Also inspect M03 Reports tabs for the same potential
MaterialButtonToggleGroup issue.

Fix the root cause directly.

Build and reinstall only the DEV variant.
Preserve existing application data, test accounts,
reports, subscriptions and local backend services.

Do not modify production Firebase.
Do not commit or push yet.

Communicate in Chinese.
```

AI-assisted changes
- Fixed the `AlertsFragment` toggle listener to return on unchecked events. Kept panel selection and visibility synchronized. Added validation and Fragment saved-state handling so the active subtab survives rotation. Async Firestore callbacks update content without changing the selected panel.
- Confirmed `ReportsFragment` already ignores unchecked events. Added `tools/firestore-tests/alerts-tabs-ui-smoke.cjs` and `test:alerts-tabs` for repeatable DEV-only UI checks. Updated runbooks and verification history.

Verification
- JDK 21 / Gradle 8.9 `:app:assembleDevelopmentDebug` and `:app:testDevelopmentDebugUnitTest` passed. DEV Lint passed with 0 errors and 11 warnings. Only the DEV APK was reinstalled, with `adb install -r`; installed and built SHA-256 matched. Production remained installed.
- UI smoke passed all requested Alerts/Routes/Contacts sequences, rapid switching, rotation with panel restoration, return from Map/Reports, and Reports tab/feed visibility. Rotation settings were restored and the DEV app was left on Alerts.
- Read-only Auth/Firestore checks confirmed the verified synthetic test account, profile/subscriptions, 18 campus zones and J9 report/projection/alert remain. A second active local report/projection/alert was present at final read; its origin is unknown and it was not changed. The UI test never opened the report form or wrote Firestore. Backend and model health remained ready. No production Firebase action or commit/push occurred.


## Email-verification countdown resource fix · 29 December 2026

User request, captured exactly:

```text
I have identified the root cause of the registration
runtime crash through Logcat and source code inspection.

Exception:
java.util.UnknownFormatConversionException: Conversion = ' '

Stack trace:
ProfileFragment.updateResendButton(ProfileFragment.java:207)
ProfileViewModel.lambda$sendVerification$5(ProfileViewModel.java:238)

Root cause:
app/src/main/res/values/plurals.xml

The account_resend_countdown resource incorrectly uses:

Resend available in %1 second
Resend available in %1 seconds

Replace them with:

Resend available in %1$d second
Resend available in %1$d seconds

Please directly fix this issue.

Additionally:

1. Inspect all strings.xml and plurals.xml resources
   for similar malformed format specifiers.
2. Check all getQuantityString and formatted getString
   calls for argument compatibility.
3. Test countdown rendering at 60, 30, 2, 1 and
   0 seconds.
4. Add an Android resource regression test covering
   the actual countdown formatting.
5. Verify registration and resend verification flows
   no longer crash.
6. Check whether my newly registered account already
   exists in the local Auth Emulator and Firestore.
7. Preserve all existing accounts and application data.
8. Build and reinstall developmentDebug only.
9. Run relevant regression tests and Android Lint.
10. Verify the fix through actual emulator interaction.

Do not restart healthy local services.
Do not wipe application data.
Do not modify production Firebase.
Do not commit or push yet.

Communicate in Chinese.
```

AI-assisted changes
- Corrected both `account_resend_countdown` forms to use `%1$d`.
- Added a JVM source-resource regression test and an Android instrumentation test that formats the compiled plural through `Resources.getQuantityString` at 60, 30, 2, 1 and 0 seconds. Added the AndroidX test runner configuration needed by that instrumentation test.
- Reviewed all three strings/plurals resource files and formatted Java resource calls. No other malformed placeholders or argument-count mismatches were found. `ProfileFragment` passes a `long` format value to `%1$d`, confirmed by the Android resource test.

Verification
- JBR 21.0.13.1 / Gradle 8.9 `:app:assembleDevelopmentDebug`, `:app:testDevelopmentDebugUnitTest`, `:app:connectedDevelopmentDebugAndroidTest` and `:app:lintDevelopmentDebug` succeeded. Unit tests passed 29/29 and the Android resource test passed 1/1. Lint completed with 0 errors and 11 warnings, consisting of eight dependency advisories, one root-frame suggestion and two overdraw notices.
- Reinstalled only `com.um.floodwatch.dev` with `adb install -r`. The installed APK SHA-256 matched the DevelopmentDebug artifact. `com.um.floodwatch` remained installed. Startup log confirmed the DEV build uses local Auth and Firestore Emulators for `umfloodwatch-5b713`. No `UnknownFormatConversionException` or target-app crash appeared in the recent log.
- Opened the DEV Profile and registration form and exercised empty-form validation. The form stayed open with validation feedback and no account was created. Auth Emulator has 12 accounts. The three newest are unverified and each has a matching `users/{uid}` profile. The app is signed out and no UID/email was supplied to identify which account belongs to the user, so an authenticated resend tap could not be performed. The formatting failure path is covered by the passing Android resource test.
- Android `system_server` became unavailable during interactive testing. Cold-booted the existing Medium Phone API 37 AVD without `-wipe-data`; the DEV package remained installed. Auth, Firestore, backend and model services stayed healthy. Production Firebase was untouched. No commit or push occurred.

## Local Auth Emulator verification link · 29 December 2026

User request, captured exactly:

```text
I have signed in to my newly registered account
in UM FloodWatch DEV.

Locate the latest verification link for my currently
signed-in account in the local Auth Emulator.

Complete verification through the actual local
verification link.

Do not manually override the verification flag.
Do not modify production Firebase.
Do not restart services or clear data.

Leave the application ready for my manual testing.
```

AI-assisted actions
- Read the email shown on the active DEV verification screen only in memory and matched it to exactly one local Auth Emulator account. Retrieved that account's pending `VERIFY_EMAIL` action links and selected the latest entry in the Emulator response order.
- Validated the action link was an `http://127.0.0.1:9099/emulator/action` `verifyEmail` link, then followed the actual local link with an HTTP GET. No Auth user flag was directly edited.
- Tapped the app's `I have verified my email` control so FirebaseUser and its ID token reloaded through the Android SDK.

Verification
- Admin SDK read from the local Auth Emulator reports the matched user as `emailVerified=true`. The corresponding local `users/{uid}` Firestore profile exists. The DEV Profile screen now shows `Email verification confirmed.` and `Verified`.
- Auth, Firestore, trusted backend and model service health checks returned HTTP 200. No service was restarted, no data was cleared, production Firebase was untouched, and no email, UID, action code or link was recorded here. The app is left on Profile for manual testing. No commit or push occurred.
## M04 Campus Information query regression · 29 December 2026

User prompt, recorded verbatim

```text
I discovered a reproducible M04 Campus Information
query bug during manual acceptance testing.

Current behaviour:

1. Search KL Gate.
2. Search FSKTM.
3. Search KK10, which has no active reports.
4. The previous KL Gate and FSKTM reports remain
   displayed instead of showing no matching reports.
5. Leaving the page and returning sometimes produces
   a different result.

Inspect ReportsFragment.java, particularly
answerQuestion() and the public report listener.

Fix the actual root causes directly.

TASK 1 – Campus zone matching

The previously pushed implementation uses:

\`lower.contains(zone.getValue().toLowerCase(Locale.ROOT))\`

This may fail when users enter campus abbreviations.

Support:
- Full campus zone names
- Zone IDs
- FSKTM
- KK1 through KK13
- KL Gate
- PJ Gate
- Damansara Gate
- Case-insensitive matching
- Leading and trailing whitespace
- Relevant natural-language questions

Reuse the existing campus dataset and map search
logic where appropriate.

Ensure KK1 does not accidentally match KK10,
KK11, KK12 or KK13.

TASK 2 – Correct query results

Every search must replace the previous answer.

Expected behaviour:

KL Gate → Only relevant KL Gate reports.

FSKTM → Only relevant FSKTM reports.

KK10 → No active published reports for KK10,
if no reports exist.

abcdefg → Location or question not recognized.

Blocked roads → Only relevant blocked-road reports.

Show all reports → All applicable active reports.

Never return all reports simply because campus
zone matching failed.

Distinguish between:
- Recognized location without reports
- Unrecognized location
- Empty input
- Data loading
- Network failure
- No published reports

Never imply that a location without reports is safe.

TASK 3 – Data consistency

Review:
- publicItems.clear()
- Firestore snapshot listener lifecycle
- startReportListener()
- Advisory tab initialization
- Switching between Public, My Reports and Advisory
- Fragment recreation and asynchronous updates

Ensure Advisory always has access to current
authorized public report data regardless of the
previously selected tab.

Prevent stale results and asynchronous race conditions.

TASK 4 – UI corrections

The Most recent sorting dropdown is incorrectly
visible on the Advisory tab.

Hide all report-feed sorting and filtering controls
when Advisory is selected.

Improve the Campus Information interface.

Add optional quick-search chips for:
- KL Gate
- PJ Gate
- FSKTM
- Nearby incidents
- All active reports

Only include shortcuts with working functionality.

Use concise user-friendly responses.

TASK 5 – Regression testing

Test the following sequence without leaving the page:

KL Gate → FSKTM → KK10 → abcdefg → KL Gate

Also test:
- Lowercase queries
- Uppercase queries
- KK1 versus KK10
- Full zone names
- Natural-language questions
- Rapid repeated searches
- Returning from other tabs
- Screen rotation
- Empty and unavailable report data

Verify the actual results against Firestore Emulator
data, including the existing KL Gate and FSKTM reports
if they remain active.

Preserve all existing reports, accounts, votes,
subscriptions and local backend services.

Build and reinstall the DEV variant only.

Do not modify production Firebase.
Do not restart healthy services.
Do not commit or push yet.

Communicate in Chinese.
```

AI-assisted changes and decisions
- Added `CampusInformationQuery` to normalize and parse questions against existing campus zone IDs/names, parenthetical abbreviations and gate aliases. Phrase boundaries prevent KK1 from matching KK10–KK13. Explicit intents cover blocked roads, nearby and all active reports. Unrecognized input never falls back to the unfiltered feed.
- Refactored `ReportsFragment` to keep the public report listener independent of My Reports. Listener, view and UID generations reject late callbacks; each accepted public snapshot replaces the cache. Remote campus-name snapshots refresh names on already loaded report items. Query answers are recalculated for every question and snapshot. Saved tab and question state restore after view recreation.
- Added distinct empty, unrecognized, loading, no-published-data, no-active-report, permission and network/service messages. Copy avoids implying that no reports means a location is safe. Nearby results remain location-dependent.
- Hid feed filters and sort control for Advisory. Added KL Gate, PJ Gate, FSKTM, Nearby incidents and All active reports quick-search chips. Added pure-Java tests for parsing, exact filtering, empty data states and access/network error classification. Added the Emulator-backed UI smoke script `tools/firestore-tests/reports-query-ui-smoke.cjs`.
- This was a targeted correction and review of the existing M04 implementation. No human/student authorship is claimed.

Verification
- JBR 21.0.13.1 / Gradle 8.9 `:app:testDevelopmentDebugUnitTest`, `:app:assembleDevelopmentDebug` and `:app:lintDevelopmentDebug` succeeded. JVM results were 36/36. Lint had 0 errors and 11 warnings, eight dependency-version notices, one `MergeRootFrame` suggestion and two `Overdraw` notices. Existing MapLibre/Kotlin metadata 2.2.0 vs 2.0.0 diagnostics were printed during lint analysis, which still completed successfully.
- Reinstalled only `com.um.floodwatch.dev` with `adb install -r`, preserving app data. DEV and production package IDs remain installed. Full API 37 UI smoke passed the specified KL Gate → FSKTM → KK10 → `abcdefg` → KL Gate sequence, casing, KK1/KK10, gate/zone IDs, campus full names, natural-language questions, blocked-road and all-report filters, nearby guidance, quick chips, rapid searches, Public→Advisory return, empty input and rotation/scroll restoration.
- Read-only Firestore Emulator REST checks using the emulator owner test token found 18 campus zone documents and two published active projections: `J9FrwhdINc5vUJ87NEch` at `gate-kl`, and `lhBBlhzhGntGbe4RkI70` at `faculty-fsktm`. UI searches and checks were read-only. Auth/Firestore Emulator and the trusted-backend port remained listening. No report, vote, profile, subscription or production data was written. No service was restarted, and no commit or push occurred.

## 2026-12-29 | Final QA and implementation audit

**Request** The user requested a five-module compliance audit, fixes for Alerts empty-state timing and synthetic-demo labels, both-variant regression tests, docs/FINAL_AUDIT.md, and accurate AI usage records.

**Changes** Updated Alerts state rendering to wait for alert and subscription snapshots, show a retryable load error, and replace stale empty copy. Unified synthetic-demo inference and fallback labels across report, map and alert projections. Updated the local trusted backend to repair synthetic metadata on idempotent publication and added focused tests. Created docs/FINAL_AUDIT.md.

**Verification** JBR 21.0.13.1 / Gradle 8.9: development and production each passed 44/44 unit tests and assemble; lint completed with 0 errors and 11 warnings per flavor. Local service unit suite passed 14/14. JavaScript syntax and git diff --check passed.

**Not verified in this pass** Auth/Firestore/backend/model Emulator integration and rendered DEV UI. Ports 8080, 9099, 8787 and 8788 had no listeners, and ADB could not connect. No service was started or restarted. No production Firebase, data, billing or Git remote changes were made. Project Planning.pdf text extraction remained blocked by local reader access; this limitation is stated in the audit.

## 2026-12-29 | Phase 12 rehearsal

Requested Phase 12 stabilization only. AI assistance added sourced KL Gate history, interval-aware rainfall and forecast checks, DEV weather simulations, route context, and local Emulator snapshots. No earlier export was found. Backed up 18 zones before seeding four synthetic users, two reports, two votes, two advisories and three TEST ONLY gate overlays. No production writes.

Verified Auth and Firestore restoration after a controlled restart, all four logins and the DEV student profile. JDK 21 builds and JVM tests passed for both variants (53 each), local service tests 14/14, API 37 device tests 3/3 after fixing the initial map viewport. External DNS failed on the AVD. Live weather and uncached tiles remain unverified. Demo fixtures do not validate AI accuracy.

## 2026-12-29 · Phase 12 team release

Requested a private GitHub merge and DEV demo release. AI assistance prepared the Windows launcher and instructions, replaced local user paths in documentation, and reviewed the release inputs. JDK 21 built both Debug variants. JVM tests passed 53/53 per variant, backend tests 14/14, and lint reported 0 errors and 11 warnings per variant. DEV APK signature verified. A fresh installation on a teammate's PC remains untested.

## Shared Demo release packaging

**Prompts**
```text
那你帮我把能重建这个最终 Demo APK 的源码、Cloudflare Worker、人工审核工具和测试说明整理好 push 到我们的 GitHub，再把同一个 APK 放到 Release 给组员下载。不要上传 token、密钥或测试账号资料，还是不开 billing、不启用自动发布。
之前的屎没有必要的也可以清理掉
保持 Public，发布给组员下载
```

**Assistance** Codex prepared a shared-demo release from the accepted staging source, reviewed the release package for credentials and private data, made the existing reviewer portable, and consolidated the build and testing instructions. The original, previously accepted APK is the distribution artifact.

**Verification** Built both Android debug flavors, passed 53 JVM tests in each flavor, verified the original APK signature and hash, passed 24 Worker tests, ran a Wrangler dry-run, and verified the bundled reviewer against an isolated Firestore emulator. A fresh build had a different APK hash, while executable disassembly and resources matched in the comparison described in the release testing notes. No Firebase or Cloudflare deployments or billing changes were part of packaging.

## Shared Demo documentation refresh

**Prompt**
```text
那你帮我把 GitHub 的 documentation 都更新到最新版，先修首页 README 的下载指示，再更新 FR／NFR 的实测状态，把旧 DEV 文档标清楚。改好后开 PR 合进 main，Release 的 APK 不用换。
```

**Assistance and verification** Codex updated the homepage install instructions, rebuilt the 15-FR and two-NFR evidence matrix from the existing test record, and labelled historical Windows DEV instructions and audits. The updated local links were checked. This documentation update did not create new runtime test evidence or replace the released APK.

## Shared Demo acceptance documentation sync

**Prompt** 那你把最新的 FR／NFR 验收结果同步到 GitHub 文档，写清楚邮箱验证已通过、NFR01 只完成了并发查询测试。开 PR 合进 main，Release 继续用同一个 APK，billing 和自动发布也保持关闭。

**Assistance** Updated the requirements matrix, testing summary, and known limitations from the earlier device test records and the team's confirmation of fresh email verification. Distinguished 100 authenticated backend test identities from the separate warm UI observation on one APK instance. Added the verified offline cold-start scope. This documentation update creates no new runtime test evidence.

## Shared Demo manual vote tally

**Prompt** 那你继续帮我补还没完成的功能，先看后台推送、线上投票汇总和逐段导航里，哪些能在不换 Demo APK、不开 billing、不启用自动发布的情况下做，先做最重要的一项并验证。

**Assistance** Reviewed the released client's integration points and connected the existing community selection policy to a manual reviewer command with a preview. It changes only community fields on a current, manually published incident. Android source, released APK, Firestore rules, and deployment settings were unchanged.

**Verification** The existing community policy tests passed 4/4. An isolated Firestore emulator test produced 3 confirm votes and 1 cleared vote after simulated account eligibility checks, verified baseline preservation and repeat tally, and rejected expired DEMO and missing public records. Both Debug flavors built successfully and the distributed APK hash matched. A read-only production query found zero active non-DEMO manually published summaries. A live Firebase account eligibility check during tally and the corresponding change in the installed APK remain unverified.

## In-app reviewer design

**Prompt** 那你帮我做 App 内的 Reviewer 审核吧，让审核员能看待审核报告和照片，填理由后手动批准发布或拒绝。可以更新 APK，但最后还是只用一个版本，不开 billing，也不要自动发布。

**Assistance** Reviewed existing app, Firestore and Worker boundaries and documented a proposed Reviewer flow, authorization model and acceptance cases for team implementation. No in-app code or live configuration changed.

**Verification** Both existing Debug variants built successfully. The existing CLI reviewer passed an isolated Firestore emulator check for cancellation, atomic public projection and private audit record creation, duplicate protection and an expired synthetic entry without public photo or AI details. The proposed in-app queue, Reviewer authorization, photo access and rejection remain unimplemented and untested.

## In-app reviewer implementation

**Prompt** 不用管这个，你可以直接帮我做

**Assistance** Implemented the requested Reviewer screen and private photo route, with Firebase role checks, a terminal review record, and an atomic public projection for an explicit approval. Added focused permission and photo regressions. The user separately authorized the Firestore rules and existing Cloudflare Free Worker deployment and selected one verified UM reviewer. No reviewer identifiers or credentials were added to source control.

**Verification** Both Debug builds and 53 Android JVM tests per variant passed. All 25 Worker tests passed. Firestore emulator tests covered allowed approval and rejection, denied regular accounts and self-review, privacy field limits, and competing decisions. An Android emulator test opened the authenticated Reviewer queue and report detail with a local fixture. The production candidate installed over the previous APK, launched, and hid the entrance for a verified Visitor. Production Firestore rules and the existing Free Worker were updated. The specified role was verified. Worker health reported automatic publication disabled, and the anonymous reviewer-photo probe returned HTTP 401. No live report was approved or rejected. The live query found no recent active non-test reports from accounts other than the nominated reviewer. The GitHub release was not changed.

## Expired DEMO reviewer acceptance candidate

**Prompt** 那就加 DEMO 审核流程吧，我们两个都用同一个更新后的 APK。组员用移动数据上传两张合成图，我批准一条、拒绝一条。批准的只在 Public 显示为过期 DEMO，不上地图也不发提醒。组员的 UM 邮箱我确认后给你，验收通过再更新 GitHub Release，还是不开 billing、不自动发布。

**Assistance** Added an explicit synthetic flag at submission, a DEMO-specific reviewer decision, and an expired, labeled public projection enforced by Firestore. Preserved private photo access controls and excluded synthetic submissions from both map layers. The 1.1.1 candidate keeps the existing signing certificate. Updated the existing Free Worker and Firestore rules with billing and automatic publication disabled.

**Verification** The isolated Firestore policy test verified approved DEMO projection, rejected DEMO staying private, and denial of active or relabeled public DEMO writes. All 26 Worker tests and both Android unit test tasks passed. Two-device live acceptance remains pending until the second uploader's verified UM email and actual mobile data submissions are available. The GitHub Release remains unchanged pending acceptance.

## Temporary Visitor DEMO acceptance

**Prompt** 那如果组员的 UM 邮箱还没确认，可以先让指定的 Visitor 账号只上传两条 DEMO 给我审核吗？正式上报还是只限 UM，验收通过再更新 Release，不开 billing，也不要自动发布。

**Assistance and verification** Added a temporary operator-managed Visitor permission enforced by Firestore and the Free Worker. The exception allows two reserved, create-only DEMO report IDs. The permission grants no formal reporting or Reviewer rights. The nominated verified account received a 72-hour grant, with two slots remaining, verified by a read-back. Firestore emulator tests covered both allowed slots and denied third, unflagged, expired and unauthorized writes. All 27 Worker tests and both Android unit test tasks passed. The existing simulator's signed-in Visitor session showed a checked, disabled DEMO option after installing 1.1.2. No test report was submitted by automation, and the GitHub Release remains unchanged pending real two-device acceptance.

## Private photo upload for verified UM accounts

**Prompt** 那你帮我改成所有已验证的 UM 账号都能上传照片，不用一个个加名单，我还是用我的 Reviewer 账号手动审核。Visitor 继续只限两条 DEMO，用同一个 APK 验收通过后再更新 Release，不开 billing，也不要自动发布。

**Assistance and verification** Removed the extra per-account Worker roster check for verified UM accounts. Firestore ownership and the temporary two-slot Visitor gate still apply. All 27 Worker tests passed, including roster-free student and staff uploads, other-user denial, and the Visitor exception. Android assembled and the exact 1.1.2 APK hash remained unchanged. The existing Free Worker was deployed and reported uploads enabled and automatic publication disabled. Anonymous photo access returned HTTP 401. Read-only live checks found one approved, expired TEST ONLY DEMO with no public photo or corresponding alert and one pending DEMO without a public projection. No review decision or GitHub release change was made.

## Live DEMO approval and rejection check

**Prompt** 我已经用 Reviewer 拒绝了剩下那条 DEMO，待审核列表和 Public 都看不到它了。你帮我核对线上验收结果，确认通过后把同一个 1.1.2 APK 更新到 GitHub Release，还是不开 billing、不自动发布。

**Verification** Confirmed both reserved DEMO submissions and both human audit entries with the designated Reviewer. The approved DEMO had an expired TEST ONLY public projection without private fields. The rejected DEMO lacked a public projection. Both private photo and assessment keys were present in KV, and neither report had an associated alert. No private media content was fetched. The Worker reported automatic publication disabled. Mobile data usage at submission must be confirmed by the participants. The APK hash matched the acceptance artifact.

**Release** The user confirmed that uploads and review both used Wi-Fi, and accepted that scope as the release gate. Published the original signed 1.1.2 APK as the sole asset of the latest GitHub release. The downloaded asset SHA-256 and the public GitHub release digest matched the accepted local APK. No source changes were pushed during the release.

## v1.1.2 source and acceptance documentation sync

**Prompt** 那你帮我把能重建这个 1.1.2 APK 的源码、Worker 和 Firestore 规则同步到 GitHub，更新 README 和验收记录，写清楚这次是 Wi-Fi 通过、移动数据还没测。开 PR 合进 main，Release 继续用同一个 APK，不上传密钥或测试账号资料，billing 和自动发布保持关闭。

**Assistance and verification** Prepared the released Android source, Worker, Firestore rules and acceptance documentation. Reran the full Android build and JVM tests with local configuration. The rebuilt APK matched the published SHA-256. The Worker passed 27 local tests and a dry-run bundle, the Firestore emulator reviewer test passed, and the rules matched production. The release asset and deployed services were untouched.

## Verified Visitor formal reporting

**Prompt** 那就选第二个，让所有已验证的 Visitor 也能提交正式报告和照片，还是由 Reviewer 手动审核。可以更新 APK，但最后只用一个版本，验收通过再更新 Release，不开 billing，也不要自动发布。

**Assistance and verification** Updated the shared Android reporting entry point, Firestore rules and Worker ownership checks for verified Visitor formal submissions. The two-slot Visitor DEMO grant, UM voting policy and explicit Reviewer publication remain separate from formal submission. The isolated Firestore suite verified a Visitor could submit a formal report and the appointed Reviewer could approve it. The suite also verified that unverified accounts, forged owners and unauthorized review actions were denied. All 28 Worker tests passed, including the Visitor owner upload, private analysis and Reviewer photo retrieval.

**Candidate and deployment** Built both Android Debug variants and ran both JVM test tasks. The 1.1.3 candidate uses the previous signing certificate and installed over 1.1.2 in the Android emulator. The existing verified Visitor session opened the submission form. With explicit approval, deployed Firestore rules and the existing Free Worker. The live Worker health check confirmed uploads enabled, automatic publication disabled and anonymous photo access denied. Live end-to-end Visitor formal reporting remains pending. The published 1.1.2 APK remains the Release asset.

## Private Visitor acceptance with a synthetic photo

**Prompt** 那现在没有真实事件，我的 Visitor 两个 DEMO 名额也用完了。你能不能带我用同一个 1.1.3 APK 和合成图验收 Visitor 正式上报、私有照片和 Reviewer 审核？测试记录不要当真实事件发布，验收通过再更新 Release，还是不开 billing、不自动发布。

**Assistance and verification** Added a server rule for descriptions prefixed with `QA-113 `. The existing formal report and photo workflows still accept these reports, and Reviewer can privately reject them. Firestore denies an approval or a public projection, and the local CLI reviewer rejects the same marker. The Firestore emulator verified the submit, denied-approval and permitted-rejection sequence. The user authorized deploying the rule. Firebase reported a successful deployment. The original signed 1.1.3 candidate hash was verified. Live submission and rejection require the participants' app actions.

**Live acceptance and release** The user's screenshots showed the Visitor formal submission and private photo analysis. With explicit approval, applied the acceptance prefix to that KK2 report and preserved the original description and photo reference. Verified a private photo key and completed Gemma 4 analysis. The user confirmed the appointed Reviewer viewed the photo and rejected the report over mobile data. Verified the rejection and reason in the private audit, the absence of the Public projection and alert, and disabled automatic publication. Published the accepted APK as the sole asset of GitHub Release v1.1.3. The downloaded asset and GitHub digest matched the local candidate. The release tag points to the existing main snapshot.

## v1.1.3 source and acceptance documentation sync

**Prompt** 那你帮我把能重建 1.1.3 APK 的源码、Worker 和 Firestore 规则同步到 GitHub，更新 README 和验收记录，写清楚 Visitor 上报、私有照片和 Reviewer 移动数据拒绝都已通过。开 PR 合进 main，Release 保留同一个 APK，不上传密钥或测试账号资料，不开 billing、不自动发布。

**Assistance and verification** Updated the release documentation and prepared the Android, Worker and Firestore sources for main. Reran both Android Debug builds and 54 JVM tests per flavor. The rebuilt APK matched 1,175 of 1,176 ZIP entries and the remaining DEX disassembly matched after excluding input filenames. The 28 Worker tests, Wrangler dry run and isolated Reviewer policy test passed. The tracked Firestore rules matched production and live Worker health reported automatic publication disabled. The original published APK remains the installable artifact.

## v1.1.3 exact APK reproduction

**Prompt** 那你帮我查一下为什么重建的 APK 只有一个 DEX 不一样，能不能让 main 重建出来的文件跟 Release 的 1.1.3 SHA-256 完全一致？Release 继续用原来的 APK，不开 billing，也不要自动发布。

**Verification** Compared DEX string tables and found that only the compiler checksum table differed, affecting 28 synthetic lambda classes from ReportsFragment. A forced clean rebuild in a fresh Gradle process repeated the previous clean-build hash. In a separate worktree, built the 1.1.2 source merge at e1e95ad, then checked out the 1.1.3 source merge at 439c812 and repeated the same Gradle invocation without clearing the build outputs. Used the local Firebase client configuration, original signing configuration, JBR 21 and the documented Worker URL. The incremental build reproduced the original DEX and the entire release APK byte for byte. Verified the public asset digest. No commit, push, release edit or backend change was made.

## FR3.2 vote and tally verification

**Prompt** 现在我们还差什么没有验证 … 这个可以验证一下吗，我好像找不到哪里可以vote

**Verification** Inspected v1.1.3 vote button conditions. The live database had two published expired DEMOs and no active public report. An isolated emulator running the production Firestore rules accepted one CONFIRM and one CLEARED from two verified UM fixtures, and denied duplicate, Visitor, expired-report and unpublished-report votes. The existing manual tally tool, using simulated Firebase Auth account lookups, updated the public projection to 1/1 and CONFLICTING_EVIDENCE. No live report or vote was written, and the device end-to-end voting scenario remains pending.

## Android client vote verification and public report lifecycle

**Prompts** 那现在没有真实事件，可以用合成 DEMO 带我测一下手机上的 Confirm、Cleared 和人工计票吗？不要把测试记录当真实事件发布，尽量用同一个 1.1.3 APK，不开 billing、不自动发布，测完再更新验收记录。

继续，能不能不要分成什么demo和真实事件，全部统一当真实事件post在public不可以吗，然后admin可以手动删掉那些report，然后那些report3天后自动expired了消失

**Assistance and verification** Ran Confirm and Cleared in the Android emulator with the 1.1.3 Development flavor and two isolated Firebase Auth accounts. Explicitly confirmed the tally and checked the 1–1 result on the Public card. Implemented a single submission form and a Reviewer withdrawal action for 1.1.4. The public lifetime is 72 hours from publication. The Android Public feed and public Map layer hide expired reports while the Firestore vote rule and manual tally enforce the same cutoff. The Firestore emulator verified that an ordinary account cannot withdraw, the atomic Reviewer withdrawal requires its audit, a linked alert is disabled, and old or withdrawn reports cannot accept votes. Both Debug builds and JVM test suites passed. The 1.1.4 Android emulator regression repeated Confirm, Cleared and explicit tally and hid a 73-hour-old projection. Synthetic fixtures were used only in isolated tests. With explicit authorization, added the required Public query index and deployed Firestore rules. No live test incident was created. No release edit or source push was made.

## v1.1.4 exact APK lifecycle acceptance

**Prompt** 那你带我用同一个 1.1.4 APK 验收 Reviewer 手动撤下和 72 小时自动过期吧。现在没有真实事件，可以用隔离的合成报告测试吗？验收通过后再更新记录和 GitHub Release，还是不开 billing、不自动发布。

**Verification** Installed the original signed candidate on the Android emulator and used a separate instrumentation APK to select isolated Firebase emulators with a test-only app configuration. The Reviewer withdrew a synthetic report in the app. The local database retained the source and private reason and deactivated the linked alert. The second report crossed its deadline while Public was open and disappeared without a database change. The candidate hash matched before the run. The initial independent Android user had emulator connectivity and stability issues, so the completed run used the existing emulator with separate local Firebase state.

**Release** Published the accepted APK as the sole asset of the v1.1.4 GitHub Release. The draft download and published asset digest matched the tested candidate. GitHub main remained at the previous source snapshot. Billing and automatic publication remained disabled.

## v1.1.4 source sync

**Prompt** 那你帮我把 1.1.4 的 Android 源码、Worker、Firestore 规则和索引同步到 GitHub，更新 README、重建说明和验收记录，注明 Reviewer 撤下和 72 小时过期是在隔离环境通过的。开 PR 合进 main，Release 保留同一个 APK，不上传密钥或测试账号资料，不开 billing、不自动发布。

**Verification** Reran both Android Debug builds and both JVM test suites. All 1,176 APK ZIP entries and their compressed payloads matched the original artifact, with different entry ordering and whole-file hash. The Worker passed 28 tests and a Wrangler dry run. The checked-in Firestore rules matched the live rules, the required index was READY and automatic publication was disabled. The published asset digest remained unchanged.

## v1.1.4 exact rebuild documentation

**Prompts** 那你帮我查一下为什么 1.1.4 重建出来的 ZIP 条目顺序不同，能不能像 1.1.3 那样从 main 重建出 SHA-256 完全一样的 APK？Release 继续用原文件，不开 billing、不自动发布。

那你帮我把 1.1.4 逐字节重建的步骤和验证过的 SHA-256 更新到 GitHub 的重建说明，开 PR 合进 main。Release 保留原 APK，不上传密钥，不开 billing，也不要自动发布。

**Assistance and verification** Documented the three-build sequence and the standalone intermediate source patch. Ran both Windows command blocks from the guide verbatim in a new worktree. Both Debug variants and both JVM test suites passed. The resulting production APK matched the GitHub Release download byte for byte with SHA-256 `414f37bd0f85fc7945a334898ced11b1e1ff114ea25426ec1ce31d0277d87ce2`. Android signature verification passed on the earlier byte-identical rebuild. The procedure was verified with the original local signing and Firebase client configuration on Windows. Byte equality on other operating systems or with other signing inputs has not been verified.
