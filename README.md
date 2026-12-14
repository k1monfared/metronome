**Status**: 🟡 MVP | **Mode**: 🤖 Claude Code | **Updated**: 2026-12-14

# Metronome

A musical metronome for the phone and for Garmin watches. Set a tempo and the number of beats in the bar, choose how each beat sounds, and it ticks with a beep, a vibration, a light, the screen, or the circles.

Project page, usage guide and downloads: <https://k1monfared.com/metronome/>

## What is in this repo

| Folder | What it is |
|--------|------------|
| `android/` | The phone app (Kotlin, Jetpack Compose). It is a full metronome on its own and can also send presets to the watch and start and stop it. See `android/README.md`. |
| `metronome/` | The watch app (Monkey C, Connect IQ), built for 134 Garmin models. It is sideloaded, it is not in the Connect IQ Store yet. See `metronome/README.md`. |
| `docs/` | The project page, served with GitHub Pages from the `docs` folder of the `master` branch. |

## Platform notes

- **Watch language:** Monkey C, with the free [Connect IQ SDK](https://developer.garmin.com/connect-iq/sdk/)
- **Sideloading:** a build produces a `.prg` file that is copied to `GARMIN/APPS/` on the watch over USB
- **Signing:** watch apps are signed with a self generated RSA 4096 bit developer key, which is never committed
- **Limitation:** sideloaded watch apps cannot use Connect IQ app settings, those need the Store

## License

GNU General Public License, version 3. See `LICENSE`.

## Status

The metronome is at the MVP stage. See `STATUS.log` for the current status, `readme.log` for the research notes, `metronome/readme.log` for the watch app and `android/decisions.log` for the phone app decisions.

This repo was split out of `garmin_apps` on 2026-12-14, with its full history.
