// Run with node art/glass-items.mjs. Model coordinates are in sixteenths of a block.
import { writeFileSync } from 'node:fs'
import { encode } from './pixels.mjs'
import { axes, pixels } from './texels.mjs'
import { facets, flaskBody, flaskFill } from './flask-body.mjs'

const assets = new URL('../src/main/resources/assets/alkimicraft/', import.meta.url)
const item = id => 'alkimicraft:item/' + id
const block = id => 'alkimicraft:block/' + id
function save(path, model) {
  // Leave each cuboid on its own line, as in the other workshop models.
  const {elements, ...fields} = model
  const lines = Object.entries(fields).map(([k,v]) => '  "' + k + '": ' + JSON.stringify(v))
  if (elements) lines.push('  "elements": [\n    ' + elements.map(el => JSON.stringify(el)).join(',\n    ') + '\n  ]')
  writeFileSync(new URL(path + '.json', assets), '{\n' + lines.join(',\n') + '\n}\n')
}
function texture(id, palette, grid) {
  const rows = grid.trim().split(/\s+/)
  if (rows.length !== 16 || rows.some(r => r.length !== 16)) throw Error('Bad sprite: ' + id)
  encode(id, palette, rows)
}
function icon(id, palette, grid, overrides) {
  texture('item/' + id, palette, grid)
  save('models/item/' + id, {parent:'minecraft:item/generated', textures:{layer0:item(id)},
    ...(overrides && {overrides})})
}

// Succulent, jointed shoots retain the ripe plant's coral highlights and olive stem.
icon('glasswort_sprig','482d29 57492c 384f30 76974b b0cf69 742f36 91343c d54b46 ff9564 ffc280', `
................
..........55....
.....55..596....
....586..5875...
....5775.565..5.
....566.5875.585
..55.575565.5875
.587.565475.565.
.5775033243575..
..565.3435445...
...587043215....
....561421......
.....0431.......
....0430........
....000.........
................`)
icon('soda_ash','454348 5f6063 75797a 8c9390 a6aca7 c6c8b9 d9dbc9 eeeedb faf8e1', `
................
................
................
..........5.....
.....6..44......
.......5764..4..
....4.678644....
.....5675443....
...3575565632...
..577456343544..
.35656544544432.
.34454424342521.
..212333323211..
....00211100....
.......000......
................`)
icon('glass_batch','45322b 6c5241 8f6946 b28556 d0a672 e1c18d f0d9a4 f7eac1 827f77 bbbeb1 e9e9d2 fcfae6', `
................
................
.......5........
...a.....9a.....
......75..9.....
.....66a543..4..
....57b96435....
..a.6986455443..
...5597549a8432.
..6564434a98321.
.75343986543382.
.45339a83423891.
.3343932423321..
..12232a32111...
.....11100......
................`)
const billet = `
................
................
................
.........011....
.......0277611..
.....0257654751.
...025764445641.
..1577544553221.
.17665445322221.
.1565553222211..
.13453233211....
.033222211......
..023211........
...001..........
................
................`
icon('hot_iron','48272a 742d2c a34029 c75827 f0822d feb042 ffdb5b fff39b',billet,
  [{predicate:{'alkimicraft:cooled':1},model:item('hot_iron_cooled')}])
icon('hot_iron_cooled','262329 3c383d 4e4949 665d59 8d8174 ab9a84 c0a68b dbbea0',billet)

function box(parts, from, to, skin, rotation) {
  const el = {from, to, faces:{}}
  for (const [dir,[u,v]] of Object.entries(axes)) {
    const tile = skin(dir,u,v)
    if (tile) el.faces[dir] = pixels(el, dir, ...tile)
  }
  if (rotation) el.rotation = rotation
  parts.push(el)
}
const pose = (rotation, translation, size) => ({rotation,translation,scale:[size,size,size]})

