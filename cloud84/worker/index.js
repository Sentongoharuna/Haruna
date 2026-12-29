// DU Camera application API. No browser session, exports of the directory, or public contact list.
const enc=new TextEncoder(), id=()=>crypto.randomUUID(), now=()=>Date.now(), day=86400000
const bytes=h=>Uint8Array.from(h.match(/../g)||[],x=>parseInt(x,16))
const hex=b=>Array.from(new Uint8Array(b),x=>x.toString(16).padStart(2,"0")).join("")
const digest=async s=>hex(await crypto.subtle.digest("SHA-256",enc.encode(s)))
const valid=h=>typeof h==="string"&&/^d[1-9][0-9]{8}$/.test(h)
const uuid=s=>typeof s==="string"&&/^[a-f0-9-]{36}$/.test(s)
const du=h=>"DU-"+h.slice(1)
class Refused extends Error {constructor(msg,code=400){super(msg);this.code=code}}
function need(ok,msg="Check your details",code=400){if(!ok)throw new Refused(msg,code)}
const clean=(s,len,optional=false)=>{need(typeof s==='string'&&s.length<=len&&!/[\x00-\x1f]/.test(s)&&(optional||s.trim()));return s.trim()}
const json=(v,s=200)=>Response.json(v,{status:s,headers:{"Cache-Control":"private, no-store","X-Content-Type-Options":"nosniff"}})
function store(db){
 const q=(s,...args)=>db.prepare(s).bind(...args)
 return {q,first:(...a)=>q(...a).first(),rows:async(...a)=>(await q(...a).all()).results,run:(...a)=>q(...a).run(),batch:a=>db.batch(a)}
}
async function limit(d,key,max,ms=60000){
 const row=await d.first("INSERT INTO guards(k,n,expiry) VALUES(?,1,?) ON CONFLICT(k) DO UPDATE SET n=n+1 WHERE n<? RETURNING n",key+":"+Math.floor(now()/ms),now()+ms,max)
 need(row,"Too many attempts. Please wait.",429)
}
const queue=(d,h,event,ms=90000)=>d.q("INSERT INTO inbox(recipient,body,expiry) VALUES(?,?,?)",h,JSON.stringify(event),now()+ms)
async function signed(d,r,vault=false){
 need(vault||+(r.headers.get('content-length')||0)<390000,"Request too large",413)
 const raw=await r.text();need(raw.length<390000)
 let a,b;try{a=JSON.parse(raw);b=JSON.parse(a.body)}catch{throw new Refused("Check request")}
 need(typeof a.pub==="string"&&/^[a-f0-9]{182}$/.test(a.pub)&&/^[a-f0-9]{128}$/.test(a.sig)&&b&&typeof b==="object")
 need(Number.isSafeInteger(b.time)&&Math.abs(b.time-now())<240000,"Check phone date and time",401)
 need(uuid(b.nonce))
 let ok=false
 try{
  const key=await crypto.subtle.importKey("spki",bytes(a.pub),{name:"ECDSA",namedCurve:"P-256"},false,["verify"])
  ok=await crypto.subtle.verify({name:"ECDSA",hash:"SHA-256"},key,bytes(a.sig),enc.encode("DU84\n"+a.body))
 }catch{}
 need(ok,"Device proof failed",403)
 const addr=await digest("du-cloud/"+(r.headers.get("CF-Connecting-IP")||"local")+"/"+Math.floor(now()/day))
 let owner=await d.first("SELECT h,touch FROM accounts WHERE pub=?",a.pub)
 if(b.action==="enrol" && !owner){
  need(/^[0-9a-f]{64}$/.test(b.recovery))
  await limit(d,"signup/"+addr,32,3600000)
  for(let t=0;t<4&&!owner;t++){
    const h='d'+(100000000+crypto.getRandomValues(new Uint32Array(1))[0]%900000000)
    await d.run("INSERT OR IGNORE INTO accounts(h,pub,recovery,touch) VALUES(?,?,?,?)",h,a.pub,b.recovery,now())
    owner=await d.first("SELECT h,touch FROM accounts WHERE pub=?",a.pub)
  }
 }
 if(b.action==="recover"){
  need(!await d.first("SELECT 1 FROM links85 WHERE pub=?",a.pub),"Detach linked device first",403)
  await limit(d,"restore/"+addr,12,3600000)
  need(/^[a-f0-9]{48}$/.test(b.code)&&/^[a-f0-9]{64}$/.test(b.recovery)&&valid(b.target))
  const old=await digest("DU84:"+b.code)
  need(old!==b.recovery&&(!owner||owner.h!==b.target))
  const claimed=await d.first("SELECT h FROM accounts WHERE recovery=? AND h=?",old,b.target)
  need(claimed,"Check your DU number and recovery key",403)
  // A replacement phone may already have an automatically allocated ID. Retire only that key.
  const tag=id()
  const [a1,a2]=await d.batch([
   d.q("UPDATE accounts SET pub=? WHERE pub=? AND EXISTS(SELECT 1 FROM accounts WHERE h=? AND recovery=?)","retired:"+tag,a.pub,b.target,old),
   d.q("UPDATE accounts SET pub=?,recovery=?,touch=? WHERE h=? AND recovery=?",a.pub,b.recovery,now(),b.target,old)])
  need(a2.meta.changes===1,"Recovery was already used",409)
  await d.batch([d.q("DELETE FROM links85 WHERE owner=? OR parent=?",b.target,a.pub),d.q("DELETE FROM approvals85 WHERE pub=?",a.pub)])
  owner=claimed
 }
 need(owner,"Sign in or recover your DU number",403)
 const linked=await d.first("SELECT a.h,a.touch FROM links85 l JOIN accounts a ON l.owner=a.h AND l.parent=a.pub WHERE l.pub=?",a.pub)
 if(linked){
  if(owner.touch<now()-30000)await d.run('UPDATE accounts SET touch=? WHERE pub=?',now(),a.pub)
  owner=linked
 }
 const h=owner.h
 b.pub85=a.pub;b.linked85=!!linked
 if(linked)need(!['recover','profile'].includes(b.action),"Use the main device",403)
 if(b.action!=="poll"){
  const nonce=await d.run("INSERT OR IGNORE INTO guards(k,n,expiry) VALUES(?,1,?)",h+"/"+b.nonce,now()+510000)
  need(nonce.meta.changes===1,"Already received",409)
 }
 if(owner.touch<now()-25000)await d.run("UPDATE accounts SET touch=? WHERE h=?",now(),h)
 return [h,b]
}
const blocked=async(d,u,v)=>!!await d.first("SELECT 1 FROM blocks WHERE (owner=? AND peer=?) OR (owner=? AND peer=?)",u,v,v,u)
async function reach(d,u,v){
 need(valid(v)&&u!==v,"Enter another DU number")
 const a=await d.first("SELECT h,name,photo,touch,private FROM accounts WHERE h=? AND pub NOT LIKE 'retired:%'",v)
 need(a&&!(await blocked(d,u,v)),"Number unavailable",404)
 if(a.private)need(await d.first("SELECT 1 FROM calls WHERE a=? AND b=? AND accepted=1",v,u),"Incoming calls restricted",403)
 return a
}
async function rtc(d,h,m,pub){
 const to=m.to,k=m.kind,key=m.id
 need(uuid(key)&&valid(to)&&h!==to&&["offer","answer","ice","bye","restart_offer","restart_answer","recheck","question","reply"].includes(k))
 const e={type:'rtc',from:h,kind:k,id:key,mode:'call',mid:String(m.mid||'').slice(0,48),line:+m.line||0,sdp:String(m.sdp||'').slice(0,32000),body:String(m.body||'').slice(0,180)}
 if(k==="offer"){
  need(m.mode==="call")
  await limit(d,"dial/"+h,12);await limit(d,"ring/"+h+to,4)
  const a=await reach(d,h,to)
  const wait=(await profile85(d,to)).waiting===1
  const profile=await d.first("SELECT name,photo FROM accounts WHERE h=?",h)
  Object.assign(e,{device92:pub,video78:!!m.video78,questions:true,name:profile.name||du(h),photo:profile.photo,purpose:String(m.purpose||'').slice(0,140)})
  const made=await d.run("INSERT OR IGNORE INTO calls(id,a,b,expiry) SELECT ?,?,?,? WHERE NOT EXISTS(SELECT 1 FROM calls WHERE (a=? OR b=?) AND expiry>?) AND (SELECT COALESCE(SUM(CASE WHEN accepted=1 THEN 1 ELSE 2 END),0) FROM calls WHERE (a=? OR b=?) AND expiry>?)<?",key,h,to,now()+45000,h,h,now(),to,to,now(),wait?2:1)
  need(made.meta.changes,"Busy or already ringing",409)
  e.until=now()+44000
  await d.batch([queue(d,to,e,44000),queue(d,to,{type:'history84',from:h,id:key,at:now(),video:!!m.video78},7*day)])
  return []
 }
 const c=await d.first("SELECT * FROM calls WHERE id=? AND expiry>?",key,now())
 if(!c)return []
 need(c.a===h&&c.b===to||c.b===h&&c.a===to,"No call",403)
 if(k==='answer'){
  need(h===c.b&&!c.accepted)
  const changed=await d.run("UPDATE calls SET accepted=1,expiry=? WHERE id=? AND accepted=0",now()+180000,key)
  need(changed.meta.changes,"Already answered",409)
  await d.run("DELETE FROM inbox WHERE recipient=? AND json_extract(body,'$.id')=? AND json_extract(body,'$.kind')='offer'",h,key)
 }else if(k==='bye'){
  await d.batch([d.q("DELETE FROM calls WHERE id=?",key),d.q("DELETE FROM inbox WHERE recipient IN (?,?) AND json_extract(body,'$.id')=? AND json_extract(body,'$.type')='rtc'",h,to,key)])
 }else if(k!=="ice"&&k!=="question"&&k!=="reply")need(c.accepted)
 if((k==='answer'||k==='bye')&&h===c.b&&(!c.accepted||k==='answer')){
  // Older clients can safely ignore this account-local terminal notice.
  await d.batch([d.q("DELETE FROM inbox WHERE recipient=? AND json_extract(body,'$.id')=? AND json_extract(body,'$.type')='history84'",h,key),
   queue(d,h,{type:'settled88',id:key,from:to,at:now(),by:await digest(pub),answered:k==='answer'},7*day)])
 }
 if(k!=="bye"&&await blocked(d,h,to))return []
 await queue(d,to,e,50000).run()
 return []
}
// A channel carries signed poll requests only. Never cache the owner or skip a device check.
// One response per request allows migration to ordinary HTTP on disconnect.
export async function poll92(d,raw,headers){
 need(typeof raw==="string"&&raw.length<8192)
 let parsed
 try{parsed=JSON.parse(JSON.parse(raw).body)}catch{}
 need(parsed?.action==="poll" && parsed.wait85!==true)
 const [h,b]=await signed(d,{headers,text:async()=>raw})
 b.socket93=true;return cloud(d,h,b)
}
function socket92(d,r){
 need(r.method==="GET"&&r.headers.get("Upgrade")?.toLowerCase()==="websocket"&&!r.headers.has("Origin"),"App connection only",403)
 const [client,server]=Object.values(new WebSocketPair())
 const headers=new Headers({"CF-Connecting-IP":r.headers.get("CF-Connecting-IP")||"local"})
 server.accept()
 let pending=false, last=0
 server.addEventListener("message",async ev=>{
  if(pending||now()-last<90){server.close(1008,"Wait for reply");return}
  pending=true;last=now()
  try{
   const result=await poll92(d,ev.data,headers)
   server.send(JSON.stringify(result))
  }catch{server.close(1008,"Use HTTPS")}finally{pending=false}
 })
 return new Response(null,{status:101,webSocket:client})
}
async function status92(d,a){
 const mode=(await get(d,"presence92/"+a.h))?.mode
 if(mode!=="online"&&mode!=="last")return {presence92:"Hidden"}
 const live=a.touch>now()-65000
 const busy=live&&!!await d.first("SELECT 1 FROM calls WHERE (a=? OR b=?) AND expiry>? LIMIT 1",a.h,a.h,now())
 return {online:live,busy,presence92:busy?"Busy":live?"Online":"Offline",...(mode==="last"&&!live?{last92:Math.floor(a.touch/60000)*60000}:{})}
}
// A managed roster creates a fresh encrypted conversation after a membership change.
// Only an administrator may issue a one-use invite. Prior messages stay with their original recipients.
async function groups92(d,h,b){
 await limit(d,"group92/"+h,30)
 const op=b.op
 if(op==="create"){
  const roster={owner:h,admins:[],members:[h],title:clean(b.title,52),room:id(),key:id()}
  await put(d,"roster92/"+roster.key,roster)
  return roster
 }
 need(uuid(b.key))
 const key="roster92/"+b.key, p=await get(d,key)
 need(p,"Group unavailable",404)
 if(op==="join"||op==="preview"){
  need(uuid(b.token)&&b.token===p.token&&p.until>now()&&!p.members.includes(h)&&p.members.length<8,"Invitation unavailable",403)
  await reach(d,h,p.owner)
  if(op==="preview")return {owner:p.owner,title:p.title}
  for(const m of p.members)await reach(d,h,m)
  p.members.push(h);p.members.sort();p.room=id();delete p.token;delete p.until
 }else{
  need(p.members.includes(h),"Members only",403)
  if(op!=="view"){
   need(h===p.owner||p.admins.includes(h),"Administrator required",403)
   if(op==="invite"){
    need(p.members.length<8,"Group full")
    p.token=id();p.until=now()+15*60000
   }else{
    if(op!=="revoke"){
     const t=b.target
     need(h===p.owner&&p.members.includes(t)&&t!==p.owner,"Owner required",403)
     need(["grant","demote","remove"].includes(op))
     p.admins=p.admins.filter(x=>x!==t)
     if(op==="grant")p.admins.push(t)
     if(op==="remove"){p.members=p.members.filter(x=>x!==t);p.room=id()}
    }
    delete p.token;delete p.until
   }
  }
 }
 if(op!=="view"){
  await put(d,key,p)
  // On a removal end all media for the previous membership, including outstanding invitations.
  if(op==="remove"||op==="join"){
   const old=await get(d,"voice93/"+b.key)
   if(old){
    const live=await get(d,"room/"+old.rid)
    if(live && !live.ended && live.roster93===b.key && live.membership93!==p.room){
     live.ended=true
     await put(d,"room/"+old.rid,live,120000)
     await d.batch(Object.keys(live.seats).map(name=>queue(d,name,{type:"group79",op:"closed",id:old.rid,notice:"Group membership changed. Reopen the voice room."})))
    }
   }
  }
 }
 if(op!=="invite"){delete p.token;delete p.until}
 return p
}

