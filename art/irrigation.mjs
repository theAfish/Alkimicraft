// node art/irrigation.mjs, then node art/check-texels.mjs and node art/check-faces.mjs
import { writeFileSync } from 'node:fs'
import { encode } from './pixels.mjs'
import { axes, pixels } from './texels.mjs'
import { branchwood } from './workshop-palette.mjs'

const root = new URL('../src/main/resources/assets/alkimicraft/', import.meta.url)
const block = id => 'alkimicraft:block/' + id
function save(path, data) {
  const text = typeof data === 'string' ? data : JSON.stringify(data, null, 2)
  writeFileSync(new URL(path + '.json', root), text + '\n')
}
function tile(id, palette, rows) {
  const image = rows.trim().split(/\s+/)
  if (image.length !== 16 || image[0].length !== 16) throw Error('Bad tile ' + id)
  encode('block/' + id, palette, image)
  return image
}
function box(from, to, skin) {
  const part = {from, to, faces:{}}
  for (const [side, [u, v]] of Object.entries(axes)) {
    if (from[u] === to[u] || from[v] === to[v]) continue
    const patch = skin[side] ?? skin.all
    if (patch) part.faces[side] = pixels(part, side, ...patch)
  }
  return part
}
function model(id, textures, parts, display) {
  save('models/block/' + id, ['{', '  "parent": "minecraft:block/block",',
    ...(display ? ['  "display": ' + JSON.stringify(display) + ','] : []),
    '  "textures": ' + JSON.stringify(textures) + ',', '  "elements": [',
    parts.map(el => '    ' + JSON.stringify(el)).join(',\n'), '  ]', '}'].join('\n'))
}
const apply = (id, y = 0) => ({model:block(id), ...(y && {y})})
const channels = ['irrigation_channel', 'stone_channel', 'terracotta_channel']

// One layout for all three cross sections. Rows 0-1 are the lip, 2-8 the outside,
// 9-13 the stained inside, and 14-15 a cut across the base. Worn timber is
// bound at the corners, stone has staggered joints, clay has a rolled rim.
function channelSkin(id, palette, rows) {
  const image = tile(id, palette, rows)
  const strip = image.slice(9, 13)
  const reverse = strip.map(row => [...row].reverse().join(''))
  encode('block/' + id + '_floor', palette, [...strip, ...reverse, ...strip, ...reverse])
}
channelSkin(channels[0], branchwood + ' 836846 a68457 ccab73', `
7655655566555567
6443434444454346
6565554555545565
ba343444433434ab
a94444445544449a
4333333332233334
3233433444333323
4522222223222254
3211222111221123
4433444443344433
3334433333333334
2223333332223333
2232222222333222
1122221222221122
4343334333434443
2322233222322322`)
channelSkin(channels[1], '262329 353339 464348 56535a 666569 767577 888688 9c9891 b3ae9e', `
6776655767776766
5545655546554556
5566666565666565
4434544334554444
3544455435454443
2333344323333332
5466526556545655
4454335544445454
2233223333222223
4433445344445444
3444344443444343
3333334333333433
2333323333323322
2122222322222222
4343334333433443
3232223232332322`)
channelSkin(channels[2], '3b2626 56312b 703c32 8b4b38 a35a40 b96e47 d38a58 e3a76e f1c18a', `
7667776767776776
6555554555554566
6556665555566656
3444344444443443
5576555565556755
4544455555444454
4444443444443444
3333443333343333
2222322222322222
5556555555655555
4445444444444454
4444444445444444
3334344333343433
2333233333323332
4344443444444443
3333333333333333`)

// Use the active resource pack's animated water. Only water faces receive the biome tint.
const water = {particle:'#water', water:'minecraft:block/water_still'}
function waterPart(part) {
  part.shade = false
  for (const face of Object.values(part.faces)) face.tintindex = 0
  return part
}
function surface(x, y, z, width, length) {
  return waterPart(box([x,y,z],[x+width,y,z+length],{up:['water',x,z]}))
}
model('irrigation_pool', water, [surface(4,5,4,8,8)])
model('irrigation_run', water, [surface(4,5,0,8,4)])

// The lip reaches two pixels into the next block. The sheet meets the
// surface below, and samples half the height of a 32-pixel flowing frame.
model('irrigation_fall', {...water,fall:'minecraft:block/water_flow'}, [
  waterPart(box([4,-11,-2],[12,5,0], {
    north:['fall',12,8,0,32], south:['fall',12,8,0,32],
    east:['fall',20,8,0,32], west:['fall',10,8,0,32], up:['water',4,14]
  }))
])

