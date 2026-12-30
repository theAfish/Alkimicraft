// Run with node art/sieving.mjs. Every texture pixel spans one sixteenth of a block.
import { writeFileSync } from 'node:fs'
import { encode } from './pixels.mjs'
import { axes, pixels } from './texels.mjs'
import { branchwood, cord, flax, loam } from './workshop-palette.mjs'

const root = new URL('../src/main/resources/assets/alkimicraft/', import.meta.url)
function save(name, data) {
  const text = typeof data === 'string' ? data : JSON.stringify(data, null, 2)
  writeFileSync(new URL(name + '.json', root), text + '\n')
}
const block = id => 'alkimicraft:block/' + id
const rows = s => s.trim().split(/\s+/)
// A dark knot gives way to the same loose, dusty fibre that lines the net.
encode('entity/winnower_fiber',cord+' '+flax,rows(`
0121210121210121
1232321232321232
2223122223122223
2131212131212131
1243311243311243
5353535353535353
3535333535353535
5545655545655545
5356535356535356
5356555356555356
5666565666565666
6567656567656567
5766565766565766
6576766576766576
7667777667777667
6767676767676767`))
function icon(id,palette,data) {
  encode('item/' + id,palette,rows(data))
  save('models/item/' + id,{parent:'minecraft:item/generated', textures:{layer0:'alkimicraft:item/'+id}})
}

// Fine highlights break up the soot. Embedded chips use the worn wood tones.
icon('ash','232226 302f33 3b393e 4d4b4f 666368 858083 a6a19c 746252 8c7761', `
................
................
..........4.....
.....3..........
........56......
...5...6534.....
......544534.2..
....145475331...
...25632734451..
..143345338322..
..1344324323311.
.34321232321222.
.01223212123210.
...1101212100...
.....00000......
................`)
icon('fine_earth','302a29 493c35 55473e 635245 806d58 93816c a99a81 c3b89f', `
................
................
................
................
...........4....
......665.......
.....654353..5..
....76453454....
...5654433443...
..453334434562..
.35542432344322.
.13233323223221.
..012222122111..
....01111000....
................
................`)

for (const [id,spacing] of [['coarse',4],['fine',2]]) {
  encode('block/sieve_'+id, branchwood, Array.from({length:16},(_,z)=>
    Array.from({length:16},(_,x)=>{
      const a=(x-2)%spacing===0, b=(z-2)%spacing===0
      if (!a && !b) return '.'
      return String((a&&b?5:a?4:3)+((x*3+z*5)%7<2?1:0))
    }).join('')))
}
// Split grain follows each rail. The small ties at the corners and the wind
// opening share the same worn sapwood highlights as the camp's drying racks.
encode('block/sieve_rim',branchwood, rows(`
4455433444543344
3332234323333223
2322332232223332
4543344454334443
4544554433455544
3233332234333323
3246533245433443
2435544345545444
3324353433443343
4556544333545545
3332344333433233
2343322232223322
3344543323434433
2223323222322322
3233343443323232
2221111222122112`))

const palette=[cord,flax,loam].join(' ')
const batt=rows(`
..3...2...3.....
32.3.251.352.323
21..256655623.21
10.2566756566201
..356756566655..
..565556667564..
..456665655654..
2356645656565412
1155465666755511
..456676556655..
..565665665654..
..465655675655..
3255466565555423
21.4555454455.21
10..4...5...4.01
...1.2.3.2.1.2..`)
// Earth catches in uneven pockets of the batting, with a few loose fibres still showing.
const earth=rows(`
998989a988998999
9ababcba9ababaa9
9abaabaabbcbbab9
9ba9abccbaababc9
9baababaabaaba99
9a9abbbcbbabbab9
9baa99abba9bbaa9
9ababcbbabbcaba9
9abbba9aaabbbab9
9aacbaabaabaabb9
9abcaab9abbbaab9
9bababbcbbabaab9
99aabbba9ababba9
9999ab9aab9aa999
9988999988889988
8988988988999988`)
const ridge=[0,0,-1,0,.6,1,.6,.1,-.5,.5,1,0,.6,-.6,0,0]
const nets={}
for(let n=0;n<=4;n++){
  const id='lined_net_'+n
  const grid=batt.map((row,z)=>[...row].map((c,x)=>{
    if(c<'4' || !n || z+ridge[x]+((x+z*3)%4-2)*.32 < 14-3*n) return c
    return earth[z][x]
  }).join(''))
  encode('block/'+id,palette,grid)
  save('models/block/'+id,{parent:block('dust_net'),textures:{mesh:block(id)}})
  for (const axis of ['x','z']) for (const lined of [false,true]) {
    nets['axis='+axis+',dust='+n+',lined='+lined]={
      model:block(lined?id:'dust_net'+(n?'_'+n:'')),...(axis==='x'?{y:90}:{})}
  }
}
save('blockstates/dust_net',{variants:nets})

