# AI Usage Log: Thet Htun Oakar

| Member | Date | AI Tool | Prompt / Task Summary | Output Used | Human Verification & Fixes |
|---|---|---|---|---|---|
| Thet Htun Oakar | 27 Dec 2026 | Claude Code (Claude Opus 5.6) | Gave the AI agent the full text of `docs/prompts/PROMPT_4_OAKAR_REPORT_IMPACT.md` and the repo link, and asked for step-by-step guiding to build Module 2 (fault report, helpdesk tracker), the FR 1.4 Add Dispenser form and Module 4 (check-in, impact tracker) | All Java in `ui/report/` and `ui/impact/` (24 files) and this log were written by the AI | **TO BE COMPLETED BY OAKAR.** No human check is recorded yet. The section below lists what the AI agent tested. It does not count as human verification. |

## Tested by the AI agent (not human verification)
- `assembleDebug` succeeds. 108 unit and screen tests pass. They are kept outside the repo, because the test folders belong to Kang Shi.
- Ran on two Android emulators, Android 8 and Android 16: fault report, new dispenser, check-in, impact screen, no internet, location refused, camera refused, rotation, and the app being closed by Android while the camera was open.
- Trial merge with `feat/map-fsktm-360` (local only): it builds, "Report Issue" fills in the form, and a check-in from the 360 view is saved after adding one line to `MapFragment`.
- A second AI agent reviewed the code. Its important findings were fixed, each checked by a test or on an emulator.
- Main bugs found and fixed: the old pin was reused after sending, so the next fault would have been merged into the wrong ticket; the check-in sheet crashed on a phone without WebView; the app crashed when the phone could not store a camera photo; location search kept running after leaving the screen; a slow AI scan replaced a bottle size chosen in the meantime.

## Not yet tested or finished
- Never run on a real phone, or on Android 17.
- The "Merged with existing ticket" message was only checked by unit tests, because the placeholder repository never merges tickets.
- The AI bottle scan was never run with a real Gemini key. Only the "could not read the bottle size" path ran on an emulator.
- Not tested with the real Firebase and Room code, which is not merged yet.
- A fault photo stays on the phone, because the ticket model has no field for it. The button says so.
- Check-ins from the 360 view are saved only after the Impact tab is opened, until `CheckInHelper.listen(this);` is added to `MapFragment.onViewCreated`.