// Each corner stays in place when the end board gives way to an open arm.
// Only the 8-wide floor reaches the centre. The adjacent channel supplies
// the other half of the joint, with no transverse lip crossing the water.
const base = ['wall', 2, 14], outer = ['wall', 4, 2], edge = ['wall', 4, 0]
const core = [box([4,0,4],[12,2,12],{up:['floor',4,4],down:['floor',4,4]})]
for (const x of [2,12]) for (const z of [2,12]) {
  const post = ['wall', x === 2 ? 0 : 14, 2]
  core.push(box([x,0,z],[x+2,7,z+2],{
    up:['wall',0,0], down:base, [x===2?'west':'east']:post, [z===2?'north':'south']:post
  }))
}
const cap = [
  box([4,0,2],[12,7,4],{north:outer,up:edge,down:base}),
  box([4,2,4],[12,7,4],{south:['wall',4,9]})
]
const arm = [box([4,0,0],[12,2,4],{up:['floor',4,0],down:['floor',4,0],north:base})]
for (const x of [2,12]) {
  const innerX = x === 2 ? 4 : 12
  arm.push(box([x,0,0],[x+2,7,2],{
    up:['wall',6,0,90], down:base, north:['wall',0,2], [x===2?'west':'east']:outer
  }), box([innerX,2,0],[innerX,7,4],{[x===2?'east':'west']:['wall',2,9]}))
}
const straight = [box([4,0,0],[12,2,16],{up:['floor',4,0],down:['floor',4,0],north:base,south:base})]
for (const x of [2,12]) {
  const innerX = x === 2 ? 4 : 12
  straight.push(box([x,0,0],[x+2,7,16],{up:['wall',0,0,90],down:['wall',0,14,90],
    [x===2?'west':'east']:['wall',0,2],north:['wall',0,2],south:['wall',14,2]}),
    box([innerX,2,0],[innerX,7,16],{[x===2?'east':'west']:['wall',0,9]}))
}
for (const id of channels) {
  const textures = {particle:'#wall', wall:block(id), floor:block(id + '_floor')}
  for (const [suffix, parts] of [['',core],['_cap',cap],['_arm',arm],['_item',straight]]) {
    if (id === channels[0]) {
      model(id+suffix, textures, parts, suffix === '_item' ?
        {gui:{rotation:[40,215,0],translation:[0,2,0],scale:[.76,.76,.76]}} : undefined)
    } else {
      save('models/block/'+id+suffix, {parent:block(channels[0]+suffix),textures})
    }
  }
  const multipart = [{apply:apply(id)}, {when:{wet:'true'},apply:apply('irrigation_pool')}]
  for (const [i,dir] of ['north','east','south','west'].entries()) {
    multipart.push({when:{[dir]:'none'},apply:apply(id+'_cap',90*i)},
      {when:{[dir]:'flat|drop'},apply:apply(id+'_arm',90*i)},
      {when:{[dir]:'flat|drop',wet:'true'},apply:{...apply('irrigation_run',90*i),uvlock:true}},
      {when:{[dir]:'drop',wet:'true'},apply:apply('irrigation_fall',90*i)})
  }
  save('blockstates/'+id, {multipart})
  save('models/item/'+id, {parent:block(id+'_item')})
}

// The cistern has twelve one-pixel graduations, with a notch every bottle
// group. The dark groove on the left stave receives the moving blue gauge.
const cistern = 'water_cistern'
const timber = branchwood + ' 85462f ab6139 d39351 f0c778 2b5361 468390 80c0ba c4ded0'
tile(cistern, timber, `
5656655655656655
4345455345545443
1273544354433443
2122232223222232
1121121112111121
1173544245432543
1142544245322443
1142443245422443
1172443254422543
1142544245322543
1142544245422443
1272233223323232
1121112112111121
1132443245322443
3432443244322443
2322332233322332`)
// The lower collars bring all four outlets flush with the neighbouring
// channel. The upper pair of strips are the raised and lowered valve grips.
tile('cistern_fittings', timber, `
56545455655455dg
43223333332243de
35222222222533de
34110000111434dg
23100000001323de
14222222222432de
23333233323332dg
65566554455565de
34433343344343de
55544334455545dg
34322332234443de
34432342323232de
cbccbc23223232dg
a9abaa32232323de
fgfgff32334323de
edeeed23223232dg`)
const shell = {particle:'#wall',wall:block(cistern),rim:block('barrel_rim'),
  inside:block('barrel_inner'),fit:block('cistern_fittings')}
const walls = [
  box([1,0,1],[15,16,15],{all:['wall',1,0],up:false,down:['rim',1,1]}),
  box([3,2,3],[13,2,13],{up:['rim',3,3]})
]
for (const [near,far] of [[1,3],[13,15]]) {
  const inner = near === 1 ? far : near
  walls.push(
    box([1,16,near],[15,16,far],{up:['rim',1,near===1?0:14]}),
    box([near,16,3],[far,16,13],{up:['rim',near===1?0:14,3]}),
    box([3,2,inner],[13,16,inner],{[near===1?'south':'north']:['inside',3,0]}),
    box([inner,2,3],[inner,16,13],{[near===1?'east':'west']:['inside',3,0]})
  )
  const s = near === 1 ? 0 : 15
  walls.push(
    box([2,0,s],[14,7,s+1],{all:['fit',0,0],up:['fit',0,7],down:['fit',0,8],
      [s===0?'south':'north']:false}),
    box([s,0,2],[s+1,7,14],{all:['fit',0,0],up:['fit',0,7,90],down:['fit',0,8,90],
      [s===0?'east':'west']:false})
  )
}
model(cistern,shell,walls)
save('models/item/'+cistern,{parent:block(cistern)})
const multipart = [{apply:apply(cistern)}]
for (const open of [false,true]) {
  const name = cistern + (open ? '_open' : '_closed'), y = open ? 14 : 9
  const grip = ['fit',0,open ? 14 : 12]
  // Raising the handle reveals the shaft above the outlet.
  model(name, shell, [
    box([7,7,0],[9,y,1],{all:['wall',6,4],up:false,down:false,south:false}),
    box([5,y,0],[11,y+2,1],{all:grip,south:false})
  ])
  multipart.push({when:{open:String(open)},apply:apply(name)})
}
for (let level=1;level<=12;level++) {
  const y = 2 + level, name = cistern + '_' + level
  const mark = ['fit',15,15-level]
  model(name, {...water,fit:block('cistern_fittings')}, [
    surface(3,y,3,10,10),
    box([14,2,.95],[15,y,.95],{north:mark}),
    box([1,2,15.05],[2,y,15.05],{south:mark}),
    box([.95,2,1],[.95,y,2],{west:mark}),
    box([15.05,2,14],[15.05,y,15],{east:mark})
  ])
  multipart.push({when:{level:String(level)},apply:apply(name)})
}
save('blockstates/'+cistern,{multipart})
