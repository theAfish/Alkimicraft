// Weathered brushwood, one texture pixel per sixteenth of a block.
// Run with node art/branches.mjs and verify with node art/check-texels.mjs.
import { encode } from './pixels.mjs'
import { branchwood } from './workshop-palette.mjs'
import { pixels, axes } from './texels.mjs'
import { writeFileSync } from 'node:fs'

const palette = [
  branchwood,
  '593a32 834635 ab603c ca8a4d ebb964',                         // iron stain and ember marks
  '263238 374951 506970 739494 a4b9ac cbd1b6',                // mist-laden fibre
  '6b5844 8f7957 b69d70 d4c192 e2d6b2'                         // sun-bleached fibre
].join(' ')
const rows = s => s.trim().split(/\s+/)
// From left to right: bound sapling, split heartwood, end grain and the log pile.
encode('block/branchwood',palette,rows(`
3442542345433421
4532542366744321
6755432367535643
4332432334224432
bbab532275646474
3232542241323142
4332542275657475
4432433242314241
4532433264756464
5432532231423131
4432432274647564
3332432232314231
5654433264535343
3432332246536543
3232322243435642
2221322243244322`))
// Two-pixel courses of bark and freshly split wood.
encode('block/rack_sticks',palette,rows(`
4445565555565544
2233333332222333
5655544445555655
3332233333332223
4445556655554444
2223333333223333
5655555655444555
3333322233333222
5665544455555554
3322222333333333
4455555555544455
2233332333222222
5554445544555565
3322233333322333
4555556655444555
2233333332233223`))
// Four wet and four dry bunches. Dark necks and staggered highlights follow the fibres.
encode('block/branch_fiber',palette,rows(`
3232323232323232
6656755665756657
gfggfgfgmllmmlml
igghiifhnmnomnlo
ihfhihgfmnlmnonm
hgihfhifmlnmolml
gfggihhflmlmnmll
fgfhgfgfllmlmlml
5455546566756566
3321212332233222
4534523334334343
aabaabbbaabbabbb
5321354343525442
4432343234434322
3221122323222211
2211221213221121`))

// Long reeds run down the pitch, with three courses of tattered overlaps.
// The other two quadrants use a woven wall pattern and a tread worn smooth across the middle.
const roofing = rows(`
3421543243245312
4321433253245422
4422532154236432
5422532153235432
4322542143235432
4321542142244322
5432542143235421
3211432154225412
2131214121422123
4321543254323532
5331543244323542
5431443244323532
4321433243322432
4331423243342442
4421523253243432
3412423152244422
1131212341121231
5342342344235324
5432242343235324
4432152343236323
4432153243235323
5422153244225313
4321432234324322
2211212113121232`)
const weave = rows(`
2443222344322232
3544564455544544
3443344444334333
2532222322223232
3433442354334444
5566554444445565
3334433343334433
2222322353222232
3544343343343344
4556555455655455
3443433344333433
2432222322222322
3333444354344333
5555554444555565
4344333344333444
2232222353222222`)
const deck = rows(`
4444455444444334
4344444444333444
3334443333333333
2233333222222232
4444555555544443
4444344444444334
3333344433333443
3222222233322233
4455444444455444
4444444555544433
3333344344333333
2222333222222332
4444455544444444
4434444444444443
3333344333334333
2222222233332222`)
const trims = rows(`
4433434544333443
3222323233222323
6765455645566675
4334443334434333
4442334354335335
5334435443253424
3322323232432223
2121121211121121`)
encode('block/branch_panels',palette,[...roofing,...trims].map((row,i)=>row+(weave[i] ?? deck[i-16])))
encode('entity/wind_vane',palette,[
  '54323345233654324543324562534332',
  '32121333221324313332113454322233',
  ...Array(6).fill('67565467344553243431232144333221'),
  ...['5433235423bbacccbbca','6532544323cbdddcccca','5432434323bbcddcccca',
      '4321543323aabbcccbaa','5321533243babbcccbba','4321433233aabbbbabba',
      '32113232139aabbbbaa9','322133321399aabbbba9'].map(r=>r.padEnd(32,'2'))
])

