# Airdrop Phase 2: Team Task Division and AI Prompt Guide

**Date:** Dec 20, 2026 (`14` days to Video Presentation on **Sun, Jan 3, 2027, 12:00 PM**; `21` days to Final Report on **Sun, Jan 10, 2027, 12:00 PM**; target Code Freeze: **Dec 28, 2026**).

You do **not** need to know how to code, set up Git, or configure Android Studio beforehand. Your AI agent will inspect your computer and walk you through every single step in plain English.

---

## 1. Start here (3 clicks, about 2 minutes)

1. **Wait for Faeyza's green light** on WhatsApp confirming **Wave 0** is pushed to `ejafee/airdrop` (so the repo has `app/build.gradle` instead of just `README.md`).
2. **Download the files listed in your row** of Section 4 below (`PROMPT_*.md` plus `MASTER_BLUEPRINT.md`, and `stitch_airdrop_campus_water_tracker.zip` if your row lists it).
3. **Upload those files into your AI coding agent** (Antigravity, Cursor, Claude Code, Windsurf, Codex, or ChatGPT) and paste this exact message:

> Follow the attached prompt file from Phase 0 to Phase 3. Assume I am a complete beginner and guide me step by step if anything needs to be installed, signed in, or fixed.

Your AI agent will handle checking Git, GitHub login/invite, Android Studio (JDK 17), cloning the repo, creating your branch, writing only your assigned files, testing the build, logging your AI usage, and pushing to GitHub.

---

## 2. GitHub access check (live status as of Dec 20, 2026)

