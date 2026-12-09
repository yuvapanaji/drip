# Putting Drip on Google Play: step by step

Everything the app needs is ready in this folder. What's left needs you: your own key and password,
your Google Play developer account, and your testers. Allow about an hour for steps 1–6, then 14 days of testing.

**Never upload "Drip Beta"** (the self-updating test version) to Play. Only the file made by `build-release.ps1`.

## 1. Make your upload key (once, ever)
1. Open the `Drip` folder in File Explorer, right-click an empty spot, choose **Open in Terminal**.
2. Run:
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\make-upload-key.ps1
   ```
3. Choose a password and write it down somewhere safe. Nobody else (Claude included) should type or see it.
4. Copy the folder `%USERPROFILE%\DripKeys` to a USB stick or a password manager. If this key is lost you
   can still ask Google to reset it, but it takes days.

## 2. Build the file you upload
```powershell
powershell -ExecutionPolicy Bypass -File .\build-release.ps1
```
After 5–15 minutes it opens the `release` folder with `drip-1.0.0.aab` (and `mapping-1.0.0.txt`, which Play
uses to read crash reports; it's already inside the .aab, so you don't need to upload it separately).

## 3. Turn on the privacy-policy web page
Play needs a public privacy policy link. It's already written (`docs/privacy.html`). Turn on the free GitHub
Pages site once: on github.com open **yuvapanaji/drip → Settings → Pages**, under "Build and deployment" pick
**Deploy from a branch**, branch **main**, folder **/docs**, then **Save**. A minute later this link works:
**https://yuvapanaji.github.io/drip/privacy.html** (Claude can do this for you if you say so.)

## 4. Create the app in Play Console (play.google.com/console)
1. **Create app**. App name: `Drip: Color Mixing Puzzle`. Default language: English (United States).
   App or game: **Game**. Free or paid: **Free**. Tick the declarations, then **Create app**.
2. The dashboard shows a "Set up your app" list. Answer each item like this:

| Play Console item | Answer |
|---|---|
| Privacy policy | `https://yuvapanaji.github.io/drip/privacy.html` |
| App access | All functionality is available without any access restrictions |
| Ads | No, my app does not contain ads |
| Content rating | Fill in the questionnaire: category **Game**, then answer **No** to every question (violence, fear, sexuality, gambling, drugs, language, user interaction/chat, location sharing, purchases). Expected: Everyone / PEGI 3 |
| Target audience | **13–15, 16–17 and 18+** (not under 13, which brings the stricter Families program) |
| News app | No |
| Data safety | Does your app collect or share user data? **No**. Is data encrypted in transit? Not needed (no data leaves the phone). Account deletion: not applicable (no accounts) |
| Government app | No |
| Financial features | My app doesn't provide any financial features |
| Health | My app doesn't have health features |
| Advertising ID | No, my app doesn't use advertising ID |

## 5. Store listing (Grow → Store presence → Main store listing)
- **Short and full description:** copy from `store/play-store-listing.md`.
- **App icon:** `store/art/icon-512.png`
- **Feature graphic:** `store/art/feature-graphic.png`
- **Phone screenshots:** all eight from `store/screenshots/` (1080×1920, Play's required 9:16 shape), in number order.
- **Category:** Game → Puzzle. **Tags:** Puzzle, Casual, Relaxing, Brain games, Offline.
- **Contact email:** required and shown publicly. Consider a separate address just for the game.

## 6. Closed test (required for new personal accounts)
1. **Test and release → Testing → Closed testing → Create track** (or use "Alpha").
2. **Testers:** create an email list with at least **12 people** (Gmail addresses of friends and family).
3. **Create release:** upload `release/drip-1.0.0.aab`. When asked about app signing, choose
   **Use Google-generated key** (Play App Signing). Release name: `1.0.0`. Release notes: "First test of Drip!"
4. **Review release → Start rollout**. Google reviews it (hours to a few days).
5. Send testers the **opt-in link** shown on the track. Each tester taps it, accepts, then installs from Play.
6. At least 12 testers must stay opted in for **14 days in a row**. Ask them to actually play: Google checks
   that testing really happened.

## 7. Go live
After 14 days the dashboard offers **Apply for production**. Answer the short questions about the test
(what testers liked, what you fixed). Once approved: **Production → Create release → add the same (or a newer)
.aab → Start rollout**. A staged rollout (say 20%) is a gentle start.

## Updating later
1. Raise `versionCode` (1 → 2 → 3…) and `versionName` (1.0.0 → 1.0.1…) in `app/build.gradle.kts`.
2. Run `build-release.ps1` and upload the new .aab as a new release on the same track.

## Re-making the art
- Icon: the launcher icon lives in `app/src/main/res/drawable/ic_launcher_*.xml`. After changing it, run
  `%USERPROFILE%\Android\jdk17\bin\java store\art\StoreArt.java` to redraw `icon-512.png` and the feature graphic.
- Screenshots: Claude can re-take them on the emulator (1080×1920 = 9:16, which Play requires; clean status bar). Ask "retake the store screenshots".

## What was checked (9 December 2026)
- Every screen scanned for screen-reader labels and 48dp tap targets; text contrast at least 4.5:1
  (menus and game screens); 200% text size, dark mode, phone landscape and "remove animations" all checked.
- The Play build has no internet permission; its only runtime permission is notifications (asked only when
  the Daily reminder is turned on). Targets Android 16 (API 36), so it meets Play's target-API rule.
