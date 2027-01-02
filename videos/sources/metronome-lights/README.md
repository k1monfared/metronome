# metronome-lights

Seeing the beat: the Circles, Screen and Light buttons while the metronome plays.

`metronome-lights.mp4`: Metronome for Android 1.2. 1080x2400, 30 fps, 26.4 s, no sound track and no captions.

| Time | On screen |
|---|---|
| 1.7 s | the metronome plays |
| 4.2 s | the circles light up with each beat |
| 8.2 s | the whole screen flashes too |
| 12.3 s | the camera light blinks on all beats |
| 15.3 s | then on the accent only |
| 18.3 s | then it is off |
| 20.1 s | the screen stops flashing |
| 24.1 s | stopped |

`taps.json` lists every touch in the video's own pixels. A drag has an event for its start and its end, and one for each turn. Times are read from the picture where the screen was still, and are within about 0.1 s. Typed text and the Back key are not touches, so they are not listed.
