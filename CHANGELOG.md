# Changelog — 1992 Games

Game design by **Sameer Khan**.

Every update raises the version in `app/build.gradle.kts` (`appVersionCode` +1, and `appVersionName`).
The version is shown on the home screen, in Settings → About, and on the winner screen.

Versioning: `MAJOR.MINOR.PATCH`
- PATCH (1.0.**1**): bug fixes and small tweaks
- MINOR (1.**1**.0): new features
- MAJOR (**2**.0.0): big redesigns

## 1.5.0 (build 9) — 2026-12-19
- **Play against the computer.** New "vs Computer" mode on the home screen for all three games:
  you are Player 1, the computer plays Player 2. Three levels — Easy, Medium, Hard. Hard plays
  Tic-Tac-Toe perfectly and uses the double-cross in Dots & Boxes. Computer games are saved too.
- **Games are saved.** An unfinished Dots & Boxes, SOS or X & O game (with its timers and match score)
  is saved after every move, so it survives Android closing the app; tap Continue on the home screen.
- **Exit game** button in Settings (asks first; unfinished games stay saved).
- Targets **Android 16 (API 36)**, as Google Play requires. Build tools updated (Android Gradle Plugin 8.13,
  Gradle 8.13, Kotlin 2.3, newer Compose/AndroidX libraries).
- Release builds now **stop with an error** if the signing key is missing, instead of silently using a debug key.
- `build-apk.ps1` also makes the **Play Store bundle (.aab)**.
- Added a privacy policy (`PRIVACY.md`), Play listing text and images (`store-listing/`) and a GitHub
  check that runs tests and lint on every push.
- All three games now share one turn-timer implementation; 19 new tests (50 in total) cover the game
  flow, timers and saved games.

## 1.4.0 (build 8) — 2026-12-16
- New game: **SOS** for 2–4 players on a 5×5, 6×6, 7×7 or 8×8 grid.
  - Pick S or O, tap a square; spelling S-O-S across, down or diagonally scores a point and gives another turn.
  - Letters pop in, each SOS is struck through in the scorer's colour, and the cards show SOS points, letters and last turn time.
  - Turn timer, total time per player and final standings on the winner screen; Pause · Sound · Exit; Continue from home.
- The home screen now shows three game cards.

## 1.3.0 (build 7) — 2026-12-15
- App renamed to **1992 Games** (launcher name, About screen, APK file `1992Games-v1.3.0.apk`). It still
  installs as an update over the old app; players and settings are kept.
- Removed the Finish Line game.
- New game: **Tic-Tac-Toe (X & O)** for two players. Player 1 plays X, Player 2 plays O, in their own colours.
  - Marks draw themselves in with a neon glow; the winning row is struck through in gold.
  - Match score across rounds (wins and draws); the other player opens each new round.
  - Round winner / draw screen with Next round and Home; Pause · Sound · Exit like Dots & Boxes.

## 1.2.1 (build 6) — 2026-12-15
- Finish Line rule change: lines are never blocked any more.
  - Going off the left side brings the line back in from the right (and the other way round);
    violet dashed "portals" mark both sides.
  - Lines can run over other players' lines and their own. The newest line is drawn on top and the
    old trail stays visible beside it. Players on the same dot fan out so every head stays visible.
  - Only ↓ Down on the start row can't move: the line stays on the start line for that turn.
- Winner screen counts wrap-arounds instead of blocked rolls.

## 1.2.0 (build 5) — 2026-12-15
- New second game: **Finish Line**. Pick it on the home screen next to Dots & Boxes.
  - 2–4 players start on the bottom row of the dot grid, each with their own colour line.
  - Tap the arrow dice: straight, down, left, right, cross left or cross right. Your line moves one dot that way.
  - Lines can't leave the board, reuse a dot or cross another line; a blocked roll passes the turn.
  - First to the finish line on top wins. Choose a Sprint (6), Classic (10) or Marathon (14) row track.
  - Winner screen with standings (row reached, lines, rolls); Pause · Sound · Exit like Dots & Boxes.
- Home title and How to Play follow the selected game.

## 1.1.1 (build 4) — 2026-12-15
- Each player's card now shows how long their last turn took ("LAST 0:12"), turning gold from 15 s and
  red from 30 s, so everyone can see who is playing slowly.
- New **Exit** button in the game (Pause · Sound · Exit). It asks first; the game is kept and can be
  continued from the home screen.
- Home screen subtitle changed to "1992 - By Sameer Khan".
- Home screen player cards: the full colour name now fits (no more "Vibrant Ora…").

## 1.1.0 (build 3) — 2026-12-15
- Up to 4 local players: choose 2P, 3P or 4P on the home screen (default 4). Each player has their own
  name, initial and colour; turns go round in seat order.
- Every player's card shows points and the number of lines they have drawn.
- Turn timer: shows how long the current player is taking and resets after every line. It stops while
  paused or when the app is in the background.
- Winner screen: full standings with rank, boxes, lines and total time per player; tied top scores share
  the win.
- Removed Undo and Restart from the game (every line is final). Play Again stays on the winner screen.

## 1.0.1 (build 2) — 2026-12-15
- Home: player cards show the colour name in full (with a colour dot) instead of cutting it off.
- Buttons placed side by side (Cancel / Save, Cancel / Start, Restart / Home) are now the same height.
- Glass cards dim the moving background behind them, so the cards look cleaner and easier to read.
- Screen rotation no longer pauses the game.
- Winner screen content is vertically centred.

## 1.0.0 (build 1) — 2026-12-14
- First release.
- Local 2-player Dots & Boxes on one device, fully offline.
- Board sizes 3×3, 4×4, 5×5, 6×6, 8×8.
- Player names, 1–2 letter initials and 8 colours.
- Glowing animated lines, box-fill animation, turn indicator, confetti winner screen.
- Undo (reverses line, boxes, score and turn), restart, pause, sound and vibration toggles.
- Game survives screen rotation; auto-pauses when the app goes to the background.
- "Game design by Sameer Khan" signature with version badge.
