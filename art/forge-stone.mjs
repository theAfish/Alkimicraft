// node art/forge-stone.mjs. Keep the grain and the workpiece at one texel per sixteenth.
import { writeFileSync } from 'node:fs'
import { encode } from './pixels.mjs'
import { axes, pixels } from './texels.mjs'
import { branchwood } from './workshop-palette.mjs'

const root = new URL('../src/main/resources/assets/alkimicraft/', import.meta.url)
const block = name => 'alkimicraft:block/' + name
const rows = s => s.trim().split(/\s+/)
function save(name, contents) {
  const data = typeof contents === 'string' ? contents : JSON.stringify(contents, null, 2)
  writeFileSync(new URL(name + '.json', root), data + '\n')
}

// A few warmer, oxidized inclusions in cold basalt. Fine chisel facets lead
// into the scoured channel. The last five rows wrap the sides of the slab.
encode('block/swage_stone', '262329 353339 464348 56535a 666569 767577 888688 9c9891 b3ae9e 584940 776450 9e825e', rows(`
3456554434555463
4565545444343655
4455444332344554
6343343344323435
5567766766776764
3223232213232323
2321212212221232
6667677677676656
4433445433444535
3466654435443654
45655a9656555543
4553456654467544
34345534445a9543
434454349a443342
2233434543332253
1222322212323222`))

// Timber baulks, darkened foot, and two courses of flax lashing.
encode('block/swage_timber', branchwood + ' 99754d b59260 d1b381 e4c896', rows(`
2221223224323322
4524355344334234
3545443332222345
5465434443455434
3344345545443332
2235543234332323
4333222223443223
2222112233222111
ab9ab9ab9ab9ab9a
a9ab9abaa9ab9ab9
5445445545554554
1234543323212443
2345433544323344
2323455445433443
2324324433322232
1211233343221222`))

// Successive hammering knocks off scale. The finished tube retains a thin
// dark seam and a cool specular line along its barrel.
encode('block/swage_iron', '241e23 373136 514e54 6c6968 919393 b2b7af 603836 8e3930 ae4430 d95b32 ed873e fab253 ffe18b', rows(`
89aaabbccbaaa989
9aaabbbbbaaa9988
87989a9999978887
6778778867877666
7889aabbb9998867
68899a9999888766
6788879878878661
6678999988776676
6767878778767666
1677666767666661
2333433333433432
3454434443445433
2233233332322322
1112122112111211
0010100010010000
1323223232223231`))

const palette = {stone:block('swage_stone'), wood:block('swage_timber'), iron:block('swage_iron'), end:block('rack_sticks')}
let parts = []
function box(from, to, skin, sides = {}) {
  const part = {from, to, faces:{}}
  for (const face of Object.keys(axes)) {
    const cfg = sides[face] ?? skin
    if (cfg) part.faces[face] = pixels(part, face, ...cfg)
  }
  parts.push(part)
}
function model(name, particle, display) {
  const tex = {particle:'#' + particle}
  for (const part of parts) for (const f of Object.values(part.faces)) {
    const key = f.texture.slice(1)
    tex[key] = palette[key]
  }
  save('models/' + name, ['{','  "parent": "minecraft:block/block",',
    '  "textures": ' + JSON.stringify(tex) + ',',
    ...(display ? ['  "display": ' + JSON.stringify(display) + ','] : []),
    '  "elements": [', parts.map(p => '    ' + JSON.stringify(p)).join(',\n'), '  ]', '}'].join('\n'))
  parts = []
}

// Two bolsters clasp a squared block beneath the stone. The cord runs
// around the narrow waist, below a pair of projecting timber keys.
box([2,0,2],[14,2,14],['wood',1,14],{up:['end',1,2],down:['end',1,1]})
box([3,2,3],[13,7,13],['wood',2,1,90],{down:false,up:false})
box([2.65,3.5,2.65],[13.35,5.5,13.35],['wood',0,8],{up:['end',2,2],down:['end',2,3]})
box([2,7,2],[14,8,14],['wood',2,10],{up:false,down:['end',2,2]})
for (const x of [4,10]) {
  box([x,5.65,2.1],[x+2,7,13.9],['wood',2,1],{south:['wood',4,3],north:['wood',4,3],up:false})
}
// Each cheek has a dressed face; a one-pixel deep groove runs between them.
box([.5,8,2.5],[15.5,9,13.5],['stone',0,15],{up:false,down:['stone',0,2]})
box([0,9,2],[16,12,14],['stone',0,12],{up:['stone',0,0],down:['stone',0,3]})
box([0,12,2],[16,13,7],['stone',0,11],{up:['stone',0,0],down:false,south:['stone',0,15]})
box([0,12,9],[16,13,14],['stone',0,11],{up:['stone',0,7],down:false,north:['stone',0,15]})
model('block/stone_anvil','stone')
save('models/item/stone_anvil', {parent:block('stone_anvil'),display:{
  gui:{rotation:[32,210,0],translation:[0,1,0],scale:[.69,.69,.69]}
}})

