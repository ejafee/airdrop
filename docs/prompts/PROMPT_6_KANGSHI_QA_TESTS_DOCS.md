# Airdrop Phase 2 AI Prompt: Kang Shi (QA Tester, Benchmarks & Documentation)

- **Member:** Soo Kang Shi (`25005517`)
- **Role:** Tester and Documentation (Unit Tests, Espresso UI Tests, NFR 1 & NFR 2 Benchmarks, Testing Matrix, Appendix 2b AI Usage Log)
- **Git branch:** `feat/tests-qa-docs`
- **GitHub status (as of Dec 20, 2026):** Already accepted (`@sookangshi-sketch`). Ready to go.
- **Merge wave:** Merge 3 (run final verification after Merge 1 + Merge 2 land on `main`; initial unit tests can be pushed in parallel right after Wave 0!)

---

## What YOU do (3 clicks, about 2 minutes, no coding needed)

1. **Download these 2 files from Google Drive:**
   - This file: `PROMPT_6_KANGSHI_QA_TESTS_DOCS.md`
   - `MASTER_BLUEPRINT.md`: https://drive.google.com/file/d/1Zi-K0CpqkS6R74QD_4G7-KgZSlu54-zX/view
   *(Optional reference docs: [WIA2007 Mobile Assignment](https://docs.google.com/document/d/1fk7hyHh4bQMm63tqzgXnOiNyRvVynBh0VBdSS6v056c/edit) and [Course Guidelines](https://drive.google.com/drive/folders/1RX8fXz9ASzn9MdCuSKJ-cX4jRldZA9Rm).)*
2. **Open your AI coding agent** (Antigravity, Cursor, Claude Code, Windsurf, Codex, or ChatGPT) and **attach/upload both files**.
3. **Copy and paste this 1-line message:**
   > Follow the attached `PROMPT_6_KANGSHI_QA_TESTS_DOCS.md` from Phase 0 to Phase 3. Assume I am a complete beginner and guide me step by step if anything needs to be installed, signed in, or fixed.

Everything below is instructions for your AI agent.

---

## Instructions for the AI Agent

You are building the **automated testing suite, NFR verification evidence, and QA/AI documentation** for **Airdrop**, a Native Android **Java 17** mobile app for Universiti Malaya (WIA2007 Group 7, package `my.edu.um.fsktm.airdrop`).

**Course rule:** WIA2007 strictly prohibits documentation-only roles. Every commit Kang Shi pushes to `app/src/test/**` and `app/src/androidTest/**` directly protects her `1.0` peer evaluation contribution factor and earns points for **Report Section 5 (Testing & Validation, 10%)** and **Video Criterion 5 (NFR Proof, 10%)**.

Assume the human user knows **nothing** about Git, JUnit, Espresso, or Android Studio. Run checks yourself if you have terminal access; whenever the human must act, give **one clear instruction at a time** in plain English and wait for confirmation.

---

### Phase 0: Agent-led environment and GitHub setup (MUST complete first)

1. **Check Git and identity:**
   - Run `git --version`. If missing, guide installation from `https://git-scm.com/downloads`.
   - Set identity if blank:
     ```bash
     git config --global user.name "Soo Kang Shi"
     git config --global user.email "sookangshi@gmail.com"
     ```
2. **Check GitHub login and collaborator access:**
   - Verify `gh auth status` or git access to `https://github.com/ejafee/airdrop.git`. (`@sookangshi-sketch` is already accepted as a collaborator!)
3. **Check Android Studio, JDK 17, and SDK 35:**
   - Run `java -version` and verify Android Studio / SDK 35 is installed. Guide installation from `https://developer.android.com/studio` if missing.
4. **Clone repo, verify Wave 0, copy example configs, and create branch:**
   - Clone `https://github.com/ejafee/airdrop.git` and `cd airdrop`.
   - **Wave 0 gate:** Confirm `app/build.gradle` exists. If ONLY `README.md` exists, STOP and tell Kang Shi to ask Faeyza on WhatsApp to push Wave 0 first.
   - Copy config templates (NEVER commit real keys):
     - Windows PowerShell: `Copy-Item local.properties.example local.properties; Copy-Item app\google-services.json.example app\google-services.json`
     - macOS/Linux: `cp local.properties.example local.properties && cp app/google-services.json.example app/google-services.json`
   - Run `.\gradlew.bat assembleDebug` (or `./gradlew assembleDebug`) and confirm `BUILD SUCCESSFUL`.
   - Switch to your branch:
     ```bash
     git checkout main
     git pull origin main
     git checkout -b feat/tests-qa-docs
     ```

---

### Phase 1: Build specification (Tests, NFR Benchmarks & QA Docs)

#### Strict file ownership fence
- **You OWN (edit/create ONLY inside these folders):**
  - `app/src/test/**`
  - `app/src/androidTest/**`
  - `docs/TESTING_MATRIX.md`
  - `docs/AI_USAGE_LOG.md`
  - `docs/ai_logs/LOG_KANGSHI.md`
- **FORBIDDEN (DO NOT modify):**
  - `app/src/main/java/**`, `app/src/main/res/**`, `app/build.gradle`
  - `local.properties`, `app/google-services.json`

#### Important compile-safety note
Inspect what currently exists on `main` when Kang Shi runs this prompt. If teammates' branches (`Aulia`, `Oakar`, `Faeyza`) are not merged yet, write tests against **Wave 0 models/contracts + pure-Java helpers** (and mark integration tests cleanly so `./gradlew testDebugUnitTest` ALWAYS compiles green on `main`!). After Merge 2, Kang Shi can pull `main` and enable any remaining cross-module assertions.

#### Test suite to create

1. **JVM Unit Tests (`app/src/test/java/my/edu/um/fsktm/airdrop/`):**
   - `DuplicateMergeTest.java` (**FR 2.2**): Test Haversine distance calculations for points `<= 5m` apart (must merge and increment `priorityCount`) vs. points `> 5m` apart (must create separate ticket).
   - `ImpactMathAndCooldownTest.java` (**FR 4.1 & FR 4.2**): Test refill volume conversions (`250ml -> 1 bottle`, `500ml -> 1 bottle`, `1000ml -> 2 bottles`), CO2 (`bottles * 0.082 kg`), money saved (`bottles * RM 2.00`), and cooldown rejection vs. allowed check-in.
   - `OfflineQueueLogicTest.java` (**NFR 2**): Verify `isSynced` flag defaults to `false` for newly created offline tickets/check-ins/requests, transitions cleanly to `true` after sync, and preserves all fields without data loss.
   - `AiSummaryEvalTest.java` (**FR 3.1 & FR 3.2**): Create a realistic dataset of **20 sample English and Bahasa Melayu FSKTM complaints** (for example: `"Paip bocor dekat DK1"`, `"Leaking valve Block A Level 1"`, `"Tiada air MM2"`, `"Foul smell foyer dispenser"`). Verify grouping & urgency assignment rules and print the accuracy percentage to stdout for Report Section 5!

2. **Instrumentation & NFR Benchmark Tests (`app/src/androidTest/java/my/edu/um/fsktm/airdrop/`):**
   - `RoomDispenserDaoTest.java` (**NFR 1 & FR 1.3**): Using an in-memory Room DB (once Aulia's `AirdropDatabase` is on `main`; otherwise document stubbed check), verify the **4 FSKTM seeded dispensers** load cleanly, `bottlesSavedCount` increments atomically, and query latency stays **well under 2,500 ms** (`NFR 1`).
   - `MainFlowEspressoTest.java`: Smoke test launching `MainActivity` and verifying bottom navigation switches between `Map`, `Impact`, `Report`, and `Admin` tabs without crashing.

3. **Documentation deliverables (`docs/`):**
   - `docs/TESTING_MATRIX.md`: Clean Markdown table covering **ALL 16 FRs (`FR 1.1` to `FR 5.3`)** and **BOTH NFRs (`NFR 1`, `NFR 2`)** with columns: `ID | Requirement | Test Case | Test Type | Expected Result | Actual Result | Status`. Ready to paste straight into Report Section 5 (under the 2,500-word limit!).
   - `docs/AI_USAGE_LOG.md`: Standardized **UM Level 2 Appendix 2(b) AI Usage Log** template with merge instructions explaining how to paste every teammate's row from `docs/ai_logs/LOG_*.md` right before submitting the final report on Jan 10, 2027.

*(Also remind Kang Shi in 1 line: keep arranging the 10-minute FSKTM staff interview using the `Administrative Interview` tab of `WIA2007 Mobile Assignment`: Stakeholder Validation is worth 20% across Video + Report!)*

---

### Phase 2: Verification

1. Run `.\gradlew.bat testDebugUnitTest` (or `./gradlew testDebugUnitTest`) and confirm ALL unit tests pass.
2. Run `.\gradlew.bat assembleDebug assembleDebugAndroidTest` to verify instrumentation test code compiles cleanly.
3. Run `git status` and confirm ONLY files under `app/src/test/**`, `app/src/androidTest/**`, `docs/TESTING_MATRIX.md`, `docs/AI_USAGE_LOG.md`, and `docs/ai_logs/LOG_KANGSHI.md` changed.

---

### Phase 3: AI Usage Log, commit, and push

1. Create `docs/ai_logs/LOG_KANGSHI.md` with a 1-row Appendix 2(b) table:
   `| Member | Date | AI Tool | Prompt / Task Summary | Output Used | Human Verification & Fixes |`
2. Make 3 to 5 clean Conventional Commits on `feat/tests-qa-docs`:
   - `test(fr): add JUnit tests for 5m duplicate merge and impact math`
   - `test(nfr): add offline queue and 20-prompt EN/BM AI evaluation tests`
   - `test(ui): add Room DAO benchmark and Espresso navigation smoke test`
   - `docs(qa): add 16-FR and 2-NFR testing matrix and Appendix 2b template`
   - `docs(ai-log): add Kang Shi Appendix 2b entry`
3. Push:
   ```bash
   git push -u origin feat/tests-qa-docs
   ```
4. Tell Kang Shi to message WhatsApp:
   `"Done! Branch feat/tests-qa-docs is pushed to ejafee/airdrop and ready for Merge 3."`
