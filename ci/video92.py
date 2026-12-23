"""Run reproducible software-only codec checks for DU calling. No handset required."""
import json
from pathlib import Path
import re
import subprocess
import tempfile
import time

CODECS = {
    "libx264": ["-preset","veryfast","-tune","zerolatency","-bf","0"],
    "libvpx-vp9": ["-deadline","realtime","-cpu-used","7","-row-mt","1","-tile-columns","1","-lag-in-frames","0"],
    "libaom-av1": ["-usage","realtime","-cpu-used","8","-row-mt","1","-tiles","2x1","-lag-in-frames","0"],
    "libvpx": ["-deadline","realtime","-cpu-used","7","-lag-in-frames","0"],
}
FRAMES = 120
SOURCE = ["-f","lavfi","-i",f"testsrc2=size=1920x1080:rate=30:duration={FRAMES/30}"]

def run(test, codec, target):
    rate=f"{target}M"
    start=time.monotonic()
    subprocess.run(["ffmpeg","-nostdin","-v","error",*SOURCE,"-frames:v",str(FRAMES),
        "-pix_fmt","yuv420p","-c:v",codec,"-threads","4","-g","60",*CODECS[codec],
        "-b:v",rate,"-maxrate",rate,"-bufsize",rate,"-y",str(test)], check=True)
    seconds=time.monotonic()-start
    details=json.loads(subprocess.check_output(["ffprobe","-v","error","-count_frames","-select_streams","v:0",
        "-show_entries","stream=codec_name,width,height,avg_frame_rate,nb_read_frames:packet=size",
        "-of","json",str(test)]))
    info=details["streams"][0]
    assert (info["width"],info["height"],info["avg_frame_rate"],int(info["nb_read_frames"])) == (1920,1080,"30/1",FRAMES)
    measured=sum(int(packet["size"]) for packet in details["packets"])*8*30/FRAMES/1e6
    stats=subprocess.run(["ffmpeg","-nostdin","-hide_banner","-i",str(test),*SOURCE,
        "-filter_complex","[0:v]settb=1/30,setpts=N[a];[1:v]settb=1/30,setpts=N[b];[a][b]psnr",
        "-f","null","-"],check=True,capture_output=True,text=True).stderr
    psnr=re.search(r"PSNR .*average:([0-9.]+)",stats)
    assert psnr
    print(f'{info["codec_name"]} | {target} | {measured:.2f} | {FRAMES/seconds:.1f} | {float(psnr[1]):.2f}', flush=True)

if __name__ == "__main__":
    print("codec | target Mbps | payload Mbps | software encode fps | average PSNR in dB")
    print("---|---:|---:|---:|---:")
    with tempfile.TemporaryDirectory() as d:
        for codec in CODECS:
            for target in [3,6]:
                run(Path(d)/"sample.mkv",codec,target)
