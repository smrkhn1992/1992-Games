# 1992 Games — 1992 - By Sameer Khan

Game design by **Sameer Khan** · Version **1.5.0** (build 9)

A native Android game (Kotlin + Jetpack Compose + Material 3) with three local multiplayer games on one phone: **Dots & Boxes** (2–4 players), **Tic-Tac-Toe / X & O** (2 players) and **SOS** (2–4 players).
Play pass & play with friends, or solo **vs Computer** (Easy, Medium or Hard).
Offline, no login, no ads, no internet permission.

---

## ⬇️ Download

**[Download the latest APK from the Releases page](../../releases/latest)** — pick the `1992Games-vX.Y.Z.apk` file
under *Assets*, then follow the steps below to install it.

## 1. Install the APK on your phone

The ready-made APK is in `release/1992Games-v1.5.0.apk` (about 1.1 MB, Android 8.0 or newer. Older versions were named `DotsAndBoxesDuo-v…apk`; the new one installs over them as an update).

**Option A — copy the file to the phone (easiest)**
1. Send the APK to your phone: USB cable (copy it into *Download*), Google Drive, or by email/WhatsApp to yourself.
2. On the phone, open **Files** (or **My Files**) → **Download** → tap `1992Games-v1.5.0.apk`.
3. Android will say the app (Files / Chrome / Drive) isn't allowed to install apps. Tap **Settings**, turn on
   **Allow from this source**, then go back.
