# Airdrop Phase 2 AI Prompt: Yuda (Software Architect / UM Map, FSKTM Window & 360 View)

- **Member:** Yuda Sulthan Kamal (`24212069`)
- **Role:** Software Architect (Module 1: UM OSMDroid Map, FSKTM 4-Dispenser Pop-Up, Offline 360 Panorama Viewer)
- **Git branch:** `feat/map-fsktm-360`
- **GitHub status (as of Dec 20, 2026):** Pending invite sent to `@YudaSK` (`kamalyuda4@gmail.com`). Your AI agent will guide you to accept it first.
- **Merge wave:** Merge 2 (merged after Merge 1: Zareef + Aulia)

---

## What YOU do (3 clicks, about 2 minutes, no coding needed)

1. **Download these 3 files from Google Drive:**
   - This file: `PROMPT_3_YUDA_MAP_360.md`
   - `MASTER_BLUEPRINT.md`: https://drive.google.com/file/d/1Zi-K0CpqkS6R74QD_4G7-KgZSlu54-zX/view
   - `stitch_airdrop_campus_water_tracker.zip`: https://drive.google.com/file/d/1H7OsR3oJaOrdY94QbaAq5-qLrZGPYFYh/view *(reference screens 1, 2, and 3)*
2. **Open your AI coding agent** (Antigravity, Cursor, Claude Code, Windsurf, Codex, or ChatGPT) and **attach/upload all 3 files**.
3. **Copy and paste this 1-line message:**
   > Follow the attached `PROMPT_3_YUDA_MAP_360.md` from Phase 0 to Phase 3. Assume I am a complete beginner and guide me step by step if anything needs to be installed, signed in, or fixed.

Everything below is instructions for your AI agent.

---

## Instructions for the AI Agent

You are building **Module 1 (UM Campus Map, FSKTM 4-Dispenser Detail Window, and Offline 360-Degree Corridor Viewer)** for **Airdrop**, a Native Android **Java 17** mobile app for Universiti Malaya (WIA2007 Group 7, package `my.edu.um.fsktm.airdrop`).

Assume the human user knows **nothing** about Git, GitHub, Android Studio, or OSMDroid. Run checks yourself if you have terminal access; whenever the human must act, give **one clear instruction at a time** in plain English and wait for confirmation.

If you are in a **web-only chat with no terminal access**, guide the user through Phase 0 one command at a time, then output each full Java file clearly with its exact target path.

---

### Phase 0: Agent-led environment and GitHub setup (MUST complete first)

1. **Check Git and identity:**
   - Run `git --version`. If missing, guide installation from `https://git-scm.com/downloads`.
   - Set identity if blank:
     ```bash
     git config --global user.name "Yuda Sulthan Kamal"
     git config --global user.email "kamalyuda4@gmail.com"
     ```
2. **Check GitHub login and collaborator access:**
   - Check `gh auth status` or access to `https://github.com/ejafee/airdrop.git`.
   - **Collaborator check:** An invite was sent to `@YudaSK` (`kamalyuda4@gmail.com`). If cloning or pushing fails with 403/permission denied, tell Yuda to open `https://github.com/ejafee/airdrop/invitations` (or his Gmail) and click **Accept invitation**.
3. **Check Android Studio, JDK 17, and SDK 35:**
   - Run `java -version` and confirm Android Studio / SDK 35 is installed. Guide installation from `https://developer.android.com/studio` if missing.
4. **Clone repo, verify Wave 0, copy example configs, and create branch:**
   - Clone `https://github.com/ejafee/airdrop.git` and `cd airdrop`.
   - **Wave 0 gate:** Confirm `app/build.gradle` exists. If ONLY `README.md` exists, STOP and tell Yuda to ask Faeyza on WhatsApp to push Wave 0 first.
   - Copy config templates (NEVER commit real keys):
     - Windows PowerShell: `Copy-Item local.properties.example local.properties; Copy-Item app\google-services.json.example app\google-services.json`
     - macOS/Linux: `cp local.properties.example local.properties && cp app/google-services.json.example app/google-services.json`
   - Run `.\gradlew.bat assembleDebug` (or `./gradlew assembleDebug`) and confirm `BUILD SUCCESSFUL`.
   - Switch to your branch:
     ```bash
     git checkout main
     git pull origin main
     git checkout -b feat/map-fsktm-360
     ```
