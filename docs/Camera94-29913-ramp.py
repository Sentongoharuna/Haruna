"""Check the experimental work file using desktop FFmpeg and NumPy.
Run in the extracted LUT directory. This uses one neutral test ramp in memory.
"""
import subprocess
import numpy as np

def process(args, data):
    return subprocess.check_output(
        ["ffmpeg", "-v", "error", "-nostdin", *args, "pipe:1"], input=data)

# 10-bit 4:2:0, Y from 64 through 940 with 3 white padding columns.
y = np.minimum(np.arange(880) + 64, 940)
raw = np.full((48, 880), 512, dtype="<u2")
raw[:32] = y
v = "(val/maxval)"
hlg = f"if(lte({v},0.5),{v}*{v}/3,(exp(({v}-0.55991073)/0.17883277)+0.28466892)/12)"
white = (np.exp((.75 - .55991073) / .17883277) + .28466892) / 12
curve = f"maxval*log(1+64*{hlg}/{white})/log(1025)"
filt = ("scale=in_color_matrix=bt2020:in_range=tv:out_range=full,format=gbrp16le,lutrgb="
        + ":".join(f"{i}='{curve}'" for i in "rgb"))
lab = process(["-f", "rawvideo", "-pix_fmt", "yuv420p10le", "-s", "880x32", "-i", "pipe:0",
               "-vf", filt, "-c:v", "ffv1", "-pix_fmt", "gbrp16le", "-level", "3",
               "-threads", "2", "-color_range", "pc", "-f", "matroska"], raw.tobytes())
for table in ("lut3d=file=DU-Lab-v1-to-HLG.cube:interp=trilinear",
              "lut1d=file=DU-Lab-v1-to-HLG-1D.cube:interp=linear"):
    frame = process(["-i", "pipe:0", "-vf", table, "-pix_fmt", "gbrp16le",
                     "-f", "rawvideo"], lab)
    rgb = np.frombuffer(frame, dtype="<u2").reshape(3, 32, 880)[:, :, :877] / 65535
    error = abs(rgb * 876 + 64 - y[:877])
    print(table, "mean", round(error.mean(), 4), "max", round(error.max(), 4),
          "nonmonotonic steps", (np.diff(rgb, axis=2) < 0).sum())
