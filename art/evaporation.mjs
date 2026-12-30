// Run node art/evaporation.mjs. One sprite pixel is a sixteenth of a block.
import { writeFileSync } from 'node:fs'
import { encode } from './pixels.mjs'
import { axes, pixels } from './texels.mjs'

const root = new URL('../src/main/resources/assets/alkimicraft/', import.meta.url)
const block = id=>'alkimicraft:block/'+id
function save(id,data) {
  const text = typeof data==='string' ? data : JSON.stringify(data,null,2)
  writeFileSync(new URL(id+'.json',root),text+'\n')
}
function paint(id,palette,grid) {
  const rows=grid.trim().split(/\s+/)
  if (rows.length!==16 || rows.some(row=>row.length!==16)) throw Error('Bad swatch '+id)
  encode(id,palette,rows)
}

// Large broken crystals. Cream cleavage planes distinguish the potash from
// the fine, cool grey soda ash used by the same workshop.
const salt='463f3b 655c51 82796b 9a907f b5aa94 ccc1a7 dbd0bb e6dec9 f2ebd9 fffbe8'
paint('item/potash',salt,`
................
................
..........65....
.........575....
.....5774.......
....599873.753..
....38776358742.
..6437664387651.
.5985255445352..
.477449985338742
.254258876448631
..1234665323542.
....1324322120..
..42..1001......
..21............
................`)
save('models/item/potash',{parent:'minecraft:item/generated',textures:{layer0:'alkimicraft:item/potash'}})

// The matte unglazed foot is the colour of the kiln. The inside has a
// thin, pale green ash glaze, darkest where it gathers below the rolled lip.
const ceramic='3b2b28 51332a 714534 945b42 b77250 ce9265 dda973 e4c491 f0d8ad f7e5c2 '+
  '324749 435c5d 56706c 67877d 84a08d 9ab3a1 b9cbb0 dbe0c0'
paint('block/dish_clay',ceramic,`
8hgggef778hhfggf
cddcbbcdddccbcbd
7888798987878897
6677776776766776
4555655554555654
2334434333434342
2221223232122221
1210111211011110
ffggfgffgghggfff
cddeefeededddcdc
ccdcddcddedddcdc
bbccbbcccbccccbc
feefeffghggfggef
dedeeeeeefeedddd
ccddcdeddedddccc
aabbccbcbccbbaab`)
paint('block/dish_glaze',ceramic,`
................
................
................
....bbbbbbbb....
...bccddccdbb...
...cdffeedccb...
...cggeeeeccb...
...cfeeeeedcb...
...dfeeeeeddb...
...cdeedfeddc...
...cddeeeeedc...
...bccdddeddc...
....bbccccbc....
................
................
................`)
paint('block/dish_ash','292429 353135 403b3c 515050 635f5e 75716b 89877e 9b9b90 bdb8a9 cfcaba',`
2131224532366264
7544864632432435
2543636645442322
1434345356563443
2332367643535132
5323487651246433
2344654423744145
2335558756684234
2313576754455731
3444165356735432
5335674465476432
4357745665353413
1445442164255334
3436533473533113
2324642216454312
3232234131422434`)
// The glaze shows through the gaps in the meniscus and reflected streaks.
paint('block/dish_liquor','576665 647674 758789 889897 99a9a7 a7b7b4 b4bfb6 c4cdbe dce2ce f7f5de',`
................
................
................
....43443334....
...3677555543...
...49.8556543...
...3846555543...
...4735556554...
...4455555454...
...4556554453...
...3444555.83...
...3343455433...
....32333333....
................
................
................`)
paint('block/dish_crystals',salt,`
8864877769588755
7743676657577654
5546554446566544
6786744358355323
5736653456543254
3455788546674556
3656777465645787
2567655288754766
3776533567644555
5345646555476654
8763457753566523
6743266537454456
5345343243332443
4354687756864577
5544775657743466
4534544444554354`)