// Billet → drawn strip → folded edges → hollow pipe with a flared lip.
box([4.5,13,6],[11.5,15,10],['iron',4,2],{up:['iron',4,0]})
box([5,15,6.5],[11,15.5,9.5],['iron',4,1],{up:['iron',4,0],down:false})
model('block/swage_billet','iron')
box([2,13,5.5],[14,13.75,10.5],['iron',2,6],{up:['iron',2,3]})
model('block/swage_strip','iron')
box([1,12,7],[15,13,9],['iron',1,8],{up:['iron',1,8]})
for (const z of [6.5,8.75]) box([1,13,z],[15,14.5,z+.75],['iron',1,8],{up:['iron',1,7]})
model('block/swage_fold','iron')
function tube(x, end, y, z, width, height) {
  // Opposing rims leave a real opening through the model, even at the ends.
  const wall = (width - 1) / 2
  box([x,y,z],[end,y+wall,z+width],['iron',0,13])
  box([x,y+height-wall,z],[end,y+height,z+width],['iron',0,10],{up:['iron',0,10],down:['iron',0,13]})
  for (const i of [z,z+width-wall]) {
    box([x,y+wall,i],[end,y+height-wall,i+wall],['iron',0,12],{up:false,down:false})
  }
}
tube(0,1,13,6.5,3,3)
tube(1,14,13.5,7,2,2)
tube(14,16,13,6.5,3,3)
model('block/swage_pipe','iron')
const multipart = []
for (const axis of ['x','z']) {
  for (const [stage,id] of ['stone_anvil','swage_billet','swage_strip','swage_fold','swage_pipe'].entries()) {
    multipart.push({when:{axis,...(stage && {stage:String(stage)})},apply:{model:block(id),...(axis==='z'&&{y:90})}})
  }
}
save('blockstates/stone_anvil',{multipart})

// A pecked stone hammerhead, flared striking faces and a bound split haft.
box([7,0,7],[9,11,9],['wood',0,1],{up:false})
box([6.75,.5,6.75],[9.25,1.5,9.25],['wood',1,4])
box([6.75,8.5,6.75],[9.25,10.5,9.25],['wood',2,8])
box([3,10.5,5.5],[13,15,10.5],['stone',2,11],{up:['stone',3,0],down:['stone',2,5]})
for (const x of [2,13]) box([x,11,6],[x+1,14.5,10],['stone',5,7],{up:['stone',1,3]})
for (const x of [6,8.1]) {
  box([x,10.25,5.25],[x+1.9,15.25,10.75],['wood',1,8,90],{
    east:['wood',1,2],west:['wood',1,2],up:['wood',3,8,90],down:['wood',0,8,90]
  })
}
box([7,15.25,7],[9,16,9],['wood',7,2],{down:false})
model('item/stone_hammer','stone',{
  gui:{rotation:[24,206,36],translation:[-1.4,-.55,0],scale:[.87,.87,.87]},
  ground:{translation:[0,3,0],scale:[.32,.32,.32]},
  fixed:{rotation:[0,180,-35],scale:[.78,.78,.78]},
  thirdperson_righthand:{rotation:[0,-90,4],translation:[0,3.7,.5],scale:[.82,.82,.82]},
  thirdperson_lefthand:{rotation:[0,90,-4],translation:[0,3.7,.5],scale:[.82,.82,.82]},
  firstperson_righthand:{rotation:[0,-84,13],translation:[1,3,1],scale:[.64,.64,.64]},
  firstperson_lefthand:{rotation:[0,84,-13],translation:[1,3,1],scale:[.64,.64,.64]}
})