// One primary DU device per approved slot. The gateway pulls public peers over HTTPS.
// No WireGuard private keys or TURN secrets go through these routes.
function wgPublic(s){
 if(typeof s!=="string" || !/^[A-Za-z0-9+/]{43}=$/.test(s))return false
 const raw=atob(s)
 return raw.length===32 && btoa(raw)===s && raw!=="\0".repeat(32)
}
function vpnSettings(env){
 const server=env.DU_VPN_PUBLIC_KEY,ipv4=env.DU_VPN_IPV4
 const disabled="DU gateway is not configured"
 need(wgPublic(server) && /^[a-f0-9]{64}$/.test(env.DU_VPN_SYNC||""),disabled,503)
 const a=String(ipv4).split(".").map(Number)
 need(a.length===4 && a.join(".")===ipv4 && a.every(x=>Number.isInteger(x)&&x>=0&&x<=255)
  && a[0]>0 && a[0]<224 && ![10,127].includes(a[0]) && !(a[0]===169&&a[1]===254)
  && !(a[0]===192&&a[1]===168) && !(a[0]===172&&a[1]>=16&&a[1]<=31)
  && !(a[0]===100&&a[1]>=64&&a[1]<=127),disabled,503)
 const slots=JSON.parse(env.DU_VPN_SLOTS||"{}")
 const entries=Object.entries(slots)
 need(entries.length<=32 && entries.every(([h,n])=>valid(h)&&Number.isInteger(n)&&n>=2&&n<=254)
  && new Set(Object.values(slots)).size===entries.length,disabled,503)
 return {server,ipv4,slots}
}
async function vpnEnroll(d,h,b,env){
 const {server,ipv4,slots}=vpnSettings(env)
 need(!b.linked85 && Object.hasOwn(slots,h),"DU gateway access required",403)
 need(wgPublic(b.key) && b.key!==server,"Invalid device public key")
 await limit(d,"vpn/"+h,12)
 const slot=slots[h]
 const record={key:b.key,device:await digest(b.pub85),slot,server}
 const saved=await d.first(`INSERT INTO docs(id,owner,version,value,expiry)
   SELECT ?,?,1,?,? WHERE NOT EXISTS (
    SELECT 1 FROM docs WHERE id GLOB 'vpn/*' AND owner<>? AND expiry>?
    AND json_extract(value,'$.key')=? AND json_extract(value,'$.server')=?)
   ON CONFLICT(id) DO UPDATE SET version=version+1,value=excluded.value,expiry=excluded.expiry RETURNING version`,
   "vpn/"+h,h,JSON.stringify(record),now()+30*day,h,now(),b.key,server)
 need(saved,"Generate a new device key",409)
 return {server,ipv4,slot}
}
async function vpnPeers(d,request,env){
 need(request.method==="POST" && /^[a-f0-9]{64}$/.test(env.DU_VPN_SYNC||""),"Unavailable",404)
 const token=request.headers.get("authorization")||""
 need(await digest(token)===await digest("Bearer "+env.DU_VPN_SYNC),"Forbidden",403)
 const {server,slots}=vpnSettings(env)
 const ids=Object.keys(slots).map(h=>"vpn/"+h)
 const rows=ids.length?await d.rows("SELECT d.owner,d.value,a.pub FROM docs d JOIN accounts a ON a.h=d.owner WHERE d.id IN ("+
  ids.map(()=>"?").join(",")+") AND d.expiry>?",...ids,now()):[]
 const peers=[]
 for(const row of rows){
  const r=JSON.parse(row.value)
  if(r.server===server && r.slot===slots[row.owner] && r.device===await digest(row.pub) && wgPublic(r.key))
   peers.push({key:r.key,slot:r.slot})
 }
 return json({server,peers})
}
async function cloud(d,h,b,env,ctx){
 if(b.action==="vpnEnroll")return vpnEnroll(d,h,b,env)
 if(b.action==="groups92")return groups92(d,h,b)
 if(b.action==="presence92"){
  const key="presence92/"+h
  if(b.mode!==undefined){
   need(["hidden","online","last"].includes(b.mode))
   const prev=await get(d,key)
   await put(d,key,{owner:h,mode:b.mode,_rev:prev?._rev||0})
  }
  return {mode:(await get(d,key))?.mode||"hidden"}
 }
 if(b.action==='chat86')return service86(d,h,b,env,ctx)
 if(b.action==='plus85')return extras85(d,h,b,env)
 const action=b.action
 if(action==='poll'){
  const ack=Number.isSafeInteger(b.ack)?Math.max(0,b.ack):0
  if(ack>0&&b.clear===true&&!b.linked85&&!await d.first("SELECT 1 FROM links85 WHERE owner=?",h))await d.run("DELETE FROM inbox WHERE recipient=? AND seq<=?",h,ack)
  if(b.live===true)await d.run("UPDATE calls SET expiry=? WHERE (a=? OR b=?) AND accepted=1 AND expiry>?",now()+180000,h,h,now())
  const read=()=>d.rows("SELECT seq,body FROM inbox WHERE recipient=? AND seq>? AND expiry>? ORDER BY seq LIMIT 32",h,ack,now())
  let rows=await read()
  if(b.socket93&&b.stream93===true && !b.wait85 && !rows.length){
   for(const ms of [130,220,360]){
    await new Promise(done=>setTimeout(done,ms))
    rows=await read()
    if(rows.length)break
   }
  }
  // A signed background-only wait reduces wake latency and tolerates suspended clients.
  if(b.wait85===true)for(let i=0;i<4&&!rows.length;i++){
   await new Promise(done=>setTimeout(done,[360,720,1350,2100][i]));rows=await read()
  }
  const events=rows.map(x=>JSON.parse(x.body))
  const mine=events.some(e=>e.type==='settled88')?await digest(b.pub85):''
  return {account85:h,events:events.filter(v=>v.type!=='settled88'||v.by!==mine).map(v=>{if(v.type==='settled88')delete v.by;return v}),ack:rows.at(-1)?.seq||ack}
 }
 if(action==='profile'){
  const name=clean(b.name,52,true),photo=b.photo||""
  need(typeof photo==='string'&&photo.length<=15000&&/^[a-zA-Z0-9+/=]*$/.test(photo))
  await d.run("UPDATE accounts SET name=?,photo=?,private=? WHERE h=?",name,photo,b.quiet?1:0,h)
 }else if(action==='find'){
  await limit(d,"lookup/"+h,100)
  const a=await reach(d,h,b.target)
  return {h:a.h,name:a.name,photo:a.photo,...await profile85(d,a.h),...await status92(d,a)}
 }else if(action==='block'||action==='report'){
  need(valid(b.target)&&b.target!==h)
  if(action==='report')await d.run("INSERT OR REPLACE INTO reports(reporter,subject,at84) VALUES(?,?,?)",h,b.target,now())
  if(b.on!==false){
   await d.run("INSERT OR IGNORE INTO blocks(owner,peer) VALUES(?,?)",h,b.target)
   await d.run("DELETE FROM calls WHERE (a=? AND b=?) OR (b=? AND a=?)",h,b.target,b.target,h)
  }else await d.run("DELETE FROM blocks WHERE owner=? AND peer=?",h,b.target)
 }else if(action==='send'){
  const m=b.event; need(m&&typeof m==='object')
  if(m.type==='progress90'){
   need(uuid(m.id)&&['received','alert','ringing','answering','screen','wake91'].includes(m.step))
   const c=await d.first('SELECT a FROM calls WHERE id=? AND b=? AND accepted=0 AND expiry>?',m.id,h,now())
   need(c,'No pending invitation',403)
   await limit(d,'progress/'+h,100)
   console.info("DU incoming call event",m.step)
   await queue(d,c.a,{type:'progress90',id:m.id,from:h,step:m.step},44000).run()
   return {events:[]}
  }
  if (m.type==='rtc'){
   const events=await rtc(d,h,m,b.pub85)
   if(m.kind==='offer'){
    if(!fb85(env))console.warn("DU ring push unavailable")
    else ctx.waitUntil(push85(d,env,m.to,"ring87",m.id).catch(()=>console.warn("DU ring push failed before dispatch")))
   }
   return {events}
  }
  if (m.type==='plan80')return {events:await planner(d,h,m)}
  if (m.type==='group79')return {events:await group(d,h,m)}
  throw new Refused("Unsupported operation")
 }else need(["enrol","recover","me"].includes(action))
 const me=await d.first('SELECT h,name,photo,private FROM accounts WHERE h=?',h)
 return {...me,number:du(h),...await profile85(d,h),linked85:b.linked85,devices85:b.linked85?[]:await devices85(d,h,b.pub85),blocked:(await d.rows("SELECT peer FROM blocks WHERE owner=?",h)).map(x=>x.peer)}
}
async function cleanDB(d){
 for(const [t,time] of [["mail86","expiry"],["blocks86","expiry"],["media86","expiry"],["typing86","expiry"],["approvals85","expiry"],["memo85","expiry"],["token85","expiry"],["guards","expiry"],["calls","expiry"],["inbox","expiry"],["chunks","expiry"],["docs","expiry"]])
   await d.run("DELETE FROM "+t+" WHERE rowid IN (SELECT rowid FROM "+t+" WHERE "+time+"<? LIMIT 100)",now())
}
function status(){
 return new Response(`<!doctype html>
<html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>DU Call Server 6.3.2</title>
<style>
*{box-sizing:border-box}body{margin:0;background:#08131f;color:#eef6ff;font:16px/1.57 system-ui,sans-serif}
main{max-width:780px;margin:auto;padding:32px 22px 70px}header{display:flex;gap:16px;align-items:center;letter-spacing:.1em;text-transform:uppercase;font-size:13px;font-weight:650;color:#78e6cf}
b{color:#7ce7ce}h1{font-size:clamp(35px,6vw,56px);letter-spacing:-.04em;line-height:1.12;margin:36px 0 15px}h2{letter-spacing:-.025em;font-size:24px;margin:32px 0 5px}
p,li{color:#c1d3e4;margin:8px 0 16px}h3{font-size:18px;margin:5px 0}
section{border:1px solid #345167;background:#0c1f2e;border-radius:19px;padding:20px;margin-top:22px}
dl{margin:0}dl div{display:flex;justify-content:space-between;gap:16px;border-bottom:1px solid #294356;padding:12px 0}
dd{text-align:right;color:#90c7ff;font-weight:640;margin:0}#health{color:#99ebde;font-size:14px}
button{font:inherit;font-weight:650;cursor:pointer;color:#041728;background:#77e7cd;border:0;border-radius:12px;padding:12px 22px}
button:focus-visible,summary:focus-visible{outline:3px solid white;outline-offset:4px}
summary{font-weight:650;cursor:pointer;padding:14px 0}details{border-bottom:1px solid #284354}small{color:#a7c1d4}svg{flex:none}
header{border:1px solid #38617a;border-radius:36px;background:linear-gradient(110deg,#102e3e,#070e1b,#122333);width:fit-content;padding:7px 22px 7px 9px;letter-spacing:.04em}
header svg{width:38px;height:38px}button{border-radius:26px;min-height:48px;margin-block:5px}button[aria-pressed=true]{background:#aed5ff}
@media(max-width:520px){main{padding:18px 14px 40px}header{font-size:.82rem}section{padding:16px}dl div{flex-direction:column;gap:4px}dd{text-align:left}button{width:100%}}
@media(prefers-reduced-motion:no-preference){button{transition:background-color .16s}button:hover{background:#c7faff}}
body{font-variant-numeric:tabular-nums}
body:not(.classic){background:radial-gradient(ellipse 550px 500px at 78% 6%,#143b54,transparent),radial-gradient(ellipse 620px 550px at 8% 35%,#0d2c30,transparent),#070b10}
body:not(.classic) :is(header,section,details){border:1px solid #526b80;background:linear-gradient(115deg,#aacfff16,#11233494 65%,#7ddcff0d);box-shadow:inset 0 1px #def7ff28,0 20px 70px #0002;backdrop-filter:blur(14px)}
body:not(.classic) section{border-radius:28px;padding:clamp(16px,3vw,30px)}
body:not(.classic) details{padding:0 18px;margin:10px 0;border-radius:19px}
main{max-width:860px}.top{display:flex;flex-wrap:wrap;justify-content:space-between;align-items:center;gap:8px}
#style93,#watch{color:#cfefff;border:1px solid #7394ad;background:#102332}#watch[aria-pressed=true]{color:#a2ffe1;border-color:#75edcc}
#style93{font-size:14px;padding:8px 16px;width:auto}button:active{transform:scale(.99)}
#island93{display:flex;align-items:center;gap:12px;justify-content:space-between;flex-wrap:wrap;padding:8px 14px;margin:16px 0 8px;border-radius:22px;background:#061320;border:1px solid #416277}
#island93 b:before{content:"";display:inline-block;width:8px;height:8px;border-radius:8px;background:currentColor;margin-right:9px}
#island93[data-state=bad] b,#relays.warn{color:#ffc26b}
#chart93{display:flex;align-items:end;gap:4px;min-width:88px;height:28px}
#chart93 i{background:#83d7ff;display:block;width:6px;border-radius:5px}
#history{font-size:14px;padding-left:24px}#history:empty{display:none}
body:not(.classic) summary{min-height:54px}
@media(min-width:690px){body:not(.classic) dl{display:grid;grid-template-columns:1fr 1fr;gap:0 28px}body:not(.classic) dl div:first-child{grid-column:1/-1}}
@media(prefers-reduced-transparency:reduce),(forced-colors:active){body:not(.classic) :is(header,section,details){background:#101820;backdrop-filter:none}}
@media(prefers-reduced-motion:reduce){button:active{transform:none}}
button:focus-visible,summary:focus-visible,a:focus-visible{outline:3px solid #a0eeff;outline-offset:4px}
summary{min-height:48px;line-height:1.5;cursor:pointer}
#island93{overflow-wrap:anywhere;min-height:48px}
#time93,dd{font-variant-numeric:tabular-nums}
#chart93{max-width:100%;overflow:hidden}
@media(max-width:440px){#island93{align-items:flex-start;flex-direction:column}button{min-height:48px}dl div{flex-wrap:wrap}dd{margin:0;text-align:left}main{padding:12px}}
@media(prefers-contrast:more){body:not(.classic) :is(section,header,details),#island93{background:#04111d;color:white;border-color:white}dt,dd,summary,p{color:white}}
@media(forced-colors:active){button:focus-visible,summary:focus-visible{outline-color:Highlight}#chart93 i{background:CanvasText}}
#paper11{font-size:.95rem}
body.paper11:not(.classic){color:#101b2c;background:linear-gradient(135deg,#e3f4fa,#f8fafc 45%,#deebf5)}
body.paper11:not(.classic) :is(header,section,details,#island93){background:#ffffffed;border-color:#637689;box-shadow:0 5px 20px #2038500c;color:#101b2c}
body.paper11:not(.classic) :is(p,li,small,summary,dt,#time93){color:#25435a}
body.paper11:not(.classic) :is(dd,b,#health,#path89){color:#005a75!important}
body.paper11:not(.classic) #island93[data-state=bad] b{color:#912235!important}
body.paper11:not(.classic) button{background:#005a75;color:white;border-color:#005a75}
body.paper11:not(.classic) :focus-visible{outline:3px solid #005a75;outline-offset:3px}
body.paper11:not(.classic) #chart93 i{background:#006b83}
@media(forced-colors:active){button:focus-visible,summary:focus-visible{outline:3px solid Highlight!important}}
</style><main><div class="top">
<header><svg viewBox="0 0 48 48" width="48" height="48" fill="none" stroke="currentColor" stroke-width="2"><circle cx="24" cy="24" r="22"/><path d="M6 24h9l4-10 7 21 5-11h11"/></svg>DU Camera 93 &nbsp; / &nbsp; Internet calls</header><button id="style93" type="button">Use Classic</button><button type="button" id="paper11" aria-pressed="false">Pure White</button></div>
<h1>DU Call Server 6.3.2</h1>
<p>Check the service, then place a test call from the Dynamic Island. Both phones need a DU number and an internet connection.</p>
<section aria-label="Network checks"><h3>Current service status</h3>
<div id="island93" role="group" aria-label="Live server checks"><b id="live93" role="status" aria-atomic="true">Checking DU Cloud</b><span id="time93"></span><span id="chart93" role="img" aria-label="No response measurements yet"></span></div>
<dl><div><dt>Signalling</dt><dd id="signal">Checking</dd></div>
<div><dt>Dedicated relays</dt><dd id="relays">Checking</dd></div>
<div><dt>Android push</dt><dd id="wake">Checking</dd></div>
<div><dt>Meeting limits</dt><dd id="capacity">Checking</dd></div>
<div><dt>File limit</dt><dd id="limit">Checking</dd></div></dl>
<p id="path89" style="color:#9dc9ef"></p><p role="status" id="health">Waiting for a response…</p>
<button type="button" id="refresh">Check again</button> <button type="button" id="watch" aria-pressed="false">Monitor this page</button><ol id="history" aria-label="Recent checks"></ol>
<p><small>Configuration alone cannot confirm a working media route, an audible ring or a successful call.</small></p></section>
<h2>Set up both phones</h2>
<details><summary>Verify Camera 93 V299.11 on Samsung</summary>
<p>Start on one phone. Back up messages and media, update in place, then check both appearance choices. Repeat on the second phone.</p>
<ol><li>Resize the DU widget and open a favourite. Check the cover screen separately on a Fold.</li>
<li>During a connected call, lock the Samsung and check the Now bar. Check incoming caller controls separately.</li>
<li>Test TalkBack, large text and reduced motion in the Island, messages and call controls.</li>
<li>Call in both directions after 10 minutes, one hour, six hours and overnight. Record sound, visible controls and successful answers separately.</li></ol>
<p>Wake configuration is a server setting. Only a real call shows how the phone handled the alert.</p></details>
<details><summary>Switch between Liquid Glass and Classic</summary><p>On the Workflow screen choose Glass or Classic. Select a base and tap Apply. The button at the top of this page changes only this browser.</p></details>
<details><summary>Read a Live Updates check</summary><p>Open Call check on the receiving Samsung. On Android 16 or newer, check Live Updates and permit DU notifications. Start a DU call, then reopen Call check. Android can confirm promotion of the ongoing call. Samsung controls Now Bar placement. Check the lock screen on the receiving phone.</p></details>
<details open><summary>1 &nbsp; Show calls on a locked Samsung</summary>
<p>Keep your existing DU Camera installed and update it in place. Save your recovery key and encrypted chat archive before upgrading. If Android rejects the update, check the signing certificate before proceeding.</p>
<p>Open the Dynamic Island and tap Call check. On Android 14 or later choose Lock screen and allow full-screen alerts. Under Alerts, enable Incoming DU calls. Leave caller information hidden if you prefer.</p>
<p>In DU calls, tap Connection lab and Start test. Lock the phone for ten minutes and call it. Compare the time of the push, alert and screen focus with what you saw. Repeat in the other direction.</p></details>
<details><summary>2 &nbsp; Make a call</summary><p>Open Main Cam, tap the Dynamic Island and choose DU calls. Enter the other DU number. Choose DU Voice or DU Video. Allow incoming alerts on the receiving phone. If push is unavailable, keep the listener active.</p><p>Lock the second phone, make a call and check for sound in both directions. Use the question mark and select Call check for microphone and notification help.</p></details>
<details><summary>3 &nbsp; Run a meeting</summary><p>On Camera 93 V299.11, choose DU calls, Group call, then Voice rooms. Start a voice conference or choose a saved managed group. Everyone starts muted. A 12-person voice conference requires updated phones and a good network.</p><p>From the Island choose Meetings. Set your time zone, add an agenda and invite people privately. Use People for attendance and moderators, Room for shared timing and consent, and Reports for PDF or Excel.</p></details>
<details><summary>4 &nbsp; Check a contact in person</summary><p>Open your direct chat on both phones and tap Compare keys. Scan the other screen and review every device before approving it. If the list changes, verify again.</p></details>
<details><summary>5 &nbsp; Privacy, group invitations and files</summary><p>Open Connect → Privacy and speed. Activity is hidden until you share it. You can turn off persistent signalling or paired uploads there. Chat lock uses the phone’s biometric or screen lock on Android 11 and later.</p><p>Managed groups use one-use QR invitations valid for 15 minutes. Changing membership creates a new conversation. Previous members retain their copies of the earlier conversation. Reopen the managed group before sending to a changed roster.</p></details>
<h2>Using the network</h2>
<p>Numbers work between DU accounts. Mobile data charges may apply. DU cannot call emergency numbers. Availability depends on your connection.</p>
<details><summary>Privacy and retention</summary><p>The service stores your device public key, recovery verifier, DU number, optional profile, activity and meeting data. People who know your DU number can look up your profile. Linked devices can access calls and messages.</p>
<p>DU chat messages and files are encrypted on the participating devices. The service keeps encrypted content for up to 30 days with delivery metadata and public device keys. Meeting files and voice messages use separate storage. Voice messages are kept for seven days unless the recipient deletes them first.</p>
<p>Call setup exchanges addressing information. Signalling uses HTTPS and voice and video use WebRTC. The service does not record calls. Use DU calls to block unwanted callers or pause incoming alerts.</p></details>
<p><small>Develop Uganda &nbsp; / &nbsp; Android test service</small></p></main>
<script>
const label=(id,text)=>document.getElementById(id).textContent=text
const history89=document.getElementById('history')
function remember(value) {
 const li=document.createElement('li');li.textContent=value;history89.prepend(li)
 if(history89.children.length>6)history89.lastChild.remove()
}
let watch89=null,lastRoutes=null
const samples91=[]
const appearance=document.getElementById('style93')
const paper11=document.getElementById('paper11')
function finish11(white){
 document.body.classList.toggle('paper11',white)
 paper11.textContent=white?'Liquid Black':'Pure White'
 paper11.setAttribute('aria-pressed',String(white))
}
try{finish11(localStorage.getItem('du.paper11')==='white')}catch{}
paper11.onclick=()=>{
 const white=!document.body.classList.contains('paper11')
 finish11(white)
 try{localStorage.setItem('du.paper11',white?'white':'black')}catch{}
}
function style93(classic){
 paper11.hidden=classic
 document.body.classList.toggle('classic',classic)
 appearance.textContent=classic?'Use Liquid Glass':'Use Classic'
}
try{style93(localStorage.getItem('du.base93')==='classic')}catch{}
appearance.onclick=()=>{
 const classic=!document.body.classList.contains('classic')
 style93(classic)
 try{localStorage.setItem('du.base93',classic?'classic':'glass')}catch{}
}
let failures93=0
function status93(ok){
 document.getElementById('island93').setAttribute('aria-busy','false')
 document.getElementById('island93').dataset.state=ok?'ok':'bad'
 const next=ok?'DU Cloud online':'Service unconfirmed'
 if(document.getElementById('live93').textContent!==next)label('live93',next)
 if(!ok)failures93++
 label('time93', (ok?samples91.at(-1)+' ms  ·  ':'')+failures93+' failed checks this visit')
 const chart=document.getElementById('chart93')
 chart.replaceChildren()
 chart.setAttribute('aria-label','Recent HTTP response times in milliseconds '+samples91.join(', '))
 for(const ms of samples91){
   const bar=document.createElement('i')
   bar.style.height=Math.max(3,26*ms/Math.max(100,...samples91))+'px'
   bar.title=ms+' ms'
   chart.append(bar)
 }
}
document.getElementById('watch').onclick=function(){
 if(watch89){clearInterval(watch89);watch89=null}
 else{check();watch89=setInterval(()=>{if(!document.hidden)check()},60000)}
 this.setAttribute('aria-pressed',String(!!watch89));this.textContent=watch89?'Stop minute checks':'Monitor this page'
}
async function check(){
 const button=document.getElementById('refresh')
 if(button.disabled)return
 button.disabled=true
 const ac=new AbortController(),timer=setTimeout(()=>ac.abort(),9000)
 const start=performance.now()
 try{
  document.getElementById('island93').setAttribute('aria-busy','true')
  const r=await fetch('/health',{cache:'no-store',signal:ac.signal})
  const v=await r.json()
  if(!r.ok||!v.ready||v.service!=='DU')throw Error('unavailable')
  const routes=v.relays87||0
  const states=['Primary','Backup 1','Backup 2'].map((name,i)=>name+' '+(i<routes?'configured':'unassigned'))
  label('path89',states.join('   ·   '))
  remember(new Date().toLocaleTimeString()+'   ·   '+Math.round(performance.now()-start)+' ms   ·   '+routes+'/3 dedicated routes'+(lastRoutes!==null&&routes<lastRoutes?'   ·   Route count fell':''))
  lastRoutes=routes
  samples91.push(Math.round(performance.now()-start))
  if(samples91.length>20)samples91.shift()
  const sorted=samples91.slice().sort((a,b)=>a-b)
  label('signal','Online · median '+sorted[Math.floor(sorted.length/2)]+' ms · '+sorted.length+' checks')
  status93(true)
  document.getElementById('relays').classList.toggle('warn',routes<3)
  label('relays',routes+' of 3 configured')
  label('wake',v.wake?'Configured · device check required':'Unavailable')
  label('capacity',v.maxRoom+' video · '+v.maxVoice93+' audio only')
  label('limit',v.maxMiB+' MiB')
  label('health','Checked at '+new Date().toLocaleTimeString()+' · '+Math.round(performance.now()-start)+' ms response')
 }catch{
  for(const id of ['signal','relays','wake','limit','capacity'])label(id,'Unconfirmed')
  status93(false);label('path89','Route status unknown');remember(new Date().toLocaleTimeString()+'   ·   Check failed')
  label('health','Unable to reach the service. Check your connection and try again.')
 }finally{clearTimeout(timer);button.disabled=false}
}
document.getElementById('refresh').onclick=check
check()
</script></html>`,{headers:{'content-type':'text/html;charset=utf-8','cache-control':'no-store','referrer-policy':'no-referrer','x-content-type-options':'nosniff'}})
}
export default {async fetch(request,env,ctx){
 try{
  const path=new URL(request.url).pathname
  if(path==='/')return status()
  // Public X.509 certificate only. The matching signer stays in Sites secrets.
  if(path==='/DU-Firebase-public.pem' && ['GET','HEAD'].includes(request.method)){
    return new Response(request.method==='HEAD'?null:`-----BEGIN CERTIFICATE-----
MIICzDCCAbSgAwIBAgIULmYr6zk1EuX0Md2OKEqBYsEiLmAwDQYJKoZIhvcNAQEL
BQAwIDEeMBwGA1UEAwwVRFUgQ2FsbCBOb3RpZmljYXRpb25zMB4XDTI2MTIyMzE3
MTkzNVoXDTI3MTIyMzE4MTkzNVowIDEeMBwGA1UEAwwVRFUgQ2FsbCBOb3RpZmlj
YXRpb25zMIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA5rJD870JRTcu
w5rIJpie3kgxz5Uajiyajc19tT+0I4TnBTqypP/kyyC4xcfw5fitbrn9GdIaT7FS
lBXSgkpQrMBmmO3huXRno7nbE2Ex1crVmeTpODyExeR8AMVviUcehlmuN1nSErOo
Tuhb8NZKUJk52rWNEEvAEEFp5BMJYT0aFtIBgrNp7SimS8WyIOxWGqwlkhdBrVUw
lvDn9VxXtkM6PQddaLFWGjUmBQkANmnGv7Cp9auYKSSlQugyD9kdvYu2ybajkDyi
UcoKK2oDw7xobtQTWYa22+O6OUjPYOGPGxyTJd9I/uW0qT3R5ngQa3O3PPZbK00B
6QWfd0lmUwIDAQABMA0GCSqGSIb3DQEBCwUAA4IBAQBN/ErfRQy1sot/24hOFTxh
uTDTgGbVCmN3dVwRk10LV9aUtuVkIzKaU/WWCvM6S4LRFzwlPbsiEaWYBaVZo7Sn
KGBqtNlRgQ5NQn6ujp4AilMp0zecg6QuxxL9qrSgVvt2mUozNvxdVKFtNrlc7IIG
zRRMDpGXuxNqhp24+Ea/OfMpMT+FZUhp5GlEbGVwuHROG+ZaCD0U7qqPTQ8NEeEU
gzHd2SEK8C0oXx4YIbjYSsNqCia0c9OroJWjDKuSYrXjCgITEOFLecIjz6lllpuB
hLjhnN7Tk97sZNjVZeNBm+rSpP+5wMm1XyqVKJOgOXYdxBy/jr76MOZlqdNKKc84
-----END CERTIFICATE-----
`,{headers:{
      'content-type':'application/octet-stream',
      'content-disposition':'attachment; filename="DU-Firebase-public.pem"',
      'cache-control':'no-store','x-content-type-options':'nosniff'
    }})
  }
  const d=store(env.DB)
  if(path==='/vpn-peers')return await vpnPeers(d,request,env)
  if(path==='/vault103')return await vault103(d,request,env)
  if(path==='/signal92')return socket92(d,request)
  if(path==='/health'){await d.first("SELECT 1 FROM accounts LIMIT 1");return json({service:'DU',version:6.3,release:'6.3.2',vault103:!!env.BUCKET,signal92:true,chat86:true,ready:true,voiceRoom93:true,maxVoice93:12,maxRoom:8,maxMiB:256,relays87:hosts87(env).length,turn:!!hosts87(env).length||!!(env.TURN_KEY_ID&&env.TURN_KEY_API_TOKEN),wake:fb85(env),progress91:true,serverTimeUtc:new Date().toISOString(),sms:sms85(env),time:now()})}
  if(path!='/v5'||request.method!=='POST')return json({error:"Use DU Camera 92"},404)
  const [h,b]=await signed(d,request);delete b.socket93
  if(Math.random()<.012)ctx.waitUntil(cleanDB(d).catch(()=>{}))
  const started=Date.now()
  const result=await cloud(d,h,b,env,ctx)
  const elapsed=Date.now()-started
  const response=json(result)
  response.headers.set('Server-Timing','du;dur='+elapsed)
  // Only compress opaque mail pages on HTTPS. Small and empty pages remain unchanged.
  if(b.action==='chat86'&&b.op==='mail'&&result.rows?.length&&
     /(?:^|,)\s*gzip\s*(?:,|$)/i.test(request.headers.get('Accept-Encoding')||'')&&
     typeof CompressionStream!=='undefined'&&JSON.stringify(result).length>=2048){
    const headers=new Headers(response.headers)
    headers.set('Content-Encoding','gzip');headers.set('Vary','Accept-Encoding')
    headers.delete('Content-Length')
    return new Response(response.body.pipeThrough(new CompressionStream('gzip')),{headers,encodeBody:'manual'})
  }
  return response
 }catch(e){return json({error:e instanceof Refused?e.message:"Network busy. Try again."},e.code&&e instanceof Refused?e.code:503)}
}}
const get=async(d,key)=>{const row=await d.first("SELECT version,value FROM docs WHERE id=? AND expiry>?",key,now());if(!row)return null;const val=JSON.parse(row.value);val._rev=row.version;return val}
async function put(d,key,obj,ttl=3650*day){
 const prev=obj._rev||0
 const saved=await d.run("INSERT INTO docs(id,owner,version,value,expiry) VALUES(?,?,?,?,?) ON CONFLICT(id) DO UPDATE SET value=excluded.value,version=excluded.version,expiry=excluded.expiry WHERE docs.version=?",key,obj.owner,prev+1,JSON.stringify(obj),now()+ttl,prev)
 need(saved.meta.changes,"Another update arrived. Refresh and try again.",409)
 obj._rev=prev+1
}
const has=(p,h)=>p&&(p.owner===h||valid(h)&&!!p.guests[h])
const people=p=>[p.owner,...Object.keys(p.guests)]
const formatters=new Map()
function wall(w,z){
 let time=Date.parse(w+':00Z');need(Number.isFinite(time))
 let fmt=formatters.get(z)
 if(!fmt){
  try{fmt=new Intl.DateTimeFormat("sv-SE",{timeZone:z,year:'numeric',month:'2-digit',day:'2-digit',hour:'2-digit',minute:'2-digit',hourCycle:'h23'})}catch{throw new Refused("Check time zone")}
  if(formatters.size>64)formatters.clear()
  formatters.set(z,fmt)
 }
 let at=time
 for(let i=0;i<3;i++){
  const shown=fmt.format(at).replace(' ','T')
  if(shown===w)return at
  at+=time-Date.parse(shown+':00Z')
 }
 return at
}
function dates(p){
 const start=Date.parse(p.wall+':00Z'),first=new Date(start),out=Object.values(p.moves),floor=now()-7200000
 const skip=p.repeat==='daily'?day:p.repeat==='weekly'?day*7:day*31
 let n=p.repeat==='once'?0:Math.max(0,Math.floor((floor-start)/skip)-2)
 for(let i=0;i<22+Object.keys(p.moves).length;i++,n++){
  const t=new Date(start)
  if(p.repeat==='monthly'){
   t.setUTCDate(1);t.setUTCMonth(first.getUTCMonth()+n+1,0);t.setUTCDate(Math.min(first.getUTCDate(),t.getUTCDate()))
  }else t.setTime(start+n*skip)
  const a=wall(t.toISOString().slice(0,16),p.zone)
  if(!p.moves[a])out.push(a)
  if(p.repeat==='once')break
 }
 return [...new Set(out.filter(t=>t>=floor))].sort((a,b)=>a-b).slice(0,8)
}
function view(p,h){
 const {id,owner,title,zone,wall,repeat,moves,topics,revision,files83,tasks83}=p
 const x={id,owner,title,zone,wall,repeat,moves,topics,revision,files83,tasks83,dates:dates(p)}
 x.at=x.dates[0]||0
 const answer=g=>g.replyAt===x.at?g.reply:'pending'
 if(owner===h){
  x.links={};x.answers={};x.receipts={}
  for(const [v,g] of Object.entries(p.guests)){
   x.links[v]=g.token;x.answers[v]=answer(g);x.receipts[v]={delivered:g.delivered||0,read:g.read||0}
  }
 }else{
  const g=p.guests[h]
  Object.assign(x,{invitation:g.invitation,delivered:g.delivered||0,read:g.read||0,reply:answer(g)})
 }
 if(p.poll83){
  const {votes,...poll}=p.poll83
  x.poll83={...poll,mine:votes[h]??-1,counts:poll.options.map((v,i)=>Object.values(votes).filter(j=>j===i).length)}
 }
 if(p.summary83){
  const {answers,...summary}=p.summary83,yes=Object.values(answers).filter(Boolean).length,total=people(p).length
  x.summary83={...summary,yes,total,approved:yes===total,revise:Object.values(answers).includes(false),mine:answers[h]==null?'waiting':answers[h]?'yes':'no'}
 }
 return x
}
async function list(d,h,focus='',notice='',token=''){
 const all=await d.rows("SELECT value FROM docs JOIN access84 ON docs.id=access84.id WHERE h=? AND expiry>? ORDER BY expiry DESC LIMIT 96",h,now())
 const event={type:"plan80",op:"list",focus,notice,rows:[],past83:[]}
 for(const row of all){
  const p=JSON.parse(row.value)
  if(!has(p,h)||p.deleted)continue
  const x=view(p,h)
  if(token&&p.guests[h]?.token===token)event.focus=p.id
  if(x.at)event.rows.push(x);else if(p.keep>now())event.past83.push(x)
 }
 if(token)need(event.focus,'Link unavailable')
 return [event]
}
async function document83(d,p,h,m){
 const head={type:'plan80',op:'part83',id:p.id}
 if(m.op==='begin83'){
  need(p.files83.length<8&&Number.isInteger(m.size)&&m.size>0&&m.size<=4194304)
  const f={owner:h,plan:p.id,size:m.size,name:clean(m.name,90),format:m.format,key:id(),next:0}
  need(!/[\/\\]/.test(f.name)&&['application/pdf','image/jpeg','image/png','text/plain','application/octet-stream'].includes(f.format))
  await limit(d,'file/'+h,10)
  await put(d,'upload/'+f.key,f,600000);return [{...head,item:f.key,next:0}]
 }
 const key=m.item;need(uuid(key))
 if(m.op==='part83'){
  const f=await get(d,'upload/'+key)
  need(f&&f.owner===h&&f.plan===p.id&&p.files83.length<8&&f.next===m.offset&&m.bytes.length<=16384)
  const len=atob(m.bytes).length
  need(len===Math.min(12288,f.size-f.next)&&len>0)
  await d.run('INSERT OR IGNORE INTO chunks(file,part,data,expiry) VALUES(?,?,?,?)',key,f.next,m.bytes,now()+3600000)
  f.next+=len
  if(f.next<f.size){await put(d,'upload/'+key,f,600000);return [{...head,item:key,next:f.next}]}
  need(!p.files83.find(x=>x.key===key));p.files83.push({key,by:h,saved:now(),format:f.format,name:f.name,size:f.size})
  await d.run('UPDATE chunks SET expiry=? WHERE file=?',now()+3650*day,key)
 }else{
  const f=p.files83.find(x=>x.key===key);need(f)
  if(m.op==='read83'){
   const data=await d.rows('SELECT data FROM chunks WHERE file=? ORDER BY part',key)
   const bytes=data.map(c=>c.data).join('');need(atob(bytes).length===f.size)
   return [{...head,item:key,bytes}]
  }
  need(f.by===h||p.owner===h);p.files83=p.files83.filter(x=>x.key!==key)
 }
}
async function planner(d,h,m){
 const o=m.op,to=m.to
 if(o==='list')return list(d,h)
 if(o==='ack82')return []
 if(o==='lookup')return list(d,h,'','Private invitation confirmed',clean(m.token,48))
 if(o==='probe')return [{type:'plan80',op:'probe',nonce:m.nonce}]
 let p,notice='Meeting updated',focus='',removed=[]
 if(o==='save'){
  await limit(d,'schedule/'+h,12)
  need(/^\d{4}-\d\d-\d\dT\d\d:\d\d$/.test(m.wall)&&['once','daily','weekly','monthly'].includes(m.repeat))
  const t=wall(m.wall,clean(m.zone,70))
  need(t>=now()-60000&&t<now()+5*366*day,'Choose a future time')
  need((await d.first("SELECT COUNT(*) AS n FROM docs WHERE owner=? AND id LIKE 'plan/%' AND expiry>?",h,now())).n<48,'Schedule full')
  p={id:id(),owner:h,title:clean(m.title,60),wall:m.wall,zone:m.zone,repeat:m.repeat,moves:{},topics:[],revision:0,guests:{},files83:[],tasks83:[]}
  notice='Meeting scheduled';focus=p.id
 }else{
  need(uuid(m.id));p=await get(d,'plan/'+m.id)
  need(p&&!p.deleted&&has(p,h),'Schedule unavailable',403)
  const host=p.owner===h,g=p.guests[h],slots=dates(p)
  const item=p.tasks83.find(x=>x.key===m.item)
  if(o==='enter'){
   need(m.at===slots[0]&&m.at<=now()+900000,'Check the start time')
   return group(d,h,{op:host?'create':'request'},p)
  }
  if(o==='receipt'){
   if(!g||g.invitation!==m.invitation)return []
   g.delivered ||= now();if(m.read)g.read ||=now()
  }else if(o==='rsvp'){
   need(g&&m.at===slots[0]&&['accepted','declined','tentative'].includes(m.reply))
   g.reply=m.reply;g.replyAt=m.at;notice='Response saved';focus=p.id
  }else if(['begin83','part83','read83','removeFile83'].includes(o)){
   const response=await document83(d,p,h,m);if(response)return response
   notice=o==='part83'?'File shared':'File removed'
  }else if(o==='done83'){
   need(item&&(host||item.assignee===h));item.done=!!m.on
   if(item.done)item.finished=now();else delete item.finished
   notice=item.done?'Task completed':'Task reopened'
  }else if(o==='vote83'){
   const q=p.poll83;need(q&&q.key===m.item&&!q.closed&&Number.isInteger(m.choice)&&q.options[m.choice])
   q.votes[h]=m.choice;notice='Vote saved'
  }else if(o==='review83'){
   need(!host&&p.summary83&&m.item===p.summary83.key&&typeof m.on==='boolean')
   p.summary83.answers[h]=m.on;notice='Review saved'
  }else{
   need(host,'Host access required',403)
   if(!o.endsWith('83'))focus=p.id
   if(o==='issue'){
    await limit(d,'guests/'+h,18);await reach(d,h,to)
    need(p.guests[to]||people(p).length<8,'Seven guests maximum')
    delete p.summary83;p.guests[to]={token:hex(crypto.getRandomValues(new Uint8Array(24))),invitation:id()};notice='Participant added'
   }else if(o==='revoke'){
    need(valid(to)&&p.guests[to]);removed=[to];delete p.guests[to];delete p.summary83
    if(p.poll83)delete p.poll83.votes[to]
    for(const t of p.tasks83)if(t.assignee===to)t.assignee=h
    notice='Invitation cancelled'
   }else if(o==='delete'){
    p.deleted=true;removed=people(p);focus='';notice='Meeting cancelled'
   }else if(o==='topics'){
    need(Array.isArray(m.topics)&&m.topics.length<=24)
    p.topics=m.topics.map(x=>{need(Number.isInteger(x.minutes)&&x.minutes>=1&&x.minutes<=180);return {label:clean(x.label,70),minutes:x.minutes}})
    notice='Agenda saved'
   }else if(o==='move'||o==='calendar'){
    need(slots.includes(m.at)&&Number.isInteger(m.newAt)&&m.newAt>=now()&&m.newAt<now()+5*366*day&&m.newAt%60000===0)
    const live=await get(d,'active/'+p.id)
    need(!live||live.at!==m.at,'Meeting already active')
    if(o==='calendar'){need(m.revision===p.revision,'Calendar conflict');p.title=clean(m.title,60)}
    if(m.newAt!==m.at){
     const orig=Object.keys(p.moves).find(k=>p.moves[k]===m.at)||m.at
     need(!slots.includes(m.newAt)&&Object.keys(p.moves).length<128)
     if(+orig===m.newAt)delete p.moves[orig];else p.moves[orig]=m.newAt
    }
    p.revision++
   }else if(o==='task83'||o==='edit83'){
    need(has(p,to)&&Number.isInteger(m.due)&&m.due>now()&&m.due<now()+5*366*day)
    const t=o==='task83'?{key:id()}:item;need(t)
    if(o==='task83'){need(p.tasks83.length<50);p.tasks83.push(t)}
    Object.assign(t,{text:clean(m.text,140),assignee:to,due:m.due,done:false});delete t.finished;notice='Meeting task assigned'
   }else if(o==='removeTask83'){need(item);p.tasks83=p.tasks83.filter(v=>v!==item)}
   else if(o==='ask83'){
    need(!p.poll83||p.poll83.closed);need(Array.isArray(m.options)&&m.options.length>=2&&m.options.length<=6)
    const options=m.options.map(x=>clean(x,60));need(new Set(options.map(x=>x.toLowerCase())).size===options.length)
    p.poll83={key:id(),question:clean(m.text,140),options,votes:{},closed:false};notice='Poll opened'
   }else if(o==='close83'){need(p.poll83&&p.poll83.key===m.item);p.poll83.closed=true}
   else if(o==='summary83'){need(people(p).length>=2);p.summary83={key:id(),text:clean(m.text,2000),answers:{[h]:true}};notice='Summary ready for review'}
   else throw new Refused("Check meeting action")
  }
 }
 if(o.endsWith('83'))p.keep=Math.max(now(),...p.tasks83.map(t=>t.due))+30*day
 const key='plan/'+p.id
 await put(d,key,p,p.deleted?300000:3650*day)
 const users=p.deleted?[]:people(p)
 const changes=[...users.map(u=>d.q('INSERT OR IGNORE INTO access84(h,id) VALUES(?,?)',u,key)),...removed.map(u=>d.q('DELETE FROM access84 WHERE h=? AND id=?',u,key))]
 if(o==='removeFile83')changes.push(d.q('DELETE FROM chunks WHERE file=?',m.item))
 if(p.deleted)for(const f of p.files83)changes.push(d.q('DELETE FROM chunks WHERE file=?',f.key))
 for(const u of new Set([...users,...removed]))if(u!==h&&(o!=='receipt'||u===p.owner)){
   // Collapse superseded notices per recipient and meeting, independently of silent refreshes.
   changes.push(d.q("DELETE FROM inbox WHERE recipient=? AND json_extract(body,'$.type')='sync84' AND json_extract(body,'$.id')=? AND (json_extract(body,'$.notice')='' OR ?=1)",u,p.id,o==='receipt'?0:1))
   changes.push(queue(d,u,{type:'sync84',id:p.id,notice:o==='receipt'?'':notice},30*day))
 }
 if(changes.length)await d.batch(changes)
 return o==='receipt'?[]:list(d,h,focus,notice)
}
// Shared meeting state is versioned. A stale device cannot admit itself or vote on an older request.
const voteClear=r=>{r.minutes='';r.vote='';r.requester='';r.share='';for(const p of Object.values(r.seats)){p.yes=p.consent=false}}
const seat=h=>({name:h,session:id(),start:now(),co:false,online:true,moderator:false,lock:false,mic:false,camera:false,voiceOnly:false})
async function group(d,h,m,plan=null){
 const o=m.op,t=m.to,ok=!!m.on,ev=(op,x={})=>({type:'group79',op,id:rid,...x})
 let rid=m.id,r,active,drop=false,events=[],out=[]
 let roster=null, pointer=null
 if(o==='voice93'){
  await limit(d,'voice93/'+h,12)
  need(uuid(m.key)&&m.v93===true)
  roster=await get(d,'roster92/'+m.key)
  need(roster?.members.includes(h),'Group members only',403)
  pointer=await get(d,'voice93/'+m.key)
  if(pointer && pointer.membership===roster.room){
   rid=pointer.rid
   const open=await get(d,'room/'+rid)
   if(open&&!open.ended)r=open
  }
 }
 if(plan)active=await get(d,'active/'+plan.id)
 if(o==='create'||(roster&&!r)){
  await limit(d,'room/'+h,12)
  need(!active||active.at!==dates(plan)[0],'Room is already open')
  rid=id();r={owner:h,seats:{[h]:seat(h)},guests:{},waiting:{},ban:[],hands:[],turn:'',locked:false,topic:0,topics:plan?.topics||[],clock:0,run:0,plan83:plan?.id||''}
  voteClear(r)
  if(roster||(!plan&&m.large93===true&&m.v93===true)){
   r.audio93=true;r.seats[h].voiceOnly=true
   if(roster){
    r.roster93=roster.key;r.membership93=roster.room
    await put(d,'voice93/'+roster.key,{owner:roster.owner,rid,membership:roster.room,_rev:pointer?._rev||0})
   }else r.large93=true
  }
  if(plan)await put(d,'active/'+plan.id,{owner:h,rid,at:dates(plan)[0],_rev:active?._rev},2*3600000)
 }else{
  if(plan){need(active&&active.at===dates(plan)[0],'The host has not started this meeting');rid=active.rid}
  need(uuid(rid));r=r||await get(d,'room/'+rid);need(r&&!r.ended,'This meeting has ended')
  if(r.roster93){
   const current=roster||await get(d,'roster92/'+r.roster93)
   need(current?.members.includes(h),'Group members only',403)
   need(!roster||roster.key===r.roster93,'Wrong group',403)
   need(!['invite','request','join','admit'].includes(o),'Open the managed voice room',403)
   need(!roster||current.room===r.membership93,'Reopen this group',409)
   if(o==='signal')need(current.members.includes(t),'Membership changed',403)
  }
  const cap=r.large93?12:8
  const me=r.seats[h],peer=valid(t)?r.seats[t]:null,host=h===r.owner,admin=host||me?.co,manage=admin||me?.moderator
  const lower=v=>{r.hands=r.hands.filter(x=>x!==v);if(r.turn===v)r.turn=''}
  const all=k=>Object.values(r.seats).every(p=>p[k])
  for(const v of Object.keys(r.guests))if(r.guests[v]<now())delete r.guests[v]
  for(const v of Object.keys(r.waiting))if(r.waiting[v]<now())delete r.waiting[v]
  if(r.minutes&&r.deadline<now()&&!all('consent')){r.minutes='';for(const p of Object.values(r.seats))p.consent=false}
  if(r.vote&&r.until<now()&&!all('yes')){r.vote='';for(const p of Object.values(r.seats))p.yes=false}
  if(o==='voice93'){
   need(r.roster93===roster.key&&!r.locked&&!r.ban.includes(h)&&(me||Object.keys(r.seats).length<cap),'Room unavailable')
   for(const user of Object.keys(r.seats))if(user!==h)await reach(d,h,user)
   r.seats[h]={...(me||seat(h)),session:id(),mic:false,camera:false,voiceOnly:true};voteClear(r)
  }else if(o==='join'||o==='request'){
   need(!r.large93||m.v93===true,'Update DU Camera for voice conferences')
   need(!me&&!r.locked&&!r.ban.includes(h)&&(plan||r.guests[h]>now())&&Object.keys(r.seats).length<cap,'Room unavailable')
   delete r.guests[h];r.waiting[h]=now()+300000;events.push(ev("waiting",{host:r.owner}))
  }else if(o==='decline'||o==='withdraw'){delete r.guests[h];delete r.waiting[h]}
  else{
   need(me,'Join this room first',403)
   if(o==='signal'){
    need(peer&&t!==h&&m.src===me.session&&m.dst===peer.session&&['offer','answer','ice'].includes(m.kind),'Stale media connection')
    need((m.kind!=='offer'||h<t)&&(m.kind!=='answer'||h>t))
    await queue(d,t,ev('signal',{from:h,src:me.session,dst:peer.session,kind:m.kind,sdp:String(m.sdp||'').slice(0,32000),line:+m.line||0,mid:String(m.mid||'').slice(0,48)}),45000).run()
    return []
   }
   if(o==='invite'){
    need(admin&&!r.locked&&!r.ban.includes(t)&&!peer&&Object.keys(r.guests).length<cap-1);await reach(d,h,t);await limit(d,'invite/'+h,20)
    r.guests[t]=now()+90000;out.push(queue(d,t,ev("invite",{large93:!!r.large93,until:r.guests[t],from:h,host:r.owner,count:Object.keys(r.seats).length})))
   }else if(['admit','deny','retract'].includes(o)){
    need(manage&&valid(t)&&(r.waiting[t]||r.guests[t]))
    if(o==='admit'){
     need(!r.locked&&r.waiting[t]&&Object.keys(r.seats).length<cap&&!r.ban.includes(t))
     r.seats[t]=seat(t);if(r.audio93)r.seats[t].voiceOnly=true;voteClear(r)
    }else out.push(queue(d,t,ev('cancel',{notice:'Entry cancelled'})))
    delete r.guests[t];delete r.waiting[t]
   }else if(o==='lock'){
    need(host);r.locked=ok
    if(ok){for(const v of [...Object.keys(r.waiting),...Object.keys(r.guests)])out.push(queue(d,v,ev('cancel',{notice:'Meeting locked'})));r.waiting={};r.guests={}}
   }else if(o==='devices'){me.mic=!me.lock&&!!m.mic;me.camera=!me.voiceOnly&&!!m.camera}
   else if(o==='voiceOnly'){need(!r.audio93||ok,'This room is audio only');me.voiceOnly=ok;if(ok){me.camera=false;if(r.share===h)r.share=''}}
   else if(o==='rejoin'||o==='repair'){me.session=id();me.mic=false;me.camera=false;voteClear(r)}
   else if(o==='hand'){lower(h);if(ok)r.hands.push(h)}
   else if(['grant','done','lower','first'].includes(o)){
    need(manage&&peer&&(o==='done'?r.turn===t:r.hands.includes(t)));lower(t)
    if(o==='first')r.hands.unshift(t);if(o==='grant')r.turn=t
   }else if(['moderate','co','mute','release','remove'].includes(o)){
    need(peer&&t!==h&&t!==r.owner&&(host||(!(peer.co||peer.moderator)&&(admin&&o==='remove'||manage&&['mute','release'].includes(o)))))
    if(o==='moderate')peer.moderator=ok
    if(o==='co')peer.co=ok
    if(o==='mute'){peer.lock=true;peer.mic=false}
    if(o==='release')peer.lock=false
    if(o==='remove'){delete r.seats[t];r.ban.push(t);lower(t);voteClear(r);out.push(queue(d,t,ev('closed',{notice:'Removed by host'})))}
   }else if(o==='timer'){
    need(manage&&r.topic===m.index&&r.topics.length>0)
    if(m.action==='start')r.run ||= now()
    if(m.action==='pause'&&r.run){r.clock+=now()-r.run;r.run=0}
    if(m.action==='reset'){r.clock=r.run=0}
    if(['next','previous'].includes(m.action)){r.topic+=m.action==='next'?1:-1;need(r.topics[r.topic]);r.clock=0;if(r.run)r.run=now()}
   }else if(o==='share'){
    if(ok){
     if(me.voiceOnly||r.share||m.src!==me.session||m.roster!==Object.keys(r.seats).join(','))return [ev('shareDenied',{notice:'Check the roster and try again'})]
     r.share=h;me.camera=false
    }else if(admin||r.share===h)r.share=''
   }else if(o==='ask'){
    need(!r.vote&&Object.keys(r.seats).length>1);r.vote=id();r.until=now()+30000;r.requester=h;me.yes=true
   }else if(o==='yes'||o==='stop'){
    need(r.vote&&r.vote===m.vote)
    if(o==='stop'){r.vote='';for(const p of Object.values(r.seats))p.yes=false}else me.yes=true
   }else if(o==='minuteAsk'){
    need(host&&!r.minutes&&Object.keys(r.seats).length>1);r.minutes=id();me.consent=true;r.deadline=now()+60000
   }else if(['minuteAllow','minuteStop','minuteSave'].includes(o)){
    need(r.minutes&&r.minutes===m.minutes)
    if(o==='minuteAllow')me.consent=true
    else{
     if(o==='minuteSave'){need(host&&all('consent'));events.push(ev('minuteSaved',{minutes:r.minutes}))}
     r.minutes='';for(const p of Object.values(r.seats))p.consent=false
    }
   }else if(o==='end'||o==='leave'){
    if(o==='end')need(host)
    delete r.seats[h];lower(h);voteClear(r)
    drop=o==='end'||!Object.keys(r.seats).length
    if(host&&!drop)r.owner=Object.keys(r.seats)[0]
    events.push(ev('closed',{notice:'You left the call'}))
   }else throw new Refused('Unknown command')
  }
 }
 if(drop)r.ended=true
 await put(d,'room/'+rid,r,drop?120000:7200000)
 if(drop&&r.plan83)await d.run('DELETE FROM docs WHERE id=? AND json_extract(value,\'$.rid\')=?','active/'+r.plan83,rid)
 const members=Object.values(r.seats).map(x=>({...x,attended:now()-x.start}))
 const state=ev('state',{audio93:!!r.audio93,large93:!!r.large93,managed93:!!r.roster93,key93:r.roster93||"",host:r.owner,members,share:r.share,vote:r.vote,requester:r.requester,captions:!!r.vote&&members.every(x=>x.yes),
  plan83:r.plan83,topics:r.topics,topic:r.topic,elapsed82:r.clock+(r.run?now()-r.run:0),running82:!!r.run,minutes:r.minutes,
  approved:!!r.minutes&&members.every(x=>x.consent),permits:members.filter(x=>x.consent).length,locked:r.locked,hands:r.hands,turn:r.turn,revision84:r._rev})
 for(const p of members){
  const msg=drop?ev('closed',{notice:'Meeting ended'}):p.name===r.owner||p.co||p.moderator?{...state,waiting:Object.keys(r.waiting),invited:Object.keys(r.guests)}:state
  if(p.name===h)events.push(msg);else out.push(queue(d,p.name,msg,60000))
 }
 if(out.length)await d.batch(out)
 return events
}

