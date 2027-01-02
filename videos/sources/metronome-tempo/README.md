# metronome-tempo

Setting the tempo: the slider, the step buttons, and typing an exact number.

`metronome-tempo.mp4`: Metronome for Android 1.2. 1080x2400, 30 fps, 30.7 s, no sound track and no captions.

| Time | On screen |
|---|---|
| 3.8 s | the metronome plays, at 100 beats per minute |
| 5.4 s | the slider moves the tempo in big steps |
| 8.2 s | and back down |
| 10.2 s | the buttons change it by 10, ... |
| 11.4 s | ... 5 ... |
| 12.7 s | ... or 1 |
| 13.9 s | and the same going down: 1, ... |
| 15.1 s | ... 5 ... |
| 16.4 s | ... and 10 |
| 18.1 s | the number is tapped and a box opens for an exact tempo |
| 23.1 s | 92 is typed |
| 25.4 s | the tempo is exactly 92 |
| 28.4 s | stopped |

`taps.json` lists every touch in the video's own pixels. A drag has an event for its start and its end, and one for each turn. Times are read from the picture where the screen was still, and are within about 0.1 s. Typed text and the Back key are not touches, so they are not listed.
