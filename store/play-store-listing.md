# Google Play listing for Drip

Copy these into Play Console (Grow → Store presence → Main store listing).

## App name (max 30 characters)
Drip: Color Mixing Puzzle

## Short description (max 80 characters)
Mix paint drop by drop until your glass vanishes. A cheerful daily color puzzle.

## Full description (max 4000 characters)
The whole screen is your target color. A glass sits in the middle. Add paint drop by drop until your mix matches so well the glass seems to disappear.

Drip mixes like real paint: blue and yellow make green, red and white make pink. Every color comes with its own set of 4 paints, from Classic to Sunset, Ocean, Garden, Candy, Desert and more. After each round you see the secret recipe, so you get better at reading color every day.

DAILY 5
• Five new colors every day, the same for everyone, each with a different paint set.
• Quick to play. Play as often as you like; only your best run counts.
• Use no more drops than the secret recipe for a thrifty bonus.
• Keep your streak alive and share your result as a row of colorful drops.

MORE WAYS TO PLAY
• Endless: how far can you go? Chain great matches for combo bonuses and win back lives. New paint sets unlock as you climb.
• Rush: match as many colors as you can in 60 seconds. Great matches add time.
• Zen: no score, no rush. Just paint.
• Recipe Quiz: see a color, guess which recipe made it.

YOUR PALETTE
• A calendar that turns every finished day into a swatch of your best mix.
• Streak badges, averages, best scores and total drops poured.
• Every color gets a fun name, like "Sparkly Ladybug" or "Calm Fern".

FRIENDLY BY DESIGN
• No ads, no accounts, no tracking. Works fully offline.
• Dot, a little paint drop, cheers you on.
• Soft drips and chimes, gentle haptics, and paint that sloshes when you tilt your phone.
• An optional daily reminder, only if you haven't played yet.
• Assist mode shows the live match and hints like "needs more yellow". Great for learning and for color-blind players.
• Dark mode, large text support, screen reader labels, and a "remove animations" friendly design.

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
- Permissions: only notifications (asked only when the player turns on the Daily reminder). Android also lists a few
  automatic ones that come with Android's job scheduler (run at startup, keep awake, network state); none reads personal data.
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
