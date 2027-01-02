# metronome-watch

Metronome on a Garmin watch: start and stop, tempo, beats and dots by touch, then the same with buttons only.

`metronome-watch.mp4`: Metronome for Garmin, in the Connect IQ simulator (Fenix 8 47mm with touch, then Instinct 3 AMOLED 50mm with buttons only). 712x918, 30 fps, 53.9 s, no sound track and no captions.

| Time | On screen |
|---|---|
| 1.9 s | a tap on the screen starts it, and the ring follows the beat |
| 6.5 s | another tap stops it |
| 8.3 s | a finger drags down and the tempo goes up |
| 11.2 s | up, and it goes down |
| 14.1 s | a quick flick: the number keeps running after the finger lifts |
| 16.7 s | a tap on the right half of the beat count adds a beat ... |
| 19.8 s | ... and on the left half takes one away |
| 22.9 s | a tap on a dot changes that beat: silent ... |
| 24.3 s | ... accent ... |
| 25.7 s | ... and normal again |
| 27.9 s | the second watch has buttons only |
| 29.8 s | a watch without a touch screen: a box marks what the buttons act on. START plays ... |
| 33.9 s | ... and stops |
| 35.7 s | UP moves the box up, to the dots |
| 37.4 s | START goes into the dots |
| 38.8 s | DOWN moves to the next dot |
| 40.2 s | START changes it |
| 41.8 s | BACK comes out again |
| 43.3 s | up to the settings ... |
| 44.6 s | ... and to the tempo |
| 46.1 s | START, and now UP and DOWN change the tempo |
| 47.4 s | UP, faster |
| 50.3 s | DOWN, slower |
| 51.7 s | START again to finish |

`taps.json` lists every touch in the video's own pixels. A drag has an event for its start and its end, and one for each turn. Times are read from the picture where the screen was still, and are within about 0.1 s. Typed text and the Back key are not touches, so they are not listed.

Filmed with the patched filming build of the watch app: the only change is that it talks to the phone through a small relay, because the watch simulator has no Bluetooth link to the emulator. What the app shows and does is the same.
