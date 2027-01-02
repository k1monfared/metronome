**Status**: 🟡 MVP | **Mode**: 🤖 Claude Code | **Updated**: 2026-12-14

# Metronome, the Android app

A full metronome for Android that works on its own, with or without a watch. If you have a Garmin watch it can also send presets to the [watch app](../metronome/README.md), start and stop it, and play on phone and watch together. The watch app is a complete app on its own, and so is this one.

**Project page: <https://k1monfared.com/metronome/>** | **Source: <https://github.com/k1monfared/metronome>** | Version 1.0, first release not out yet

## What it does

- **Metronome tab:** tempo (2 to 500 BPM) with a slider, fine buttons and a typed value, beats per bar (1 to 16), and a circle for each beat to set accent, normal or silent. A ring follows the beat while it plays.
- **Five ways to feel the beat:** sound (ten built in tones), vibration (four strengths), circles, a full screen flash and the camera light. Each is a button that switches on or off, and the options that belong to it appear in a tinted block under it.
- **Start button:** one, for the phone. With the watch add-on installed there are three, for phone, watch, and both. A button that is playing is its own stop button. It keeps playing with the screen off and the app in the background, and the notification shows the pattern with play and stop buttons.
- **Land on the beat:** while the phone plays, four buttons move every following click earlier or later in small steps, to fall on the beat of another song.
- **Watch tab (only with the watch add-on):** your paired watches, the sound on the watch (it can differ from the phone), the tempo step of the watch buttons, a switch to make the watch follow every change, and **Send to watch**.
- **Presets tab:** save everything as a named preset, load it again, send it to the watches (with the add-on), rename, delete, and import, export or share them. The app reopens on the preset you were editing.
- **Settings tab:** the app name and version, how the phone is asked to vibrate, keeping the screen on (never, only while playing, always, normal or dimmed), and the beat colors.

## How a preset travels

A preset is plain data with one set of rules, checked on both sides. The phone sends one flat dictionary through Garmin Connect Mobile and the Connect IQ Mobile SDK:

| Key | Meaning |
|-----|---------|
| `m` | Message code: 1 preset, 2 start, 3 stop, 4 state (watch to phone) |
| `version` | 1 |
| `bpm` | 2 to 500 |
| `beats` | 1 to 16 |
| `pattern` | One number per beat, 2 accent, 1 normal, 0 silent, length equals `beats` |
| `feedback` | 0 beep, 1 vibrate, 2 both, 3 silent |
| `primaryTone`, `secondaryTone` | 0 to 3: Beep, Start, Stop, Interval |
| `vibration` | 25, 50, 75 or 100 |
| `step` | 1, 2, 5, 10 or 20 |

The name and the phone sound stay on the phone, the watch gets the watch sound. The watch checks every field and ignores a whole preset if anything is wrong, so a bad message can never change its settings.

## Install

The first release is not out yet. When it is:

