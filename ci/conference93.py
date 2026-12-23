"""Offline 12-person mesh feasibility experiment on one host, with synthetic tones."""
import asyncio
import itertools
import math
import struct
import time
import sys
from unittest.mock import patch

import av
from aiortc import AudioStreamTrack, RTCPeerConnection, RTCConfiguration, RTCRtpSender

class Tone(AudioStreamTrack):
    def __init__(self, index):
        super().__init__()
        self.phase = index
        self.samples = struct.pack("<960h", *(int(9500 * math.sin(2*math.pi*(300+index*50)*n/48000))
                                              for n in range(960)))
    async def recv(self):
        tick = await super().recv()
        frame = av.AudioFrame(format="s16", layout="mono", samples=960)
        frame.sample_rate, frame.pts, frame.time_base = 48000,tick.pts,tick.time_base
        frame.planes[0].update(self.samples)
        return frame

async def run(size):
    pool, readers, audio = [], [], {}
    async def count(track, path):
        while True:
            pcm = memoryview((await track.recv()).planes[0]).cast('h')
            if max(pcm[:192:4])>500:
                audio[path] += 1
    def peer(sender,receiver):
        pc = RTCPeerConnection(RTCConfiguration(iceServers=[]))
        pool.append(pc)
        pc.addTrack(Tone(sender))
        codecs=[c for c in RTCRtpSender.getCapabilities('audio').codecs if c.mimeType.lower()=='audio/opus']
        assert codecs
        pc.getTransceivers()[0].setCodecPreferences(codecs)
        @pc.on('track')
        def receive(track):
            path=(receiver,sender)
            audio[path]=0
            readers.append(asyncio.create_task(count(track,path)))
        return pc
    async def offer(left,right):
        a,b=peer(left,right),peer(right,left)
        await a.setLocalDescription(await a.createOffer())
        await b.setRemoteDescription(a.localDescription)
        await b.setLocalDescription(await b.createAnswer())
        await a.setRemoteDescription(b.localDescription)
    try:
        pairs=list(itertools.combinations(range(size),2))
        for pos in range(0,len(pairs),11):
            await asyncio.gather(*(offer(*pair) for pair in pairs[pos:pos+11]))
        deadline=time.monotonic()+30
        while any(pc.connectionState!='connected' for pc in pool):
            assert time.monotonic()<deadline, str(__import__('collections').Counter(pc.connectionState for pc in pool))
            await asyncio.sleep(.2)
        assert len(audio)==2*len(pairs)
        print(f'{size} simulated participants, {len(pairs)} Opus links on loopback.',flush=True)
        await asyncio.sleep(1)
        base=audio.copy()
        cpu=time.process_time()
        start=time.monotonic()
        await asyncio.sleep(10)
        duration=time.monotonic()-start
        total=sorted(audio[key]-base[key] for key in base)
        print(f'{duration:.2f} s, {sum(v>0 for v in total)} of {len(total)} directions with decoded signal, {(time.process_time()-cpu)/duration:.2f} CPU cores')
        print('Frames with signal per direction, minimum / median / maximum',total[0],total[len(total)//2],total[-1])
        assert min(total)>0 and all(pc.connectionState=='connected' for pc in pool)
    finally:
        for r in readers:r.cancel()
        await asyncio.gather(*readers,return_exceptions=True)
        await asyncio.gather(*(pc.close() for pc in pool))
if __name__=="__main__":
    with patch('aioice.ice.get_host_addresses',return_value=['127.0.0.1']):
        size=int(sys.argv[1]) if len(sys.argv)>1 else 12
        assert 2<=size<=12
        asyncio.run(run(size))
