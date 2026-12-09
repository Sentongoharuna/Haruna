const fs=require('node:fs'),vm=require('node:vm'),assert=require('node:assert/strict');
const model=require('../app/src/main/assets/corner_solver.js');
const dir='app/src/androidTest/assets/corner/';
const bench=vm.runInNewContext(fs.readFileSync(dir+'input.js','utf8')+';cornerBench',{});
const wall=bench.frame('wall'),empty=bench.frame('background');
const cal=model.calibrate(Array(32).fill(wall)),bg=model.background(Array(48).fill(empty)),grid=new model.Grid(cal.wall);
function solve(frame){const {h,sn}=model.preprocess(frame,cal,bg);return grid.locate(h,sn)}
for(const x of [-.55,.48]){const res=solve(bench.frame('track',x));assert(res.estimate&&Math.abs(res.estimate[0]-x)<.2&&Math.abs(res.estimate[1]-.91)<.2,'known optical bench geometry: '+JSON.stringify(res.estimate))}
assert.equal(solve(empty).estimate,null);
const bad=bench.frame('wall');bad.d[0]=0;assert.throws(()=>model.calibrate(Array(32).fill(bad)));
const zonal=bench.frame('track');zonal.h=zonal.h.map((r,i)=>i<3?r:empty.h[i]);assert.equal(solve(zonal).estimate,null);
let matches=0;
for(const n of [0,70,140,183,220,300,400]){
 const fixture=JSON.parse(fs.readFileSync(dir+n+'.json'));const res=new model.Grid(fixture.wall).locate(fixture.hist,fixture.hist.map(r=>r.map(v=>v/12)));
 if(res.estimate){const diff=Math.hypot(res.estimate[0]-fixture.reference[0],res.estimate[1]-fixture.reference[2]);assert(diff<.25);matches++;console.log('Recorded frame',n,'reference estimate difference (m)',diff.toFixed(3))}
 else console.log('Recorded frame',n,'unresolved');
}
assert(matches>=4);
