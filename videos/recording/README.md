# Recording scripts for the feature clips

These filmed the clips in `videos/sources/` on 1 January 2027, on a Linux computer with an Android emulator (1080x2400) and the Garmin Connect IQ simulator. They are kept as they were used: paths and screen positions are fixed. They run from one folder up, for example `python3 clips/metronome.py tempo`.

- `ui.py`: reads the emulator's screen, taps and types.
- `film.py`: records a clip and logs every touch, then writes the video, `taps.json`, the README and a check sheet. Where the picture stands still for longer than about two seconds, it shortens the wait.
- `metronome.py`: the phone clips.
- `wfilm.py`, `watch_clips.py`, `sim.sh`: the watch clips, recorded from the simulator's window.
- `together.py`: phone and watch recorded at the same time and placed side by side.

`metronome-watch`, `metronome-watch-settings` and `metronome-together` use patched filming builds. Their messages go through a small relay, because the watch simulator has no Bluetooth link to the emulator. The relay (`relay.py`, `RelayLink.kt`) and the patches are in the pitcher repo, branch `video-sources`, folder `videos/recording/`.
