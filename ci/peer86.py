"""Independent test recipient for Android chat, receipts and transfer checks."""
import asyncio, json, pathlib, time, hashlib, uuid, secrets, urllib.request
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
import base64
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
from cryptography.hazmat.primitives.asymmetric import rsa,padding
enc=lambda b:base64.b64encode(b).decode()
raw=base64.b64decode
def api(op,**args):
    return query(dict(action="chat86",op=op,**args))
def unpack(label,secret,data):
    b=raw(data)
    return AESGCM(secret).decrypt(b[:12],b[12:],label.encode())
oaep=padding.OAEP(mgf=padding.MGF1(hashes.SHA1()),algorithm=hashes.SHA256(),label=None)
account=query(dict(action='enrol',recovery=hashlib.sha256(secrets.token_bytes(24)).hexdigest()))
me="d"+account["number"][-9:]
key=rsa.generate_private_key(public_exponent=65537,key_size=2048)
api("register",box=enc(key.public_key().public_bytes(serialization.Encoding.DER,serialization.PublicFormat.SubjectPublicKeyInfo)))
pathlib.Path("/tmp/du86.peer").write_text(me)
def post(members,room,kind,**arguments):
    keys=api("keys",members=members)['keys']
    secret=secrets.token_bytes(32)
    iv=secrets.token_bytes(12)
    identifier=str(uuid.uuid4())
    data=json.dumps(dict(room=room,kind=kind,**arguments)).encode()
    body=enc(iv+AESGCM(secret).encrypt(iv,data,identifier.encode()))
    boxes={v['device']:enc(serialization.load_der_public_key(raw(v['box'])).encrypt(secret,oaep)) for devices in keys.values() for v in devices}
    packet=json.dumps(dict(v=1,id=identifier,author=me,members=members,keys=boxes,body=body),separators=(',',':'))
    proof=device.sign(('DU86\n'+packet).encode(),ec.ECDSA(hashes.SHA256())).hex()
    assert api("post",members=members,packet=packet,proof=proof)['stored']
    return identifier
print("Waiting for the Android device")
cursor=0
received=set()
for attempt in range(115):
    time.sleep(1)
    for row in api("mail",since=cursor)['rows']:
        cursor=row['seq']
        if row['author']==me: continue
        serialization.load_der_public_key(bytes.fromhex(row['device'])).verify(bytes.fromhex(row['proof']),('DU86\n'+row['packet']).encode(),ec.ECDSA(hashes.SHA256()))
        p=json.loads(row['packet'])
        msg=json.loads(unpack(p['id'],key.decrypt(raw(p['keys'][pub]),oaep),p['body']))
        people=p['members']
        room=msg['room']
        if msg['kind']=='text':
            assert msg['text']=="Can you check the plans before our call?"
            assert msg['text'] not in row['packet']
            received.add('text')
            post(people,room,'read',target=p['id'])
            post(people,room,'text',text="Yes, send the original here. I’ll review it now.")
            print("Verified signed text and returned an encrypted reply and read receipt")
        if msg['kind']=='file':
            data=b''
            for i in range((msg['size']+262143)//262144):
                part=api('read',id=msg['file'],part=i)['data']
                data+=unpack("file86/%s/%s"%(msg['file'],i),raw(msg['secret']),part)
            assert data==b'Kampala site plan\n'*18000
            received.add('file')
            post(people,room,'read',target=p['id'])
            post(people,room,'text',text="I’ve opened the file. Let’s discuss it on video.")
            print("Verified exact 324000 original bytes after two independent encrypted file parts")
        if msg['kind']=='read':
            received.add("read")
    if received=={'file','text','read'}:break
assert received=={'file','text','read'},received
print("PASS signed two-way text, read receipt from Android, two-part file and exact byte comparison")
