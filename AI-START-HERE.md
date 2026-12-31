# ReelCap: instructions for an AI coding assistant

You are continuing **ReelCap**, an offline Android app that limits Reels/Shorts scrolling (latest version 6.5, versionCode 18). The owner is not a programmer: explain in plain words, decide small things yourself, and ask only about real choices.

Read this file, then `README.md`.

## Rules the owner set
- No internet permission, ever. Nothing the app learns ever leaves the phone.
- No Accessibility service: it gets revoked by Google's Advanced Protection, and the owner won't turn that off. Only Usage access, Display-over-other-apps, and (optionally) Notification access.
- Loosening a limit (longer run before a break, shorter away-reset, higher hourly cap) needs a code from the `unlock-tool/` laptop tool. Making it stricter never does.
- Do not upload to GitHub without asking. This public copy's signing key and unlock secret are throwaway values made only for it — never reuse the real ones from a private build.

## How it works
- `WatchService` polls every 1–3 seconds: which app is in front (Usage access), is media audio active, is the screen unlocked. From that it decides "watching" and feeds `Store`.
- `Store` is plain Java (no Android), so it's unit-testable on its own (`test/StoreTest.java`): the break/reset/hourly-cap math, the rolling 60-minute window, and the HMAC-based unlock-code scheme.
- `Gate.java` handles YouTube ads: the first 30 s of an unclear clip are shown on the timer but only saved once it has gone on too long to be an ad, and dropped if a long video follows.
- The break screen pauses the video behind it, so silence must never close it: see `WatchService.block`.
- `Wheel.java` is the letter ring on the break screen (`BreakScreen.java`). Words must be 5 or 6 letters; `Store.nextWord` keeps the shuffled queue so none repeats until all are used.
- `Glass.java` draws the liquid-glass look (an AGSL `RuntimeShader`, API 33+; a plain translucent panel below that).
- `MediaListener` is an empty `NotificationListenerService`, declared only so `WatchService` can ask `MediaSessionManager` how long the current video is, to skip long-form (non-Reel) videos. It never reads notification content.

## Build
Needs JDK 17 and Android SDK build-tools 36 + platform android-36. See the README's "Build it yourself" section — you need your own signing key and unlock secret; this repo intentionally ships neither.

```powershell
cd app
.\build.ps1 -KeyStore <your.jks> -KsPass <password> -SecretFile <your-secret.txt> -VersionCode <n> -VersionName "<x.y>"
```

Run `test/StoreTest.java` after any change to `Store.java`, `test/GateTest.java` after `Gate.java`, and `test/WheelTest.java` (with android.jar on the classpath) after `Wheel.java` or the word list, and `test/BreakTest.java` (same classpath) after the sums or the memory question. For a new version, raise both `VersionCode` and `VersionName`.