// The ash bed has the same cool charcoal shadows as the terrain and a few grain highlights.
encode('block/sieve_ash','272629 333235 424042 535153 696568 858083 635245 93816c',rows(`
1212321232123212
2103211122321223
1322123223162312
2122152123221212
1032321210212321
2312212613235212
2123021324232213
3231212122132321
2122512213210212
1223121232212323
2321230212327121
0123215310321223
2632112212123212
2213012132321123
3122321216232321
1212123112321213`))
// Loose fines on the lower mesh have the same muted earth colours as the catch.
const grains=rows(`
4542323544535345
3421144323435744
4242032356453345
6454337543420123
4335544324231234
5423421433542443
1234330224343554
3346433454533432
4754345743544435
3445322324643521
2334331453324324
5445233544312435
4654346232323544
3124544435343423
4235432354535434
3544235454343534`)
encode('block/sieve_fines',loam,grains)
const textures={wood:block('branchwood'),rim:block('sieve_rim'),bottom:block('rack_sticks'),
  fine:block('sieve_fine'),coarse:block('sieve_coarse'),ash:block('sieve_ash'),
  fines:block('sieve_fines'),rock:block('quarried_stone')}
let elements=[]
function box(from,to,skin,rotation) {
  const el={from,to,...(rotation&&{rotation}),faces:{}}
  for(const [side,[u,v]] of Object.entries(axes)) {
    if(from[u]===to[u]||from[v]===to[v]) continue
    const config=typeof skin==='function'?skin(side,u,v):skin
    if(!config) continue
    el.faces[side]=pixels(el,side,...config)
  }
  elements.push(el)
}
function make(id) {
  const used={particle:'#wood',wood:textures.wood}
  for(const e of elements) for(const f of Object.values(e.faces)){
    const k=f.texture.slice(1)
    used[k]=textures[k]
  }
  save('models/block/'+id, ['{','  "parent": "minecraft:block/block",',
    '  "textures": '+JSON.stringify(used)+',','  "elements": [',
    elements.map(el=>'    '+JSON.stringify(el)).join(',\n'),'  ]','}'].join('\n'))
  elements=[]
}
function rail(axis,from,to,v=0) {
  box(from,to,(_,u,w)=>axis!==u&&axis!==w?['wood',8,0]:['rim',0,v,w===axis?90:0])
}
function post(x,z,h,start) {
  box([x,start,z],[x+2,h,z+2],(_,u,v)=>v===1?['wood',0,0]:['wood',8,1])
}
function ring(y,h,v,outer=1,thick=2) {
  const edge=16-outer
  for(const z of [outer,edge-thick]) rail(0,[outer,y,z],[edge,y+h,z+thick],v)
  for(const x of [outer,edge-thick]) rail(2,[x,y,outer+thick],[x+thick,y+h,edge-thick],v)
}

