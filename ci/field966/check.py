"""Run after the Android debug build with JDK 17, NumPy, FFmpeg and FFprobe."""
from pathlib import Path
from tempfile import TemporaryDirectory
import os
import subprocess as sp

import numpy as np

here = Path(__file__).resolve().parent
cache = Path(os.getenv("GRADLE_USER_HOME", Path.home() / ".gradle")) / "caches"
lib = next((cache / "modules-2/files-2.1/org.jetbrains.kotlin/kotlin-stdlib/2.2.20").rglob("*.jar"))
kit = next((cache / "8.13/transforms").rglob("jetified-ffmpeg-kit-min-8.1.7-api.jar"))
jar = Path(os.environ["ANDROID_HOME"]) / "platforms/android-36/android.jar"
classes = Path(os.getenv("DU_APP_BUILD", here.parents[1] / "app/build")) / "tmp/kotlin-classes/debug"
jdk = Path(os.environ["JAVA_HOME"]) / "bin"
ff = ["ffmpeg", "-v", "error", "-y", "-threads", "2", "-filter_complex_threads", "2"]
with TemporaryDirectory() as tmp:
    base = Path(tmp)
    cp = os.pathsep.join(map(str, (classes,lib,kit,jar,base)))
    sp.run([jdk / "javac","-cp",cp,"-d",tmp,here / "Probe.java"],check=True)
    probe = [jdk / "java","-cp",cp,"Probe",tmp]
    sp.run(probe,check=True)
    for mode,start,length in (("tv",64,876),("pc",0,1023)):
        values = np.linspace(0,1,256)
        y = np.tile(np.round(values*length+start),(32,1)).astype("<u2")
        uv = np.full((16,256),512,dtype="<u2")
        raw = sp.check_output(ff+["-f","rawvideo","-pix_fmt","yuv420p10le","-s","256x32","-i","-",
            "-filter_complex",(base/mode).read_text(),"-map","[graded]","-pix_fmt","gbrp16le",
            "-f","rawvideo","-"],input=y.tobytes()+uv.tobytes())
        result = np.frombuffer(raw,dtype="<u2").reshape(3,32,256)/65535.
        expected = 1-(y.astype(float)-start)/length
        delta = np.abs(result-expected).max()
        print(mode,"single inverse LUT max normalised error",round(float(delta),6))
        assert delta < 0.004
    for n in (24,30,60):
        for kind,hz in (("fractional",f"{n*1000}/1001"),("integer",str(n))):
            path = base / "test.mp4"
            sp.run(ff+["-f","lavfi","-i",f"testsrc2=s=32x32:r={hz}:d=120","-threads","2",
                "-c:v","mpeg4","-bf","2","-video_track_timescale",str(n*1000),path],check=True)
            lines = sp.check_output(["ffprobe","-v","error","-select_streams","v:0",
                "-show_entries","packet=pts_time","-of","csv=p=0",path],text=True).splitlines()
            (base/"times").write_text("".join(f"{round(float(t)*1e6)}\n" for t in lines))
            sp.run(probe+[str(n),kind],check=True)