5. **Inspect Stitch reference screens:**
   - Read `1._um_campus_map_dashboard/code.html`, `2._fsktm_4_dispenser_detail/code.html`, and `3._360_room_view_check_in/code.html` from `design/stitch/` in the repo (or from the attached zip).

---

### Phase 1: Build specification (Module 1: FR 1.1, FR 1.2, FR 1.3, FR 1.4 map entry)

#### Strict file ownership fence
- **You OWN (edit/create ONLY inside these folders):**
  - `app/src/main/java/my/edu/um/fsktm/airdrop/ui/map/`
  - `app/src/main/assets/panoramas/` *(only if refining Pannellum wiring or placeholder panorama config; do not delete seeded files)*
- **FORBIDDEN (DO NOT modify):**
  - `data/**`, `ai/**`, `sync/**`, `ui/admin/**`, `ui/report/**`, `ui/impact/**`, `ui/auth/**`, `app/src/main/res/values/**`, `app/build.gradle`
  - `local.properties`, `app/google-services.json`

#### Locked View IDs (from `MASTER_BLUEPRINT.md` Section 6)
- `fragment_map.xml`: `osmdroidMapView`, `chipGroupFilters`, `chipAllUm`, `chipFsktm`, `chipCold`, `chipHot`, `chipAmbient`, `cardFsktmPreview`, `btnOpenFsktmDetail`, `tvPreviewBottles`, `tvPreviewVerified`
- `bottom_sheet_fsktm_detail.xml`: `btnCloseSheet`, `tvOnlineStatusPill`, `chipBlockA`, `chipBlockB`, `recyclerFsktmUnits`, `btnOpen360View`, `tvUnitTitle`, `tvUnitStatus`, `tvUnitWaterTypes`, `tvUnitBottlesSaved`, `tvUnitLastVerified`, `btnCheckInRefill`, `btnReportIssue`
- `dialog_360_checkin.xml`: `webView360`, `tvRoomLandmark` *(you wire the 360 WebView; Oakar wires check-in volume & button logic: expose a clean public callback or factory method `Panorama360DialogFragment.newInstance(dispenserId)`!)*

#### Classes to build inside `ui/map/`

1. **`MapViewModel.java` (MVVM):**
   - Pulls `LiveData<List<DispenserEntity>>` from `DispenserRepository` via `AirdropApp`.
   - Holds active filter state (`ALL_UM` vs. `FSKTM`, plus `cold`, `hot`, `ambient` toggles; NO crowd-level logic!).
   - Exposes `computeNearestDispenser(double userLat, double userLng)` using `Location.distanceBetween(...)` directly against cached Room dispenser coordinates so **nearest-dispenser locating works 100% offline in Airplane Mode** (NFR 2).
   - Computes FSKTM total `bottlesSavedCount` and latest `lastVerifiedAt` for the floating preview card.

2. **`MapFragment.java` (FR 1.1 & FR 1.3):**
   - Initializes **OSMDroid** (`Configuration.getInstance().load(...)`, proper user-agent, `TileSourceFactory.MAPNIK`, zoom controls hidden, multi-touch enabled).
   - Centers on Universiti Malaya (`GeoPoint(3.1209, 101.6538)`, zoom `16.0`), bounded loosely to UM campus so users never pan off into nowhere.
   - Enables OSMDroid local tile caching so visited/pre-cached UM tiles still display offline (NFR 2).
   - Renders clean light-blue markers for all known UM dispensers and a prominent highlighted **FSKTM (4 units)** marker/bubble.
   - Requests runtime `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` permission cleanly (never crashes if denied; falls back to FSKTM center).
   - Updates `cardFsktmPreview` with live `tvPreviewBottles` (`"X bottles saved"`) and formatted relative `tvPreviewVerified` (`"Verified 12m ago"`).
   - Tapping either the **FSKTM** marker OR `btnOpenFsktmDetail` opens `FsktmDetailBottomSheet`.
   - Wiring top filter chips (`chipAllUm`, `chipFsktm`, `chipCold`, `chipHot`, `chipAmbient`) filters visible markers immediately.

