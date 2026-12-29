import worker,{poll92} from './worker/index.js'
import {DatabaseSync} from 'node:sqlite'
import {readFileSync} from 'node:fs'
import {strict as assert} from 'node:assert'
const db=new DatabaseSync(':memory:')
db.exec(readFileSync('drizzle/0000_du.sql','utf8'))
db.exec(readFileSync('drizzle/0001_enable85.sql','utf8'))
db.exec(readFileSync('drizzle/0002_chat86.sql','utf8'))
const DB={prepare:s=>({bind:(...p)=>{
 const st=db.prepare(s)
 return {first:()=>st.get(...p),all:()=>({results:st.all(...p)}),run:()=>({meta:st.run(...p)})}
}}),batch:a=>a.map(t=>t.run())}
const host=process.env.DU_SERVER||"https://testing.invalid"
const env90={DB},background90=[]
const sender=req=>process.env.DU_SERVER?fetch(req):worker.fetch(req,env90,{waitUntil:p=>background90.push(p)})
const cv=crypto.subtle,hex=b=>Buffer.from(b).toString('hex')
async function client(){
 const key=await cv.generateKey({name:"ECDSA",namedCurve:"P-256"},true,["sign","verify"])
 const pub=hex(await cv.exportKey('spki',key.publicKey))
 const code=hex(crypto.getRandomValues(new Uint8Array(24)))
 const recovery=hex(await cv.digest('SHA-256',Buffer.from("DU84:"+code)))
 let ack=0
 async function go(action,args={},status=200){
  const body=JSON.stringify({action,nonce:crypto.randomUUID(),time:Date.now(),...args})
  const sig=hex(await cv.sign({name:"ECDSA",hash:"SHA-256"},key.privateKey,Buffer.from("DU84\n"+body)))
  const req=new Request(host+'/v5',{method:"POST",headers:{"Content-Type":"application/json"},body:JSON.stringify({body,pub,sig})})
  if(args.checkSocket92)return poll92({prepare:DB.prepare,first:async(s,...p)=>DB.prepare(s).bind(...p).first(),rows:async(s,...p)=>DB.prepare(s).bind(...p).all().results,run:async(s,...p)=>DB.prepare(s).bind(...p).run()},await req.text(),req.headers)
  if(args.testZip93)req.headers.set("Accept-Encoding","br, gzip")
  const actual=await sender(req)
  if(args.testZip93){
   assert.match(actual.headers.get("Server-Timing"),/^du;dur=/)
   assert.equal(actual.headers.get("Content-Encoding"),"gzip")
   return new Response(actual.body.pipeThrough(new DecompressionStream("gzip"))).json()
  }
  if(actual.status!==status)console.log(action,args.event?.op,actual.status,(await actual.clone().text()).slice(0,90))
  assert.equal(actual.status,status)
  return actual.json()
 }
 const enrol=()=>go("enrol",{recovery})
 const send=async(event,s)=>(await go("send",{event},s)).events
 const poll=async()=>{const r=await go("poll",{ack,clear:true});ack=r.ack;return r.events}
 const plan=(op,p={},s)=>send({type:'plan80',op,...p},s)
 const group=(op,id,p={},s)=>send({type:'group79',op,id,...p},s)
 async function vault(account,op,params,data,status){
  const body=JSON.stringify({account,action:"vault103",op,...params,nonce:crypto.randomUUID(),time:Date.now()})
  const sig=hex(await cv.sign({name:"ECDSA",hash:"SHA-256"},key.privateKey,Buffer.from("DU84\n"+body)))
  const result=await sender(new Request(host+"/vault103",{method:"POST",headers:{"X-DU-Proof":JSON.stringify({body,pub,sig}),"Content-Length":String(data?.byteLength||0)},body:data}))
  assert.equal(result.status,status)
  return result
 }
 return {pub,code,recovery,go,enrol,send,poll,plan,group,vault}
}
const a=await client(),b=await client(),c=await client(),x=await a.enrol(),y=await b.enrol(),z=await c.enrol()
if(!process.env.DU_SERVER){
 const pub=()=>Buffer.from(crypto.getRandomValues(new Uint8Array(32))).toString("base64")
 const key=pub(),server=pub(),ipv4="9.9.9.9",token="a".repeat(64)
 const load=auth=>sender(new Request(host+"/vpn-peers",{method:"POST",headers:{authorization:"Bearer "+auth}}))
 assert.equal((await load(token)).status,404)
 await a.go("vpnEnroll",{key},503)
 Object.assign(env90,{DU_VPN_PUBLIC_KEY:server,DU_VPN_SYNC:token,DU_VPN_IPV4:ipv4,DU_VPN_SLOTS:JSON.stringify({[x.h]:2})})
 await b.go("vpnEnroll",{key},403)
 await a.go("vpnEnroll",{key:"bad key"},400)
 assert.equal((await load("other")).status,403)
 assert.deepEqual(await a.go("vpnEnroll",{key}),{server,ipv4,slot:2})
 const peers=async()=>await (await load(token)).json()
 assert.deepEqual(await peers(),{server,peers:[{key,slot:2}]})
 env90.DU_VPN_SLOTS=JSON.stringify({[x.h]:2,[y.h]:3})
 await b.go("vpnEnroll",{key},409)
 assert.deepEqual(await peers(),{server,peers:[{key,slot:2}]})
 const replacement=pub()
 await a.go("vpnEnroll",{key:replacement})
 assert.deepEqual(await peers(),{server,peers:[{key:replacement,slot:2}]})
 env90.DU_VPN_SLOTS="{}"
 assert.deepEqual(await peers(),{server,peers:[]})
 for(const k of Object.keys(env90))if(k.startsWith("DU_VPN_"))delete env90[k]
 console.log("DU gateway: denied unconfigured, unlisted, malformed and unauthorized requests. Enrolled, rotated and revoked a public peer.")
}
if(!process.env.DU_SERVER){
 const storage=new Map()
 env90.BUCKET={
  async put(k,body){storage.set(k,body)},
  async get(k){return storage.has(k)?{body:storage.get(k)}:null},
  async delete(keys){keys.forEach(k=>storage.delete(k))},
  async list({prefix}){return {objects:[...storage].filter(([key])=>key.startsWith(prefix)).map(([key,v])=>({key,size:v.byteLength}))}}
 }
 const label=crypto.randomUUID()
 const item={key:label,slot:0,size:120}
 const raw=crypto.getRandomValues(new Uint8Array(120))
 const hash=hex(await cv.digest('SHA-256',raw))
 const store=(op,args={},data=null,status=200)=>a.vault(x.h,op,{...item,...args},data,status)
 await store('start')
 await store('finish',{},null,409)
 await store('write',{hash:"0".repeat(64),part:0},raw,400)
 await store('write',{hash,part:0},raw)
 await store('finish')
 await b.vault(y.h,'read',{...item,part:0},null,404)
 await b.vault(x.h,'read',{...item,part:0},null,403)
 assert.equal((await (await store("list")).json()).items[0].done,true)
 assert.equal(hex(await (await store('read',{part:0})).arrayBuffer()),hex(raw))
 await store('delete')
 assert.equal(storage.size,0)
 assert.equal((await (await store("list")).json()).items.length,0)
 console.log("Vault transfer, completion, integrity, account isolation and delete passed")
}
assert(x.number.match(/^DU-\d{9}$/));assert.equal(x.h,(await a.enrol()).h);assert.notEqual(x.number,y.number)
if(!process.env.DU_SERVER){
 assert.equal((await a.go('poll',{checkSocket92:true})).account85,x.h)
 await assert.rejects(()=>a.go("profile",{checkSocket92:true}))
 await assert.rejects(()=>a.go("poll",{checkSocket92:true,wait85:true}))
 assert.equal((await b.go("find",{target:x.h})).presence92,"Hidden")
 await a.go("presence92",{mode:"last"})
 assert.equal((await b.go("find",{target:x.h})).presence92,"Online")
 await a.go("presence92",{mode:"hidden"})
 const {key}=await a.go("groups92",{op:"create",title:"Friends"})
 const manage=(who,op,props={},status=200)=>who.go("groups92",{op,key,...props},status)
 const old=await manage(a,"invite")
 await manage(a,"revoke")
 await manage(b,"join",{token:old.token},403)
 const fresh=await manage(a,"invite")
 const joined=await manage(b,"join",{token:fresh.token})
 assert.notEqual(joined.room,fresh.room)
 await manage(c,"join",{token:fresh.token},403)
 await manage(b,"invite",{},403)
 await manage(a,"grant",{target:y.h})
 const third=await manage(b,"invite")
 assert.equal((await manage(c,"preview",{token:third.token})).owner,x.h)
 assert.equal((await manage(c,"join",{token:third.token})).members.length,3)
 await manage(b,"remove",{target:x.h},403)
 const voice=async who=> (await who.group("voice93","",{key,v93:true}))[0]
 const session=await voice(a)
 assert(session.audio93&&session.managed93)
 assert.equal((await voice(b)).id,session.id)
 await a.group("invite",session.id,{to:z.h},403)
 await b.group("voiceOnly",session.id,{on:false},400)
 await b.group("leave",session.id)
 assert.equal((await voice(b)).members.length,2)
 await manage(a,"remove",{target:y.h})
 await b.group("voice93","",{key,v93:true},403)
 assert.notEqual((await voice(c)).id,session.id)
 await a.poll();await b.poll();await c.poll()
 await manage(b,"view",{},403)
 console.log("6.3 signed poll, presence privacy and revocable group invitations OK")
}
console.log('Independent numbers and repeat registration OK')
await a.go("profile",{name:"Test host",photo:""})
assert.equal((await b.go("find",{target:x.h})).name,"Test host")
const call=crypto.randomUUID(),msg={type:'rtc',mode:'call',kind:'offer',id:call,to:y.h,sdp:'test',video78:true,from:z.h}
await a.send(msg);let e=await b.poll();assert.equal(e[0].from,x.h);assert(e[0].video78)
if(!process.env.DU_SERVER){
const progress={type:'progress90',id:call,step:'alert',to:z.h}
await c.send(progress,403)
await a.send(progress,403)
await b.send(progress)
assert.deepEqual((await a.poll())[0],{type:'progress90',id:call,from:y.h,step:'alert'})
for(const step of ['received','ringing','screen','wake91','answering']){
 await c.send({...progress,step},403)
 await b.send({...progress,step})
 assert.deepEqual((await a.poll())[0],{type:'progress90',id:call,from:y.h,step})
}
}
await c.send({...msg,kind:'answer'},403)
await b.send({...msg,to:x.h,kind:'answer'});assert.equal((await a.poll())[0].kind,'answer')
if(!process.env.DU_SERVER)await b.send({type:'progress90',id:call,step:'alert'},403)
await a.send({...msg,kind:'ice'});assert.equal((await b.poll())[0].kind,'ice')
await b.send({...msg,to:x.h,kind:'bye'})
assert.equal((await a.poll()).find(event=>event.id===call)?.kind,'bye')
await b.go('block',{target:x.h});await a.go("find",{target:y.h},404);await b.go('block',{target:x.h,on:false})
console.log('Direct call, answer, ICE, hangup, block and caller identity OK')
const w=new Date(Date.now()+600000).toISOString().slice(0,16)
const meeting=(await a.plan("save",{wall:w,title:"Trial",zone:"UTC",repeat:"weekly"}))[0].rows[0]
const {id,at}=meeting
assert.equal(meeting.dates.length,8)
await a.plan("issue",{id,to:y.h});await c.plan("enter",{id,at},403);await b.plan("delete",{id},403)
const invitation=(await b.plan('list'))[0].rows[0].invitation
await b.plan('receipt',{id,invitation})
let receipt=(await a.plan('list'))[0].rows[0].receipts[y.h]
assert(receipt.delivered&&!receipt.read)
await b.plan('receipt',{id,invitation,read:true})
assert((await a.plan('list'))[0].rows[0].receipts[y.h].read)
const topics=Array.from({length:24},(_,i)=>({label:'Topic '+i,minutes:i===0?1:180}))
await a.plan('topics',{id,topics})
await a.plan('topics',{id,topics:topics.concat(topics[0])},400)
await a.plan('topics',{id,topics:[{label:'Long',minutes:181}]},400)
await a.plan('topics',{id,topics:topics.slice(0,3)})
assert.equal((await b.poll()).filter(e=>e.type==='sync84'&&e.id===id).length,1)
await b.plan("rsvp",{id,at,reply:'accepted'})
assert.equal((await a.plan("list"))[0].rows[0].answers[y.h],"accepted")
const q=(await a.plan("ask83",{id,text:"Date?",options:["Fri","Sun"]}))[0].rows[0].poll83
await b.plan('vote83',{id,item:q.key,choice:1})
assert.deepEqual((await a.plan("list"))[0].rows[0].poll83.counts,[0,1])
const f=(await a.plan('begin83',{id,size:4,format:'text/plain',name:'test.txt'}))[0].item
await a.plan('part83',{id,item:f,offset:0,bytes:"ZmlsZQ=="})
assert.equal((await b.plan('read83',{id,item:f}))[0].bytes,'ZmlsZQ==')
const g=(await a.plan("enter",{id,at}))[0].id
await b.plan("enter",{id,at});await c.group('admit',g,{to:z.h},403)
await a.group('admit',g,{to:y.h})
const state=(await b.poll()).findLast(v=>v.op==='state')
assert.equal(state.members.length,2)
await b.group('timer',g,{index:0,action:'start'},400)
await a.group('moderate',g,{to:y.h,on:true})
for(const action of ['start','pause','reset','next']){
 const v=(await b.group('timer',g,{index:0,action}))[0]
 assert.equal(v.running82,action==='start')
}
await b.group('timer',g,{index:1,action:'previous'})
await a.group('moderate',g,{to:y.h,on:false})
const minutes=(await a.group('minuteAsk',g))[0].minutes
await a.group('minuteSave',g,{minutes},400)
await b.group('minuteAllow',g,{minutes})
assert((await a.group('minuteSave',g,{minutes})).some(e=>e.op==='minuteSaved'))
await a.group('minuteSave',g,{minutes},400)
console.log('Stage 8 OK · delivery, opened, offline collapse, topic limits, moderator timing and consent')
await b.group('hand',g,{on:true});assert.equal((await a.group('grant',g,{to:y.h}))[0].turn,y.h)
await a.group('end',g)
await a.plan('delete',{id})
console.log('Scheduling, approval boundaries, voting, attachments, group admission and moderation OK')
const r=await client()
await r.go('recover',{target:y.h,recovery:r.recovery,code:c.code},403)
assert.equal((await r.go('recover',{target:y.h,recovery:r.recovery,code:b.code})).h,y.h)
await b.go('me',{},403)
console.log('Recovery, rejecting wrong key and revoking old access OK')
const extra=(agent,op,data={},status)=>agent.go('plus85',{op,...data},status)
const nick='qa_'+crypto.randomUUID().replaceAll('-','').slice(0,14)
const meta={nick,company:'Test',bio:'Camera 85',state:'Available',waiting:true}
await extra(a,'edit',meta)
assert.equal((await extra(c,'directory',{nick})).h,x.h)
await extra(c,'edit',meta,409)
const k=await extra(c,'prepare',{label:'Test tablet'})
assert.equal((await extra(a,'approve',{ticket:k.ticket})).label,'Test tablet')
const devs=(await extra(a,'approve',{ticket:k.ticket,confirm:true})).devices
assert.equal((await c.go('me')).h,x.h)
await extra(c,'edit',meta,403)
assert(devs[0].seen88>0)
const ring=crypto.randomUUID()
await r.send({type:'rtc',kind:'offer',mode:'call',id:ring,to:x.h})
assert((await c.poll()).some(event=>event.kind==='offer'&&event.id===ring))
await a.send({type:'rtc',kind:'answer',id:ring,to:y.h})
assert((await c.poll()).some(event=>event.type==='settled88'&&event.answered&&event.id===ring))
assert(!(await a.poll()).some(event=>event.type==='settled88'&&event.id===ring))
await a.send({type:'rtc',kind:'bye',id:ring,to:y.h})
console.log('Linked device ring completion OK')
await extra(a,'detach',{ref:devs[0].ref})
assert.equal((await c.go('me')).h,z.h)
console.log('Unique names, approved phone, linked restrictions and removal OK')
const dial=async (agent,target,cid)=>agent.send({type:'rtc',mode:'call',kind:'offer',to:target,id:cid,sdp:'test'})
const cid=id85(),wid=id85()
function id85(){return crypto.randomUUID()}
await dial(c,x.h,cid)
await a.send({type:'rtc',kind:'answer',id:cid,to:z.h,sdp:'test'})
await dial(r,x.h,wid)
assert((await a.poll()).some(v=>v.id===wid))
for(const [key,dst] of [[cid,z.h],[wid,y.h]])await a.send({type:'rtc',kind:'bye',id:key,to:dst})
await extra(c,'memo',{to:x.h,data:'ZGF0YQ=='.slice(0,4).repeat(40)})
const note=(await extra(a,'mail')).items[0].k
assert((await extra(a,'play',{k:note})).data)
await extra(c,'play',{k:note},404)
await extra(a,'remove',{k:note})
await extra(a,'play',{k:note},404)
console.log('Second incoming call and recipient-only voice mailbox OK')
if(!process.env.DU_SERVER){
 const peers=[]
 for(let j=0;j<8;j++){const dev=await client();peers.push([dev,(await dev.enrol()).h])}
 const room=(await a.group('create',''))[0].id
 for(const [dev,handle] of peers.slice(0,7)){
  await a.group('invite',room,{to:handle})
  await dev.group('request',room)
  await a.group('admit',room,{to:handle})
 }
 assert.equal((await a.group('lock',room,{on:false}))[0].members.length,8)
 await a.group('invite',room,{to:peers[7][1]})
 await peers[7][0].group('request',room,{},400)
 await a.group('end',room)
 const large=(await peers[0][0].group('create','',{large93:true,v93:true}))[0]
 assert(large.large93&&large.audio93)
 for(let i=0;i<5;i++){const d=await client();peers.push([d,(await d.enrol()).h])}
 const host93=peers[0][0]
 for(const [dev,handle] of peers.slice(1,12)){
  await host93.group("invite",large.id,{to:handle})
  await dev.group("join",large.id,{v93:true})
  await host93.group("admit",large.id,{to:handle})
 }
 const members93=(await host93.group("lock",large.id,{on:false}))[0].members
 assert.equal(members93.length,12)
 assert(members93.every(m=>m.voiceOnly&&!m.camera&&!m.mic))
 await host93.group("invite",large.id,{to:peers[12][1]})
 await peers[12][0].group("join",large.id,{v93:true},400)
 await host93.group("end",large.id)
 console.log("Managed voice membership, 12 muted audio seats and 13th rejection OK")
 await extra(a,'sms' ,{mobile:'+256700000000'},503)
 console.log('Eight seats admitted, ninth rejected, unavailable SMS disabled OK')
}
const run86=async()=>{
 const [l,m,n]=await Promise.all([client(),client(),client()])
 const [u,v,w]=await Promise.all([l.enrol(),m.enrol(),n.enrol()])
 const go=(who,op,args={},status)=>who.go('chat86',{op,...args},status)
 const members=[u.h,v.h].sort(), b64=len=>Buffer.from(crypto.getRandomValues(new Uint8Array(len))).toString("base64")
 for(const who of [l,m,n])await go(who,'register',{box:b64(294)})
 const targets=(await go(l,'keys',{members})).keys
 assert.equal(targets[v.h][0].device,m.pub)
 await go(l,'register',{box:b64(294)},409)
 const fid=crypto.randomUUID(),piece=b64(4100)
 const reserve=crypto.randomUUID(),base87=(await go(l,'quota87')).used
 await go(l,'begin',{id:reserve,parts:1025,members},400)
 await go(l,'begin',{id:reserve,parts:1024,members})
 await go(m,'cancel87',{id:reserve})
 assert.equal((await go(l,'quota87')).used,base87+1024)
 await go(l,'cancel87',{id:reserve})
 assert.equal((await go(l,'quota87')).used,base87)
 console.log("6.3 OK · 256 MiB reservation, access control, cancellation and quota recovery")
 const dual=crypto.randomUUID()
 await go(l,'begin',{id:dual,parts:3,members})
 const up=(part,code=200)=>go(l,"part",{id:dual,part,data:piece,parallel92:true},code)
 await up(2,409);assert.equal((await up(1)).cursor,0)
 await go(m,"read",{id:dual,part:1},403)
 assert.equal((await up(0)).cursor,2)
 assert.equal((await up(1)).cursor,2)
 assert.equal((await up(2)).cursor,3)
 assert.equal((await go(m,"read",{id:dual,part:1})).data,piece)
 console.log("Two-part window, gap, replay and complete file checks passed")
 const start=()=>go(l,'begin',{id:fid,parts:2,members})
 assert.equal((await start()).cursor,0)
 await go(l,'part',{id:fid,part:0,data:piece})
 assert.equal((await start()).cursor,1)
 await go(m,'read',{id:fid,part:0},403)
 await go(n,'part',{id:fid,part:1,data:piece},409)
 await go(l,'part',{id:fid,part:1,data:b64(54)})
 assert.equal((await go(m,'read',{id:fid,part:0})).data,piece)
 await go(n,'read',{id:fid,part:0},403)
 const msg=ids=>({members:ids,packet:JSON.stringify({members:ids,author:u.h,id:crypto.randomUUID(),v:1,keys:{[l.pub]:b64(256),[m.pub]:b64(256),[n.pub]:b64(256)},body:b64(100)}),proof:'ab'.repeat(70)})
 const p=msg(members);p.packet=JSON.stringify({...JSON.parse(p.packet),body:b64(1200)})
 await go(l,'post',p);await go(l,'post',p)
 const page=await go(m,'mail')
 if(!process.env.DU_SERVER)assert.deepEqual((await m.go('chat86',{op:'mail',testZip93:true})).rows,page.rows)
 assert.equal(page.rows.length,1);assert.equal(page.rows[0].packet,p.packet)
 assert.equal((await go(n,'mail')).rows.length,0)
 assert.equal((await go(m,'mail',{since:page.rows[0].seq})).rows.length,0)
 await go(n,'post',p,400)
 await go(l,'typing',{members,room:'direct'})
 assert((await go(m,'mail')).typing.some(r=>r.author===u.h))
 await go(l,'post',msg([...members,w.h].sort()))
 assert.equal((await go(n,'mail')).rows.length,1)
 await m.go('block',{target:u.h,on:true})
 await go(l,'post',msg(members),404)
 await go(m,'read',{id:fid,part:0},403)
 console.log("Chat 86 OK · device binding, mail cursors, duplicate retry, group, typing, blocking, file resume and access")
}
await run86()

