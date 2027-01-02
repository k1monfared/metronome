# metronome-together

Phone and Garmin watch together: send a tempo, start either one or both, and let the watch follow the phone.

`metronome-together.mp4`: Metronome for Android 1.2 with the watch add-on, and the watch app on a Fenix 8 47mm in the simulator. 1920x2400, 30 fps, 35.4 s, no sound track and no captions.

| Time | On screen |
|---|---|
| 1.8 s | the phone is set to 110, ... |
| 2.9 s | ... 120 |
| 4.6 s | Send: the watch changes to 120 too |
| 6.5 s | the middle button starts the watch, from the phone |
| 10.5 s | and stops it |
| 12.3 s | the left button plays on the phone only |
| 15.3 s | stopped |
| 17.1 s | the right button plays on both |
| 21.6 s | both stop |
| 23.9 s | the Watch tab shows the connected watch |
| 27.0 s | "Watch follows the phone" is switched on |
| 28.7 s | back on the Metronome tab |
| 30.4 s | now every change goes to the watch by itself: the tempo ... |
| 32.1 s | ... and the beats |

`taps.json` lists every touch in the video's own pixels. A drag has an event for its start and its end, and one for each turn. Times are read from the picture where the screen was still, and are within about 0.1 s. Typed text and the Back key are not touches, so they are not listed.

Phone on the left, watch on the right, recorded at the same moment. All touches are on the phone.

Filmed with the patched filming builds of the phone app, the add-on and the watch app: the only change is that their messages go through a small relay on the same computer, because the watch simulator has no Bluetooth link to the emulator. What the apps show and do is the same.
