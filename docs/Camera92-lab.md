# DU Camera 92 and Server 6.1 lab results

These measurements use the V299.06 source from [the test release](https://github.com/Sentongoharuna/Haruna/releases/tag/du-92-29906). No customer calls, private videos or production message data were used. See the [39-item register](Camera92-upgrades.md) for open work.

## New messages and query time · 16 and 17

The production worker was run locally on a disposable in-memory SQLite database. There were 50,000 unrelated entries plus 48 target entries in each of the inbox and mail tables. Mail included synthetic base64 data. Each case had one warm-up and 100 sequential signed requests. Timing includes handler work through response-body reading and excludes creation of the signed request. These are local wall-clock measurements with no cellular connection, remote database latency or concurrent load.

case | rows | response bytes | gzip estimate | p50 ms | p95 ms
---|---:|---:|---:|---:|---:
mail | 24 | 34341 | 21220 | 0.652 | 1.404
mail | 1 | 1474 | 1033 | 0.492 | 0.943
mail | 0 | 46 | 56 | 0.425 | 0.667
poll | 32 | 4113 | 928 | 0.420 | 0.721
poll | 1 | 176 | 150 | 0.424 | 0.910
poll | 0 | 50 | 64 | 0.427 | 0.669

Verified cursor bounds, repeatable responses, gzip round trips and indexed retrieval for calls, mail and typing.

When just one message was new, retaining the cursor saved about 96% of the response bytes compared with refetching a full 24-row page in this fixture. Gzip added bytes to empty responses. The gzip column is an offline estimate. The test does not establish which production responses are compressed. Validate actual network bytes before adding compression on another layer.

## Loss recovery · 25 and 26

libopus 1.5.2
voice | target bps | lost frames | next-packet output differs | PLC RMS error | FEC request RMS error
---|---:|---:|---:|---:|---:
slt | 24000 | 82 | 81 | 2629.7 | 854.6
slt | 48000 | 82 | 81 | 2592.1 | 470.8
rms | 24000 | 95 | 94 | 1739.5 | 560.7
rms | 48000 | 95 | 94 | 1744.5 | 342.2

Each synthetic voice was encoded at 48 kHz mono with 20 ms frames, FEC enabled and 10% expected loss. The test discarded every tenth packet. It compared ordinary packet loss concealment (PLC) with decoding the next packet for in-band recovery when available. The reference was a loss-free decode of the same encoded stream. Error is measured in signed 16-bit sample units over lost frames only. Lower is better. The output difference count cannot identify how many frames contained redundancy. A decoder can also conceal a loss. Recovery depends on the next packet arriving in time. This experiment uses desktop libopus and does not certify WebRTC on Android or human speech quality.

## Low light and motion · 36 and 37

The compiled app's blend function processed the luma from all 24 frames of the [participant test fixture](../app/src/androidTest/assets/participant-check-NOTICE.txt) with simulated low exposure and repeatable Gaussian noise. Each sample was evaluated first at rest and then with a three-pixel horizontal shift per step. The numbers are luma-level errors measured against the noiseless darkened reference, before brightness lift.

scene | samples | raw RMS error | filtered RMS error
---|---:|---:|---:
still | 22118400 | 4.011 | 3.401
shift | 24576000 | 4.010 | 3.654

Samples above the ten-level threshold passed through unchanged: 5628683

This checks the temporal calculation only. Compare face colour, exposure, ghosting, battery use and sustained capture speed on real cameras. No optical stabilisation, colour or skin tone improvement can be concluded from the luma test.

## Reproduce

Check out this validation branch. Use Node 24, Python 3 with NumPy, libopus, FFmpeg with Flite, and JDK 17. For the last test first compile the camera using [the build guide](Camera92.md).

    node cloud84/bench92.mjs
    python3 ci/opus92.py
    bash ci/shadow92.sh

Data is generated locally. Exact durations, encoded sizes and error measurements vary by dependency version and machine.

## Video codec checks · 35, 38 and 39

Run `python3 ci/video92.py` with FFmpeg, FFprobe and software encoders libx264, libvpx and libaom. Every case produced and decoded 120 frames at 1920 × 1080 and 30 frames per second. Each clip used four seconds of FFmpeg's testsrc2 motion pattern. The encoding throughput includes generating the input and starting the encoder, using up to four encoder threads. Payload rates exclude container and transport overhead. Peak signal-to-noise ratio (PSNR) compares decoded frames with the original pattern.

codec | target Mbps | payload Mbps | software encode fps | average PSNR in dB
---|---:|---:|---:|---:
h264 | 3 | 3.06 | 128.1 | 39.55
h264 | 6 | 6.27 | 176.5 | 43.76
vp9 | 3 | 2.50 | 107.6 | 36.60
vp9 | 6 | 4.25 | 103.1 | 39.39
av1 | 3 | 2.96 | 69.1 | 38.60
av1 | 6 | 5.90 | 56.1 | 41.73
vp8 | 3 | 3.00 | 63.3 | 37.49
vp8 | 6 | 6.02 | 70.5 | 40.82

Short clips can overshoot or undershoot the target. Encoder settings differ across libraries. This experiment does not identify the best codec for a pair of handsets. It excludes camera capture, background effects, transport latency and hardware acceleration.

The packaged WebRTC dependency (150.7871.10) requests automatic exposure and checks for optical stabilisation, then video stabilisation, and continuous video autofocus on its Camera2 path. This confirms existing library behaviour only. For a physical comparison, use both cameras on each phone, record the negotiated codec and transmitted and received dimensions, repeat walking and backlit scenes, then compare with and without effects after 15 minutes. Record any drops below 30 fps, focus pulsing, blur or heat restrictions. Keep the same network and lighting for each comparison.