Repo: [ejafee/airdrop](https://github.com/ejafee/airdrop) | Collaborator settings (Faeyza only): [Manage Collaborators](https://github.com/ejafee/airdrop/settings/access)

| Member | GitHub / Email | Status | What to do before coding |
| --- | --- | --- | --- |
| **Faeyza** (`24226508`) | `@ejafee` (`ashiraeja@gmail.com`) | Accepted (Owner) | Push Wave 0 to `main`, add Zareef once he sends his username/email, and merge Wave 1 PRs |
| **Kang Shi** (`25005517`) | `@sookangshi-sketch` (`sookangshi@gmail.com`) | Accepted | Ready. Verify `git config user.email` matches your GitHub email when your AI checks |
| **Yuda** (`24212069`) | `@YudaSK` (`kamalyuda4@gmail.com`) | Invite pending | Open Gmail or [repo invitations](https://github.com/ejafee/airdrop/invitations) and click **Accept invitation** |
| **Oakar** (`24209805`) | `@RORRE-ERROR` (`thettunoakar.tom@gmail.com`) | Invite pending | Open Gmail or [repo invitations](https://github.com/ejafee/airdrop/invitations) and click **Accept invitation** |
| **Aulia** (`24222534`) | `aulia.zulfadhli@gmail.com` | Invite pending | Search Gmail for `"ejafee/airdrop"` or `"GitHub"` and click **Accept invitation** |
| **Zareef** (`24206189`) | Not added yet | Missing invite | Send Faeyza your GitHub username or Gmail on WhatsApp (`"Bro, please add my GitHub to ejafee/airdrop: <username or email>"`), then click **Accept invitation** in your email |

*(Your individual AI prompt file also checks your GitHub access automatically during Phase 0 and reminds you if an invite still needs accepting.)*

---

## 3. Shared Drive and GitHub resource links

- **Phase 2 folder (all prompts and files):** [Phase 2 - Team Prompts & Resources](https://drive.google.com/drive/folders/1pBJBgxxWAYlFTV-ZvNudmqw2ftQyFYns)
- **Master Blueprint (shared contract):** [MASTER_BLUEPRINT.md](https://drive.google.com/file/d/1Zi-K0CpqkS6R74QD_4G7-KgZSlu54-zX/view)
- **UI Design Screens (all 6 Stitch HTML files):** [stitch_airdrop_campus_water_tracker.zip](https://drive.google.com/file/d/1H7OsR3oJaOrdY94QbaAq5-qLrZGPYFYh/view)
- **Live Project Master Doc (4 tabs):** [WIA2007 Mobile Assignment](https://docs.google.com/document/d/1fk7hyHh4bQMm63tqzgXnOiNyRvVynBh0VBdSS6v056c/edit)
- **Official Course Guidelines:** [guidelines folder](https://drive.google.com/drive/folders/1RX8fXz9ASzn9MdCuSKJ-cX4jRldZA9Rm)
- **GitHub Repository:** [ejafee/airdrop](https://github.com/ejafee/airdrop)

---

## 4. Six-member task division and AI prompt links

Every member owns separate folders so parallel work causes zero merge conflicts.

| Member | Role & Branch | Assigned Modules (FRs/NFRs) | Download Your AI Prompt | Upload These Extra Files to Your AI | Merge Wave |
| --- | --- | --- | --- | --- | --- |
| **Zareef** (`24206189`) | Frontend / UI (`feat/ui-stitch-layouts`) | All 6 Stitch screens in Material 3 XML, colors, drawables, `nav_graph.xml`, accessibility (Video Criterion 3) | [PROMPT_1_ZAREEF_FRONTEND_UI.md](https://drive.google.com/file/d/1k8fimvWbvE6sPn-zs12PonsZa-giFlwp/view) | `MASTER_BLUEPRINT.md` + **`stitch_airdrop_campus_water_tracker.zip`** *(all 6 HTML screens)* | **Merge 1** |
| **Aulia** (`24222534`) | Backend & DB (`feat/data-room-firebase`) | Room DB (5 entities/DAOs), Firestore/Storage/FCM, 5m merge, cooldown, **NFR 1 & NFR 2** offline sync | [PROMPT_2_AULIA_BACKEND_DATA.md](https://drive.google.com/file/d/1SWN6aZaNtEsItq3eiP05N7WCnyTS0Fdm/view) | `MASTER_BLUEPRINT.md` | **Merge 1** |
| **Yuda** (`24212069`) | Software Architect (`feat/map-fsktm-360`) | **Module 1 (`FR 1.1` to `FR 1.4` map flow)**: UM OSMDroid map, FSKTM 4-unit window, offline 360 Pannellum view | [PROMPT_3_YUDA_MAP_360.md](https://drive.google.com/file/d/1Sss9rVM81HwySC8LgIQwyqQkFgoS8Iq0/view) | `MASTER_BLUEPRINT.md` + `stitch_airdrop_campus_water_tracker.zip` *(screens 1, 2, 3)* | **Merge 2** |
| **Oakar** (`24209805`) | System Developer (`feat/report-impact`) | **Module 2 (`FR 2.1` to `FR 2.3`)**, **FR 1.4 form**, & **Module 4 (`FR 4.1` to `FR 4.3`)**: draggable pin, check-in, impact & leaderboard | [PROMPT_4_OAKAR_REPORT_IMPACT.md](https://drive.google.com/file/d/1OVZ7ohvGyH1GTv-9KRvC4VdEhg8jifyp/view) | `MASTER_BLUEPRINT.md` + `stitch_airdrop_campus_water_tracker.zip` *(screens 3, 4, 5)* | **Merge 2** |
| **Faeyza** (`24226508`) | PM, AI & Admin (`feat/ai-admin-auth`) | **Module 3 (`FR 3.1` to `FR 3.3`)**, **Module 5 (`FR 5.1` to `FR 5.3`)**, Auth & demo role switch | [PROMPT_5_FAEYZA_AI_ADMIN_AUTH.md](https://drive.google.com/file/d/1TsNvfBPYJPZT-c_bz753ZbX8V-JFPtNa/view) | `MASTER_BLUEPRINT.md` + `stitch_airdrop_campus_water_tracker.zip` *(screen 6)* | **Merge 2** |
| **Kang Shi** (`25005517`) | QA Tester & Docs (`feat/tests-qa-docs`) | JUnit 4 + Espresso tests, **NFR 1 & NFR 2** benchmarks, 20-prompt EN/BM AI eval, `TESTING_MATRIX.md`, Appendix 2(b) | [PROMPT_6_KANGSHI_QA_TESTS_DOCS.md](https://drive.google.com/file/d/1v4FnP1_lJgcU9KGy5fPRm5gsXQotlO3N/view) | `MASTER_BLUEPRINT.md` *(optional: `WIA2007 Mobile Assignment` & `guidelines`)* | **Merge 3** |

**Note for Zareef:** Yes, you need the Stitch HTML files. Upload `stitch_airdrop_campus_water_tracker.zip` (or the 6 unzipped `code.html` files) together with `PROMPT_1_ZAREEF_FRONTEND_UI.md` and `MASTER_BLUEPRINT.md`. Once Wave 0 is cloned, those same 6 HTML files also live inside `design/stitch/` in the repo so your AI can read them directly.

---

## 5. Five non-negotiable team rules

1. **Wait for Wave 0 on `main`:** Do not start coding against an empty repo containing only `README.md`. Wait until Faeyza announces Wave 0 is pushed (`app/build.gradle` exists on `main`).
2. **Stay inside your own folders:** Never edit files outside the owned paths listed in your prompt. This prevents merge conflicts when all 6 branches merge back into `main`.
3. **Never push secret keys:** `ejafee/airdrop` is public. Never commit `local.properties` (`GEMINI_API_KEY`) or `app/google-services.json`. Share real keys privately on WhatsApp/Discord only.
4. **Commit under your own GitHub account:** Push at least 3 to 5 commits on your own `feat/*` branch (including test code for Kang Shi; docs-only roles are forbidden). This protects your `1.0` peer evaluation multiplier and Report Section 7 proof.
5. **Log your AI usage (Appendix 2b):** Every member's AI creates its own separate file `docs/ai_logs/LOG_<YOURNAME>.md` so there are zero merge conflicts. Kang Shi merges all 6 rows into `docs/AI_USAGE_LOG.md` before the Jan 10 report deadline.