// Exercise the actual FCM request builder offline. Never send to Google in this test.
if(!process.env.DU_SERVER){
 const savedFetch=globalThis.fetch
 const fake=await cv.generateKey({name:'RSASSA-PKCS1-v1_5',modulusLength:2048,publicExponent:new Uint8Array([1,0,1]),hash:'SHA-256'},true,['sign','verify'])
 Object.assign(env90,{FB_PROJECT:'test',FB_EMAIL:'test@example.invalid',
  FB_PRIVATE_KEY:Buffer.from(await cv.exportKey('pkcs8',fake.privateKey)).toString('base64'),
  FB_ANDROID_KEY:'placeholder',FB_APP_ID:'test-app',FB_SENDER:'123',
  DU_RELAY_HOSTS:'one.invalid',DU_RELAY_SECRET:'test-primary',
  DU_ALT_HOST:'two.invalid',DU_ALT_SECRET:'test-second',
  DU_THIRD_HOST:'three.invalid',DU_THIRD_SECRET:'test-third'})
 const messages=[]
 globalThis.fetch=async(url,options)=>{
  if(url==='https://oauth2.googleapis.com/token')return Response.json({access_token:'fake'})
  assert.equal(url,'https://fcm.googleapis.com/v1/projects/test/messages:send')
  if(!messages.length){messages.push("expired");return new Response(null,{status:401})}
  messages.push(JSON.parse(options.body).message)
  return Response.json({error:{details:[{errorCode:'UNREGISTERED'}]}},{status:404})
 }
 try{
  const sender=await client(),receiver=await client()
  await sender.enrol()
  const to=(await receiver.enrol()).h
  const services=await receiver.go('plus85',{op:'services'})
  assert.equal(services.turn.length,3)
  assert.equal(new Set(services.turn.map(s=>s.credential)).size,3)
  assert.equal(services.push.app,'test-app')
  await receiver.go('plus85',{op:'push',token:'fake-device'})
  const call91=crypto.randomUUID()
  await sender.send({type:'rtc',mode:'call',kind:'offer',id:call91,to,sdp:'test'})
  await Promise.all(background90)
  assert.deepEqual(messages,['expired',{token:'fake-device',data:{op:'ring87',call:call91},android:{priority:'high',ttl:'30s',collapse_key:'ring87'}}])
  assert.equal(db.prepare('SELECT count(*) n FROM token85 WHERE token=?').get('fake-device').n,0)
  console.log('Offline FCM envelope, unregistered device cleanup and three TURN credentials OK')
 }finally{globalThis.fetch=savedFetch}
}

