# AI Usage Log: Zareef

| Member | Date | AI Tool | Prompt / Task Summary | Output Used | Human Verification & Fixes |
| --- | --- | --- | --- | --- | --- |
| Zareef | 2026-12-29 | Claude Code (Claude Opus 5.6) | Phase 0: environment and GitHub setup (Prompt 1 below) | Repo cloned, local config files created (gitignored), branch `feat/ui-stitch-layouts` created. AI-run `gradlew assembleDebug` on unchanged Wave 0 code: BUILD SUCCESSFUL. No app files changed. | Confirmed the Android SDK path when asked. Ran the practice push and reported it showed `[new branch]`. |
| Zareef | 2026-12-29 | Claude Code (Claude Opus 5.6) | Map screen redesign from Stitch screen 1 (Prompts 8 and 10 to 18 below) | `fragment_map.xml`, `bottom_nav_menu.xml` icons, `themes.xml`, `strings.xml`, new chip colour files and icons. AI-run `gradlew assembleDebug`: BUILD SUCCESSFUL. | Chose option A, asked for a shorter card, simpler code, and matching colours for the Cold, Hot and Ambient chips. Reported checking on Medium_Phone: the chip row swipes, the chips change colour, the other tabs open and return to Map, and everything is readable. |

## Exact prompts

### Prompt 1 (2026-12-29)

````text
I'm Zareef, the frontend developer for https://github.com/ejafee/airdrop.
Clone it here, then read docs/prompts/PROMPT_1_ZAREEF_FRONTEND_UI.md and
docs/MASTER_BLUEPRINT.md. Do Phase 0 only, then stop.

These corrections override the prompt file:
1. The build file is app/build.gradle.kts, and Wave 0 is already on main.
2. The project uses compileSdk 37.
3. After copying local.properties.example, set sdk.dir to my real SDK path.
4. Improve the existing layouts. Keep every existing android:id, including
   tvItemUnitName, tvItemUnitMeta, tvCheckInTitle, tvCheckInTime,
   tvCheckInVolume, tvRank, tvLeaderName and tvLeaderScore.
5. Keep the nav_graph and bottom_nav_menu IDs identical, and keep
   mapFragment as the start screen.
6. Use #001C38 for text on the sky gradient, not white. All text needs at
   least 4.5:1 contrast, or 3:1 if large.
7. Make every button and chip at least 48dp high, and put text in strings.xml.
8. Work on one screen at a time. Offer me 2 design options before editing,
   explain what you changed, and wait for me to check it.
9. Save my exact prompts in docs/ai_logs/LOG_ZAREEF.md. I will tell you what
   I checked and changed. Never claim I tested something I haven't confirmed.
10. I'm on Windows. Use the JDK bundled with Android Studio for Gradle.
11. I haven't made a virtual phone yet, so guide me through that when needed.
12. 12. I don't know my Android SDK path. Find it on my laptop and confirm it with me.
    My project folder is E:\Software\Claude\WIA2007-MAD-Project-stuff
````

Follow-up: the AI asked whether to use `E:\Software\Android Studio Rabbit3-Patch1` as `sdk.dir`. Answer chosen: "Yes, use it (Recommended)".

### Prompt 2 (2026-12-29)

````text
It shows [new branch], so I have access. For this project only, set my Git
name to "Zareef Nabil Haider" and keep my siswa email. Then start Medium_Phone
if it isn't running, install the app on it and open it. Don't change any
layouts yet.
````

### Prompt 3 (2026-12-29, sent with an emulator screenshot)

````text
change my commit name to Zarraf not Zareef Nabil Haider
it just shows this, what am i supposed to do? i cant click on anything? whats up with that?
````

### Prompt 4 (2026-12-29)

````text
Yes, cold boot it
````

### Prompt 5 (2026-12-29)

````text
what background command is running and why are you stuck at updating log and repott
````

### Prompt 6 (2026-12-29)

````text
i was on the phone yea, why dont u test the phone one more time to double check
````

### Prompt 7 (2026-12-29)

````text
Show me the Git name and email that will be on my commits in this project.
Don't change anything.
````

### Prompt 8 (2026-12-29)

````text
now show me the designs you made for me to choose
````

### Prompt 9 (2026-12-29)

````text
before anything else go back to manual mode
````

### Prompt 10 (2026-12-29)

````text
i want option A but it takes too much of the screen right now. can you rework it?
````

### Prompt 11 (2026-12-29)

````text
Make one commit per screen, only after I've checked it and said it's OK.
give me a small list of stuff that was done and ask me what the commit title and message should look like, after i give it to you then ask me a final ask and then push
````

### Prompt 12 (2026-12-29)

````text
Keep the code simple enough for a second-year student to understand. Avoid
clever tricks and use the basic layouts from our lectures where they work.
After each screen, explain the main parts in plain English and ask me 2
questions to check I understand. Suggest one small change I can make myself.

redo it so it follows these requirements
no redo this step for the one ur asking for permission from me for first
````

### Prompt 13 (2026-12-29)

````text
Start and install
````

### Prompt 14 (2026-12-29)

````text
shouldnt we add colors to the icon of the hot and cold up top also?
````

### Prompt 15 (2026-12-29)

````text
can we make it so that when you choose cold thw whole button turns to the color of the ice color icon and when we choose hot the select button color is the color of the fire icon within which both the ice and fire icon will be white?
````

### Prompt 16 (2026-12-29)

````text
yea sure
````

(Reply to: "Do you want Ambient to turn green when selected, to match?")

### Prompt 17 (2026-12-29)

````text
1. Why FrameLayout and not LinearLayout?
cuz it lets things sit on top of each other. as the map fills the whole screen, with the filter buttons and the card floating over it. a linear layout would puts things one after another, so the map would have to share the space instead of sitting behind everything


2. What do 0dp and weight="1" do together?
In a horizontal row, layout_width="0dp" means "don't pick a width yourself". `layout_weight="1"` means "take the leftover space". soo the button will stretch out to fill whatever the other items leave, on any screen size. If two buttons both had weight 1, they'd split the space equally.

3. What did you check on the phone?
Only you can answer this one, because it goes in your log. Take 2 minutes and try:

* swiping to see if that works
* see if the buttons up top like ambient and hot and cold give feedback
* opening Impact, Report and Admin, then going back to Map
* checked that no text is cut off, and that nothing sits under the clock or the bottom menu
````

### Prompt 18 (2026-12-29)

````text
1. it swipes left to write
2. it does change color
3. it does open and we can get back to map
4. everything is readable
````

### Prompt 19 (2026-12-29)

````text
can we just add the ambient icon we have on the location map to the top?

after doing that make a commit with the following,

feat(ui): redesign map screen

added a preview card with status, water icons and a button.
made the filter chips higher and give each water type its own colour.
using the app's blue instead of the default purple.
````

(The Ambient icon was added after the checks in Prompt 18.)

### Prompt 20 (2026-12-29)

````text
remove the co authored by calude part
````
