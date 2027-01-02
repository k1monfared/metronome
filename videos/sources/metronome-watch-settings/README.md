# metronome-watch-settings

The watch app's own settings: feedback, beep tones, vibration strength, tempo step and Water mode.

`metronome-watch-settings.mp4`: Metronome for Garmin, in the Connect IQ simulator (Fenix 8 47mm). 712x918, 30 fps, 33.7 s, no sound track and no captions.

| Time | On screen |
|---|---|
| 1.9 s | the settings open |
| 3.8 s | Feedback: each tap goes on to the next of beep, vibration, both and silent |
| 9.2 s | the next row: the tone of the accent |
| 11.7 s | another tone |
| 14.4 s | the tone of the normal beats |
| 17.0 s | another tone |
| 18.4 s | the strength of the vibration |
| 21.0 s | another strength |
| 23.7 s | Tempo step: how much one press of UP or DOWN changes the tempo |
| 26.3 s | another step |
| 29.0 s | Water mode |
| 31.5 s | Water mode turns the touch screen off, so drops press nothing |

`taps.json` lists every touch in the video's own pixels. A drag has an event for its start and its end, and one for each turn. Times are read from the picture where the screen was still, and are within about 0.1 s. Typed text and the Back key are not touches, so they are not listed.

Filmed with the patched filming build of the watch app: the only change is that it talks to the phone through a small relay on the same computer, because the simulator has no Bluetooth.
