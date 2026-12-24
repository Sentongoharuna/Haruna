"""Run with the compiled Android app, FFmpeg and numpy. Use synthetic media only."""
from pathlib import Path
from tempfile import TemporaryDirectory
import os
import subprocess as sp

import numpy as np

root = Path(__file__).resolve().parents[2]
cache = Path(os.getenv("GRADLE_USER_HOME", Path.home() / ".gradle")) / "caches"
lib = next((cache / "modules-2/files-2.1/org.jetbrains.kotlin/kotlin-stdlib/2.2.20").rglob("*.jar"))
kit = next((cache / "8.13/transforms").rglob("jetified-ffmpeg-kit-min-8.1.7-api.jar"))
jar = Path(os.environ["ANDROID_HOME"]) / "platforms/android-36/android.jar"
classes = root / "app/build/tmp/kotlin-classes/debug"
java = Path(os.environ["JAVA_HOME"]) / "bin/java"
ff = ["ffmpeg", "-v", "error", "-threads", "2", "-filter_complex_threads", "2"]

with TemporaryDirectory() as name:
    base = Path(name)
    sp.run([java, "-cp", os.pathsep.join(map(str, (classes, lib, kit, jar))),
            Path(__file__).with_name("Precision.java"), base], check=True)
    def graph(key):
        return ["-filter_complex", (base / key / "graph").read_text(), "-map", "[graded]", "-threads", "2"]

    # Feed 4,096 distinct neutral values in a single row. Count real decoded
    # values, since bit-depth metadata alone cannot show intermediate rounding.
    patch = np.broadcast_to(np.arange(4096,dtype="<u2") * 16,(3,32,4096)).tobytes()
    graded = None
    for key in ("clean", "grade", "png"):
        png = key == "png"
        path = base / ("frame.png" if png else key + ".mkv")
        codec = ["-c:v", "png"] if png else ["-c:v", "ffv1", "-level", "3", "-pix_fmt", "gbrp16le"]
        sp.run(ff + ["-f", "rawvideo", "-pix_fmt", "gbrp16le", "-s", "4096x32", "-i", "-"]
               + graph(key) + codec + ["-frames:v", "1", path], input=patch, check=True)
        width = 3840
        raw = sp.check_output(ff + ["-i", path, "-pix_fmt", "gbrp16le", "-f", "rawvideo", "-"])
        decoded = np.frombuffer(raw,dtype="<u2").reshape(3,-1,width)
        counts = [len(np.unique(channel[0])) for channel in decoded]
        print(key, "unique G/B/R", counts)
        assert min(counts) > 1024, "unexpected colour quantisation"
        if key == "grade":
            graded = decoded
        if png:
            assert np.array_equal(graded,decoded), "archive and PNG pixels disagree"

    for key, shape in (("eco","384x216"),("detail","1280x720")):
        path = base / (key + ".mp4")
        sp.run(ff + ["-f", "lavfi", "-i", "testsrc2=size=1280x720:rate=30:duration=2"]
               + graph(key) + ["-c:v", "mpeg4", "-q:v", "2", path], check=True)
        result = sp.check_output(["ffprobe","-v","error","-count_frames","-select_streams","v:0",
            "-show_entries","stream=width,height,nb_read_frames","-of","csv=p=0:s=x",path],text=True).strip()
        print(key, result)
        assert result == shape + "x60"


    # Optional real 4K encode without writing hundreds of MB to disk.
    # Each output packet contributes its timestamp, size and checksum.
    if os.getenv("DU_TEST_4K") == "1":
        import time
        start = time.monotonic()
        path = base / "packets.txt"
        with path.open("wb") as output:
            sp.run(ff + ["-f", "lavfi", "-i", "testsrc2=size=3840x2160:rate=24:duration=30,format=yuv420p10le"]
                   + graph("master") + ["-c:v", "prores_ks", "-profile:v", "3",
                     "-pix_fmt", "yuv422p10le", "-f", "framecrc", "-"], stdout=output, check=True)
        packets = [line.split(",") for line in path.read_text().splitlines() if not line.startswith("#")]
        assert len(packets)==720
        assert [int(row[2]) for row in packets]==list(range(720))
        assert all(int(row[4])>0 for row in packets)
        print("4K ProRes 422 HQ",len(packets),"consecutive packets,",sum(int(row[4]) for row in packets),
              "bytes,",round(time.monotonic()-start,1),"seconds elapsed")
