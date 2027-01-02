# metronome-beats

Beats per bar and the circles: accent, normal and silent beats, up to 16 in two rows, then 7/8 as 3 + 2 + 2.

`metronome-beats.mp4`: Metronome for Android 1.2. 1080x2400, 30 fps, 28.9 s, no sound track and no captions.

| Time | On screen |
|---|---|
| 1.8 s | each tap changes a beat: from normal ... |
| 2.9 s | ... through silent and accent ... |
| 4.1 s | ... and back to normal |
| 5.7 s | plus adds beats |
| 8.5 s | from nine beats the circles sit in two rows |
| 10.2 s | minus takes beats away, down to seven |
| 12.6 s | 2, 3, 5 and 7 are made silent, leaving 1, 4 and 6 |
| 17.1 s | 7/8 as 3 + 2 + 2: the beat falls on 1, 4 and 6 |
| 26.1 s | stopped |

`taps.json` lists every touch in the video's own pixels. A drag has an event for its start and its end, and one for each turn. Times are read from the picture where the screen was still, and are within about 0.1 s. Typed text and the Back key are not touches, so they are not listed.