const root = new URL('../src/main/resources/assets/alkimicraft/',import.meta.url)
const write = (path,text) => writeFileSync(new URL(path+'.json',root),text+'\n')
const state = (id,data) => write('blockstates/'+id,JSON.stringify(data,null,2))
const ref = id => 'alkimicraft:block/'+id
const item = (id,parent=id,display) => write('models/item/'+id,JSON.stringify({parent:ref(parent),display}))
const roll = (id,y=0) => ({model:ref(id),...(y && {y})})
const dirs = ['north','east','south','west']
const around = (model,when={}) => dirs.map((facing,i)=>({when:{facing,...when},apply:roll(model,90*i)}))
const tilt = (origin,angle,axis='z') => ({origin,axis,angle})
const textures = {
  b:ref('branchwood'), mat:ref('branch_panels'), tuft:ref('branch_fiber'), sticks:ref('rack_sticks'),
  wetEdge:ref('rack_wet_edge'), dryEdge:ref('rack_dry_edge'),
  wet:'alkimicraft:item/wet_plume_fiber', dry:'alkimicraft:item/plume_fiber'
}
let pieces = []
function model(id,elements=pieces) {
  // Cull only axis-aligned boundary faces. BranchSpan checks that the next
  // piece covers the same section before suppressing a shared end.
  if (['branch_deck','branch_beam','wattle_wall'].includes(id)) {
    for (const e of elements) for (const [side,[u,v]] of Object.entries(axes)) {
      const axis=3-u-v, low=['west','north','down'].includes(side)
      if ((low?e.from[axis]===0:e.to[axis]===16) && e.faces[side]) e.faces[side].cullface=side
    }
  }
  const used = {b:textures.b,particle:'#b'}
  for(const e of elements) for(const f of Object.values(e.faces)) {
    const key=f.texture.slice(1)
    used[key]=textures[key]
  }
  write('models/block/'+id,[
    '{','  "parent": "minecraft:block/block",',
    '  "textures": '+JSON.stringify(used)+',',
    '  "elements": [',elements.map(e=>'    '+JSON.stringify(e)).join(',\n'),'  ]','}'
  ].join('\n'))
  pieces=[]
  return elements
}
function box(from,to,skin,rotation,omit=[]) {
  const el={from,to,...(rotation && {rotation}),faces:{}}
  for(const [side,[u,v]] of Object.entries(axes)) {
    if(omit.includes(side)) continue
    const [map,x,y,turn] = typeof skin==='function' ? skin(side,u,v) : skin
    el.faces[side]=pixels(el,side,map,x,y,turn,map==='mat'?32:16)
  }
  pieces.push(el)
}
const end = ['b',8,0]
function rod(axis,from,to,bark=0,rotation,omit=[]) {
  box(from,to,(_,u,v)=> axis!==u && axis!==v ? end : ['b',bark,0,u===axis?90:0],rotation,omit)
}
function span(id) {
  model(id)
  state(id,{variants:{'axis=x':roll(id),'axis=z':roll(id,90)}})
  item(id)
}
function facing(id,display) {
  model(id)
  state(id,{variants:Object.fromEntries(dirs.map((f,i)=>['facing='+f,roll(id,i*90)]))})
  item(id,id,display)
}

// Lashings are part of the bark, with geometry only where a rail joins the post.
rod(1,[6,0,6],[10,16,10])
model('branch_post')
rod(2,[6,12,0],[10,16,6],4,undefined,['south'])
model('branch_tenon')
state('branch_post',{multipart:[{apply:roll('branch_post')},...dirs.map((side,i)=>({
  when:{[side]:'true'},apply:roll('branch_tenon',90*i)}))]})
