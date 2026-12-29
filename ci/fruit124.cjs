// Regenerate the seekable campaign pack from Betrayedmanmakingdecisions
// codex/fruit-rush-10000 @ 12e7c15. Run node ci/fruit124.cjs /path/to/fruit-rush
const fs=require('node:fs'), path=require('node:path')
const root=path.resolve(process.argv[2]), engine=require(path.join(root,'engine.js'))
const pack=Buffer.alloc(116*engine.TOTAL), trials=Buffer.alloc(32*engine.TOTAL)
for(let n=1;n<=engine.TOTAL;n++){
  const level=engine.campaign(n),base=(n-1)*116, route=(n-1)*32
  if(level.goals.length>3 || level.solution.length>15)throw Error(n)
  pack.writeUInt32LE(level.refill,base)
  pack[base+4]=level.moves
  pack[base+5]=level.colors
  pack.set(level.board,base+6)
  for(const c of level.crates)pack[base+70+(c>>1)] |= 1<<(4*(c%2))
  for(const [c,k] of level.frost)pack[base+70+(c>>1)] |= (1+k)<<(4*(c%2))
  for(const c of level.nectar)pack[base+70+(c>>1)] |= 4<<(4*(c%2))
  level.goals.forEach((g,i)=>{
    const id=['','score','turns','crate','frost','nectar','fruit','nutrition'].indexOf(g.type)
    if(id<1)throw Error(n)
    const off=base+102+4*i
    pack[off]=id
    pack[off+1]=g.color??['vitamin','fiber','water'].indexOf(g.group)
    pack.writeUInt16LE(g.amount,off+2)
  })
  trials[route]=level.solution.length
  trials.set(level.solution.flat(),route+1)
}
fs.mkdirSync('app/src/test/resources',{recursive:true})
fs.writeFileSync('app/src/test/resources/fruit-trials124.bin',trials)
fs.writeFileSync('app/src/main/assets/fruit124.bin',pack)
fs.copyFileSync(path.join(root,'orchard24.webp'),'app/src/main/res/drawable-nodpi/fruit_orchard124.webp')
