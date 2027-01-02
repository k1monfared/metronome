# Feature videos

Short narrated clips, one per feature, for the wiki and for Patreon posts. Each clip is
built from a silent screen recording and a small spec, so the words, the voice and the
captions can change without filming again.

| Path | What it is |
|---|---|
| `clips/<id>.json` | One clip: the recording it uses, and its beats. Each beat has a line to say (`say`), a short caption with the point it sits next to (`caption.near`, in the recording's pixels), and optionally where to hold the picture while the line is spoken (`hold_at`). A clip can also leave parts of the recording out (`cuts`, in the recording's seconds), and set its output `width` and caption size (`ui`). |
| `sources/<id>/` | The silent recording (`.mp4`, no captions) and `taps.json`, every tap and drag with its time and position. |
| `tools/compose.py` | Builds a clip: speaks each line, holds the picture where a line is longer than the action, draws the captions next to the action and a ripple where each tap lands, and mixes the voice in. Writes `<id>.mp4`, `<id>.vtt` (the narration as subtitles) and `<id>.json` (timings). |
| `tools/narrate.py` | Text to speech with Kokoro-82M, cached by line. |
| `tools/assemble.py` | Joins a few clips into one Patreon video: fades through black between clips, a song underneath that fades in and out and dips by itself while the voice speaks, loudness at -14 LUFS, and one `.vtt` for the whole video. |
| `posts/<id>.json` | One assembled video: which clips, which song, where in the song to start and how loud. |
| `music/` | The two songs, their licence and `credits.json`. |
| `../docs/wiki/clips/` | Built clips (`.mp4`, `.vtt` subtitles, `.json` timings), shown on the guide pages. |
| `fonts/` | Inter SemiBold for the captions (SIL Open Font License, see `Inter-LICENSE.txt`). |

`sources/` comes from the `video-sources` branch, where `videos/recording/` holds the scripts
that drove the emulator and recorded the screen and the Garmin simulator on k76.

## Voice

The narration uses [Kokoro-82M](https://github.com/hexgrad/kokoro), voice `af_bella` by default,
through [kokoro-onnx](https://github.com/thewh1teagle/kokoro-onnx). The model and its voices are
Apache-2.0, so the clips can be used anywhere, Patreon included. kokoro-onnx is MIT.
Other voices are a flag away: `--voice af_heart`, `--voice bf_emma`.

## Build a clip

Needs Python 3.10 or newer and ffmpeg.

```bash
python3 -m venv ~/.venvs/videos
~/.venvs/videos/bin/pip install kokoro-onnx soundfile pillow numpy
mkdir -p ~/.cache/kokoro && cd ~/.cache/kokoro
curl -LO https://github.com/thewh1teagle/kokoro-onnx/releases/download/model-files-v1.0/kokoro-v1.0.onnx
curl -LO https://github.com/thewh1teagle/kokoro-onnx/releases/download/model-files-v1.0/voices-v1.0.bin
cd -   # back to the repo root
~/.venvs/videos/bin/python videos/tools/compose.py videos/clips/metronome-tempo.json --out docs/wiki/clips
```

Without `--out`, the clip lands in `videos/out/` (ignored by git). Set `KOKORO_DIR` to keep the model files
somewhere else. The first build of a line takes a second or two; later builds reuse
`videos/.cache/tts/`.

## Assemble a Patreon video

The songs are in `music/` with their credits in `music/credits.json` (both CC0, by HoliznaCC0).
A post names its clips and one song:

```bash
~/.venvs/videos/bin/python videos/tools/assemble.py videos/posts/metronome-basics.json --clips docs/wiki/clips
```

Besides the video and its `.vtt`, this writes `<id>.credits.md`: one line crediting the song.
**Put that line in the text of every page that shows the video** (the Patreon post, or any web
page), anywhere on the page. It never goes on the video itself.

Two built examples are in `posts/`:

- `metronome-basics.mp4`: tempo, beats and lights, 102.0 s, with Spring At Last. -14.1 LUFS.
- `metronome-watch.mp4`: the watch app and phone with watch, 101.1 s, with Sense Of Purpose.
  The phone-and-watch clip is wider, so it sits in the watch clip's frame with dark bars.

Music: "Sense Of Purpose" and "Spring At Last" by HoliznaCC0, from
[Spring at last (LOFI TAPE)](https://freemusicarchive.org/music/holiznacc0/spring-at-last-lofi-tape),
[CC0 1.0 Universal](https://creativecommons.org/publicdomain/zero/1.0/).

## The Metronome clips

Ten clips, built with `af_bella` at speed 0.95, in `../docs/wiki/clips/`, and shown on the guide pages:

| Clip | Length | Guide page |
|---|---|---|
| `metronome-tempo` | 34.8 s | Tempo and beats |
| `metronome-beats` | 37.3 s | Tempo and beats |
| `metronome-sound-vibrate` | 34.7 s | Feel the beat |
| `metronome-lights` | 29.9 s | Feel the beat |
| `metronome-land-on-the-beat` | 33.4 s | Play, and land on the beat |
| `metronome-presets` | 56.0 s | Presets |
| `metronome-settings` | 48.5 s | Phone settings |
| `metronome-watch` | 60.5 s | The watch app |
| `metronome-watch-settings` | 37.9 s | The watch app |
| `metronome-together` | 40.6 s | Phone and watch together |

They show Metronome 1.2, filmed before 1.3. The presets clip leaves out two share sheets and
the file picker, because the emulator has no app to share with and its picker lists unrelated
files; the settings clip leaves out two pauses. The watch clips were filmed in the Connect IQ
simulator with a filming build that only swaps Bluetooth for a local relay (see each source README).
