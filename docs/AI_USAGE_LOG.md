# Appendix 2(b): AI Usage Log (WIA2007 Group 7 — Airdrop)

> **Course Policy (Universiti Malaya Level 2 — Limited Usage):** Generative AI tools may be used for brainstorming, drafting boilerplate code, refining academic tone, and summarizing technical concepts, provided every member contributes original engineering judgment, verifies and tests generated output, and declares usage transparently here.
>
> **Deadline:** Consolidate all 6 members' verified rows before Final Report submission on **Sunday, Jan 10, 2027 (12:00 PM)**.

---

## How to Merge Teammate Logs Before Submission

To prevent Git merge conflicts during Phase 2, each teammate keeps their own entry in `docs/ai_logs/LOG_<NAME>.md`. Before exporting Appendix 2(b) into the final report:

1. Pull the latest `main` branch (`git checkout main && git pull origin main`).
2. Open every file inside `docs/ai_logs/`:
   - `LOG_FAEYZA.md` — Present (verified)
   - `LOG_AULIA.md` — Present (verified)
   - `LOG_YUDA.md` — Present (verified)
   - `LOG_OAKAR.md` — Present (**action needed:** Oakar must replace `"TO BE COMPLETED BY OAKAR"` with his own human verification steps before Jan 10!)
   - `LOG_ZAREEF.md` — **Pending** (remind Zareef to add his file after Merge 1 / before Jan 10!)
   - `LOG_KANGSHI.md` — Present (verified and pasted below)
3. Copy each teammate's single row from their `LOG_<NAME>.md` table into the consolidated table below (or append rows if a member ran multiple AI sessions).
4. Remove any `*(Pending)*` placeholder markers once all 6 rows have confirmed human verification.
5. Paste the final table into **Appendix 2(b)** of the WIA2007 Final Report (appendices do **not** count toward the 15-page / 2,500-word main body limit).
6. Summarize the team's overall AI usage and verification process in **Report Section 4(c)** (`2–4` concise sentences).

---

## Consolidated Appendix 2(b) Table

