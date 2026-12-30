// node art/retort.mjs. The receiving end points north (-Z); all coordinates
// and UVs below are in sixteenths of a block.
import { writeFileSync } from 'node:fs'
import { encode } from './pixels.mjs'
import { axes, pixels } from './texels.mjs'
import { flaskBody, flaskFill } from './flask-body.mjs'

const assets = new URL('../src/main/resources/assets/alkimicraft/', import.meta.url)
const block = id => 'alkimicraft:block/' + id
function save(path, data) {
  const {elements, ...rest} = data
  const rows = Object.entries(rest).map(([k,v]) => '  "' + k + '": ' + JSON.stringify(v))
  if (elements) rows.push('  "elements": [\n    ' + elements.map(el => JSON.stringify(el)).join(',\n    ') + '\n  ]')
  writeFileSync(new URL(path + '.json', assets), '{\n' + rows.join(',\n') + '\n}\n')
}
function sprite(id, palette, text) {
  const rows = text.trim().split(/\s+/)
  if (rows.length !== 16) throw Error(id)
  encode('block/' + id, palette, rows)
}

// The first strips shade the wall, ridge, and shadow under the hollow beak.
// Warm pinpoints run along the bend, with a deeper moss tint in thick glass.
const olive = '29372c 415441 597459 77926d a2b586 c3cb99 e0dbac f6ebc8'
sprite('retort',olive+' adc28550 cad38a75 92ab689c 6a824cb8 e6dfa8c4 c5bd76ae',`
5925c3a214a26142
4a24c29213a24.13
483793b114a33321
5825c3b214b24421
6a24d38226b36543
592493a215b34332
492483a214a23211
482583a213a23112
382593b224b25432
4a2643a214b24322
5a2593a113b23211
492493a224b23322
4a25c3b215a35543
482493a114a24433
482483b213b23211
492493b213a21221`)
sprite('retort_water', '342d21 4d4129 625237 776746 8a7a54 a29369 b9ab7b cbc490 e7dca6',`
6656545656556556
5666776665555655
4556766556665655
5666555665567655
5655555656776556
4566555565456545
5556665555555645
5454556565544665
5666556556655565
4545554454445555
4444344454554444
3444344334344444
3433433334334334
2333323322333233
2233223322322323
2212122221221221`)
sprite('retort_boiling', '392f21 54462e 695b3d 81734f 948b63 aaa279 c5c398 dcd9b1 f4eac5 fff6d9',`
6676655677665666
6776665666766656
6677665566666666
6666566655665556
6556667676657666
5556766766767766
6666655666666666
6666666665566665
5666556665666656
4534445344534334
3334334343343343
3333333323332333
2122222123212221
1212122212122122
1110111121110111
8778897778878797`)

const parts = []
function box(from,to,tile,rotation) {
  const el = {from,to,...(rotation && {rotation}),faces:{}}
  for (const [side,[u,v]] of Object.entries(axes)) {
    if (from[u] === to[u] || from[v] === to[v]) continue
    const spec = typeof tile === 'function' ? tile(side,u,v) : tile
    if (spec) el.faces[side] = pixels(el,side,...spec)
  }
  parts.push(el)
}
function model(name, textures) {
  save('models/block/'+name,{parent:'minecraft:block/block',ambientocclusion:false,
    textures:{particle:'#glass',glass:block('retort'),...textures},elements:parts})
  parts.length = 0
}

const turn = (axis, angle, origin) => ({axis, angle, origin})
const cx=8, cz=10.5
flaskBody(parts,[cx,4.5,cz],9)

// A low, thick throat flows into a drawn neck. Each piece overlaps the
// next on the outside of the bend. Leave the bore open at the joins.
box([6.1,9,8.6],[9.9,9.55,12.4],(s,u,v)=>
  s==='down'?null:v===1?['glass',12,5.15]:['glass',12,.1])
box([6.4,9.55,8.9],[9.6,11.48,12.1],(s,u,v)=>v===1?['glass',.04,3.1]:null)
function neck(y,z,len,angle,width,row) {
  const r=width/2
  box([8-r,y-r,z-len/2],[8+r,y+r,z+len/2],(s,u,v)=>{
    if (s==='north'||s==='south') return
    if (v===2) return ['glass',(s==='up'?4.5:7.5)-r,row]
    return ['glass',1.5-r,row,90]
  },turn('x',angle,[8,y,z]))
}
neck(11.83,9.42,4.48,45,2.96,1)
neck(13.48,7.31,2.36,22.5,2.76,4)
neck(13.8,5.85,2.03,0,2.58,0)
neck(13.32,4.04,3.06,-22.5,2.28,6)
neck(10.92,.96,5.92,-45,1.96,2)
neck(7.38,-2.58,4.48,-45,1.7,9)
neck(4.59,-5.37,3.62,-45,1.43,5)
// Fire-rounded end. The axis still terminates over the receiving flask.
box([7.15,2.45,-6.96],[8.85,4.15,-6.24],(s,u,v)=>
  s==='north'?['glass',12.65,.65]:s==='south'?null:['glass',9,2],
  turn('x',-45,[8,3.3,-6.6]))
model('retort',{planes:block('flask_planes')})
const pose=(rotation,translation,s)=>({rotation,translation,scale:[s,s,s]})
const held=pose([6,69,0],[0,1,.1],.63)
const third=pose([61,76,0],[0,2,2],.57)
save('models/item/retort',{parent:block('retort'),display:{
  gui:pose([11,80,0],[1.8,.45,0],.71),
  ground:pose([0,73,0],[.8,3.4,0],.43),fixed:pose([0,90,0],[1.25,.1,0],.72),
  firstperson_righthand:held,firstperson_lefthand:held,thirdperson_righthand:third,thirdperson_lefthand:third
}})

// The liquid follows the four long, flat walls of the flask.
for (const boiling of [false,true]) {
  const id = boiling ? 'retort_boiling' : 'retort_water'
  flaskFill(parts,cx,cz,.85,boiling?3.18:4.95,3.85,.83)
  if (boiling) {
    for (const [x,y,z,b] of [[6.15,4.02,9,.9],[9,4,12,.76],[10.6,4.1,9,.63],[6.5,5,11.5,.54],
        [8.4,5.6,9.7,.65],[8,7.5,11,.45],[8.1,11.1,9.6,.55]]) {
      box([x,y,z],[x+b,y+b,z+b],()=>['liquid',1,15])
    }
  }
  model(id,{liquid:block(id)})
}
const multipart=[]
for (const [i,facing] of ['north','east','south','west'].entries()) {
  for (const [n,id] of ['retort','retort_water','retort_boiling'].entries()) {
    multipart.push({when:{facing,...(n&&{stage:String(n)})},apply:{model:block(id),...(i&&{y:i*90})}})
  }
}
save('blockstates/retort',{multipart})
