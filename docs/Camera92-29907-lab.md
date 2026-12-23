# Camera 92 V299.07 maintenance checks

These measurements use [the released source](https://github.com/Sentongoharuna/Haruna/tree/du-92-29907). The probes run offline on disposable data. For field checks see the [Samsung guide](Camera92-29907.md) and the [28 open items at the start of this release](Camera92-29907-upgrades.md).

## Voice conferences (75)

Start with two phones. Increase the group gradually while checking speech quality and heat. The server admits up to 12 participants in the voice-only mode. Do not rely on continuous playback at that size yet.

Simulated participants | Peer connections | Directions carrying audio | Median frames with signal in about 10 s
---:|---:|---:|---:
2 | 1 | 2 of 2 | 500
4 | 6 | 12 of 12 | 500
6 | 15 | 30 of 30 | 500
8 | 28 | 56 of 56 | 295
12 | 66 | 132 of 132 | 113

One Python event loop produced, encoded, received and decoded all Opus tones over loopback. A steady source produces about 500 frames in 10 seconds. At eight and twelve participants, the experiment fell behind. This is a throughput limit observed in this test. It cannot tell us the packet loss or capacity of separate Android devices. This check excludes DU signalling, physical audio, mobile networks and TURN. An initial desktop connection timeout also occurred with a different dependency set. The versions below completed every size.

## Captions (80)

Each small Vosk pack passed the app's file checksum and loaded. A single synthetic sentence per pack gave these word edit counts. Both English packs received the same US English voice. These samples cannot establish accuracy for any regional accent or language. Check names, numbers and times manually.

Pack | Word edits / reference words
---|---:
US English 0.15 | 4 / 14
Indian English 0.4 | 5 / 14
French 0.22 | 7 / 15
Spanish 0.42 | 2 / 17

## Mail and signalling (16, 17)

The local worker processed signed requests against in-memory SQLite with 50,000 unrelated rows plus 48 for the test account in each queue. The test checked indexes, cursor bounds, timing headers and byte equality after decompression. Each timing column covers 100 requests per case and excludes the internet and the production database. Payload sizes exclude HTTP headers. The large mail response shrank by about 38%.

case | rows | identity bytes | negotiated bytes | p50 ms | p95 ms
---|---:|---:|---:|---:|---:
mail | 24 | 34341 | 21215 | 1.502 | 3.143
mail | 1 | 1474 | 1474 | 0.481 | 0.755
mail | 0 | 46 | 46 | 0.504 | 0.783
poll | 32 | 4113 | 4113 | 0.601 | 0.868
poll | 1 | 176 | 176 | 0.395 | 0.707
poll | 0 | 50 | 50 | 0.353 | 0.786

## Video (36, 39)

Synthetic horizontal displacement of a textured 64 by 36 grid gave the following mean absolute change between adjacent frames in grid cells. The last two cases have the same rounded input pattern. This evaluates the app's estimated offsets before image resampling. Real walking, panning, skin tones and camera behaviour require handset trials.

Input amplitude | Before | After compensation
---:|---:|---:
1 | 0.67 | 0.15
2 | 1.33 | 0.30
3 | 2.00 | 0.68
4 | 2.00 | 0.68

A separate regression check on artificially darkened luma with added noise reduced RMS error from 4.011 to 3.401 for still samples and 4.010 to 3.654 for changing samples. All 5,628,683 samples above the motion threshold passed through unchanged.

## Reproduction

Use the validation branch with Node 24, FFmpeg, Python 3 and the JDK 17 debug build described in the Samsung guide. Use a clean Python environment. Download the four small model archives from [Vosk](https://alphacephei.com/vosk/models) into a local directory called models. Rename each vosk-model-small-VERSION.zip to model-VERSION.zip, keeping the language code as part of VERSION. Do not commit the models.

```sh
node cloud84/bench92.mjs
python3 -m pip install aiortc==1.14.0 av==16.1.0 aioice==0.10.1 pyOpenSSL==25.3.0 cryptography==46.0.7 vosk==0.3.45 espeakng-loader==0.2.4
for size in 2 4 6 8 12
do
  python3 ci/conference93.py "$size"
done
python3 ci/captions93.py models
bash ci/shadow92.sh
KOT=$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches/modules-2/files-2.1/org.jetbrains.kotlin/kotlin-stdlib/2.2.0" -name 'kotlin-stdlib-2.2.0.jar' | head -1)
java -cp "app/build/tmp/kotlin-classes/debug:$KOT" ci/Walking93.java
```