// The trays have different mesh apertures. The handles, ties and visible gap show the two levels.
function sieve() {
  ring(0,2,2)
  ring(5,3,0)
  for(const x of [1,13]) for(const z of [1,13]) post(x,z,5,2)
  for(const x of [0,15]) {
    rail(2,[x,5,5],[x+1,7,11],4)
    for(const z of [3.25,10.75]) box([x?12.9:.9,4.85,z],[x?15.1:3.1,8.1,z+2],['rim',3,8])
  }
  box([3,1,3],[13,1,13],['fine',3,3])
  box([3,5.5,3],[13,5.5,13],['coarse',3,3])
}
sieve()
make('sieve')
save('models/item/sieve',{parent:block('sieve'),display:{gui:{rotation:[42,215,0],translation:[0,2,0],scale:[.76,.76,.76]}}})
const stages=['sieve','sieve_loaded','sieve_coarse','sieve_ready','sieve_winnowed']
const partial=[]
for(let k=0;k<3;k++){
  const r=2+k
  box([8-r,5.55,8-r],[8+r,6.05+k*.15,8+r],['ash',2,1])
  box([9-r,6.05+k*.15,9-r],[7+r,6.3+k*.26,7+r],['ash',4,4])
  const id='sieve_load_'+(k+1)
  make(id)
  // The same three heaps shrink in reverse order during a held sift.
  const levels = Array.from({length:5},(_,i)=>1+k*5+i)
  partial.push({when:{stage:[...levels,22-k].join('|')},apply:{model:block(id)}})
}
// Ash below the top mesh distinguishes an interrupted sift from a tray still being filled.
box([3,1.05,3],[13,2.2,13],['ash',2,3])
make('sieve_lower_ash')
partial.push({when:{stage:'20|21|22|17'},apply:{model:block('sieve_lower_ash')}})
for(let n=1;n<stages.length;n++){
  if(n===1) {
    box([3,5.55,3],[13,6.6,13],['ash',1,1])
    // The full heap and the retained stone must clear the rim at standing eye level.
    box([4,6.6,4],[12,8.25,12],['ash',3,4])
    box([5,8.25,5],[11,9.1,11],['ash',6,6])
    box([6,9.1,6],[9,9.55,9],['ash',3,3])
  } else if(n===2){
    // Reveal the stone only when it can actually be picked up.
    box([4,2.2,4],[12,2.85,12],['ash',4,5])
    box([5,5.55,6],[8,6.15,9],['ash',4,3])
    box([8,5.55,8],[10,5.95,10],['ash',7,5])
  } else {
    if(n===3){
      box([3,1.05,3],[13,1.6,13],['fines',2,3])
      box([4,1.6,4],[9,2.5,9],['fines',4,5])
      box([8,1.6,9],[12,2.22,12],['fines',1,4])
    }
    box([5,5.55,6],[8,8.25,9],['rock',4,3])
    box([5.5,8.25,6.45],[7.55,8.95,8.55],['rock',3,11])
  }
  make(stages[n])
}
save('blockstates/sieve',{multipart:[{apply:{model:block('sieve')}},...partial,
  ...stages.slice(1).map((model,i)=>({when:{stage:String(i+16)},apply:{model:block(model)}}))]})

// The open Z faces are the wind channel. Two sloping side boards funnel falling grains to the tray.
box([2,0,2],[14,1,14],['bottom',2,2])
ring(1,2,2)
for(const x of [1,13]) for(const z of [1,13]) {
  post(x,z,13,3)
  for(const y of [3.2,11]) box([x-.14,y,z-.14],[x+2.14,y+1.6,z+2.14],['rim',4,8])
}
for(const x of [1,13]){
  rail(2,[x,3.4,3],[x+2,5.4,13],4)
  rail(2,[x,9.6,3],[x+2,11.6,13],4)
  box([x+.5,7,1.9],[x+1.5,8,14.1],['wood',1,1],{origin:[8,7.5,8],axis:'x',angle:-22.5})
  box([x+.4,7,1.9],[x+1.6,8,14.1],['wood',1,1],{origin:[8,7.5,8],axis:'x',angle:22.5})
}
ring(13,3,0,0,2)
for(const side of [-1,1]){
  const x=8+side*3.1
  box([x-3,12,3],[x+3,13,13],['bottom',2,3],{origin:[x,12.5,8],axis:'z',angle:side*22.5})
}
for(const z of [0,14]) {
  box([6.1,12.8,z-.11],[9.9,15.85,z+2.11],['rim',2,6])
  box([5,1.25,z+.66],[11,2.75,z+1.34],['rim',3,8])
}
make('winnower')
save('blockstates/winnower',{variants:{'axis=z':{model:block('winnower')},'axis=x':{model:block('winnower'),y:90}}})
save('models/item/winnower',{parent:block('winnower')})
