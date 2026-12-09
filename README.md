# Drip

A calm Android color-mixing game. The target color fills the screen; a glass sits in the middle.
Add paint drops until the glass matches so well it seems to vanish. Every color has its own set of 4 paints
(Classic red/yellow/blue/white, Sunset, Ocean, Garden, Candy, Desert, Midnight, Storm).
Modes: Daily 5 (the same 5 colors for everyone each day), Endless (combos, paint sets unlock as you climb),
Rush (60 seconds), Zen (no score) and Recipe Quiz. Palette calendar, streak badges, stats, Share, Dot the mascot,
pop-up cheers and an optional 6 pm reminder. No ads, accounts or tracking.

**Status:** All 7 milestones done (version 1.0.0), plus automatic "Drip Beta" updates from GitHub. See `CLAUDE.md`.

Three versions of the app come out of this project:

| Name on phone | What it's for | Updates |
|---|---|---|
| **Drip** | Google Play. Fully offline; only asks for notifications if you turn on the reminder | through Google Play |
| **Drip Beta** | your own phones before launch | **itself, from GitHub**, every time you push to `main` |
| **Drip Dev** | quick testing over USB | `run-on-phone.ps1` |

## Automatic updates (Drip Beta)

How it works: every push to `main` on GitHub (repo `yuvapanaji/drip`) makes GitHub's build robot test and build a
signed Drip Beta and publish it under **Releases**. Drip Beta checks for it when you open the app and shows a
**New version ready** card on Home (also Settings → Updates). Tap **Update** → Android asks **Update?** → done.
Your progress is kept.

One-time setup (on this PC):
1. Open the `Drip` folder in File Explorer → right-click → **Open in Terminal**, then run:
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\setup-ota.ps1
   ```
   Choose a password when asked (write it down) and back up `%USERPROFILE%\DripKeys`.
2. Wait about 10 minutes, then on your phone open **https://github.com/yuvapanaji/drip/releases/latest**,
   tap **drip.apk**, and install it (allow your browser to install apps when asked). This is the only manual install.
3. The first time you tap **Update** inside the app, Android asks to allow Drip Beta to install apps: allow it once.

To ship an update: commit your change and push to `main` (or ask Claude to). A few minutes later every phone with
Drip Beta sees the update. Watch builds at https://github.com/yuvapanaji/drip/actions.

## Run it on your phone (Windows)

One-time phone setup:
1. Settings → About phone → tap **Build number** 7 times (Samsung: About phone → Software information → Build number).
2. Settings → System (or the main Settings list) → **Developer options** → turn on **USB debugging**.
3. Plug the phone into the PC with a USB cable. On the phone, tick **Always allow from this computer** and tap **Allow**.

Each time you want the newest version:
1. Open the `Drip` folder in File Explorer, right-click an empty spot → **Open in Terminal**.
2. Paste this and press Enter:
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\run-on-phone.ps1
   ```
3. When it says **Done!**, **Drip Dev** is open on the phone (a test copy that sits next to Drip / Drip Beta).

## Publish to Google Play

1. **Once ever:** make your private upload key (you choose the password):
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\make-upload-key.ps1
   ```
   Back up the `%USERPROFILE%\DripKeys` folder somewhere safe.
2. **Every release:** build the Play Store file:
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\build-release.ps1
   ```
   It creates `release\drip-<version>.aab`.
3. Follow **`store/PLAY-LAUNCH.md`**: every Play Console screen in order (listing, content rating, data safety,
   closed test with 12 testers for 14 days, going live). Texts: `store/play-store-listing.md`. Icon and feature
   graphic: `store/art/`. Screenshots: `store/screenshots/`. Privacy policy web page: `docs/privacy.html`
   (served by GitHub Pages at https://yuvapanaji.github.io/drip/privacy.html once Pages is on).
4. For each update, raise `versionCode` and `versionName` in `app/build.gradle.kts` first.

## Build and test by hand

```powershell
$env:JAVA_HOME="$env:USERPROFILE\Android\jdk17"; $env:ANDROID_HOME="$env:USERPROFILE\Android\sdk"
```
- `.\gradlew.bat :engine:test`: game-rule unit tests (64 tests)
- `.\gradlew.bat assemblePlayDebug`: Drip Dev APK → `app/build/outputs/apk/play/debug/`
- `.\gradlew.bat bundlePlayRelease`: signed Play bundle (needs `keystore.properties`)
- `.\gradlew.bat assembleBetaRelease`: Drip Beta (normally built by GitHub, see above)

Tools (already on this PC): JDK 17 and Android SDK 36 in `%USERPROFILE%\Android`. Android Studio also works: open this folder.

## Folder map

```
Drip/
├─ engine/                 Pure Kotlin game rules (no Android), unit-tested
│  └─ src/main/kotlin/com/srini/drip/engine/
│     PaintMixer, ColorScience   paint mixing (RYB), CIEDE2000 matching
│     Pigment                    16 paints + the 8 paint sets (Palette)
│     TargetGenerator            seeded targets (daily, endless, zen, rush)
│     DailyRun, EndlessGame      Daily and Endless rules (combos)
│     Modes                      Rush and Recipe Quiz rules
│     Fun                        color names, paint facts, streak titles
│     Scoring, Streaks, Hints    numbers, streaks, assist hints
│     SaveCodec                  saving games in progress
├─ app/src/main/java/com/srini/drip/
│  ├─ MainActivity, DripApp      start-up, theme, app container
│  ├─ nav/                       screen switching with animations
│  ├─ home/ daily/ game/         Home, Daily Run, Endless + shared game stage
│  ├─ modes/                     Rush, Zen, Recipe Quiz
│  ├─ notify/                    optional daily reminder (WorkManager)
│  ├─ game/glass/                the glass: drops, splash, swirl shader, tilt
│  ├─ history/ settings/ onboarding/
│  ├─ data/                      Room history, DataStore settings/stats/progress
│  ├─ audio/                     sounds synthesized in code
│  ├─ update/                    updater interface (Beta updater in app/src/beta, none in app/src/play)
│  ├─ ui/                        theme, fonts, buttons, icons, confetti, Dot the mascot, pop-ups, streak badge
│  └─ debug/                     developer color mixer (debug builds only)
├─ app/schemas/                  database schema history (for safe upgrades)
├─ store/                        Play launch guide, listing text, privacy policy, screenshots,
│                                art (StoreArt.java draws the Play icon + feature graphic; make_icon.py writes the launcher icon)
├─ docs/                         small website for GitHub Pages: privacy policy page
├─ .github/workflows/beta.yml    GitHub build robot: push to main → new Drip Beta release
├─ setup-ota.ps1                 one-time Drip Beta key + GitHub secrets setup
├─ run-on-phone.ps1              build + install Drip Dev on a USB phone
├─ make-upload-key.ps1           create your Play upload key (once)
├─ build-release.ps1             build the signed .aab for Play
├─ README.md                     this file
└─ CLAUDE.md                     compact notes for AI coding sessions
```
