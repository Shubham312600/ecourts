# eCourts AI — Indian Judicial Case Tracker & AI Legal Command Center (`v4.0.0`)

**eCourts AI** is a native Android application (Kotlin + Jetpack Compose + Material 3) built for Indian advocates, litigants, and legal clerks. It connects live to India's official **District Courts** (`services.ecourts.gov.in`) and **High Courts** (`hcservices.ecourts.gov.in`) portals while pairing them with an AI Command Center, an Animated AI Judge mascot, a Full-Screen AI Chat & Search reader, a Chrome-style Programmable App Scripts & Extensions engine, an on-device Legal Document Studio (`.docx` & `.pdf`), exact Reminder Alarms, and a 5-Widget Android Home Screen Suite.

---

## Complete Feature Summary (v1.0 → v4.0)

### 1. Live Official eCourts Portal Integration (`District Courts` & `High Courts`)
- **Dual Court Tier Selector**: Instant switching between **District Court** and **High Court** across all Indian states, districts, court complexes, and High Court benches.
- **10 Live Case Status Search Modes**:
  - **CNR Number** (16-character direct lookup + QR / barcode scan & smart clipboard CNR detector)
  - **Case Number**, **Party Name**, **Filing Number**, **FIR Number**, **Advocate Name**, **Act & Section**, **Case Type**, **Caveat**, and **Pre-Trial Application**
- **Live Cause Lists**: Fetch Civil & Criminal daily cause lists with court hall selection, date picker, and instant case drill-down.
- **Full 11-Section Case History View**: Case Details, Case Status, Petitioner & Advocate, Respondent & Advocate, Acts & Sections, FIR Details, Subordinate Court Information, History of Case Hearings, Interim Orders & Judgments, Transfer Details, and Court Location / Maps launcher.
- **In-App Official Court Order PDF Viewer & Exporter**:
  - Render official eCourts order PDFs natively inside the app with zoomable page rendering (`PdfRenderer`) and fallback A4 formatted order sheets.
  - Export directly to `Downloads/eCourts_Orders/`, share via `FileProvider`, or ask AI to explain any order in simple English.
- **Embedded Live Official Govt Portal Browser**: Full-featured WebView portal switcher with cookie-authenticated PDF downloads, query copy banner, and back/forward navigation.
- **Session & Token Diagnostics**: Real-time token rotation tracking, CAPTCHA binding status, and quick copyable diagnostic reports.

### 2. AI Legal Command Center, Animated AI Judge & Full-Screen Chat (`v4.0.0`)
- **Animated AI Judge Command Center**:
  - Seamless layered Compose Canvas AI Judge mascot integrated into the deep navy & electric-blue courthouse header.
  - **8 Real Event-Driven Animation States**: `IDLE`, `GREETING`, `LISTENING` (voice wave bars), `SEARCHING` (scanning aura & floating legal motifs), `THINKING` (cyan neural particles & pulsing rings), `RESPONDING`, `SUCCESS`, and `ERROR`.
  - Lifecycle-aware animation pausing and Reduced Motion / Master Control animation toggle.
- **1-Tap Full-Screen AI Chat Mode & In-Chat Search**:
  - Expands the AI conversation to full-screen reading mode by hiding the top app bar, bottom navigation bar/rail, debug HUD, and script ribbons while keeping the full bottom composer (Attach File, Voice Mic, Prompt Input, Send, and collapsible Quick Action chips).
  - **In-Chat Search Bar & Corresponding Filter Options**: Filter messages by `All`, `AI Replies`, `My Prompts`, or `Cases/Orders`, with live match counter and **Previous / Next match jump** navigation.
- **Autonomous AI Function Calling & Inline Court Lookups**:
  - Ask AI in plain English or via voice to search cases, switch court tiers, prepare cause lists, check hearing counts on any date, add reminders, mark court holidays, or explain court orders.
  - Interactive inline Court Selector & Live CAPTCHA cards directly inside the chat stream (with 1-tap CAPTCHA refresh & copy assistance).
