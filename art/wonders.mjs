// Original Ash Flats pixel art and block models. Regenerate with Node 22+:
//     node art/wonders.mjs
import { encode } from './pixels.mjs'
import { writeFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'

const root = fileURLToPath(new URL('../src/main/resources/assets/alkimicraft/', import.meta.url))
const ref = name => 'alkimicraft:block/' + name
function save(path, value) {
  // Keep generated geometry diffable with one element per line.
  const text = JSON.stringify(value).replaceAll('},{"from"', '},\n{"from"')
  writeFileSync(root + path + '.json', text + '\n')
}
const model = (id, value) => save('models/block/' + id, value)
const states = (id, variants) => save('blockstates/' + id, { variants })
const turn = id => [0, 90, 180, 270].map(y => ({ model: ref(id), y }))
const rows = (...patterns) => patterns.flatMap(s => s.trim().split(/\s+/))
const draw = (path, palette, pixels) => {
  const data = typeof pixels === 'function'
    ? Array.from({length:16}, (_,y) => Array.from({length:16}, (_,x) => pixels(x,y).toString(36)))
    : pixels
  if (data.length !== 16 || !data.every(row => row.length === 16)) throw Error(path + ': ' + data.join(' '))
  encode(path, palette, data)
}
function seed(id, palette, pixels) {
  draw('item/' + id, palette, rows(pixels))
  save('models/item/' + id, { parent: 'minecraft:item/generated', textures: {layer0:'alkimicraft:item/' + id} })
}

// Split tubular husk, verdigris seed tucked inside. Keep the silhouette readable in a slot.
seed('wind_organ_seed', '34252a 5e3429 98432b c36735 e99549 f8c971 176065 30978b 80dac3 fff1b2', `
................
..........000...
.........06980..
.......0078870..
.....00788760...
....0688766010..
...05407001320..
..04954321310...
..05334432110...
..0421133310....
..0322112210....
...03221110.....
...0143200......
..010000........
.00.............
................`)

// A silver samara, with the first bronze radicle already breaking through the casing.
seed('inverted_tree_seed', '25313d 465765 859ea4 c3d6cd f9fff1 4a2b2a 855033 ba7540 e4ac57 ffe498', `
................
............00..
..........0430..
........044320..
.......0433220..
..00..04332210..
.043004332110...
.02310821100....
..022597550.....
..012587765.....
...05577655.....
.....56555......
......575.......
.....575........
.....55.........
................`)

// Speckled, compressed clods. Low contrast and occasional trapped root threads
// allow a player to build an uninterrupted wall with no artificial block borders.
const ash = '393637 423d40 4b4546 544d4c 5f5653 68605b 73675e 8b7867 a48c73'
const ashLayers = rows(`
3333323334445333
2244444322332223
3443355433223343
2322332334444433
4432322312223324
3322324433322244
2333332344444333
3434445322233344
3233333233222223
2222344434443233
3455433332333434
3323322212223343
2232223343344422
2333444554432333
4443323333333444
3322233222222333`)
function mottled(seed, canvas) {
  return (x,y) => {
    let n = (x + 137 * y + seed * 811) * 1664525
    n = Math.imul(n ^ (n >>> 15), 0x45d9f3b)
    const r = (n ^ (n >>> 16)) & 31
    return Math.max(0, Math.min(7, +canvas[y][x] + (r < 5 ? -1 : r > 27 ? 1 : 0)))
  }
}
for (let phase=0; phase<2; phase++) {
  const base = mottled(4 + phase, ashLayers)
  draw('block/bound_ash' + (phase ? '_b' : ''), ash, (x,y) => {
    const a=(x + phase*7)%16, b=(y + phase*5)%16
    if ((b===5 && a>=8 && a<=10) || (b===6 && a>=11 && a<=12) || (b===13 && a>=2 && a<=3)) return phase ? 5 : 6
    if ((b===4 && a===7) || (b===12 && a===4)) return phase ? 6 : 7
    return base(a,b)
  })
}
draw('block/bound_ash_top', ash, mottled(6, rows(`
3333322233444333
3444432223344322
3443344432233343
2322334334344333
3322323312223324
4332324243322244
3444332344444333
3334445322233344
3243333213222213
2222344434443233
3355433332333434
3323322122233443
2242223343344422
2333444554432333
4443323333333444
3322233222232333`)))
function column(id, side, end) {
  model(id, {parent:'minecraft:block/cube_column',textures:{side:ref(side),end:ref(end)}})
}
column('bound_ash','bound_ash','bound_ash_top')
column('bound_ash_b','bound_ash_b','bound_ash_top')
states('bound_ash', {'':[...turn('bound_ash'),...turn('bound_ash_b')]})
save('models/item/bound_ash', { parent:ref('bound_ash') })

function axisBlock(id, palette, outer, core) {
  draw('block/' + id, palette, rows(outer))
  draw('block/' + id + '_end',palette,rows(core))
  column(id,id,id + '_end')
  states(id, {'axis=y':{model:ref(id)},'axis=z':{model:ref(id),x:90},'axis=x':{model:ref(id),x:90,y:90}})
}

// Vascular bundles in a charcoal matrix. Small secondary lacunae beside a large,
// fibrous, stepped central lumen distinguish a transverse cut from a root ring.
axisBlock('organ_channel',
  '17171c 262026 403337 544340 694838 875337 aa633c c27b46 dc9c57 f8ce7f 315757 489184 73b9a1',`
3223265485753423
2423265475653a23
342325547566ab22
34242655767ab632
4334254586ab2563
523426458ab43554
352435557b654435
2355357576644332
3244557676653322
4332a47586574423
2432b56586565422
34323b5686653523
35322ab675653522
532224a575653424
4332265477653423
3233265485753423`,`
3522353433335323
42a3356776543225
2253678899876532
32268866556787a3
33687543223458ba
4577521111124b74
2785410000013583
3786310000013584
2786410000013576
3685b10000013576
357b521111124664
44b8854322345762
5ab6786655677533
2a23467898874325
2523344555543aa3
3225433322335532`)

// Deeply fluted heartwood. The silver cork gleams through a warm grey outer rind.
// A displaced growth centre and a short split make the end grain legible.
axisBlock('inverted_root',
  '38252b 4c3130 613f34 784d39 945f40 b37a4d ce985e eab872 ffdf93 716058 8e7966 ab977c c9b692 d9d5ae',`
2a9314932a431492
2a9323a3294324a2
3b9323a2294214a3
3ba223b329312393
2a9123a33a314493
2a9124924b323a42
299123924c923a42
29a214933ba32992
29b324a329b21392
39b32aa223a213a2
3aa32b93239223a3
4a933a9223923393
3a933a9233924a32
3922299324a24a22
3931199324a33922
3932139324923492`,`
aa9349abcca9943a
b32123443333321a
a115566667665519
9136744544455713
9257466676754613
a257464443776629
b257464774546629
b256454874546629
c25645466544662a
a25646555454662b
925745444457662a
9136745566755619
a315666765567523
b325444333342213
aa32222222222219
a9934a99abb9939a`)

// Walls of the wind organs. The crown has an ivory cutting edge, an oxidized
// blue-green throat and a dark slit. The inside of the tube is a separate material.
const ceramic = '281820 402332 592b2c 77372b 97422b b4522d cf6934 e88943 f8a950 fdc968 ffe7a0 204447 276467 368079 59aea0 97dac0'
draw('block/organ_flute',ceramic,rows(`
4532524654343463
5543535765343464
6544536765453465
6544636765454465
6534536765444456
5533525765443456
5434535865453466
5434635865453466
5434635765453465
6435635764453465
6535635764354465
6535635765354465
6534635765354475
6534635765353475
5544635865453475
5544535765453464`))
draw('block/organ_bell',ceramic,rows(`
8999899989988998
7778877877887787
5455456544554566
deeefdedefeefdee
cdcdeddcdecdedcd
bcbbdcbbccbccbcb
453cd253345c3465
553c5357744c4465
6534536005453466
6534632002453466
5434632002443465
5434536115453465
5534536875453464
6534535764354465
6533635765354465
6533635765353465`))
draw('block/organ_bore',ceramic,(x,y) => {
  const n = (x*7 + y*11) % 5
  if (y===0) return n===2 ? 4 : 3
  if (y<4) return n===3 ? 3 : 2
  return n<2 ? 0 : 1
})
draw('block/organ_lip',ceramic,(x,y) => {
  const n = (x*11 + y*3 + x*y) % 23
  return n < 2 ? 8 : n < 11 ? 9 : 10
})
const pipeTextures = {particle:'organ_flute', stem:'organ_flute', bell:'organ_bell', lip:'organ_lip', bore:'organ_bore'}
const dirs = {n:'north',s:'south',w:'west',e:'east',u:'up',d:'down'}
const textures = table => Object.fromEntries(Object.entries(table).map(([k,v])=>[k,ref(v)]))
function box(elements, from, to, faces, rotation) {
  if (from.some((v,i)=>v<0 || v>=to[i] || to[i]>16)) throw Error('Bad element ' + from + ' ' + to)
  const el = {from, to, faces:{}}
  if (rotation) el.rotation = rotation
  for (const [side,material] of Object.entries(faces)) {
    if (!material) continue
    const [name,uv,rot] = typeof material === 'string' ? [material] : material
    el.faces[dirs[side]] = {texture:'#' + name, uv, rotation:rot}
  }
  elements.push(el)
}
function solid(elements, from, to, side, top=side, rotation) {
  box(elements,from,to,{n:side,s:side,e:side,w:side,d:side,u:top},rotation)
}

// Beveled panels form an octagonal, genuinely open tube. Emit
// only exposed sides. Young secondary shoots have simpler, four-sided throats.
function tube(elements, x,z, y,h, r, i, wall, top, bottom) {
  const lip = top ? 'lip' : null, foot = bottom ? 'stem' : null
  const part = (a,b,c,d,faces) => box(elements,[x+a,y,z+b],[x+c,y+h,z+d],{...faces,u:lip,d:foot})
  const q = r-1
  if (q===i) {
    part(-r,-r,r,-i,{n:wall,s:'bore',e:wall,w:wall})
    part(-r, i,r, r,{s:wall,n:'bore',e:wall,w:wall})
  } else {
    part(-q,-r,q,-q,{n:wall,w:wall,e:wall})
    part(-q, q,q, r,{s:wall,w:wall,e:wall})
    part(-r,-q,r,-i,{s:'bore',w:wall,e:wall})
    part(-r, i,r, q,{n:'bore',w:wall,e:wall})
    // Narrow risers of the four bevels. Keep these distinct from the hidden
    // north/south area above so all interior edges stay closed when seen low.
    for (const a of [-r,q]) {
      box(elements,[x+a,y,z-q],[x+a+1,y+h,z-i],{n:wall})
      box(elements,[x+a,y,z+i],[x+a+1,y+h,z+q],{s:wall})
    }
  }
  part(-r,-i,-i,i,{w:wall,e:'bore'})
  part( i,-i, r,i,{e:wall,w:'bore'})
}
const pipes={}
for (const [j,r] of [3,5,6].entries()) {
  for (const tip of [false,true]) {
    const id = 'organ_pipe_' + (j+1) + (tip ? '_tip' : '')
    const elements = []
    tube(elements,8,8,0,tip ? 10 : 16,r,r-2,tip?'bell':'stem',tip,false)
    if (tip) {
      tube(elements,8,8,10,3,r+1,r-1,'bell',true,true)
      tube(elements,8,8,13,3,r+2,r,'bell',true,true)
    }
    model(id,{parent:'minecraft:block/block', textures:textures(pipeTextures), elements})
    pipes['thickness=' + (j+1) + ',tip=' + tip] = turn(id)
  }
}
states('organ_pipe',pipes)

const buds = [
  [[8,8,2,4]],
  [[7,7,3,8],[12,11,2,4]],
  [[6,7,3,12],[12,11,3,8],[11,4,2,5]],
  [[5,5,4,16],[12,12,3,11],[12,4,2,7],[5,13,2,5]]
]
function plant(id, skins, build, fruit) {
  const multipart=[]
  for (let age=0; age<4; age++) {
    const key = id + '_' + age, elements=[]
    build(elements,age)
    model(key,{parent:'minecraft:block/block',textures:textures(skins),elements})
    multipart.push({when:{age:String(age)}, apply:turn(key)})
  }
  // PioneerCrown.at(64) marks exactly one harvest. Multipart sections use
  // the same random seed, keeping the pair of seed pods aligned to the crown.
  const key = id + '_fruit', elements=[]
  fruit(elements)
  model(key,{parent:'minecraft:block/block',textures:textures(skins),elements})
  multipart.push({when:{age:'3',pulse:'16',damp:'0|1|2|3'},apply:turn(key)})
  save('blockstates/' + id,{multipart})
}
plant('wind_organ',pipeTextures,(elements,age) => {
  const start=5-age
  solid(elements,[start,0,start],[16-start,1,16-start],'stem')
  // Tint each mouth with the top two rows of the larger colony's patina.
  for (const [x,z,r,h] of buds[age]) {
    tube(elements,x,z,1,h-3,r,r<3?1:r-2,'stem',false,true)
    tube(elements,x,z,h-2,2,r,r<3?1:r-2,['bell',[5,3,11,5]],true,false)
  }
}, elements => {
  for (const [x,z,h] of [[12,12,11],[12,4,7]]) {
    solid(elements,[x-1,h-1,z-1],[x+1,h+1,z+1],['bell',[4,3,6,5]])
    solid(elements,[x-2,h+1,z-2],[x+2,h+3,z+2],['bell',[2,0,6,2]],'lip')
    solid(elements,[x-1,h+3,z-1],[x+1,h+4,z+1],['bell',[4,3,6,4]])
  }
})

// Frosted blades with indigo undersides, a longitudinal vein and amber kernel.
draw('block/inverted_leaf','2b303a 3b4857 495d6c 587684 6f909b 85a6ae a5bfc1 bcd5d2 d2e5dd e8f4e3 fffff0 714531 aa6939 d8964b f4be64 fbe098',rows(`
9887889a98898889
8977679a98777889
8876568a97566788
7765468997656778
7764468987545677
6653457887455566
5542346776344455
4431245665243344
2334322122333243
2332123332213322
cbbbadcccbccbcbb
dccdceccbbddecbb
cdedefddbccddcdc
fefeefecdeffefee
4676545676545667
3534434345443544`))
const leafSkins = {particle:'inverted_leaf',leaf:'inverted_leaf',bark:'inverted_root',ash:'ash_block'}
// Each blade is three inclined cuboids. Use whole pixels rather than the
// ultra-thin planes of a grass sprite so silver edges read from below too.
function blade(elements, dir, base, length, angle) {
  const alongX = dir % 2 === 1
  const sign = dir===0 || dir===3 ? -1 : 1
  const rotation = {origin:[8,base,8],axis:alongX?'z':'x',angle:angle*sign*(alongX?1:-1)}
  function section(a,b,width,height,shade) {
    const p=8 + Math.min(a*sign,b*sign), q=p+b-a
    const lo=8-width, hi=8+width
    const from=alongX?[p,base,lo]:[lo,base,p]
    const to=alongX?[q,base+height,hi]:[hi,base+height,q]
    const side=['leaf',[lo,shade,hi,shade+height]]
    const top=['leaf',[lo,8-b,hi,8-a],90*dir]
    solid(elements,from,to,side,top,rotation)
  }
  const taper = length < 5 ? 1 : 2
  section(0,1,1,1,8)
  section(1,length-taper,length<5?1:2,length<=5?1:2,4)
  section(length-taper,length,1,1,1)
}
plant('inverted_tree',leafSkins,(elements,age) => {
  // A one-pixel mantle hides the taproot until the player excavates the ash.
  box(elements,[0,0,0],[16,1,16],{u:'ash',n:'ash',s:'ash',e:'ash',w:'ash'})
  const r = age===0 ? 1 : 2
  solid(elements,[8-r,1,8-r],[8+r,age<2?2:3,8+r],'bark')
  const shape = [
    [[0,1,3,22.5],[2,1,3,22.5]],
    [[0,1,5,45],[1,1,4,22.5],[3,1,5,22.5]],
    [[0,1,7,45],[1,1,6,22.5],[2,1,5,45],[3,1,7,22.5]],
    [[0,1,8,22.5],[1,2,8,45],[2,1,8,22.5],[3,2,7,45]]
  ]
  for (const [dir,y,len,angle] of shape[age]) blade(elements,dir,y+1,len,angle)
  if (age>=2) {
    const bud=['leaf',[3,10,7,13]]
    solid(elements,[7,2,7],[9,age===3?6:4,9],bud,['leaf',[4,13,6,14]])
  }
}, elements => {
  for (const [x,z] of [[6,7],[8,8]]) {
    solid(elements,[x,6,z],[x+2,8,z+2],['leaf',[2,11,4,13]],['leaf',[4,13,6,14]])
    const edge=x===6?5:9
    solid(elements,[edge,8,z],[edge+2,9,z+1],['leaf',[7,0,9,1]])
  }
})