// The wet, raw pipe and the two working pipes use the same atlas layout.
// Left: four shaft faces, right: paired collars, mouthpiece, socket and dry cord.
const pipeSkin = `
2132214143223443
3142313223324323
4253424353445454
5343534252353423
4233433221122211
4334334234654354
5343534256545565
5344534245456454
4343423233543544
4343423278979798
534353429a89aa99
4343433289789878
3242323289798797
423232429a9a9a99
3242323288978978
2131213277867786`
const binding = '674832 8b6844 b18c60 d5b98a'
texture('item/clay_blowpipe','412622 62352a 854733 a66041 c68054 d4905d e8b781 ' + binding,pipeSkin)
texture('item/iron_blowpipe','24242b 363339 47434a 645e5e 817c77 a29f94 cac5ae ' + binding,pipeSkin)
texture('item/unfired_blowpipe','49352b 594439 71574a 8c7262 a38c79 bba895 cdc0a6 ' + binding,pipeSkin)
// Tube ends. The damp blank still has a straw core. Fired mouths are dark inside.
texture('item/blowpipe_ends','211b1d 593226 90533a c38154 39393c 646268 a09d93 9c6d45 d6a565 e4c187',`
3336669999666422
3026059079346422
2225558888555422
3326657675455422
3016048074455422
2215548873445422
3316649983555422
3016048073445422
2215547773445422
2215448873445422
3316648893455422
2215447873445422
3316649883445422
2215448883445422
2215447773445422
3316648983445422`)

// The parison cools at the surface first. The hot centre stays straw-coloured
// through the first expansion; after a full cooldown the same gather is olive.
const parison = `
2332110024321011
3444321134432210
4455532144654321
4566643254565432
5677654345676532
5766664345566542
5666543245665432
3444322134454312
4322233443322223
4344333554443533
4455555565555543
4556667667665543
3467776777665543
3455666556554432
2344454454444321
1122333233233211`
texture('item/blowpipe_gather','94311d b4451c d65c1a ea7720 ff9825 ffbd38 ffdd59 fff1a2',parison)
texture('item/blown_bottle','94311d b4451c d65c1a ea7720 ff9825 ffbd38 ffdd59 fff1a2',parison)
texture('item/blowpipe_cold','2e3e3e 3f5151 495f5a 53716c 69867a 839e8e a2b9a7 c5d6bb',parison)

function pipe(kind, phase) {
  const id = kind + '_blowpipe'
  const blank = kind === 'unfired', iron = kind === 'iron'
  const parts = []
  const textures = {particle:'#tube', tube:item(id), mouth:item('blowpipe_ends')}
  const faces = {south:0,east:1,north:2,west:3}
  function band(y,h,d,u,v,cap) {
    box(parts,[8-d/2,y,8-d/2],[8+d/2,y+h,8+d/2],(dir,x,z) => {
      if (z===1) return ['tube',u+(d>2?faces[dir]:faces[dir]*2),v]
      if (cap===dir) return ['mouth',blank?6:iron?3:0,0]
      return d>2 ? ['tube',u,v] : null
    })
  }
  band(-1,1,3,8,2,'down')
  band(0,2,2,0,13)
  if (blank) band(2,5,2,0,8)
  else {
    band(2,1,3,8,13)
    band(3,3,2.5,8,9)
    band(6,1,3,8,13)
  }
  band(7,7,2,0,1)
  band(14,1.5,3,8,0,'up')
  if (blank) {
    // The forming reed is visible until the first firing.
    for(const y of [-2.2,15.5]) {
      box(parts,[7.32,y,7.32],[8.68,y+1.2,8.68],() => ['mouth',6.1,10.2])
    }
  }
  if (phase) {
    textures.glass = item(phase===4?'blowpipe_cold':'blowpipe_gather')
    // A narrow neck opens into the blown bulb. The gather contracts again
    // when cold. The four bevels catch the furnace light at a different angle.
    const neck = phase===3 ? (iron?2.4:1.8) : 0
    const radius = phase===3 ? (iron?3:2.4) : phase===2 ? 2.65 : 1.8
    if (neck) box(parts,[7,15.5,7],[9,15.5+neck,9],()=>['glass',2,1])
    if (phase===3) {
      textures.blank=item('blown_bottle')
      flaskBody(parts,[8,15.5+neck+radius,8],2*radius,{skin:'blank',solid:true})
    }
    else bulb(parts,'glass',15.5+neck,radius,2*radius,radius*1.6)
  }
  const hand = pose([-45,0,16],[0,0,0],.78)
  const third = pose([-12,0,0],[0,3,1],.82)
  const display = {
    firstperson_righthand:hand, firstperson_lefthand:hand,
    thirdperson_righthand:third, thirdperson_lefthand:third,
    gui:phase ? pose([6,-14,-45],[-1.6,-1.6,0],.76) : pose([10,-14,-45],[.3,.3,0],blank ? .88 : .99),
    ground:pose([0,0,-80],[0,2,0],.52),
    fixed:pose([0,0,-45],phase?[-1,-1,0]:[0,0,0],phase ? .7 : .88)
  }
  const model = {parent:'minecraft:block/block', textures, display, elements:parts}
  if (!phase && !blank) {
    model.overrides = [1,2,3,4].map(i =>
      ({predicate:{'alkimicraft:blowing':i/4},model:item(id+'_'+i)}))
  }
  save('models/item/'+id+(phase?'_'+phase:''),model)
}
pipe('unfired',0)
for (const kind of ['iron','clay']) for (let i=0;i<=4;i++) pipe(kind,i)

