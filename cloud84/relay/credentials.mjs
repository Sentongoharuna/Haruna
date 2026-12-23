import worker from '../worker/index.js'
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
const host="https://testing.invalid"
const env={DB,DU_THIRD_HOST:'third.test',DU_THIRD_SECRET:process.env.DU_THIRD_SECRET,DU_RELAY_HOSTS:'127.0.0.1',DU_ALT_HOST:'localhost',DU_ALT_SECRET:process.env.DU_ALT_SECRET,DU_RELAY_SECRET:process.env.DU_RELAY_SECRET}
const sender=req=>worker.fetch(req,env,{waitUntil:()=>{}})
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
  const actual=await sender(req)
  if(actual.status!==status)console.log(action,args.event?.op,actual.status,(await actual.clone().text()).slice(0,90))
  assert.equal(actual.status,status)
  return actual.json()
 }
 const enrol=()=>go("enrol",{recovery})
 const send=async(event,s)=>(await go("send",{event},s)).events
 const poll=async()=>{const r=await go("poll",{ack,clear:true});ack=r.ack;return r.events}
 const plan=(op,p={},s)=>send({type:'plan80',op,...p},s)
 const group=(op,id,p={},s)=>send({type:'group79',op,id,...p},s)
 return {pub,code,recovery,go,enrol,send,poll,plan,group}
}

assert.equal(env.DU_RELAY_SECRET.length,64)
const user=await client()
await user.enrol()
const get=async()=> (await user.go("plus85",{op:"services"})).turn
const pair=await Promise.all([get(),get()])
for (const r of pair.flat()){
  assert.equal(r.urls.length,3)
  assert(r.urls[0].includes("transport=udp"))
  assert(r.urls[1].includes("transport=tcp"))
  assert(r.urls[2].startsWith("turns:"))
  const left=+r.username.split(":")[0]-Math.floor(Date.now()/1000)
  assert(left>3500&&left<=3600)
}
assert.notEqual(pair[0][0].username,pair[1][0].username)
assert.equal(new Set(pair[0].map(v=>v.credential)).size,3)
delete env.DU_THIRD_SECRET
assert.equal((await get()).length,2)
delete env.DU_RELAY_SECRET
assert.equal((await get()).length,1)
assert.equal(pair[0].length,3)
assert.notEqual(pair[0][0].credential,pair[0][1].credential)
delete env.DU_ALT_SECRET
assert.equal((await get()).length,0)
process.stdout.write(JSON.stringify(pair))