4. Tap **Install**. If Google Play Protect shows "Unrecognised app", choose **More details → Install anyway**
   (it appears because the app isn't from the Play Store).
5. Open **1992 Games** from your app drawer.

**Option B — USB with adb (for developers)**
1. On the phone: Settings → About phone → tap **Build number** 7 times → back to Settings → **Developer options** →
   turn on **USB debugging**.
2. Connect the phone and run:
   ```powershell
   D:\AndroidBuild\sdk\platform-tools\adb.exe install -r release\1992Games-v1.5.0.apk
   ```

**Updating later:** install the newer APK over the old one; scores/settings are kept. This works only if it is
signed with the same key (`release-keystore.jks`) and has a higher version code. **Back up
`release-keystore.jks` and `keystore.properties` somewhere safe** — without them you can't ship updates
to the installed app (you would have to uninstall first).

---

## 2. How to play

### Dots & Boxes
- Pick **2P, 3P or 4P** on the home screen, then take turns drawing a line between two neighbouring dots.
- Close the 4th side of a box to claim it. Your initial appears inside and you **play again**.
- No box closed → the turn passes to the next player.
- When every box is claimed, most boxes wins; players tied on the top score share the win.

Every line is final: there is **no Undo or Restart**. Each player's card shows points, lines drawn and how long
their **last turn** took (gold from 15 s, red from 30 s, so everyone can see who is slow). The turn pill shows a
live timer for the current player that resets after every line. The winner screen lists each player's
boxes, lines and **total time**. Controls: **Pause** (with sound/vibration switches, Resume, Home), **Sound** and **Exit**
(asks first; the game is kept and can be continued from the home screen).
The Back button pauses the game; the timer stops while paused or when the app is in the background.

---

### Tic-Tac-Toe — X & O (second game)
- Choose **X & O** under *Choose game* on the home screen. It is always two players: Player 1 plays **X**, Player 2 plays **O**
  (names and colours come from the first two player cards).
- Take turns tapping an empty square. Three in a row — across, down or diagonally — wins the round; a full grid is a draw.
- The winning row lights up gold, then the round screen shows the **match score** (wins for each player and draws).
  **Next round** keeps the score and lets the other player open; starting from the home screen begins a new match at 0–0.
- Controls: **Pause**, **Sound**, **Exit** (the round is kept; continue it from the home screen).

### SOS (third game)
- Choose **SOS** under *Choose game*, pick **2P, 3P or 4P** and a grid: 5×5, 6×6, 7×7 or 8×8.
- On your turn pick **S** or **O** at the bottom, then tap an empty square to write it.
- Spell **S-O-S** in a straight line (across, down or diagonally) to score a point and **play again**. One letter can make several SOS.
- When the grid is full, the most SOS wins. Each card shows SOS points, letters written and the last turn time;
  the winner screen lists everyone's SOS, letters and total time. Pause · Sound · Exit work like the other games.

---

## 2b. Test on the PC with the Android emulator

Installed emulator: **DotsTest** — a virtual Pixel 6 running Android 14 (API 34, x86_64), stored in
`%USERPROFILE%\.android\avd`. It uses Windows Hypervisor Platform for speed.

Open it with the game installed and running (PowerShell, in this folder):
```powershell
.\open-emulator.ps1
```
It opens the phone in a window, installs the newest APK from `release\` and starts the game.
Use `.\open-emulator.ps1 -NoInstall` to only open the phone.

In the emulator window:
- Click = tap; click-and-drag = swipe; your PC keyboard types into text fields.
- The side toolbar has **Rotate left/right** (test landscape), **Volume** (hear the sound effects), **Back**,
  **Home** and **Screenshot** (saved to your Desktop).
- Close the window to shut the phone down.

Not every phone feature works the same: vibration can't be felt on the emulator, so check it on a real phone.

---

## 3. Build it yourself

Requirements: JDK 17 and the Android SDK (platform 34, build-tools 34). Android Studio Ladybug or newer
works too: **File → Open** this folder and press **Run**.

From PowerShell in this folder:
```powershell
.\build-apk.ps1
```
This runs the unit tests, builds the signed release APK and copies it to `release\`.
On this PC the toolchain lives in `D:\AndroidBuild` (JDK 17, Android SDK, Gradle).

### Releasing an update (change the version every time)
1. In `app/build.gradle.kts` raise **both** values:
   ```kotlin
   val appVersionCode = 9        // always +1
   val appVersionName = "1.5.0"  // what players see
   ```
2. Add an entry at the top of `CHANGELOG.md`.
3. Run `.\build-apk.ps1` → `release\1992Games-v1.5.0.apk`.

The home screen, Settings → About and the winner screen show the version automatically.

---

## 3b. Google Play

- `.\build-apk.ps1` makes both `release\1992Games-vX.Y.Z.apk` (to share directly) and
  `release\1992Games-vX.Y.Z.aab` (the file Google Play wants).
- Store text, images, form answers and the release checklist are in [`store-listing/`](store-listing/README.md).
- Privacy policy: [`PRIVACY.md`](PRIVACY.md) — use its GitHub address as the Play privacy policy URL.
- The release build refuses to run without `keystore.properties` + `release-keystore.jks`, so an update
  is never signed with the wrong key. Keep both backed up privately; with Play App Signing the keystore
  is your **upload key**.
- GitHub runs the unit tests, lint and a debug build on every push (`.github/workflows/ci.yml`).
  Signing never happens on GitHub.

## 4. Project structure

```
app/src/main/java/com/sameerkhan/dotsandboxes/
├── MainActivity.kt          Entry point, screen transitions, auto-pause
├── GameViewModel.kt         App state (survives rotation), game flow, debounce, turn timers
├── game/
│   ├── TicTacToe.kt         X & O rules: turns, three in a row, draw
│   ├── Sos.kt               SOS rules: S/O placement, SOS detection, extra turn, winners
│   ├── GameEngine.kt        Pure rules: moves, box detection, extra turn, 2–4 players, winners
│   └── BoardGeometry.kt     Touch → nearest line (tested)
├── data/
│   ├── Models.kt            PlayerProfile, AppSettings, AppInfo (brand + version)
│   └── PreferencesStore.kt  Saves players & settings on the device
├── audio/
│   ├── SoundSynth.kt        Generates the sound effects (no audio files needed)
│   └── FeedbackManager.kt   SoundPool + vibration
└── ui/
    ├── theme/Theme.kt       Colours, player palette, typography, Material 3 theme
    ├── components/          Glass panels, buttons, avatars, brand footer, background, confetti, logo
    ├── home/                Home screen, player editor, rules, settings, board-size picker
    ├── game/                Dots & Boxes, X & O and SOS screens, boards, score cards, pause overlay
    └── result/              Winner / draw screens (with the X & O match score)
app/src/test/…               Unit tests: rules, touch mapping, saved games, timers and the game flow (ViewModel)
```

### Reliability notes
- The game state is immutable; each move creates a new snapshot.
- Already-drawn lines can't be redrawn; taps within 140 ms of an accepted move are ignored (no double taps).
- Taps in the middle of a box are ignored, so you can't draw a line by accident.
- Tests play 300 random full games across every board size and 2–4 players, checking scoring,
  line counts, turn order and the extra-turn rule.