let elements=[]
function piece(from,to,skin,rotation) {
  const el = {from,to,...(rotation && {rotation}),faces:{}}
  for (const side of Object.keys(axes)) {
    const face=skin[side]??skin.all
    if (face) el.faces[side]=pixels(el,side,...face)
  }
  elements.push(el)
}
function model(id,extra={}) {
  const textures={particle:'#clay',clay:block('dish_clay'),...extra}
  save('models/block/'+id,[
    '{','  "parent":"minecraft:block/block",','  "textures":'+JSON.stringify(textures)+',',
    '  "elements":[',elements.map(el=>'    '+JSON.stringify(el)).join(',\n'),'  ]','}'
  ].join('\n'))
  elements=[]
}

// Side walls and four mitred pieces surround an open interior. Each corner
// sits a fraction higher than the flat section, like a pinch-formed lip.
function band(radius,halfSide,y,top,gauge,outside,inside,edge) {
  for (const s of [-1,1]) {
    const lo=s<0 ? 8-radius : 8+radius-gauge, hi=lo+gauge
    const a=8-halfSide,b=8+halfSide
    const foot=['clay',2,6],finish=['clay',2,edge]
    const glaze=['clay',1,inside],body=['clay',s===1?1:6,outside]
    piece([a,y,lo],[b,top,hi],{
      north:s<0?body:glaze,south:s<0?glaze:body,up:finish,down:foot})
    piece([lo,y,a],[hi,top,b],{
      west:s<0?body:glaze,east:s<0?glaze:body,up:['clay',4,edge,90],down:['clay',4,6,90]})
    for (const t of [-1,1]) {
      const x=8+t*(radius+halfSide)/2,z=8+s*(radius+halfSide)/2
      const d=+((radius-halfSide)/Math.SQRT2).toFixed(5)
      piece([x-d,y+.035,Math.min(z,z-s*gauge)],[x+d,top+.035,Math.max(z,z-s*gauge)],
        {north:s<0?body:glaze,south:s<0?glaze:body,up:['clay',8,edge],down:foot},
        {axis:'y',angle:s*t*45,origin:[x,y,z]})
    }
  }
}
piece([4,0,4],[12,.48,12],{all:['clay',2,6],down:['clay',3,3],up:['clay',3,2]})
piece([3,.48,3],[13,1,13],{up:['well',3,3],down:['well',3,3]})
band(5.22,3,.44,1.28,.83,5,11,11)
band(5.65,3.3,1.28,3.17,.73,2,9,8)
band(6,3.45,3.17,3.965,.96,1,10,0)
model('evaporating_dish',{well:block('dish_glaze')})
save('models/item/evaporating_dish',{parent:block('evaporating_dish'),
  display:{gui:{rotation:[36,213,0],translation:[0,3.5,0],scale:[.91,.91,.91]}}})

const layers=[{apply:{model:block('evaporating_dish')}}]
for (const [index,fill] of ['ash','liquor','crystals'].entries()) {
  const id='dish_'+fill
  const height=[1.76,2.82,1.52][index]
  // Tuck the bed just under the four mitred corners of the bowl.
  for(const [x,z,w,d] of [[3,4,10,8],[4,3,8,1],[4,12,8,1]]) {
    piece([x,1,z],[x+w,height,z+d],{up:['fill',x,z]})
  }
  if(index===0) {
    piece([4.5,height,5],[11.6,2.22,10.5],{all:['fill',4,4]})
    piece([6,2.22,6.12],[9.8,2.84,9.12],{all:['fill',3,6],down:false})
    piece([9.7,2.22,8.15],[10.95,2.66,9.5],{all:['fill',8,4],down:false})
  }
  if(index===2) {
    for (const [x,z,h,w,d,angle] of [
      [5.45,7,1.22,1.72,1.48,-22.5],[7.2,5.68,.84,1.65,1.45,0],
      [7.55,7.96,1.97,2.12,1.68,22.5],[5.7,9.72,.68,1.2,1.4,0],
      [9.9,6.75,1.14,1.5,1.35,45],[10.22,9.4,1.45,1.45,1.74,-22.5],
      [8.5,10.87,.61,1.14,1.31,-22.5]
    ]) {
      piece([x-w/2,height,z-d/2],[x+w/2,height+h,z+d/2],
        {all:['fill',6,1],up:['fill',8,0],down:false},
        angle===0 ? null : {axis:'y',angle,origin:[x,height,z]})
    }
  }
  model(id,{fill:block(id)})
  layers.push({when:{stage:String(index+1)},apply:{model:block(id)}})
}
save('blockstates/evaporating_dish',{multipart:layers})
