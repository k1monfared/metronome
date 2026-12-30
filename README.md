**Status**: 🟡 MVP | **Mode**: 🤖 Claude Code | **Updated**: 2026-12-14

# Metronome

A free metronome for your Android phone and for most Garmin watches. Set a tempo and the number of beats in the bar, choose how each beat sounds, and it ticks with a beep, a vibration, a light, the screen, or the circles.

Project page, usage guide and downloads: <https://k1monfared.com/metronome/>

User guide: <https://k1monfared.com/metronome/wiki/>, written in `docs/wiki-src/` and built with `python3 docs/build_wiki.py`.

## The three parts

| Part | What it is | Where |
|------|------------|-------|
| Phone app | A full Android metronome on its own, written in Kotlin with Jetpack Compose. With a watch it can also send presets and start and stop it. First release not out yet. | `android/`, see `android/README.md` |
| Watch add-on | Built, not released yet. A small second Android app that holds the link to the watch, so the phone app contains no Garmin code and can go on F-Droid. It is released with the phone app on GitHub. | Described in `android/README.md` |
| Watch app | Monkey C, Connect IQ, built for 134 Garmin models. Sideloaded over USB, not in the Connect IQ Store yet. | `metronome/`, see `metronome/README.md` |

Other folders: `docs/` is the project page, served with GitHub Pages from the `docs` folder of the `master` branch. Its look comes from the shared kit [k1pp](https://github.com/k1monfared/k1pp), copied into `docs/k1/` and `k1pp/` by its sync script, so do not edit those by hand.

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
