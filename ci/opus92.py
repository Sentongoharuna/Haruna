"""Offline packet loss experiment. No audio leaves memory and no real users participate."""
import ctypes as c
from ctypes.util import find_library
import subprocess
import numpy as np

lib = c.CDLL(find_library("opus") or "libopus.so.0")
P, I = c.c_void_p, c.c_int
for name, result, types in [
    ("opus_encoder_create", P, [I, I, I, c.POINTER(I)]),
    ("opus_decoder_create", P, [I, I, c.POINTER(I)]),
    ("opus_encoder_ctl", I, [P, I]),
    ("opus_encoder_destroy", None, [P]),
    ("opus_decoder_destroy", None, [P]),
    ("opus_encode", I, [P, P, I, P, I]),
    ("opus_decode", I, [P, P, I, P, I, I]),
    ("opus_get_version_string", c.c_char_p, []),
]:
    func = getattr(lib, name)
    func.argtypes, func.restype = types, result

RATE, FRAME = 48000, 960
def encode(samples, bps):
    status = I()
    codec = lib.opus_encoder_create(RATE, 1, 2048, c.byref(status))
    assert codec and not status.value
    packets = []
    try:
        # Bitrate, in-band FEC, expected packet loss percentage, voice signal.
        for request, value in [(4002, bps), (4012, 1), (4014, 10), (4024, 3001)]:
            assert lib.opus_encoder_ctl(codec, request, I(value)) == 0
        temp = c.create_string_buffer(4000)
        for frame in samples:
            n = lib.opus_encode(codec, frame.ctypes.data, FRAME, temp, len(temp))
            assert n > 0
            packets.append(temp.raw[:n])
    finally:
        lib.opus_encoder_destroy(codec)
    return packets

def decode(packets, missing, use_next):
    status = I()
    decoder = lib.opus_decoder_create(RATE, 1, c.byref(status))
    assert decoder and not status.value
    pcm = np.empty((len(packets), FRAME), dtype=np.int16)
    try:
        for i, packet in enumerate(packets):
            fec = i in missing and use_next and i+1 < len(packets) and i+1 not in missing
            data = packets[i+1] if fec else None if i in missing else packet
            n = lib.opus_decode(decoder, data, len(data or b""), pcm[i].ctypes.data, FRAME, int(fec))
            assert n == FRAME
    finally:
        lib.opus_decoder_destroy(decoder)
    return pcm.astype(np.float64)

def main():
    print(lib.opus_get_version_string().decode())
    print("voice | target bps | lost frames | next-packet output differs | PLC RMS error | FEC request RMS error")
    print("---|---:|---:|---:|---:|---:")
    for voice in ["slt", "rms"]:
        text = ("Please call again from the office when the meeting has ended. "
                "We can hear your voice clearly on the phone. ")*3
        audio = subprocess.check_output(["ffmpeg","-v","error","-f","lavfi","-i",
            f"flite=voice={voice}:text={text}","-ar",str(RATE),"-ac","1","-f","s16le","-"])
        samples = np.frombuffer(audio, dtype="<i2")
        frames = samples[:samples.size//FRAME*FRAME].reshape(-1,FRAME)
        lost = list(range(7,len(frames)-1,10))
        assert len(lost) >= 30
        for rate in (24000,48000):
            packets = encode(frames,rate)
            perfect = decode(packets,set(),False)
            plc = decode(packets,set(lost),False)
            fec = decode(packets,set(lost),True)
            def rms(value):
                return np.sqrt(np.mean((value[lost]-perfect[lost])**2))
            changed = np.count_nonzero(np.any(plc[lost]!=fec[lost],axis=1))
            print(f"{voice} | {rate} | {len(lost)} | {changed} | {rms(plc):.1f} | {rms(fec):.1f}")

if __name__ == "__main__":
    main()