// Green wood-ash glass. The neck has a dark bore, a rolled rim, and
// cork and flax tiles at the right of the sprite.
const glass = '29372c 415441 597459 77926d a2b586 c3cb99 e0dbac f6ebc8 fff6df'
texture('block/round_flask',glass+' 45271a 724427 a16738 c7904f e6b971 a2bd9196 59785396',`
76547654327654..
5..24..24e6..2..
4..13..14e4..2..
32213221443221..
7e527e426e7643..
5e325e323e6554..
4f214f212f6443..
32423242215432..
57345443dcbcab..
25322321badcba..
2f422411aabbac..
4e534e32abacba..
ba9aab9abccbaa..
dccbdccbaddabc..
aabbbaaabcbaaa..
99999999bcbba9..`)
encode('block/flask_planes',glass+' 93b9931b a5c49832 b5c88b50 ebe3b587 33402dbe 5a7755c4 8f9b6473',facets)
encode('block/flask_planes_hot','8a2f1e a83c20 c84e1d df611f f27122 fc8e2d ffa745 ffc95d fff3b0',
  facets.map(row=>row.replace(/[9abcf]/g,'.').replace(/[de]/g,'3')))

const liquor = `
5666666655555555
5765665546555455
6555655455546565
5456655554545345
5566555454544345
4455554543454354
4444454443453343
4434443433433343
7777676666566666
5455554444434443
4455443433333332
2434333332332332
2332333232222221
2322222221212121
2222222222222111
1111111111111111`
texture('block/dew_flask','173933 225448 327060 469381 70b49b 91c7ad b6dfbf e1f4cd f2ffff fbfff6',liquor)
texture('block/distilled_flask','44666b 578282 72a19c 8fb5b0 aecac0 c9ded1 dce9d6 f2f3dc fbffff ffffff',liquor)
texture('block/glow_flask','6e2c18 8d3d16 aa5519 d98022 f1a130 ffc557 ffdf81 fff0a0 fff5be fffde3',liquor
  .replace('54555544','54557544').replace('44554434','44589834').replace('24343333','24347333'))

// The gather and the first bubble keep a rounded profile.
function bulb(parts,material,bottom,r,height,depth) {
  const q=r*.5, bevel=r-q, d=bevel/Math.SQRT2
  const near=8-depth/2,far=8+depth/2,top=bottom+height
  const mid=[8-q,8+q],low=bottom+bevel,high=top-bevel
  box(parts,[8-r,low,near],[8+r,high,far],(dir,u,v) =>
    v===1 ? [material,u===2?8:0,8] : null)
  for (const s of [-1,1]){
    const y=s===-1?low:high
    box(parts,[mid[0],Math.min(y,y+s*bevel),near],[mid[1],Math.max(y,y+s*bevel),far],(dir,u,v) => {
      if (dir==='south'||dir==='north') return [material,r-q,8+(s<0?high-low:0)]
      if (dir===(s<0?'down':'up')) return [material,0,0]
    })
    for (const x of mid) {
      const sign=x<8?-1:1
      const turn={origin:[x,y,8],axis:'z',angle:-s*sign*45}
      box(parts,[x-d,y-d,near+.012],[x+d,y+d,far-.012],(dir,u,v)=>{
        if (dir===(s<0?'down':'up')) return [material,1,s<0?11:1]
        if (dir==='north'||dir==='south') return [material,1,s<0?10:8]
      },turn)
    }
  }
}