- **Multimodal Document & Evidence Attachments**:
  - Attach **PDFs** (multi-page rendered vision analysis), **Images** (`JPG`/`PNG`/`WebP`), **Excel/CSV Spreadsheets** (`.xlsx`, `.csv`, `.tsv`), and **Word Documents** (`.docx`) up to 12 MB with bounded memory-safe streaming.
- **Rich Judicial Markdown Renderer**: Native scrollable Navy/Gold data tables, Indian court banners (`IN THE COURT OF...`, `PRAYER`, `VERIFICATION`), statutory citation & CNR highlighting, callout boxes, and code blocks.
- **Persistent Multi-Session AI Chat History**: Create, browse, resume, cross-reference, and delete AI chat threads stored locally and synced to Firestore.

### 3. My Cases Vault, Court Calendar, Reminders & Alarms
- **My Cases & Portfolio Manager**:
  - Save cases from any live search or cause list; group **Date-Wise** or **District-Wise**, search/filter, batch refresh saved cases for hearing/stage/order change alerts, and bulk delete safely.
  - **Advocate Case Extras**: Per-case Client Directory (name, phone, email), **1-Tap WhatsApp Client Hearing Updates**, Fee & Billing Ledger (agreed fee, billed/received entries, pending balance), and **Hearing Voice Notes** with AI summarization.
- **Interactive Court Calendar & Holiday Marker**:
  - Monthly judicial calendar highlighting hearings, pending reminders, and user-marked Court Holidays.
- **Exact Reminder Alarms & Auto Hearing Alarms**:
  - Full-screen lock-screen-capable ringing alarm (`ReminderAlarmActivity`) backed by a foreground audio/vibration service (`ReminderAlarmService`) with **Stop**, **Snooze 5m**, and **Mark Completed** actions.
  - **Automatic Hearing Alarms**: Optional evening-before and morning-of alarms automatically scheduled for every upcoming saved hearing, restored automatically across device reboots (`ReminderBootReceiver`).
- **5-Widget Android Home Screen Suite (`WidgetUpdateHub` + `WidgetMidnightRefreshReceiver`)**:
  1. **Today's Courtroom Docket (Scrollable 4×3)**: Scrollable `ListView` of all upcoming hearings with TODAY/TOMORROW/IN-XD badges, Today/Alarms/Cases counters, 1-tap Morning Brief, Refresh button, and tap-to-open Case deep links.
  2. **AI Quick Command & Search Bar (4×1)**: 1-tap home-screen launcher for Ask AI, Voice Mic (auto-starts speech recognition), Full-Screen AI Chat, CNR Number Lookup, Morning Brief, and Cause List.
  3. **Reminders & Deadlines Interactive Checklist (4×3)**: Scrollable pending reminders list with **on-widget `✓` check-off** (marks completed, cancels AlarmManager alarm, syncs live UI) and `+ Add` button.
  4. **Single Pinned Case Countdown Card (2×2 / 4×2)**: Configurable per-widget case picker (`PinnedCaseWidgetConfigActivity`) supporting multiple independent pinned cases with live countdown badge, unread change dot, cycle next (`›`), Open Case, and 1-tap Client WhatsApp Update.
  5. **App Scripts & Quick Actions Dock (4×1)**: 4 dynamic home-screen buttons populated from enabled App Extension Scripts (with Advocate Tool fallbacks: Morning Brief, Cause List, IPC↔BNS, Limitation Calculator).
  - Automatic midnight refresh (`00:01 AM`) + reboot sync keeps all countdowns accurate without opening the app.

### 4. Advocate Legal Toolkit & On-Device Document Studio
- **Legal Document Studio (`.docx` & `.pdf`)**:
  - Edit any AI-drafted legal application, bail/PR bond, legal notice, affidavit, or pleading in-app and export genuine Microsoft Word OOXML (`.docx`) and multi-page court-formatted A4 `.pdf` files to `Downloads/eCourts_Drafts/`.
- **Indian Law Converter (IPC ↔ BNS, CrPC ↔ BNSS, IEA ↔ BSA)**:
  - Instant offline cross-reference between legacy Indian criminal statutes and the 2023/2024 Bharatiya Nyaya Sanhita, Bharatiya Nagarik Suraksha Sanhita, and Bharatiya Sakshya Adhiniyam.