item('branch_post')
rod(0,[0,12,6],[16,16,10])
span('branch_beam')

// The over/under weave and three vertical stakes share a single panel.
box([0,0,6],[16,16,10],(_,u,v)=>u===0 && v===1 ? ['mat',16,0] :
    u===0 ? ['mat',0,24] : ['b',4,0])
span('wattle_wall')
for(const x of [1,13]) rod(1,[x,0,7],[x+2,16,9])
for(const y of [2,12]) rod(0,[0,y,6],[16,y+2,8],4)
for(const d of [-1,1]) rod(1,[7.5,.5,8.25+d*.5],[8.5,15.5,9.25+d*.5],d>0?0:4,
    tilt([8,8,9],d*45))
span('branch_lattice')

// The panel is solid, with bark ties and a worn pale centre on its walking surface.
box([0,12,0],[16,16,16],(_,u,v)=>v===2?['mat',16,16]:['mat',0,u===0?24:28])
model('branch_deck')
rod(1,[6,0,6],[10,12,10],0,undefined,['up'])
model('branch_foot')
state('branch_deck',{multipart:['x','z'].flatMap((axis,i)=>[
  {when:{axis},apply:roll('branch_deck',90*i)},
  {when:{axis,down:'true'},apply:roll('branch_foot',90*i)}
])})
item('branch_deck')

// A 45-degree panel is 16√2 pixels long. Crop its last texel instead of
// stretching a 16px tile. Keep one raised transverse batten to break up the pitch.
const slope=tilt([8,8,8],45,'x'), run=8*Math.SQRT2
const thatch=(_,u,v)=>v===2?['mat',0,0]:u===2?['mat',4,0,90]:['mat',0,24]
box([0,6,8-run],[16,9,8+run],thatch,slope)
box([0,9,1],[16,10,2],['mat',0,26],slope,['down'])
facing('branch_roof',{gui:{rotation:[26,135,0],scale:[.57,.57,.57]}})

for(const x of [2,12]) rod(1,[x,0,14],[x+2,16,16])
for(const y of [1,5,9,13]) rod(0,[1,y,13],[15,y+2,14],0)
facing('branch_ladder')
rod(1,[7,0,7],[9,12,9])
rod(1,[7,0,7.5],[9,6,8.5],4,tilt([8,6,8],22.5))
box([6.5,9,6.5],[9.5,11,9.5],['tuft',0,10])
const pivot = model('wind_vane')
state('wind_vane',{variants:{'':roll('wind_vane')}})
rod(0,[4,12.5,7.5],[12,13.5,8.5],4)
for(let i=0;i<3;i++){
  box([1+i,10.5+i*.5,7],[2+i,15.5-i*.5,9],['tuft',i,8])
  box([12+i,10.5+i,7],[13+i,15.5-i,9],['tuft',0,10])
}
model('wind_vane_item',pivot.concat(pieces))
item('wind_vane','wind_vane_item')

// Packed sticks show their cut ends. Only the last course is incomplete:
// render at most four rows instead of sixteen intersecting individual sticks.
box([2,0,2],[14,2,14],(_,u,v)=>v===2?['mat',16,16]:['mat',0,28])
for(const x of [3,11]) for(const z of [2,12])
  rod(1,[x,2,z],[x+2,12,z+2],0,undefined,['down'])
model('stick_rack')
const sticks=around('stick_rack')
const range = (a,b) => Array.from({length:b-a+1},(_,i)=>i+a).join('|')
for(let i=0;i<16;i++) {
  const row=Math.floor(i/4), h=2+row*2, n=1+i%4
  const x=[0,1,0,1][row]
  box([x,h,4],[16-x,h+2,4+n*2],(_,u,v)=>u===2?['b',8,4+row*2]:
      v===2?['sticks',0,0]:['sticks',0,8+row*2])
  const name='stick_rack_'+(i+1)
  model(name)
  sticks.push(...around(name,{sticks:range(i+1,n===4?16:i+1)}))
}
state('stick_rack',{multipart:sticks})
item('stick_rack')