const profile85=async(d,h)=>await d.first("SELECT nick,company,bio,state,discover,waiting,mobile IS NOT NULL AS verified85 FROM people85 WHERE h=?",h)||{}
const devices85=(d,h,pub)=>d.rows("SELECT l.label,l.born,l.ref,a.touch AS seen88 FROM links85 l JOIN accounts a ON a.pub=l.pub WHERE l.owner=? AND l.parent=? ORDER BY l.born DESC",h,pub)
const sanitise85=x=>String(x||'').trim().replace(/^@/,'').toLowerCase()
async function ice85(env){
 if(!env.TURN_KEY_ID||!env.TURN_KEY_API_TOKEN)return []
 const r=await fetch("https://rtc.live.cloudflare.com/v1/turn/keys/"+encodeURIComponent(env.TURN_KEY_ID)+"/credentials/generate-ice-servers",{method:"POST",headers:{Authorization:"Bearer "+env.TURN_KEY_API_TOKEN,"Content-Type":"application/json"},body:JSON.stringify({ttl:3600})})
 need(r.ok,"Relay unavailable",503)
 const data=await r.json()
 return [data.iceServers].flat().filter(s=>s?.username&&s?.credential).map(s=>({username:s.username,credential:s.credential,urls:[s.urls].flat().filter(u=>/^turns?:/.test(u)&&!u.includes(':53?'))}))
}
const fb85=env=>!!(env.FB_PROJECT&&env.FB_PRIVATE_KEY&&env.FB_EMAIL&&env.FB_ANDROID_KEY&&env.FB_APP_ID&&env.FB_SENDER)
const sms85=env=>!!(env.VERIFY_SERVICE&&env.VERIFY_SID&&env.VERIFY_SECRET)
const b64url85=x=>btoa(String.fromCharCode(...new Uint8Array(x))).replaceAll('+','-').replaceAll('/','_').replace(/=+$/,'')
let bearer85
async function access85(env){
 if(bearer85?.until>now())return bearer85.token
 const time=Math.floor(now()/1000),uri="https://oauth2.googleapis.com/token"
 const body=[{alg:"RS256",typ:"JWT"},{iss:env.FB_EMAIL,scope:"https://www.googleapis.com/auth/firebase.messaging",aud:uri,iat:time,exp:time+3600}].map(x=>b64url85(enc.encode(JSON.stringify(x)))).join('.')
 const key=await crypto.subtle.importKey("pkcs8",Uint8Array.from(atob(env.FB_PRIVATE_KEY.replace(/-----[^-]+-----|\s/g,'')),c=>c.charCodeAt(0)),{name:"RSASSA-PKCS1-v1_5",hash:"SHA-256"},false,["sign"])
 const sig=b64url85(await crypto.subtle.sign("RSASSA-PKCS1-v1_5",key,enc.encode(body)))
 const response=await fetch(uri,{method:"POST",signal:AbortSignal.timeout(6000),body:new URLSearchParams({grant_type:"urn:ietf:params:oauth:grant-type:jwt-bearer",assertion:body+'.'+sig})})
 need(response.ok)
 const data=await response.json()
 bearer85={until:now()+3300000,token:data.access_token}
 return data.access_token
}
async function push85(d,env,h,op="checkDU85",call=""){
 if(!fb85(env))return
 const endpoints=await d.rows("SELECT DISTINCT token FROM token85 WHERE expiry>? AND pub IN (SELECT pub FROM accounts WHERE h=? AND pub NOT IN(SELECT pub FROM links85) UNION SELECT l.pub FROM links85 l JOIN accounts a ON l.owner=a.h AND l.parent=a.pub WHERE l.owner=?)",now(),h,h)
 if(!endpoints.length){if(op==="ring87")console.warn("DU ring push has no registered device");return}
 const token=await access85(env)
 const attempts=await Promise.allSettled(endpoints.map(async target=>{const send91=auth=>fetch("https://fcm.googleapis.com/v1/projects/"+env.FB_PROJECT+"/messages:send",{method:'POST',headers:{Authorization:'Bearer '+auth,'Content-Type':'application/json'},signal:AbortSignal.timeout(6500),body:JSON.stringify({message:{token:target.token,data:call?{op,call}:{op},android:{priority:"high",ttl:"30s",collapse_key:op}}})})
  let res=await send91(token)
  if(res.status===401){
   if(bearer85?.token===token)bearer85=undefined
   res=await send91(await access85(env))
  }
  if(res.status===404) {
   const problem=await res.json().catch(()=>({}))
   if(problem.error?.details?.some(x=>x.errorCode==="UNREGISTERED"))await d.run('DELETE FROM token85 WHERE token=?',target.token)
  }
  if(!res.ok)console.warn("DU push rejected",res.status)
  return res.ok
 }))
 if(op==="ring87"){
  const accepted=attempts.filter(a=>a.status==="fulfilled"&&a.value).length
  console.info("DU ring FCM", {accepted,failed:attempts.length-accepted})
 }
}
async function extras85(d,h,b,env){
 const {op,pub85:pub,linked85:link}=b
 const primary=()=>need(!link,"Use the main device",403)
 if(op==='services'){
  const turn=[...await coturn86(env),...await ice85(env).catch(()=>[])]
  return {turn,maxMiB:256,relays87:hosts87(env).length,sms:sms85(env),push:fb85(env)?{key:env.FB_ANDROID_KEY,project:env.FB_PROJECT,sender:env.FB_SENDER,app:env.FB_APP_ID}:null}
 }
 if(op==='push'){
  if(!b.token)await d.run("DELETE FROM token85 WHERE pub=?",pub)
  else{need(fb85(env));await d.run("INSERT OR REPLACE INTO token85 VALUES(?,?,?)",pub,clean(b.token,4096),now()+28*day)}
  return {}
 }
 if(op==='directory'){
  const nick=sanitise85(b.nick);need(/^[a-z][a-z0-9_]{2,23}$/.test(nick),'Use 3 to 24 letters, digits or underscores')
  const v=await d.first("SELECT h FROM people85 WHERE nick=?",nick)
  need(v,'Name unavailable',404)
  const a=await reach(d,h,v.h)
  return {h:v.h,name:a.name,number:du(v.h),...await profile85(d,v.h)}
 }
 if(op==='edit'){
  primary()
  const nick=sanitise85(b.nick)
  need(!nick||/^[a-z][a-z0-9_]{2,23}$/.test(nick),'Start with a letter. Use 3 to 24 letters, digits or underscores.')
  need(['Available','In a meeting','Away','Busy'].includes(b.state))
  const current=await profile85(d,h)
  need(!b.discover||current.verified85,"Verify the mobile number first")
  const sql="INSERT INTO people85(h,nick,company,bio,state,discover,waiting) VALUES(?,?,?,?,?,?,?) ON CONFLICT(h) DO UPDATE SET nick=excluded.nick,company=excluded.company,bio=excluded.bio,state=excluded.state,discover=excluded.discover,waiting=excluded.waiting"
  const args=[h,nick||null,clean(b.company,64,true),clean(b.bio,120,true),b.state,b.discover?1:0,b.waiting?1:0]
  try{await d.run(sql,...args)}catch{throw new Refused("Choose another username",409)}
  return profile85(d,h)
 }
 if(op==='prepare'){
  primary()
  await limit(d,'pair/'+h,6)
  const ticket=hex(crypto.getRandomValues(new Uint8Array(8)))
  await d.run('INSERT OR REPLACE INTO approvals85 VALUES(?,?,?,?)',await digest(ticket),pub,clean(b.label,40),now()+180000)
  return {ticket}
 }
 if(op==='approve'){
  primary()
  await limit(d,'grant/'+h,6)
  const ticket=await digest(clean(b.ticket,16))
  const row=await d.first("SELECT * FROM approvals85 WHERE ticket=? AND expiry>?",ticket,now())
  need(row&&row.pub!==pub,'Code unavailable or expired',404)
  if(!b.confirm)return {label:row.label}
  need(!(await d.first('SELECT 1 FROM links85 WHERE parent=?',row.pub)),"Detach other devices from the new device first")
  const [ans]=await d.batch([d.q("INSERT OR IGNORE INTO links85 SELECT pub,?,?,?,label,? FROM approvals85 WHERE ticket=? AND expiry>? AND (SELECT COUNT(*) FROM links85 WHERE owner=? AND parent=?)<2",h,pub,now(),id(),ticket,now(),h,pub),d.q('DELETE FROM approvals85 WHERE ticket=?',ticket)])
  need(ans.meta.changes===1,'Two devices already linked or code unavailable',409)
  return {devices:await devices85(d,h,pub)}
 }
 if(op==='detach'){
  const changed=link?await d.run("DELETE FROM links85 WHERE pub=?",pub):await d.run("DELETE FROM links85 WHERE owner=? AND parent=? AND ref=?",h,pub,clean(b.ref,36))
  return {removed88:changed.meta.changes===1}
 }
 if(op==='sms'||op==='verify'){
  primary()
  need(sms85(env),"SMS verification is not connected",503)
  const mobile=String(b.mobile)
  need(/^\+[1-9]\d{7,14}$/.test(mobile),"Enter a full international mobile number")
  const tag=await digest("DU-phone/"+mobile)
  const check=op==='verify',key='verify85/'+h
  await limit(d,"otp/"+op+h,check?6:2,600000)
  await limit(d,"dst/"+op+tag,check?8:3,600000)
  const prev=await get(d,key),form=new URLSearchParams({To:mobile})
  if(check){need(prev?.tag===tag&&/^\d{4,10}$/.test(b.code),"Check number and code");form.set("Code",b.code)}
  else form.set("Channel","sms")
  const res=await fetch("https://verify.twilio.com/v2/Services/"+env.VERIFY_SERVICE+"/"+(check?"VerificationCheck":"Verifications"),{method:"POST",headers:{Authorization:"Basic "+btoa(env.VERIFY_SID+":"+env.VERIFY_SECRET)},body:form})
  need(res.ok,'Verification unavailable')
  const data=await res.json()
  if(!check){
   need(data.status==='pending')
   await d.run("INSERT OR REPLACE INTO docs VALUES(?,?,1,?,?)",key,h,JSON.stringify({owner:h,tag,sid:data.sid}),now()+300000)
   return {sent:true}
  }
  need(data.status==="approved"&&data.sid===prev.sid&&data.to===mobile,'Check the verification code')
  await d.batch([d.q("INSERT INTO people85(h,mobile) VALUES(?,?) ON CONFLICT(h) DO UPDATE SET mobile=excluded.mobile,discover=0",h,tag),d.q("DELETE FROM docs WHERE id=?",key)])
  return {verified85:true}
 }
 if(op==='unlink'){primary();await d.run("UPDATE people85 SET mobile=NULL,discover=0 WHERE h=?",h);return {}}
 if(op==='match'){
  await limit(d,'match/'+h,5,3600000)
  need((await profile85(d,h)).verified85&&Array.isArray(b.tags)&&b.tags.length<=50&&b.tags.every(v=>/^[0-9a-f]{64}$/.test(v)),'Verify your own mobile number before matching')
  const hits=await d.rows("SELECT h,mobile FROM people85 WHERE discover=1 AND h<>? AND mobile IN (SELECT value FROM json_each(?))",h,JSON.stringify(b.tags))
  const matches=[]
  for(const v of hits){try{await reach(d,h,v.h);matches.push(v)}catch{}}
  return {matches}
 }
 if(op==='memo'){
  const t=b.to;await reach(d,h,t);await limit(d,'memo/'+h,5,600000)
  need(typeof b.data==='string'&&b.data.length<=69000&&/^[0-9a-zA-Z+/]+=*$/.test(b.data)&&b.data.length>40)
  const k=id()
  await d.batch([d.q("INSERT INTO memo85 VALUES(?,?,?,?,?,?)",k,t,h,now(),b.data,now()+7*day),queue(d,t,{type:"memo85",id:k,from:h,at:now()},7*day)])
  return {sent:true}
 }
 if(op==='mail')return {items:await d.rows("SELECT k,caller,made FROM memo85 WHERE h=? AND expiry>? AND caller NOT IN(SELECT peer FROM blocks WHERE owner=?) ORDER BY made DESC LIMIT 30",h,now(),h)}
 if(op==='play'){
  const memo=await d.first("SELECT data,caller FROM memo85 WHERE h=? AND k=? AND expiry>?",h,b.k,now())
  need(memo&&!(await blocked(d,h,memo.caller)),'Message unavailable',404)
  return {data:memo.data}
 }
 if(op==='remove'){await d.run("DELETE FROM memo85 WHERE h=? AND k=?",h,b.k);return {}}
 throw new Refused("Unknown operation")
}

