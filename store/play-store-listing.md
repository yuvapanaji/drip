# Google Play listing for Drip

Copy these into Play Console (Grow → Store presence → Main store listing).

## App name (max 30 characters)
Drip: Color Mixing Puzzle

## Short description (max 80 characters)
Mix paint drop by drop until your glass vanishes. A calm daily color puzzle.

## Full description (max 4000 characters)
The whole screen is your target color. A glass sits in the middle. Add drops of red, yellow, blue and white until your mix matches so well the glass seems to disappear.

Drip mixes like real paint: blue and yellow make green, red and white make pink. Every color can be made, and after each round you see the secret recipe, so you get better at reading color every day.

DAILY 8
• Eight new colors every day, the same for everyone.
• Play as often as you like. Only your best run counts.
• Use no more drops than the secret recipe for a thrifty bonus.
• Build a streak and share your result as a row of colored squares.

ENDLESS
• Rounds never end, but the bar keeps rising.
• Three lives. Black paint joins the palette at round 15.
• Chase your best score.

YOUR PALETTE
• A calendar that turns every finished day into a swatch of your best mix.
• Streaks, averages, best scores and total drops poured.

CALM BY DESIGN
• No timers, no ads, no accounts, no tracking. Works fully offline.
• Soft drips and chimes, gentle haptics, and paint that sloshes when you tilt your phone.
• Assist mode shows the live match and hints like "needs more yellow". Great for learning and for color-blind players.
• Dark menus, large text support, screen reader labels, and a "remove animations" friendly design.

Pour slowly. Make it vanish.

## Category and tags
- App category: Game → Puzzle
- Tags (pick up to 5): Puzzle, Casual, Relaxing, Brain games, Offline

## Graphics checklist
- App icon 512×512: `store/art/icon-512.png`
- Feature graphic 1024×500: `store/art/feature-graphic.png`
- Phone screenshots (2–8, at least 1080 px tall): take them on your phone (Power + Volume down) of
  Home, a mix in progress, the "Vanished!" card, the run summary, and the History calendar.

## Content rating questionnaire (IARC)
Answer "No" to violence, fear, sexuality, gambling, drugs, bad language, user interaction, sharing location,
and digital purchases. Expected rating: Everyone / PEGI 3.

## Target audience
Choose 13+ (or 18+) unless you want to enter the Families program. Picking under-13 ages adds extra policy
requirements; the app is suitable, but Families review takes longer.

## Data safety form
- Does your app collect or share any of the required user data types? **No.**
- The app has no internet permission. Everything stays on the device (game history and settings).
- Encryption in transit: not applicable (no data leaves the device).
- Data deletion: players can erase everything in Settings → Reset all data, or by uninstalling.

## Privacy policy
Play requires a privacy policy link. Host `store/privacy-policy.md` (for example as a free GitHub Pages or
Google Sites page) and paste its URL into App content → Privacy policy.

## Ads
Contains ads: **No**.

## Release steps (first time)
1. Run `make-upload-key.ps1` once, then `build-release.ps1`.
2. Play Console → Create app → fill in the listing above.
3. Testing → Internal testing → Create release → upload `release/drip-1.0.0.aab`
   (let Google manage the app signing key when asked: "Play App Signing").
4. New personal developer accounts must run a closed test with at least 12 testers for 14 days
   before they can publish to Production. Plan for this.
5. Promote to Production when ready.

## Updating later
Raise `versionCode` (1 → 2 → 3…) and `versionName` in `app/build.gradle.kts` for every upload.
