<div align="center">

# ReelCap

*An offline Android app that makes you take a break from Reels and Shorts.*

### [⬇ Download ReelCap 6.4 (APK)](https://github.com/Ayush-5500/reelcap/releases/latest/download/ReelCap_v6.4-demo.apk)

No account · No internet permission · Nothing ever leaves your phone

<table>
<tr><td align="center"><img src="screenshots/01-main.png" width="200" alt="Main screen"><br><sub>Main screen</sub></td><td align="center"><img src="screenshots/03-timer-notification.png" width="200" alt="Timer notification"><br><sub>Timer notification</sub></td><td align="center"><img src="screenshots/05-break.png" width="200" alt="Break screen, sums"><br><sub>Break: sums</sub></td></tr>
<tr><td align="center"><img src="screenshots/04-history.png" width="200" alt="History"><br><sub>History</sub></td><td align="center"><img src="screenshots/02-settings.png" width="200" alt="Settings"><br><sub>Settings</sub></td><td align="center"><img src="screenshots/06-word.png" width="200" alt="Break screen, word puzzle"><br><sub>Break: slide the letters</sub></td></tr>
</table>

<sub>Screenshots are from the emulator with test data, not a real phone.</sub>

</div>

---

## What it does
- Watches for Instagram and YouTube being open on screen, with a video actually playing.
- After 10 minutes of continuous watching: a full-screen break. Answer 9 questions before you can continue: 5 sums (2 easy like 38 + 27, 3 harder like 347 + 86), 2 words out of 1,143 to spell by sliding through a ring of letters (each has a clue and a hint button), and 2 memory questions (a 6-digit number shows for 4 seconds, then you type it backwards).
- A hard cap per hour (45 minutes by default), after which it blocks you until the hour rolls over.
- Being away for a few minutes starts a fresh run.
- History, folded one row per day. Settings for the break timing and hourly cap.
- Optional: skip long videos (normal YouTube videos of any length, Instagram videos over 3:20) so a regular YouTube video, or an ad before or inside it, doesn't count against you — see [Notes](#notes) below.
- A liquid-glass look throughout, and (Android 16+) the timer can sit in the system's own status pill via a Live Update notification.

## Why it works this way
Android removed this app's ability to read what's on your screen (Accessibility), because Google's Advanced Protection revokes that permission and this author wasn't willing to turn Advanced Protection off. So ReelCap only uses two ordinary permissions — **Usage access** (which app is open) and **Display over other apps** (to show the break screen) — plus, optionally, **Notification access** (to read a playing video's length). It can't read what's actually on screen, open a browser's tabs, or send anything anywhere. There's no internet permission in the manifest at all.

## Install
1. Download the APK above (also in [`releases/`](releases)) on an Android phone (Android 10 or newer) and tap it.
2. Open ReelCap, allow notifications, then grant **Usage access** and **Display over other apps** from the two red cards.
3. In Settings → **Background running**, allow it, and check your phone's battery settings don't kill background apps (common on Xiaomi/Oppo/Vivo/OnePlus) or the timer will stop silently.
4. Optional: Settings → **Skip long videos** → turn on, for the long-video exception above.

## A laptop "unlock code" for loosening limits
This is meant to be a little annoying to loosen on a whim. Raising the hourly cap, shortening the away-reset, or lengthening the break interval needs a short code typed into a small laptop tool (`unlock-tool/`), which prints back a matching code to type into the phone. Making limits *stricter* needs no code. This only matters if you want that friction for yourself — delete that folder if you don't.

## Build it yourself
This repo's release APK is signed with, and reads its unlock-code secret from, throwaway values made only for this public copy — never the author's own. **Before relying on this app for real, build your own:**

```powershell
# 1. Make your own unlock secret (64 lowercase hex characters) - keep this file private, never commit it
-join ((1..64) | ForEach-Object { "{0:x}" -f (Get-Random -Max 16) }) | Set-Content my-secret.txt

# 2. Make your own signing key
keytool -genkeypair -keystore my-key.jks -storepass <pick one> -keypass <same> -alias reelcap -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=ReelCap, O=You"

# 3. Build (needs JDK 17 and Android SDK build-tools 36 + platform android-36)
cd app
.\build.ps1 -KeyStore my-key.jks -KsPass <your password> -SecretFile my-secret.txt -VersionCode 1 -VersionName "6.4"
```
Keep `my-secret.txt` and `my-key.jks` somewhere private and back them up — losing the key means you can't install an update over the old app; losing the secret means the laptop unlock tool in `unlock-tool/` stops matching your phone.

## Notes
- **"Skip long videos"** relies on what Instagram/YouTube report about the current video through Android's media-session API. Logs from the real YouTube app showed that normal videos report "playing" and seekable, ads report "playing" but not seekable, and Shorts report "nothing playing", which is how ReelCap tells them apart. The YouTube rule in 6.4 has only been checked with automatic tests, not end to end with the real app. The timer has sometimes been seen running on a long video until the video is reopened; the cause is not known. A video ad on YouTube's home page that plays for over 30 seconds still counts. If it doesn't skip a long video for you, that permission isn't giving ReelCap what it needs, and the feature can't work this way on your phone.
- Browsers aren't counted at all (the app can't see a URL without Accessibility, so it can't tell a Reels-shaped page from anything else).
- No login, no ads, no analytics, no network calls of any kind.

## License
MIT — see [LICENSE](LICENSE).

---
Made by Ayush ([@Ayush-5500](https://github.com/Ayush-5500)), with Claude.