// The public status panel must stay useful without browser storage or an available health endpoint.
if(!process.env.DU_SERVER){
 const vm=await import('node:vm')
 const response=await sender(new Request(host+'/'))
 const html=await response.text()
 assert.equal(response.status,200)
 assert.match(html,/DU Call Server 6\.3\.2/)
 assert.match(html,/id="live93" role="status"/)
 assert.match(html,/prefers-contrast:more/)
 const service09=await (await sender(new Request(host+'/health'))).json()
 assert.equal(service09.version,6.3)
 assert.equal(service09.release,'6.3.2')
 const script=html.split('<script>')[1].split('</script>')[0]
 const nodes=new Map()
 const element=()=>({dataset:{},style:{},classList:{toggle(k,v){this[k]=v},contains(k){return this[k]===true}},children:[],setAttribute(){},
   append(c){this.children.push(c)},prepend(c){this.children.unshift(c)},replaceChildren(){this.children=[]}})
 for(const [,id] of html.matchAll(/ id="([^"]+)"/g))nodes.set(id,element())
 const get=id=>{assert.ok(nodes.has(id),id);return nodes.get(id)}
 let fail=false
 const context={document:{getElementById:get,createElement:element,body:element()},AbortController,
    performance,setTimeout,clearTimeout,fetch:async path=>{
     if(fail)throw Error('test interruption')
     return sender(new Request(host+path))
    }}
 vm.runInNewContext(script,context)
 await new Promise(resolve=>setTimeout(resolve,20))
 assert.equal(get('island93').dataset.state,'ok')
 assert.equal(get('chart93').children.length,1)
 get('paper11').onclick()
 assert.equal(get('paper11').textContent,'Liquid Black')
 get('style93').onclick()
 assert.equal(get('paper11').hidden,true)
 assert.equal(get('style93').textContent,'Use Liquid Glass')
 fail=true;await get('refresh').onclick()
 assert.equal(get('island93').dataset.state,'bad')
 assert.equal(get('wake').textContent,'Unconfirmed')
 fail=false;await get('refresh').onclick()
 assert.equal(get('island93').dataset.state,'ok')
 assert.match(get('time93').textContent,/1 failed/)
 console.log('Glass status, offline fallback, recovery and Classic toggle OK')
}