- **Indian Limitation Act (1963) Deadline Calculator**:
  - Built-in statutory presets (CPC Written Statements, Appeals, Revisions, SLPs, NI Act Sec 138/142, Consumer Complaints, Decrees) with automatic Section 12 certified copy exclusions and Section 4 Sunday + Court Holiday roll-forward.
- **Court Complex Locator**, **Local Case Vault Manager**, and **Google Drive Sync**:
  - Export complete Word case dossiers (`.docx`) and official court order PDFs directly into structured Google Drive folders per case title or local vault storage.

### 5. Gemini Brain, Master Control & Programmable App Scripts Engine (`v3.0` → `v4.0`)
- **Gemini Brain Adaptive Memory**: Pin, toggle, edit, and organize persistent legal practice facts, preferred courts, and drafting instructions automatically injected into AI conversations.
- **Master Control Customization**: Toggle judicial animations, compact bubbles, rich Markdown tables, AI tool badges, quick-action chips, theme modes (`System`/`Light`/`Dark`), and developer diagnostics.
- **Programmable App Scripts & Extensions Studio**:
  - **Sandboxed Custom JavaScript Runtime (`AppScriptJsRuntime`)**: Zero network/file/cookie access headless JS engine with strict timeout and persistent per-script storage.
  - **Dynamic UI Button Injection**: Scripts can inject and remove custom action buttons in the **Top Ribbon** or **Floating Bottom Bar** (`ui.addButton(...)`, `ui.removeButton(...)`).
  - **Structured Screen View Reader & Selector Engine (`ScreenSelectorEngine`)**: Read live sanitized screen state (`screen.getText()`, `screen.select(...)`, `#id`, `@label:`, `@section:`, dot/wildcard paths, and regex extraction) without ever exposing sensitive credentials, API keys, or CAPTCHA inputs.
  - **Automatic Custom Triggers**: Run scripts automatically on App Launch, Tab Switch, Screen Data Change, Search Results Loaded, Case Opened (Search, Cause List & My Cases), Before/After AI Prompt, Case Saved, Cause List Loaded, Civil/Criminal Switch, Interval Timer, or Custom Rule Match.
  - **AI Script Builder**: Generate runnable extension scripts from natural-language descriptions.

### 6. Authentication, Cloud Sync & Security
- **Firebase Authentication & Cloud Firestore**: Google Sign-In and Email/Password authentication with strict per-user `firestore.rules` isolation, schema validation, and Firebase App Check diagnostics.
- **Offline-First Atomic Local Persistence**: All reminders, AI chat histories, case extras, widget snapshots, AI memories, and App Scripts are written atomically (`.tmp` → rename) so unexpected process kills never corrupt user data.

---

## Tech Stack & Architecture
- **Language & UI**: Kotlin, Jetpack Compose, Material 3, Compose Canvas Animations
- **Architecture**: Single-Activity MVVM (`MainActivity` + `ECourtsViewModel` + immutable `StateFlow`)
- **Cloud & AI**: Firebase Auth, Cloud Firestore, Firebase App Check, Google Gemini API (`@google/genai` / REST), Google Drive REST API v3
- **Live Portal Layer**: `ECourtsLiveClient` + `ECourtsWebViewBridge` + `ECourtsHtmlParser`
- **Document & Alarm Engines**: Pure-Kotlin OOXML `.docx` generator (`CaseDocxBuilder`, `LegalDocumentExporter`), Android `PdfDocument` / `PdfRenderer`, `AlarmManager` + Foreground `ReminderAlarmService` + `AppWidgetProvider`

---

## Build & Release
- **Current Version**: `4.0.0` (`versionCode = 40`)
- **Local Debug Build**:
  ```bash
  ./gradlew :app:assembleDebug
  ```
  *(Builds cleanly even if `app/google-services.json` is omitted locally; place your real Firebase `google-services.json` in `app/` for full Firebase Auth/Firestore/Drive sign-in.)*
- **GitHub Actions CI/CD**: Automated signed APK builds and GitHub Releases configured in `.github/workflows/android-release.yml`.