- **GitHub:** the APK will be on the [releases page](https://github.com/k1monfared/metronome/releases).
- **F-Droid:** planned.
- **From source:** see Build below.

To use it with a watch you also need Garmin Connect on the phone, your watch paired, and the [watch app](../metronome/README.md) on the watch, see the [project page](https://k1monfared.com/metronome/). The watch needs a build that can receive messages, which is every file offered there now.

## Watch add-on

The link to Garmin watches lives in a second small app, the watch add-on (`com.k1monfared.metronome.garmin`), because Garmin's Connect IQ library is not free software. This app contains no Garmin code, stays fully free software and can go on F-Droid.

- Until the add-on is installed this app shows no watch features at all: no Watch tab, no watch play buttons, no send buttons. Settings has a Garmin watch section with a button to the add-on's download page.
- The add-on has no screen. Its icon opens this app. This app binds to the add-on's service, which only an app with the same signing key may do (a signature permission both apps declare).
- Both apps are built from this repo with one version (`version.properties`) and signed with one key, and released together on GitHub. The add-on is not on F-Droid, since it holds the Garmin library.
- It needs Garmin Connect on the phone, a paired watch and the [watch app](../metronome/README.md) on the watch.

How it is built: three Gradle modules. `link` is the shared protocol with no Garmin code, `app` is this app and depends on `link`, and `addon` holds the Connect IQ library and the link service. The text that travels between the apps is in `link/src/main/java/com/k1monfared/metronome/Wire.kt`, and `AddonLinkCore` in the app is the phone side of it, with tests.

## Build

You need a JDK 21 (with `javac`) and the Android SDK. From this folder:

```bash
./gradlew testDebugUnitTest :link:testDebugUnitTest :addon:testDebugUnitTest   # unit tests
./gradlew assembleDebug :addon:assembleDebug   # the phone app and the add-on
adb install -r app/build/outputs/apk/debug/metronome-debug.apk
adb install -r addon/build/outputs/apk/debug/metronome-watch-addon-debug.apk
```

The same commands run on GitHub for every push (`.github/workflows/build.yml`), which also checks that the phone app holds no Garmin code.

### Releasing

Signing happens on your machine and never on GitHub. With the [k1pp kit](https://github.com/k1monfared/k1pp) next to this repo:

```bash
k1pp=~/public/k1pp/scripts
$k1pp/keys.sh create metronome                 # once, the password goes into pass
$k1pp/keys.sh pin metronome k1pp.app.env       # once, writes the key's fingerprint into k1pp.app.env
git commit -am "Pin the release key"
$k1pp/release.sh                               # dry run: builds both APKs, signs, verifies, shows the notes
$k1pp/release.sh --publish                     # tags, pushes the tag, creates the GitHub release
```

Set the SDK path in `local.properties` (`sdk.dir=...`, git ignored) and, if the system Java has no compiler, `org.gradle.java.home` in `~/.gradle/gradle.properties`.

### Trying it without a watch

A debug build of the add-on can talk to the Connect IQ simulator instead of Garmin Connect Mobile:

```bash
./gradlew :addon:assembleDebug -Ptethered=true
adb forward tcp:7381 tcp:7381
```

Start the simulator with the metronome loaded, then use the simulator's menu to connect to the phone app.

## Limits

- Android only.
- Phone and watch together are started one after the other over Bluetooth, so they are close but not beat synchronised. A preset takes effect on the watch when it arrives.
- The watch app must be open or launchable. Some watches ask you to confirm opening an app from the phone.
- The watch cannot tell the phone when its app closes, so the status can say "running" a little after the app was closed on the watch.
- The preset list lives on the phone only.
- The phone plays over other audio and does not ask for audio focus.

## Decisions

Every choice and the reason for it is in [`decisions.log`](decisions.log), with notes on how to change it.

## Try it on your watch

This has not been run against a real watch yet. To check it:

1. Sideload the metronome `.prg` for your model from the project page, and open it on the watch.
2. Install both debug APKs (see Build), open the app and look at the Watch tab. It should say "Connected to" and your watch name.
3. Press **Send to watch** with a new tempo. The watch screen should change to it.
4. Press the **Watch** start button. The watch should tick. Press it again to stop.
5. Press the **Both** start button, then stop.
6. Close the metronome on the watch and press **Send to watch** again. The phone should ask the watch to open the app and then deliver the preset.

If you have two watches, tick one, then both, and repeat steps 3 to 5. Please report what happens at each step.

## Tested on

- **Unit tests:** presets and storage, tick timing and click synthesis, message parsing, watch selection, view model, labels, beat shifting and option motion timings. Run `./gradlew test`, all pass.
- **Android emulator (Android 15, 1080 by 2400):** the four tabs, saving a preset, starting the metronome (the audio stream and the foreground service were running), the grouped options under the Sound button.
- **Connect IQ simulator:** the watch app starts and shows its normal screen, with the message receiver registered.
- **Not tested:** the sound by ear (the emulator has no speaker here), a real phone with Garmin Connect, a real watch, more than one watch, remote launch of the watch app, the tethered debug mode, how closely phone and watch line up when started together, the motion with the phone's Remove animations setting on.

## License

GNU General Public License, version 3. See [`../LICENSE`](../LICENSE).
