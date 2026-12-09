# CLAUDE.md: Drip (context for AI sessions)

Owner is not technical: explain plainly, give exact steps. App is headed for Google Play: keep it Play-ready.
Owner wants the UI fun, uncluttered (never "science lab"), with smooth high-quality animations.
Never show hex codes or ΔE to players (the debug screen only).

## Stack
Kotlin 2.2.21 · AGP 8.13.2 · Gradle 8.14.3 · KSP 2.3.4 · Compose BOM 2025.10.00 (+ material3-window-size-class)
· Room 2.8.5 · DataStore Preferences 1.2.1 · WorkManager 2.11.2. minSdk 26, compile/targetSdk 36, JDK 17. Material 3 only as a base.
One activity, MVVM (activity-scoped ViewModels + StateFlow). Custom nav (no navigation library): `nav/DripNav.kt`.
Play build: only POST_NOTIFICATIONS (asked when the reminder is turned on) + WorkManager's automatic ones
(its FOREGROUND_SERVICE + SystemForegroundService are removed in the manifest). Fonts: Fredoka + Nunito variable TTFs (res/font), OFL texts in assets/licenses.
Toolchain on this PC: `%USERPROFILE%\Android\{jdk17,sdk,gradle-8.14.3}`. Bash: `export JAVA_HOME=/c/Users/srini/Android/jdk17`;
`export MSYS_NO_PATHCONV=1` for adb. Emulator AVD `binnder_pixel` (API 35). R8 builds take ~15 min while the
emulator runs; run them in the background. Slow screenshots of animations: `adb shell settings put global animator_duration_scale 10`.
Debug builds log each Endless recipe (logcat tag `Drip`). Write non-ASCII text (emoji) with Write/Edit, never python heredocs.
Test the reminder: `cmd alarm set-time` to 18:01, then `cmd jobscheduler run -f -n androidx.work.systemjobscheduler <pkg> <id>`. Long-press the Home logo opens the debug mixer (debug only).

## Folders (app package com.srini.drip; engine package com.srini.drip.engine)
- engine: Pigment(+Palette), Recipe, Rgb, PaintMixer, ColorScience, SeededRandom, TargetGenerator(+DailyTargets,
  EndlessTargets, ZenTargets, RushTargets), EndlessGame, DailyRun(+ShareText), Modes (RushGame, RecipeQuiz),
  Fun (ColorNames, PaintFacts, StreakTitles), Scoring, Streaks, Hints, SaveCodec. 64 tests.
- app: `DripApp`/`AppContainer` (daily repo, stats, progress, settings, sound, `today` flow, `resets` flow)
  · `data/` Room `DailyRecord`(date ISO PK, bestScore, attempts, bestMixColor ARGB, perTargetMatches CSV, completed, assisted),
  DataStores: settings / stats (endless best, total drops) / progress (encoded runs in progress)
  · `game/GameStage` shared game screen (glass, blobs, assist bar, celebrations, card slot) · `game/Endless*`
  · `daily/Daily*` (+RunSummaryScreen) · `home/` · `history/` (pager calendar) · `settings/` · `onboarding/`
  · `modes/` Rush, Zen, Quiz (screen + VM each) · `notify/Reminders` (+ReminderWorker, 18:00 periodic)
  · `game/ResultCards` (ResultCard with auto-advance, DripCard, FinalScoreCard, PaletteBanner, FactBubble)
  · `game/glass/` Glass canvas, AGSL SwirlShader (API 33+, fallback gradient), Tilt sensor · `audio/SoundFx` (PCM synth)
  · `ui/` theme/fonts, Adaptive (window size class), MenuScaffold, Buttons (PaintBlob, DripPill, RoundIconButton), icons, PaintBurst,
  Buddy (`DripBuddy` mascot "Dot", moods), Toaster (`LocalToaster`, pop-ups), Indicators (MatchDrops, WeekStrip, StreakBadge).
- applicationId `com.srini.drip` (permanent once on Play); debug suffix `.debug`. versionCode 1, versionName 1.0.0.

## Build flavors and OTA (dimension "channel")
- `play` → "Drip": offline, notification permission only, signed with upload key (`keystore.properties`). `bundlePlayRelease`.
- `beta` → "Drip Beta", id `com.srini.drip.beta`: self-updating from GitHub. `src/beta/AndroidManifest.xml` adds
  INTERNET + REQUEST_INSTALL_PACKAGES + FileProvider (`${applicationId}.updates`, cache/updates/).
  versionCode = env `DRIP_VERSION_CODE` (CI: 1000 + run number), versionNameSuffix `-beta.<code>`,
  signed by env `OTA_STORE_FILE`/`OTA_STORE_PASSWORD` (alias `ota`). Debug build type → "Drip Dev".
