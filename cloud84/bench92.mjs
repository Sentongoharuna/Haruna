// Run with Node 24 from cloud84. Uses disposable data only, regardless of environment variables.
import { DatabaseSync } from 'node:sqlite'
import { readFileSync } from 'node:fs'
import { randomBytes } from 'node:crypto'
import { gunzipSync } from 'node:zlib'
import assert from 'node:assert/strict'
import worker from './worker/index.js'

const db = new DatabaseSync(':memory:')
for (const file of ['0000_du', '0001_enable85', '0002_chat86'])
  db.exec(readFileSync(new URL('./drizzle/'+file+'.sql', import.meta.url),'utf8'))

// Use the deployed worker's statements, recording a query plan on first use.
const plans = new Map()
const DB = {
  prepare: sql => ({bind(...params) {
    const stmt = db.prepare(sql)
    if (/^SELECT .* FROM (inbox|mail86|typing86) /i.test(sql) && !plans.has(sql))
      plans.set(sql, db.prepare('EXPLAIN QUERY PLAN '+sql).all(...params).map(r=>r.detail))
    return {
      first:()=>stmt.get(...params), all:()=>({results:stmt.all(...params)}),
      run:()=>({meta:stmt.run(...params)})
    }
  }}),
  batch: items=>items.map(s=>s.run())
}
const me = 'd100000000'
const author = 'd100000001'
const now = Date.now()
const pair = await crypto.subtle.generateKey({name:'ECDSA',namedCurve:'P-256'},true,['sign','verify'])
const pub = Buffer.from(await crypto.subtle.exportKey('spki',pair.publicKey)).toString('hex')
db.prepare('INSERT INTO accounts(h,pub,recovery,touch) VALUES (?,?,?,?)').run(me,pub,'fixture',now)
const note = db.prepare('INSERT INTO mail86(token,receiver,author,device,packet,proof,created,expiry) VALUES(?,?,?,?,?,?,?,?)')
const event = db.prepare('INSERT INTO inbox(recipient,body,expiry) VALUES(?,?,?)')
const insert = (who, i)=>{
  note.run(String(i),who,author,'a'.repeat(182),randomBytes(768).toString('base64'),randomBytes(64).toString('hex'),now,now+3600000)
  event.run(who,JSON.stringify({type:'rtc',id:crypto.randomUUID(),kind:'ice',from:author,candidate:'candidate:fixture '+i}),now+3600000)
}
db.exec('BEGIN')
for(let i=0;i<50000;i++) insert('d'+(200000000+i%1000),i)
for(let i=0;i<48;i++) insert(me,i)
db.exec('COMMIT')
const params = {
  mail: seq=>({action:'chat86',op:'mail',since:seq}),
  poll: seq=>({action:'poll',ack:seq})
}
const tasks=[]
async function request(kind,seq,gzip=false) {
  const body=JSON.stringify({...params[kind](seq),time:Date.now(),nonce:crypto.randomUUID()})
  const signature=await crypto.subtle.sign({name:'ECDSA',hash:'SHA-256'},pair.privateKey,Buffer.from('DU84\n'+body))
  const req=new Request('https://local.invalid/v5',{method:'POST',headers:{'accept-encoding':gzip?'gzip':'identity'},body:JSON.stringify({pub,body,sig:Buffer.from(signature).toString('hex')})})
  const start=performance.now()
  const response=await worker.fetch(req,{DB},{waitUntil:p=>tasks.push(p)})
  const data=Buffer.from(await response.arrayBuffer())
  const ms=performance.now()-start
  assert.equal(response.status,200)
  assert.match(response.headers.get('Server-Timing'),/^du;dur=/)
  return {data,ms,compressed:response.headers.get('content-encoding')==='gzip'}
}
console.log('case | rows | identity bytes | negotiated bytes | p50 ms | p95 ms')
console.log('---|---:|---:|---:|---:|---:')
for(const kind of ['mail','poll']){
  for(const n of [kind==='mail'?24:32,1,0]){
    const cursor=50048-n
    const sample=await request(kind,cursor)
    const json=JSON.parse(sample.data)
    if(kind==='poll')assert.equal(json.ack,50048)
    else if(n)assert.equal(json.rows[0].seq,cursor+1)
    assert.equal((json.rows||json.events).length,n)
    const negotiated=await request(kind,cursor,true)
    assert.equal(negotiated.compressed,kind==='mail' && n===24)
    assert.deepEqual(negotiated.compressed?gunzipSync(negotiated.data):negotiated.data,sample.data)
    const times=[]
    for(let i=0;i<100;i++){
      const {data,ms}=await request(kind,cursor,true)
      assert.deepEqual(data,negotiated.data)
      times.push(ms)
    }
    times.sort((a,b)=>a-b)
    console.log([kind,n,sample.data.length,negotiated.data.length,times[49].toFixed(3),times[94].toFixed(3)].join(' | '))
  }
}
await Promise.all(tasks)
const indexes=[...plans.values()].flat().join('\n')
for(const name of ['messages','deliver86','sqlite_autoindex_typing86_1'])
  assert.ok(indexes.includes('INDEX '+name), 'Review plan for '+name+'\n'+indexes)
console.log('\nVerified cursor bounds, repeatable responses, gzip round trips and indexed retrieval for calls, mail and typing.')
db.close()