// Camera 87. Participants receive opaque envelopes. A cursor belongs to one
// local installation. Reading on one phone does not consume another's mail.
const ttl86=30*day
async function devices86(d,h) {
 return d.rows("SELECT k.device,k.box FROM keys86 k JOIN accounts a ON a.h=k.account WHERE k.account=? AND ((k.device=a.pub AND NOT EXISTS(SELECT 1 FROM links85 WHERE pub=k.device)) OR EXISTS(SELECT 1 FROM links85 WHERE owner=a.h AND parent=a.pub AND pub=k.device)) ORDER BY k.device LIMIT 3",h)
}
async function service86(d,h,b,env,ctx){
 const {op,pub85:device}=b, t=now()
 if(op==='register'){
  need(typeof b.box==='string'&&/^[A-Za-z0-9+/]{360,760}={0,2}$/.test(b.box))
  const existing=await d.first('SELECT box,account FROM keys86 WHERE device=?',device)
  if(existing?.account===h)need(existing.box===b.box,"This device key changed. Link or recover this installation.",409)
  if(!existing||existing.account!==h)
   await d.run("INSERT INTO keys86 VALUES(?,?,?) ON CONFLICT(device) DO UPDATE SET account=excluded.account,box=excluded.box WHERE account<>excluded.account",h,device,b.box)
  return {account:h}
 }
 if(op==='mail'){
  const since=Number.isSafeInteger(b.since)?Math.max(0,b.since):0
  const rows=await d.rows("SELECT seq,author,device,packet,proof,created FROM mail86 m WHERE receiver=? AND seq>? AND expiry>? AND NOT EXISTS (SELECT 1 FROM blocks WHERE (owner=m.receiver AND peer=m.author) OR (owner=m.author AND peer=m.receiver)) ORDER BY seq LIMIT 24",h,since,t)
  const typing=await d.rows("SELECT author,room FROM typing86 m WHERE receiver=? AND expiry>? AND NOT EXISTS (SELECT 1 FROM blocks WHERE (owner=m.receiver AND peer=m.author) OR (owner=m.author AND peer=m.receiver)) LIMIT 20",h,t)
  return {rows,typing,account:h}
 }
 if(op==='read'){
  need(uuid(b.id)&&Number.isSafeInteger(b.part))
  const f=await d.first('SELECT * FROM media86 WHERE id=? AND expiry>?',b.id,t)
  need(f&&JSON.parse(f.members).includes(h)&&f.cursor===f.parts&&!(await blocked(d,h,f.owner)),'File unavailable',403)
  const piece=await d.first('SELECT data FROM blocks86 WHERE file=? AND part=?',b.id,b.part)
  need(piece,'File expired',404)
  return piece
 }
 if(op==='cancel87'){
  need(uuid(b.id))
  // Only an unfinished reservation can be released. Never recall a delivered file.
  await d.batch([d.q('DELETE FROM blocks86 WHERE file=? AND EXISTS(SELECT 1 FROM media86 WHERE id=? AND owner=? AND cursor<parts)',b.id,b.id,h),
   d.q('DELETE FROM media86 WHERE id=? AND owner=? AND cursor<parts',b.id,h)])
  return {}
 }
 if(op==='quota87'){
  const q=await d.first('SELECT COALESCE(SUM(parts),0) AS n FROM media86 WHERE owner=? AND expiry>?',h,t)
  return {used:q.n,max:2048,maxPartCount:1024}
 }
 if(op==='part'){
  need(uuid(b.id)&&Number.isSafeInteger(b.part)&&b.part>=0)
  const f=await d.first("SELECT * FROM media86 WHERE id=? AND owner=? AND expiry>?",b.id,h,t)
  need(f&&b.part<f.parts&&b.part<=f.cursor+(b.parallel92===true?1:0),"Resume from the last confirmed part",409)
  if(f.cursor>b.part)return {cursor:f.cursor}
  need(typeof b.data==='string'&&b.data.length>=40&&b.data.length<=349600&&/^[A-Za-z0-9+/=]+$/.test(b.data))
  await d.batch([d.q("INSERT OR IGNORE INTO blocks86 VALUES(?,?,?,?)",b.id,b.part,b.data,f.expiry),
    d.q("UPDATE media86 SET cursor=cursor+1 WHERE id=? AND EXISTS(SELECT 1 FROM blocks86 WHERE file=media86.id AND part=media86.cursor)",b.id),
    d.q("UPDATE media86 SET cursor=cursor+1 WHERE id=? AND EXISTS(SELECT 1 FROM blocks86 WHERE file=media86.id AND part=media86.cursor)",b.id)])
  if(b.parallel92===true)return await d.first("SELECT cursor FROM media86 WHERE id=?",b.id)
  return {cursor:b.part+1}
 }
 need(Array.isArray(b.members)&&b.members.length>=2&&b.members.length<=8)
 const ids=[...new Set(b.members)].sort()
 need(ids.length===b.members.length&&ids.every(valid)&&ids.includes(h))
 const others=ids.filter(x=>x!==h)
 await limit(d,"chat86/"+h,210)
 await Promise.all(others.map(who=>reach(d,h,who)))
 if(op==='keys'){
  const keys={}
  await Promise.all(ids.map(async who=>{keys[who]=await devices86(d,who)}))
  return {keys}
 }
 if(op==='typing'){
  need(typeof b.room==='string'&&/^[a-z0-9_.-]{1,66}$/.test(b.room))
  await d.batch(others.map(who=>d.q('INSERT OR REPLACE INTO typing86 VALUES(?,?,?,?)',who,h,b.room,t+5500)))
  return {}
 }
 if(op==='begin'){
  need(uuid(b.id)&&Number.isInteger(b.parts)&&b.parts>=1&&b.parts<=1024,'Maximum file size is 256 MiB')
  const existing=await d.first('SELECT * FROM media86 WHERE id=?',b.id)
  if(existing){
   need(existing.owner===h&&existing.members===JSON.stringify(ids)&&existing.parts===b.parts&&existing.expiry>t,'Upload expired or changed',409)
   return {cursor:existing.cursor,parallel92:true}
  }
  const q=await d.first('SELECT COALESCE(SUM(parts),0) AS n FROM media86 WHERE owner=? AND expiry>?',h,t)
  need(q.n+b.parts<=2048,'This test account has reached its 30-day transfer allowance',429)
  await d.run('INSERT INTO media86(id,owner,members,parts,expiry) VALUES(?,?,?,?,?)',b.id,h,JSON.stringify(ids),b.parts,t+ttl86)
  return {cursor:0,parallel92:true}
 }
 if(op==='post'){
  const {packet,proof}=b
  need(typeof packet==='string'&&packet.length<=37000&&typeof proof==='string'&&/^[a-f0-9]{132,148}$/.test(proof))
  let p
  try{p=JSON.parse(packet)}catch{}
  need(p&&p.author===h&&uuid(p.id)&&JSON.stringify(ids)===JSON.stringify(p.members)&&p.v===1)
  need(typeof p.body==='string'&&p.body.length>=40&&/^[A-Za-z0-9+/=]+$/.test(p.body))
  const prior=await d.first('SELECT seq FROM mail86 WHERE author=? AND receiver=? AND token=?',h,h,p.id)
  if(prior)return {stored:true}
  for(const who of ids){
   const targets=await devices86(d,who)
   need(targets.length&&targets.every(k=>typeof p.keys?.[k.device]==='string'&&/^[A-Za-z0-9+/=]{340,700}$/.test(p.keys[k.device])),'Device list changed. Refresh the conversation.',409)
  }
  const work=ids.map(who=>d.q('INSERT OR IGNORE INTO mail86(token,receiver,author,device,packet,proof,created,expiry) VALUES(?,?,?,?,?,?,?,?)',p.id,who,h,device,packet,proof,t,t+ttl86))
  for(const who of others)work.push(queue(d,who,{type:'sync86',from:h,id:p.id},day))
  await d.batch(work)
  if(fb85(env))for(const who of others)ctx.waitUntil(push85(d,env,who).catch(()=>{}))
  return {stored:true}
 }
 throw new Refused("Update DU Camera")
}
function relayHosts86(env){
 return String(env.DU_RELAY_HOSTS||'').split(',').map(s=>s.trim().toLowerCase()).filter(s=>/^[a-z0-9.-]{3,170}$/.test(s)).slice(0,3)
}
function hosts87(env){
 const list=env.DU_RELAY_SECRET?relayHosts86(env).map(host=>[host,env.DU_RELAY_SECRET]):[]
 const alt=String(env.DU_ALT_HOST||'').toLowerCase().trim()
 if(env.DU_ALT_SECRET && /^[a-z0-9.-]{3,170}$/.test(alt)&&!list.some(([h])=>h===alt))list.push([alt,env.DU_ALT_SECRET])
 const third=String(env.DU_THIRD_HOST||'').toLowerCase().trim()
 if(env.DU_THIRD_SECRET&&/^[a-z0-9.-]{3,170}$/.test(third)&&!list.some(([h])=>h===third))list.push([third,env.DU_THIRD_SECRET])
 return list.filter(([h],i)=>list.findIndex(a=>a[0]===h)===i)
}
async function coturn86(env){
 return Promise.all(hosts87(env).map(async ([host,secret])=>{
  const username=Math.floor(now()/1000+3600)+':'+id()
  const key=await crypto.subtle.importKey('raw',enc.encode(secret),{name:'HMAC',hash:'SHA-1'},false,['sign'])
  const credential=btoa(String.fromCharCode(...new Uint8Array(await crypto.subtle.sign('HMAC',key,enc.encode(username)))))
  return {username,credential,urls:['turn:'+host+':3478?transport=udp','turn:'+host+':3478?transport=tcp','turns:'+host+':5349?transport=tcp']}
 }))
}