- Repo: public `yuvapanaji/drip` (owner chose public so the app can download without credentials).
  `.github/workflows/beta.yml`: on push to main (and manual) → `:engine:test assembleBetaRelease` → GitHub Release
  `beta-<code>` with `drip.apk` + `update.json` {versionCode, versionName, notes (commit subject), sha256, apkUrl}.
  Skips with a warning if secrets `OTA_KEYSTORE_BASE64` / `OTA_STORE_PASSWORD` are missing (set by `setup-ota.ps1`;
  key in %USERPROFILE%\DripKeys\drip-beta.jks).
- App side: `update/AppUpdater` (main) + `createUpdater()` per flavor (play → null; beta → `GithubUpdater`).
  Checks `BuildConfig.UPDATE_BASE_URL` + `update.json` (Home on open, throttled 30 min; Settings → Updates forces),
  downloads, verifies SHA-256, opens the system installer (ACTION_VIEW). `UpdateCard` on Home.
  Local test: build betaDebug with `-PupdateBaseUrl=http://10.0.2.2:8000/` (debug-only cleartext config in src/debug)
  and serve update.json + drip.apk with `python -m http.server 8000 --bind 127.0.0.1`. Verified v1→v2 on emulator.
- Commits in this public repo use the GitHub noreply email (repo-local git config), not the owner's Gmail.

## Rules and numbers
- Glass max 12 drops. Each target has a Palette of 4 paints (16 paints: base R,Y,B,W,K keep ordinals 0–4, then
  Tangerine O, Leaf G, Plum P, Bubblegum N, Sky S, Butter U, Teal T, Lime L, Berry M, Cocoa C, Ash A).
  Sets: Classic(R Y B W) Sunset Ocean Garden Candy Desert (daily + Endless rounds 1/3/5/7/9/11), Midnight (has black, Endless 15+),
  Storm (Endless 18+). Recipe encode always writes base five ("R1Y4B0W0K0") + non-zero extras.
- Mix: every paint is a vector (r,y,b,w,k); drops summed → RYB counts scaled to max 1 → trilinear Gosset-Chen cube (W=(1,1,1) R=(1,0,0) Y=(1,1,0) B=(.163,.373,.6)
  RY=(1,.5,0) RB=(.5,0,.5) YB=(0,.66,.2) RYB=(.2,.094,0)) → lerp to white by white/total → lerp to black by black/total.
- Match % = clamp(100 − ΔE00×2.5, 0, 100), 1 decimal (D65 Lab).
- Targets: recipe 2–10 drops, ≥2 colors, ≤2 black, GCD-reduced; reject muddy (chroma<15, L<20, L>96) and ΔE<15 vs previous.
- Daily (from 2026-12-09): seed yyyyMMdd, 5 targets; #1 Classic, then the 4 other daily sets shuffled
  (SeededRandom(seed*31+17)); maxDrops min(10, 4+i). Before that date: legacy 8 classic targets (pinned by test).
  Target score = match + 10 thrifty bonus if 1 ≤ drops ≤ recipe drops AND match ≥ 50 (`Scoring.earnsThriftyBonus`);
  max = colors × 110 (550). Unlimited attempts,
  best counts. Attempt is counted on the first Done of a run. Calendar swatch = best-matching mix of the best run.
- Endless: need 80%+1/round (max 96). 3 lives. Pass → +round(match), next round. Miss → −1 life, new color, same round.
  Target i uses RNG seed*1_000_003 + i*7_919. maxDrops = min(10, 4+(round−1)/2). Palette picked from unlocked sets
  (a set is shown on the round it unlocks). Combo: consecutive great (≥95) passes; bonus 10×(combo−1), max 50;
  every 3rd combo step restores a life (max 3). Save format v2 (v1 still decodes for classic recipes).
- Rush: 60 s, pass ≥80 → round(match) + streak bonus; +3 s great / +1 s pass. Zen: no score, maxDrops 6.
  Quiz: 6 questions, 3 recipe options (decoys mutate the real recipe).
- Streak: consecutive local dates with a finished run; alive until today ends. Share: one color emoji per target (ColorNames.emoji)
  + ✨ (≥95) / 💧 (≥85); never squares (owner: too Wordle-like). Streak titles + milestones in Fun.kt.
- Assist (setting): live match % + hint (start with / needs more / too much / too light / too dark / so close).
  Daily records made with assist get `assisted=true` (small marker in calendar, "· assist" in share text).

## Key decisions (why)
- Engine is a JVM module: forces "no Android imports", fast tests. Own PRNG so daily puzzles never change;
  `dailyTargetsAreStableAcrossVersions` pins 2026-12-08's (legacy) recipes. Only change deliberately.
- Daily cut from 8 to 5 (owner: 8 felt long); paint sets add variety; result cards auto-advance to keep it snappy.
- Liquid drawn in exact mix color, no shading → a perfect match truly disappears. Blob buttons get shading only.
- Games in progress saved (debounced 150 ms) via SaveCodec to DataStore; resumed on launch. Stats written per round.
- Daily run that started yesterday is discarded when the Daily screen is re-entered on a new day (finishing across
  midnight while on screen still counts for the start date). `today` flow re-checks the date every 20 s.
