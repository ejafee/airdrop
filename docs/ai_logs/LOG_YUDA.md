# AI Usage Log: Yuda Sulthan Kamal (24212069)

| Member | Date | AI Tool | Prompt / Task Summary | Output Used | Human Verification & Fixes |
|---|---|---|---|---|---|
| Yuda Sulthan Kamal | 26 Dec 2026 | Claude (Sonnet 5.6) | Step-by-step help with project setup, Module 1 (UM campus map, FSKTM 4-dispenser pop-up, offline 360 view, draggable pin helper) and debugging | AI-written Java: MapViewModel, MapFragment, FsktmUnitAdapter, FsktmDetailBottomSheet, Panorama360DialogFragment, DraggablePinHelper | Built and ran on a Samsung A55. Tested the map, Hot filter, pop-up, Block filters, Report Issue button and 360 view. Tested map, pop-up and 360 view in Airplane mode. Fixed with AI guidance: wrong Java (JDK) setting, filter buttons under the status bar, button colours, and a crash after location permission was removed (delayed the permission request, then retested). |

## Not yet tested or finished
- DraggablePinHelper builds but is not yet used by the Report screen.
- Check-in sends its data, but saving it is not connected yet.
- 360 photos are placeholders.
- Offline map only shows areas that were viewed before.