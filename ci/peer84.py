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
    pc=RTCPeerConnection(RTCConfiguration(iceServers=[]))
    pc.addTrack(AudioStreamTrack())
    channels=[]
    @pc.on('connectionstatechange')
    async def state():print('Transport',pc.connectionState,flush=True)
    @pc.on('datachannel')
    def data(channel):
        channels.append(channel.label)
        print("Data channel established",flush=True)
    pathlib.Path('/tmp/du84.peer').write_text(account['number'])
    print('Ready for a test call',flush=True)
    mark=0;session=None;ended=False
    try:
        for i in range(240):
            res=await ask(action='poll',ack=mark,clear=True)
            mark=res.get('ack',mark)
            for m in res['events']:
                kind=m.get('kind')
                if kind=='offer':
                    assert not session
                    session=m['id']
                    await pc.setRemoteDescription(RTCSessionDescription(sdp=m['sdp'],type='offer'))
                    await pc.setLocalDescription(await pc.createAnswer())
                    await ask(action='send',event=dict(type='rtc',to=m['from'],id=session,kind='answer',sdp=pc.localDescription.sdp))
                    print('Answered the Android offer',flush=True)
                elif kind=='ice' and m['id']==session:
                    v=candidate_from_sdp(m['sdp'].removeprefix('candidate:'))
                    v.sdpMid=m['mid'];v.sdpMLineIndex=m['line']
                    await pc.addIceCandidate(v)
                elif kind=='bye' and m['id']==session:ended=True
            if ended:break
            await asyncio.sleep(.4)
        assert ended and 'du74' in channels
        stats=(await pc.getStats()).values()
        up=sum(x.packetsSent for x in stats if x.type=='outbound-rtp' and x.kind=='audio')
        down=sum(x.packetsReceived for x in stats if x.type=='inbound-rtp' and x.kind=='audio')
        print(f'Audio packets sent {up}, received {down}',flush=True)
        assert up>10 and down>10
        print('PASS · signed cloud call with bidirectional RTP and remote hang-up')
    finally:await pc.close()
asyncio.run(main())
