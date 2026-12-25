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

==================================================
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