// Device-encrypted vault. No public object URLs. Only the signed primary device may transfer data.
async function vault103(d,r,env){
 need(r.method==="POST"&&env.BUCKET,"Private storage unavailable",503)
 const proof=r.headers.get("X-DU-Proof")||""
 need(proof.length>0&&proof.length<4096,"Sign in to DU",401)
 const wrapper=JSON.parse(proof)
 need(JSON.parse(wrapper.body).action==="vault103")
 const [h,b]=await signed(d,{headers:r.headers,text:async()=>proof},true)
 need(!b.linked85&&b.account===h,"Use the primary DU account",403)
 await limit(d,"vault103/"+h,180)
 const bucket=env.BUCKET,block=4*1024*1024
 const root="vault103/"+h+"/"
 if(b.op==="list"){
  const rows=await d.rows("SELECT value FROM docs WHERE owner=? AND id LIKE ? AND expiry>? LIMIT 24",h,root+'%',now())
  return json({items:rows.map(x=>JSON.parse(x.value)).map(({slot,key,size,done})=>({slot,key,size,done}))})
 }
 need(Number.isInteger(b.slot)&&b.slot>=0&&b.slot<24&&uuid(b.key))
 const doc=root+b.slot,base=doc+"/"+b.key+"/"
 const old=await get(d,doc)
 if(b.op==="start"){
  need(Number.isSafeInteger(b.size)&&b.size>48&&b.size<=128*block)
  if(!old)await put(d,doc,{owner:h,slot:b.slot,key:b.key,size:b.size,done:false})
  else need(old.key===b.key&&old.size===b.size,"Refresh your storage list",409)
  return json({ok:true})
 }
 need(old&&old.key===b.key&&old.owner===h,"Copy unavailable",404)
 const count=Math.ceil(old.size/block)
 if(b.op==="delete"){
  await bucket.delete(Array.from({length:count},(_,i)=>base+i))
  await d.run("DELETE FROM docs WHERE id=? AND owner=? AND version=?",doc,h,old._rev)
  return json({ok:true})
 }
 if(b.op==="finish"){
  const objects=await bucket.list({prefix:base,limit:129})
  const sizes=new Map(objects.objects.map(x=>[x.key,x.size]))
  for(let i=0;i<count;i++)need(sizes.get(base+i)===Math.min(block,old.size-i*block),"Incomplete copy",409)
  if(!old.done)await put(d,doc,{...old,done:true})
  return json({ok:true})
 }
 need(Number.isSafeInteger(b.part)&&b.part>=0&&b.part<count)
 const path=base+b.part
 if(b.op==="read"){
  need(old.done,"Incomplete copy",409)
  const object=await bucket.get(path)
  need(object,"Part unavailable",404)
  return new Response(object.body,{headers:{"Content-Type":"application/octet-stream","Cache-Control":"private, no-store","X-Content-Type-Options":"nosniff"}})
 }
 need(b.op==="write"&&!old.done)
 const length=Math.min(block,old.size-b.part*block)
 need(Number(r.headers.get('content-length'))===length,"Incorrect part size",413)
 const raw=await r.arrayBuffer()
 need(raw.byteLength===length&&hex(await crypto.subtle.digest("SHA-256",raw))===b.hash,"Check upload",400)
 await bucket.put(path,raw,{sha256:b.hash})
 return json({ok:true})
}