- Reset all data clears Room + stats + progress (keeps settings) and emits `resets` so open games restart.
- Slosh is deliberately subtle (0.45 × gravity slope). Reduce-motion (animator scale 0) disables fall/swirl/slosh/burst.
- Release: R8 + resource shrink; signing from `keystore.properties` (gitignored) made by `make-upload-key.ps1`;
  key lives in %USERPROFILE%\DripKeys (outside OneDrive). Play App Signing expected.
- Accessibility rules (audited 2026-12-09, keep them): menu text never below alpha 0.7 (4.5:1 on Paper/PaperDeep/Ink);
  text on target/paint colors is solid `contentColorOn()` = white or `DripColors.OnColorDark` (pure black: worst
  mid-tone still 4.58:1; `prefersDarkContent` compares against black). A group with its own spoken label uses
  `clearAndSetSemantics` (after `clickable`, which keeps the action) so children aren't read twice; decorative
  badges next to text (StreakBadge) are cleared. Tap targets ≥ 48dp (calendar cell = whole cell). `GameTopBar` title
  takes weight(1f) so the clock/score never wrap at 200% text. Home hides the Daily card until `state.loaded`.
- Launcher icon = "Dot" mascot on an indigo→violet gradient: `store/art/make_icon.py` writes the three
  `res/drawable/ic_launcher_*.xml` layers; `StoreArt.java` renders the Play icon/feature graphic FROM those XMLs
  (only absolute M L C Q Z path commands). `--preview <png>` shows circle/squircle/themed masks.
- Play build share text ends with the Play Store link (`BuildConfig.SHARE_URL`; empty in beta).

## Status
- [x] M1 engine + tests + debug mixer · [x] M2 Endless visuals/animations · [x] M3 Daily, Room, resume
- [x] M4 Home, History calendar, stats, Share · [x] M5 Onboarding, Settings, assist, sound, haptics
- [x] M6 large fonts (200%), tablet portrait/landscape, phone landscape, dark mode, resume after kill (all checked on emulator)
- [x] M7 icon + store art (store/art, StoreArt.java), R8, signing scripts, listing + privacy policy (store/)
- [x] OTA: Drip Beta flavor + GitHub Actions releases + in-app updater (tested end to end; owner's phone runs it)
- [x] Fun pass: 16 paints/8 sets, Daily 5, combos, Rush/Zen/Quiz, mascot, pop-ups, color names, facts,
  drop-style match indicators + streak badge (no squares), 6 pm reminder (checked on emulator 2026-12-09)
- [x] Phone landscape for the new screens: Home, Quiz and FinalScoreCard go two-column when
  heightSizeClass == Compact (`MenuScaffold(maxWidth)`, `DripCard(maxWidth)`). Zen result card never auto-advances.

- [x] Play prep (2026-12-09): a11y/UX audit + fixes, new icon + feature graphic, 8 screenshots in `store/screenshots/`
  (1080×1920: Play requires exactly 9:16; `wm size 1080x1920` + demo-mode status bar), `store/PLAY-LAUNCH.md` owner guide, `docs/` Pages site with privacy policy.

## Next steps / ideas
Done 2026-12-09: GitHub Pages on (main, /docs; privacy URL https://yuvapanaji.github.io/drip/privacy.html live);
Play Console app created (developer account "ShriCodes", package com.srini.drip, en-US, Game, Free, Play's automatic
protection on). Play Console forms filled 2026-12-09: privacy URL, sign-in (none), ads (no), target 13+, data safety
(no data), government/financial/health (none), advertising ID (no), trader status (not a trader for Drip), category
Game→Puzzle, contact email, listing texts (draft), content rating done (Everyone / PEGI 3 / all ages). Still open:
listing images (icon, feature graphic, 8 screenshots: owner uploads; the in-app browser can't upload files). Settings now has a "Privacy policy" row
(Play requires an in-app link; opens the Pages URL in the browser). Owner next: make-upload-key.ps1 +
build-release.ps1, closed test with 12 testers for 14 days. Possible later: more languages (strings are inline English in Compose), widgets,
a monthly "palette" share image, Baseline Profile module for faster cold start.

## Known issues
- Before Play launch decide whether to keep the beta flavor (it must never be uploaded to Play: Play disallows
  self-updating apps and REQUEST_INSTALL_PACKAGES for games).
- Debug builds start slowly on the emulator (5–15 s); release (R8) is much faster.
- UI strings are hard-coded English (not in strings.xml), so translating needs a pass first.
- A tap in the first ~100 ms of a blob's bouncy entrance may miss (starts at 40% size).
- Project lives in OneDrive: if a build fails with "file locked", pause OneDrive sync or move the folder.
