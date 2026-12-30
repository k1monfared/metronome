# Edge ring test run

Simulator tests of the **Beat display: Edge** setting (PR #1), run on 2026-12-30 with Connect IQ SDK 9.3.1.
Commit tested: `1f5b00082b7002c4d747147c2e1c9542c0fc6af6`. Later commits on the branch that only touch `docs/` don't change the app.

## Results

| Device | Unit tests | Screenshots at 3, 4 and 7 beats |
|---|---|---|
| fr55 | 106 of 106 passed | good |
| instinct2 | 106 of 106 passed | good, see the 16 beat note below |
| fenix8solar51mm | 106 of 106 passed | good |
| venusq2 | 106 of 106 passed | not taken in this run |

`logs/run.txt` has the commit and the summary, and `logs/tests-<device>.log` has the full test output.

The commit before it, `facb1f2`, did not compile: `hidden` is a reserved word in Monkey C, and six helper functions had been dropped by mistake.

## Screenshots

- `screenshots/instinct2.png`: Dots mode (first row), the setting, then Edge at 3, 4 and 7 beats, stopped and running, and 16 beats stopped. The pieces stop at the grey rim of the top right window and carry on after it. The first beat's piece is lit on both sides of the window.
- `screenshots/instinct2-closeup.png`: four of those screens, 4 times larger. The focus box goes round the count at 3, 7 and 16 beats, "beats" is clear of the window, and the last one is Dots mode.
- `screenshots/fr55.png`: the same on the Forerunner 55. The first beat is red because the watch has 8 colours.
- `screenshots/fenix8solar51mm.png`: the same on the Fenix 8 Solar 51mm, without the Dots mode run or 16 beats.

The frames of a running beat are taken a fraction of a second apart, so several can show the same beat. The name under each picture is the file name that `drive.py` gave it.

Still visible on instinct2 at 16 beats: the ring touches the top left corner of the count's focus box, and the outer dots of the bottom row.

## Run it again

This needs Linux with Docker, the `python:3.12-slim` image, Xvnc, ImageMagick, `python3-xlib`, the Connect IQ SDK with the four devices, and a developer key. The simulator runs in containers that use the host's `/usr`, so it does not touch your desktop.

```
cd metronome/docs/test-runs/edge-ring/scripts
./run.sh       # build, unit tests and screenshots, about a minute
./sheets.sh    # put the screenshots together
```

Results go to `~/public/metronome-edge-ring-run`. Set `RUN`, `SDK`, `KEY` or `REPO` to use other places. `box.sh` expects user id 1000 and a home folder of `/home/k1`; change those for another machine.

- `build.sh`: the test build and the normal build for each device
- `box.sh`: starts a script in a container with its own display and no network
- `tests.sh`: the unit tests of one device
- `drive.sh`, `drive.py`: press the buttons in the simulator and take the screenshots of one device