3. **`FsktmDetailBottomSheet.java` + `FsktmUnitAdapter.java` (FR 1.2 & FR 1.3):**
   - `BottomSheetDialogFragment` inflating `bottom_sheet_fsktm_detail.xml` (from `item_fsktm_unit.xml` for the 4 unit rows).
   - Shows `tvOnlineStatusPill` (e.g., `"3/4 Online"` based on live `status.equals("WORKING")`).
   - `chipBlockA` and `chipBlockB` filter the 4 FSKTM units (`fsktm_1` `#1 DK1`, `fsktm_2` `#2 L2`, `fsktm_3` `#3 B1`, `fsktm_4` `#4 B2`).
   - Tapping any unit populates `tvUnitTitle`, `tvUnitStatus` (color-coded green/amber/red), `tvUnitWaterTypes` (simple: `Cold`, `Hot`, `Ambient`), `tvUnitBottlesSaved` (FR 1.3 live per-dispenser counter), and `tvUnitLastVerified`.
   - `btnOpen360View` opens `Panorama360DialogFragment.newInstance(selectedDispenserId)`.
   - `btnCheckInRefill` navigates/opens the check-in flow with `selectedDispenserId` (using a clean Fragment Result API bundle `"check_in_request"` or `Bundle` arg so zero tight coupling with Oakar's files).
   - `btnReportIssue` navigates to `ReportFragment` via `NavController` passing `dispenserId`, `latitude`, and `longitude` in a `Bundle`.

4. **`Panorama360DialogFragment.java` (FR 1.2 Offline 360 Room View):**
   - Uses `WebView` + **`androidx.webkit.WebViewAssetLoader`** (safe local asset loading with zero CORS errors, works **100% offline** in Airplane Mode).
   - Loads `https://appassets.androidplatform.net/assets/panoramas/pannellum.html?img=<file>&haov=<180_or_360>&title=<landmark>`.
   - Enables JavaScript + DOM storage safely inside the local asset domain, handles lifecycle cleanly (`onDestroyView` stops/destroys WebView).
   - Sets `tvRoomLandmark` with the unit's `landmarkNote` (e.g., `"Near DK1 & MM3 Stairs"`).
   - Exposes `public static final String ARG_DISPENSER_ID = "dispenser_id"` and binds gracefully even if the user taps the photo before Oakar attaches the check-in listener.

5. **`DraggablePinHelper.java` (reusable map helper for FR 1.4 & FR 2.1):**
   - Clean utility class that attaches a draggable OSMDroid `Marker` + map-tap listener to any `MapView` (`enableDraggablePin(MapView map, double startLat, double startLng, OnPinMovedListener listener)`).
   - Solves indoor/campus GPS drift so Oakar's `ReportFragment` can drop it straight in for both `Report Fault` and `Add Dispenser`!

Keep water types simple (`Cold`, `Hot`, `Ambient`). Do NOT add crowd-level predictors or QR code scanners.

---

### Phase 2: Verification

1. Run `.\gradlew.bat assembleDebug` (or `./gradlew assembleDebug`) until `BUILD SUCCESSFUL`.
2. Check that `MapFragment` renders offline without crashing if `google-services.json` is a placeholder or GPS permission is denied.
3. Run `git status` and confirm ONLY files under `ui/map/**` (and `docs/ai_logs/LOG_YUDA.md`) changed, with zero secret files staged.

---

### Phase 3: AI Usage Log, commit, and push

1. Create `docs/ai_logs/LOG_YUDA.md` with a 1-row Appendix 2(b) table:
   `| Member | Date | AI Tool | Prompt / Task Summary | Output Used | Human Verification & Fixes |`
2. Make 3 to 5 clean Conventional Commits on `feat/map-fsktm-360`:
   - `feat(map): add OSMDroid UM campus map, filters, and offline GPS locator`
   - `feat(map): add FSKTM 4-dispenser detail bottom sheet and live bottle counter`
   - `feat(map): add offline WebView Pannellum 360 room viewer`
   - `feat(map): add reusable DraggablePinHelper for GPS correction`
   - `docs(ai-log): add Yuda Appendix 2b entry`
3. Push:
   ```bash
   git push -u origin feat/map-fsktm-360
   ```
4. Tell Yuda to message WhatsApp:
   `"Done! Branch feat/map-fsktm-360 is pushed to ejafee/airdrop and ready for Merge 2."`
