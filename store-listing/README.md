# Google Play listing — 1992 Games

Everything needed for the Play Console, ready to copy. Images are in this folder.

| Play Console field | File / value |
|---|---|
| App icon (512 × 512 PNG) | `icon-512.png` |
| Feature graphic (1024 × 500) | `feature-graphic-1024x500.png` |
| Phone screenshots (2–8, portrait) | `screenshots/` |
| App bundle to upload | `release/1992Games-vX.Y.Z.aab` (made by `.\build-apk.ps1`) |
| Privacy policy URL | `https://github.com/smrkhn1992/1992-Games/blob/main/PRIVACY.md` |

## Store listing text

**App name (max 30):** `1992 Games`

**Short description (max 80):**
`Dots & Boxes, X & O and SOS — play friends on one phone or the computer solo.`

**Full description:**
```
Remember playing these on the back page of a school notebook? 1992 Games brings three classics to your phone — pass it around and play together.

● DOTS & BOXES — 2 to 4 players. Take turns joining two dots. Close a box to claim it and play again. Most boxes wins. Boards from 3×3 to 8×8.
● TIC-TAC-TOE (X & O) — 2 players. Three in a row wins the round, with a running match score.
● SOS — 2 to 4 players. Write S or O; spell S-O-S across, down or diagonally to score and play again.

Play solo against the computer — Easy, Medium or Hard — or together:
• Up to 4 players on one device, each with their own name and colour
• Turn timer and "last turn" time, so everyone sees who is slow
• Pause, sound and vibration controls; leave and continue later
• Glowing neon look, smooth animations

Fully offline. No ads, no accounts, no internet, no data collected.

Game design by Sameer Khan.
```

**Category:** Game → Board · **Tags:** Board, Casual, Offline, Multiplayer (local)

## App content answers

- **Privacy policy:** URL above.
- **Ads:** No, the app contains no ads.
- **App access:** All functionality is available without special access.
- **Content rating (IARC questionnaire):** Category *Game*; answer **No** to violence, fear, sexuality,
  gambling, drugs, language, user-generated content sharing, chat, location sharing and purchases.
  Expected rating: Everyone / PEGI 3.
- **Target audience:** 13+ is simplest. If you pick ages under 13, Play adds Families policy checks
  (still fine — the app has no ads or data collection).
- **Data safety:** *Does your app collect or share any of the required user data types?* → **No.**
  Encryption in transit → not applicable (no data sent). Data deletion → users clear app storage or uninstall.
- **Government / financial / health / news app:** No.

## Release checklist (Play Console)
1. Create the app: name `1992 Games`, Game, Free.
2. **App integrity → Play App Signing:** keep the default (Google manages the app signing key).
   Your `release-keystore.jks` becomes the **upload key** — keep it and `keystore.properties` backed up.
3. Fill in App content (answers above) and Store listing (text + images above).
4. **Testing → Internal testing:** upload the `.aab`, add your own email as a tester, install from the opt-in link.
5. New personal developer accounts must run a **closed test with at least 12 testers for 14 days**
   before production access — plan for that.
6. **Production:** create a release with the same `.aab` (or a newer one) and roll out.