// The tufts hang on edge, like suspension files on a rail. Their broad
// faces are parallel to the end frames. No item entities or per-frame draws.
for(const x of [1,15]){
  rod(2,[x-1,0,3],[x+1,2,13],4)
  rod(1,[x-1,2,7],[x+1,12,9],0,undefined,['up','down'])
}
rod(0,[0,12,7],[16,14,9],0)
model('drying_rack')
const hanging=around('drying_rack')

// One transparent column between tufts lets each contour strip span the
// entire group. The cutouts line up with the separate item faces.
const edgeRows={
  wet:['12','23','34','35','45','34','35','45','34','23','34','36','26','23','12','11'],
  dry:['12','23','34','35','45','34','35','45','34','34','23','34','23','12','12','11']
}
const edgeColors={
  wet:'28353e 354451 536b78 7395a1 91b2b8 b7cfd0 489abd',
  dry:'483930 635144 917357 b8a180 d3c096 ede1bb'
}

// Pixel spans in the two 16px item silhouettes. The wet droplet changes
// the lower right outline. Ranges are half-open.
function silhouette(wet) {
  const rows=[[],[8,11],[7,12],[4,13],[3,13],[2,14],[2,15],[1,15],[1,15],
    [1,wet?13:14],[2,13],[3,wet?14:12],[3,wet?14:10],wet?[2,7,10,13]:[2,7],[2,4],[]]
  return (u,v)=>{
    const [a,b,c,d]=rows[v]??[]
    return u>=a && u<b || u>=c && u<d
  }
}

// One quad covers the exposed part of each solid run, including any
// internal pixels between two visible steps. Never bridge a hole.
function contour(solid,emit) {
  for(const vertical of [false,true]) for(const sign of [-1,1]){
    const inside=(line,k)=>vertical?solid(line,k):solid(k,line)
    const side=vertical?(sign>0?'north':'south'):(sign>0?'down':'up')
    for(let line=1;line<15;line++){
      let first=-1,last
      for(let k=1;k<=15;k++){
        if(!inside(line,k)){
          if(first>=0) emit(side,sign>0?line+1:line,first,last+1)
          first=-1
        } else if(!inside(line+sign,k)){
          if(first<0) first=k
          last=k
        }
      }
    }
  }
}

const unit=10/16, top=12+unit, back=8.75+8*unit, pitch=3
for(const stage of ['wet','dry']){
  encode('block/rack_'+stage+'_edge',edgeColors[stage],edgeRows[stage].map(row=>(row+'.').repeat(4).padEnd(16,'.')))
  const solid=silhouette(stage==='wet')
  for(let n=1;n<=4;n++){
    const width=pitch*n-1, left=8-width*unit/2, right=16-left
    for(let i=0;i<n;i++){
      const x=left+pitch*i*unit
      pieces.push({
        from:[x,top-16*unit,back-16*unit],to:[x+(pitch-1)*unit,top,back],
        faces:{east:{texture:'#'+stage,uv:[0,0,16,16]},west:{texture:'#'+stage,uv:[16,0,0,16]}}
      })
    }
    contour(solid,(side,line,a,b)=>{
      const vertical=side==='north'||side==='south'
      const from=[left,top-unit*(vertical?b:line),back-unit*(vertical?line:b)]
      const to=[right,top-unit*(vertical?a:line),back-unit*(vertical?line:a)]
      const uv=side==='north'?[width,a,0,b]:side==='up'?[0,b,width,a]:[0,a,width,b]
      pieces.push({from,to,faces:{[side]:{texture:'#'+stage+'Edge',uv}}})
    })
    const name='drying_rack_'+stage+n
    model(name)
    hanging.push(...around(name,{tufts:String(n),progress:stage==='dry'?'6':range(0,5)}))
  }
}
state('drying_rack',{multipart:hanging})
item('drying_rack')