function finishNeck(parts,x,base,size,stoppered) {
  const small=size===5
  const neck=small?1.55:2.35, lip=small?2.65:3.55
  const ring=(w,y,h,u,v,cap)=>box(parts,[x-w/2,base+y,x-w/2],[x+w/2,base+y+h,x+w/2],
    (dir,i,j)=>j===1?['glass',u,v]:cap)
  const h=small?2.27:3, ridge=small ? .29 : .35
  // At the foot of the neck a small ridge catches the kiln light.
  ring(small?2.08:2.89,0,ridge,.2,9.15,['glass',4.4,.4])
  ring(neck,ridge,h-ridge,2-neck/2,4.25)
  ring(lip-.33,h-.31,.31,.4,9.1,['glass',.4,.4])
  ring(lip,h,small ? .73 : .9,2-lip/2,8,['glass',2-lip/2,2-lip/2])
  if (stoppered) {
    // A narrow double turn of flax under the rim; a stub of cork above.
    ring(2.56,1.82,.37,.3,12.3,['glass',8.3,13])
    ring(2.64,2.19,.44,3.1,13.2,['glass',9.3,12])
    ring(2.18,3.9,1.1,10.2,10.35,['glass',9,8.3])
    // Tie the stopper on the broad face of the flask.
    for (const s of [-1,1]) {
      const len=s>0?1.28:1.78
      box(parts,[x+.22,base+2.26-len,x-1.69+s*.04],[x+.63,base+2.26,x-1.42+s*.04],
        ()=>['glass',s>0?4.2:.4,12.2],{axis:'z',angle:22.5*s,origin:[x+.4,base+2.26,x-1.55]})
    }
    box(parts,[x-.02,base+1.84,x-1.85],[x+.84,base+2.6,x-1.28],()=>['glass',4.42,12.62])
  }
}
function flask(id) {
  const full=id!=='round_flask'
  const parts=[]
  const textures={particle:'#glass',glass:block('round_flask'),planes:block('flask_planes')}
  flaskBody(parts,[8,4,8],8)
  finishNeck(parts,8,8,8,full)
  if (full) {
    textures.liquid=block(id)
    flaskFill(parts,8,8,.67,4.02,3.62,.82)
  }
  const hand=pose([5,1,-3],[-.65,2.35,-.65],.68)
  const third=pose([65,0,0],[0,3,2],.73)
  const display={
    gui:pose([15,28,0],[0,full?1.25:1.8,0],1.02),
    ground:pose([0,0,0],[0,4,0],.5),
    fixed:pose([0,180,0],[0,1.5,0],1),
    firstperson_righthand:hand,firstperson_lefthand:hand,
    thirdperson_righthand:third,thirdperson_lefthand:third
  }
  save('models/block/'+id,{parent:'minecraft:block/block',ambientocclusion:false,textures,elements:parts})
  save('models/item/'+id,{parent:block(id),display})
  save('blockstates/'+id,{variants:{'axis=x':{model:block(id)},'axis=z':{model:block(id),y:90}}})
}
for(const id of ['round_flask','dew_flask','glow_flask','distilled_flask']) flask(id)

// Only placed bottles use this geometry. Rotate a single NW bottle about
// the block centre to match the four occupancy bits in SmallBottles.
function smallBottles() {
  const parts=[]
  flaskBody(parts,[4,2.5,4],5)
  finishNeck(parts,4,5,5,false)
  const textures={particle:'#glass',glass:block('round_flask'),planes:block('flask_planes')}
  save('models/block/small_bottles',{parent:'minecraft:block/block',ambientocclusion:false,textures,elements:parts})
  const masks=Array.from({length:15},(_,i)=>i+1)
  const multipart=[1,2,8,4].map((bit,n)=>({
    when:{slots:masks.filter(m=>m&bit).join('|')},
    apply:{model:block('small_bottles'),y:90*n}
  }))
  save('blockstates/small_bottles',{multipart})

  // Return the occupied slots even when the shelf is removed from below.
  const functions=[2,3,4].map(count=>{
    const terms=masks.filter(m=>m.toString(2).split('1').length-1===count).map(m=>({
      condition:'minecraft:block_state_property',block:'alkimicraft:small_bottles',properties:{slots:String(m)}
    }))
    return {function:'minecraft:set_count',count,conditions:[{condition:'minecraft:any_of',terms}]}
  })
  const loot={type:'minecraft:block',pools:[{rolls:1,conditions:[{condition:'minecraft:survives_explosion'}],
    entries:[{type:'minecraft:item',name:'minecraft:glass_bottle',functions}]}]}
  writeFileSync(new URL('../../data/alkimicraft/loot_table/blocks/small_bottles.json',assets),JSON.stringify(loot,null,2)+'\n')
}
smallBottles()
