# metronome-land-on-the-beat

Land on the beat: small shifts while it plays, to put the clicks on the beat of another song.

`metronome-land-on-the-beat.mp4`: Metronome for Android 1.2. 1080x2400, 30 fps, 23.0 s, no sound track and no captions.

| Time | On screen |
|---|---|
| 1.8 s | the metronome plays |
| 3.5 s | below, "Land on the beat" is there while it plays |
| 5.9 s | the clicks come 20 ms earlier with each tap |
| 10.7 s | smaller steps of 5 ms |
| 14.1 s | and later, by 5 ms ... |
| 15.4 s | ... or 20 ms |
| 20.7 s | stopped, and the buttons go away |

`taps.json` lists every touch in the video's own pixels. A drag has an event for its start and its end, and one for each turn. Times are read from the picture where the screen was still, and are within about 0.1 s. Typed text and the Back key are not touches, so they are not listed.

The clip has no sound, and no song is playing next to it on the phone. The change is in the sound only: nothing on the screen moves with these buttons except the button that is pressed.
