"""One temporary, test-only WebRTC endpoint. No directory, no saved credentials."""
import asyncio, json, pathlib, time, hashlib, uuid, secrets, urllib.request
from aiortc import AudioStreamTrack, RTCConfiguration, RTCPeerConnection, RTCSessionDescription
from aiortc.sdp import candidate_from_sdp
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec, utils
device=ec.generate_private_key(ec.SECP256R1())
pub=device.public_key().public_bytes(serialization.Encoding.DER,serialization.PublicFormat.SubjectPublicKeyInfo).hex()
def query(data):
    body=json.dumps(dict(**data,time=int(time.time()*1000),nonce=str(uuid.uuid4())),separators=(',',':'))
    sig=device.sign(('DU84\n'+body).encode(),ec.ECDSA(hashes.SHA256()))
    signature=b''.join(x.to_bytes(32,'big') for x in utils.decode_dss_signature(sig)).hex()
    packet=json.dumps(dict(body=body,sig=signature,pub=pub)).encode()
    req=urllib.request.Request("https://du-call-network.haruna52.chatgpt.site/v5",data=packet,headers={'Content-Type':'application/json'})
    with urllib.request.urlopen(req,timeout=18) as response:
        return json.load(response)
async def ask(**data):return await asyncio.to_thread(query,data)
async def main():
    account=await ask(action='enrol',recovery=hashlib.sha256(secrets.token_bytes(24)).hexdigest())
    await ask(action="plus85",op="edit",nick="field"+account["number"][-9:],state="Available",bio="Automated call check",company="DU test",waiting=False,discover=False)
    pc=RTCPeerConnection(RTCConfiguration(iceServers=[]))
    pc.addTrack(AudioStreamTrack())
    channels=[]
    counts=[0,0]
    async def measure():
        while pc.connectionState not in ('failed','closed'):
            stats=(await pc.getStats()).values()
            for i,(typ,attr) in enumerate([('outbound-rtp','packetsSent'),('inbound-rtp','packetsReceived')]):
                counts[i]=max(counts[i],sum(getattr(x,attr) for x in stats if x.type==typ and x.kind=='audio'))
            await asyncio.sleep(.2)
    observer=asyncio.create_task(measure())
    @pc.on('connectionstatechange')
    async def state():print('Transport',pc.connectionState,flush=True)
    @pc.on('datachannel')
    def data(channel):
        channels.append(channel.label)
        print("Data channel established",flush=True)
    pathlib.Path('/tmp/du84.peer').write_text(account['number'])
    print('Ready for a test call',flush=True)
    mark=0;session=None;ended=False;started=None;closed=None
    try:
        for i in range(240):
            res=await ask(action='poll',ack=mark,clear=True)
            mark=res.get('ack',mark)
            for m in res['events']:
                kind=m.get('kind')
                if kind=='offer':
                    assert not session
                    session=m['id'];started=time.monotonic();caller=m['from']
                    await pc.setRemoteDescription(RTCSessionDescription(sdp=m['sdp'],type='offer'))
                    await pc.setLocalDescription(await pc.createAnswer())
                    await ask(action='send',event=dict(type='rtc',to=m['from'],id=session,kind='answer',sdp=pc.localDescription.sdp))
                    print('Answered the Android offer',flush=True)
                elif kind=='ice' and m['id']==session:
                    v=candidate_from_sdp(m['sdp'].removeprefix('candidate:'))
                    print("ICE path",v.type,v.protocol,flush=True)
                    v.sdpMid=m['mid'];v.sdpMLineIndex=m['line']
                    await pc.addIceCandidate(v)
                elif kind=='bye' and m['id']==session:ended=True
            if ended:break
            if pc.connectionState=='closed':
                if not closed:
                    closed=time.monotonic()
                    print(f'Audio packets before disconnect: sent {counts[0]}, received {counts[1]}',flush=True)
                if time.monotonic()-closed>35:break
            if started and time.monotonic()-started>115:break
            await asyncio.sleep(.4)
        up,down=counts
        print(f'Hang-up received from Android over HTTPS: {ended}',flush=True)
        assert ended and 'du74' in channels
        print(f'Audio packets sent {up}, received {down}',flush=True)
        assert up>10 and down>10
        # Issue a fresh incoming call with its own description and verify explicit decline.
        await asyncio.sleep(14)
        reply=RTCPeerConnection(RTCConfiguration(iceServers=[]))
        try:
            reply.addTrack(AudioStreamTrack())
            reply.createDataChannel("du74")
            await reply.setLocalDescription(await reply.createOffer())
            key=str(uuid.uuid4())
            await ask(action='send',event=dict(type='rtc',mode='call',to=caller,id=key,kind='offer',sdp=reply.localDescription.sdp))
            for _ in range(70):
                r=await ask(action='poll',ack=mark,clear=True);mark=r.get('ack',mark)
                if any(m.get('kind')=='bye' and m.get('id')==key for m in r['events']):
                    print("Return call declined by the Android app")
                    break
                await asyncio.sleep(.5)
            else:raise AssertionError("Missing rejection")
        finally:await reply.close()
        print('PASS · signed cloud call with bidirectional RTP and remote hang-up')
    finally:
        observer.cancel()
        await pc.close()
asyncio.run(main())