| Member | Date | AI Tool | Prompt / Task Summary | Output Used | Human Verification & Fixes |
| --- | --- | --- | --- | --- | --- |
| Muhammad Faeyza Ashira (`24226508`) | 2026-12-20 | Antigravity | Wave 0 Android Java MVVM scaffold, locked models/interfaces, Stitch HTML integration, seed data, offline 360 viewer | Gradle Kotlin DSL scripts, `model/*`, repository/AI interfaces, baseline XML + View IDs, `seed_dispensers.json`, `pannellum.html` | Verified `./gradlew assembleDebug testDebugUnitTest` passed and checked `git status` excludes secret files |
| Muhammad Faeyza Ashira (`24226508`) | 2026-12-31 | Antigravity | Implement `feat/ai-admin-auth` (`PROMPT_5_FAEYZA_AI_ADMIN_AUTH.md`): Module 3 (`GeminiAiService` + `LocalFallbackSummarizer`), Module 5 (`AdminDashboardFragment`, adapters, KPIs), and `LoginFragment` | `ai/LocalFallbackSummarizer.java`, `ai/GeminiAiService.java`, `ui/admin/*`, `ui/auth/LoginFragment.java` | Verified Gemini REST endpoint (`gemini-3.5-flash-lite:generateContent` with `x-goog-api-key`) via Context7 docs, confirmed zero API key logging, matched locked View IDs, ran `gradlew.bat assembleDebug testDebugUnitTest`, and checked strict ownership fence via `git status` |
| Muhammad Aulia Zulfadhli Sjamsudin (`24222534`) | 2026-12-29 | Antigravity | Implement Phase 2 backend & offline data layer (`feat/data-room-firebase`): Room DB + 5 DAOs + seed loader, Firestore/Storage/FCM helpers with local fallback, repositories (FR 1.3, 1.4, 2.2, 2.3, 4.1, 5.1, 5.2), and NFR 2 `OfflineSyncWorker` + `NetworkMonitor` + `GeoUtils` | `data/local/*`, `data/remote/*`, `data/repository/*`, `sync/*` | Reviewed file ownership boundaries (`git diff` empty on Wave 0 files, secrets gitignored); verified `.\gradlew.bat assembleDebug testDebugUnitTest` passed (`BUILD SUCCESSFUL`) |
| Yuda Sulthan Kamal (`24212069`) | 2026-12-26 | Claude (Sonnet 5.6) | Step-by-step setup and Module 1 implementation (`feat/map-fsktm-360`): UM campus map, FSKTM 4-dispenser pop-up, offline 360 view, draggable pin helper | `ui/map/*` (`MapViewModel`, `MapFragment`, `FsktmUnitAdapter`, `FsktmDetailBottomSheet`, `Panorama360DialogFragment`, `DraggablePinHelper`) | Built and tested on Samsung A55 (map, Hot filter, pop-up, Block filters, Report Issue, 360 view, and Airplane mode). Fixed JDK setting, status bar overlap on filter chips, button colors, and location permission revocation crash |
| Thet Htun Oakar (`24209805`) | 2026-12-27 | Claude Code (Claude Opus 5.6) | Implement `feat/report-impact` (`PROMPT_4_OAKAR_REPORT_IMPACT.md`): Module 2 (fault report, helpdesk tracker), FR 1.4 Add Dispenser form, and Module 4 (check-in, impact tracker) | 24 Java files in `ui/report/` and `ui/impact/` | ***(Pending human sign-off by Oakar — see `docs/ai_logs/LOG_OAKAR.md` before Jan 10 submission)*** |
| Zareef Nabil Haider (`24206189`) | *(Pending)* | *(Pending)* | *(Pending — paste from `docs/ai_logs/LOG_ZAREEF.md` once committed)* | `app/src/main/res/**` layouts, theme, colors, drawables, navigation | *(Pending human verification summary from Zareef)* |
| Soo Kang Shi (`25005517`) | 2027-01-01 | Antigravity | Followed `PROMPT_6_KANGSHI_QA_TESTS_DOCS.md` (Phases 0–3): verified environment & merged `main`, wrote 4 JVM unit test suites (FR 2.2 merge, FR 4.1/4.2 math & cooldown, NFR 2 offline queue, FR 3.1/3.2 20-prompt EN/BM AI eval), 2 `androidTest` files (Room NFR 1 benchmark & Espresso 4-tab smoke test), `TESTING_MATRIX.md` (16 FRs + 2 NFRs), and Appendix 2(b) `AI_USAGE_LOG.md` template. | `app/src/test/java/my/edu/um/fsktm/airdrop/{DuplicateMergeTest,ImpactMathAndCooldownTest,OfflineQueueLogicTest,AiSummaryEvalTest}.java`, `app/src/androidTest/java/my/edu/um/fsktm/airdrop/{RoomDispenserDaoTest,MainFlowEspressoTest}.java`, `docs/TESTING_MATRIX.md`, `docs/AI_USAGE_LOG.md`, `docs/ai_logs/LOG_KANGSHI.md` | Verified `.\gradlew.bat assembleDebug`, `.\gradlew.bat testDebugUnitTest` (`25/25` PASS; `AiSummaryEvalTest` 20 EN/BM prompts: Topic `100.0%`, Urgency `95.0%`, Empty `100.0%`, Overall `98.3%`), and `.\gradlew.bat assembleDebugAndroidTest` (`BUILD SUCCESSFUL`). Fixed `MainFlowEspressoTest` permission descriptor cleanup (`closeQuietly` → try-with-resources). Confirmed strict file ownership fence and zero secret files staged via `git status`. Attempted headless emulator run (`emulator-5554` reported `unauthorized`), cleaned up process, and documented AVD execution instructions plus `MapFragment` `CheckInHelper.listen(this)` QA finding honestly in `TESTING_MATRIX.md`. |

---

## Blank Template Row (For Any Additional AI Sessions)

```markdown
| <Full Name (Matric)> | <YYYY-MM-DD> | <Tool & Model> | <Short prompt / task summary> | <Files / output kept> | <What you personally tested, checked, and fixed> |
```
