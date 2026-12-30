// Run with node art/glass-kiln.mjs. All north elevations share the same
// sixteen-pixel datum, including the stepped arch, sill and pot in the fire.
import { writeFileSync } from 'node:fs'
import { encode } from './pixels.mjs'
import { axes, pixels } from './texels.mjs'
import { flaskBody } from './flask-body.mjs'

const root = new URL('../src/main/resources/assets/alkimicraft/', import.meta.url)
const block = name => 'alkimicraft:block/' + name
const rows = data => data.trim().split(/\s+/)
function save(name, data) {
  const json = typeof data === 'string' ? data : JSON.stringify(data, null, 2)
  writeFileSync(new URL(name + '.json', root), json + '\n')
}
function sprite(name, palette, image) {
  const data = typeof image === 'string' ? rows(image) : image
  if (data[0].length !== 16 || data.length % 16) throw Error(name + ' needs a 16px grid')
  encode('block/' + name, palette, data)
}

// Grout, dark scoria and fire-clay. The three bonds keep the same row joints
// at their edges, but vary the size, tone and wear of the individual bricks.
const clay = '211d20 31292a 433533 57433b 70574a 856c5a 9f836b baa088 ' +
  '583932 714535 88523d 9e6347 b77553 c98963 d99f76 e7bb8b'
const bricks = [
  rows(`
cdccdba3dbbbbdba
bcbabba3babbbabb
aa9aba929aaa9aa9
3343232233343333
aaad3cdccced2cba
bbba3abbccb929aa
9a99299abaaa299a
3233233433443342
3dc6645443ccddcd
35bb5aa4b2bbcbcb
29a9a989a289abaa
2333232334323333
ba3bbccca3dcddcc
ba2babbba3bcbbcb
893a9a9a929aaa9a
3342332323334333`),
  rows(`
bbcbba2dcddbdccd
aaaba92cbbbcbbcb
989a9a299aaa9aba
3233243343332332
dccbb3abb5542cdd
bcbbc2aabb542cbc
aa9aa289a9a939aa
4333343323233343
3ccbbcda2bcdcccb
3bbbbcba29abbbab
299a9b99298a99aa
2333323243343333
a3cdddcdcdc3aaaa
a2bcbbcbcba3989a
8399aaab9aa28988
3323433233443333`),
  rows(`
cddccccc3abcbbab
bbbcbabb2abaabab
9aaab99938999a9a
3333433333232333
cdc2abccbddcc3bc
bbb2aabcbbabb3ab
aa93a9a9a9a9a29a
4333233323333433
cbdca2cccccba3bb
abbba2bbaccc939a
aa9a9399baa9928a
3323334334333334
44a3aabccd2bddcc
5a8389abbb2abcbb
483289aa9a3a9a99
3333433233233332`)
]
bricks.forEach((r,i) => sprite('kiln_bricks_' + i,clay,r))
sprite('kiln_pavers',clay,`
3343343333223323
3bcdcddc3cbbb5bc
3bbcbcb924abb554
2baababa3a9baa99
3343233334333433
ccc3bbbcbdbc2cbd
bab3bcbbacbb3bcb
aa92aa9aba9929aa
3243332433443233
3ddcccbbca3cddcc
3bccabbcbb3bbacc
299a9a9baa2aa9aa
3334333243342323
cbba2bcdcdc2ddcc
baaa3abaabb3cbab
9989399a999299a9`)

const elements = []
// Crop the visible faces at their position in world space, including the
// reversals on the north and east. The inside of a recess is never culled.
function box(from,to,material,faces={},lit=false,rotation) {
  const el = {from,to,...(rotation && {rotation}),...(lit && {shade:false}),faces:{}}
  for (const [side,[u,v]] of Object.entries(axes)) {
    const tex = faces[side] ?? material
    if (!tex) continue
    const x = ['north','east'].includes(side) ? 16-to[u] : from[u]
    const y = side === 'up' ? from[v] : 16-to[v]
    const f = Array.isArray(tex) ? pixels(el,side,...tex) : pixels(el,side,tex,x,y)
    if (from[0] >= 0 && to[0] <= 16 && from[2] >= 0 && to[2] <= 16 &&
        ({west:from[0], east:16-to[0], north:from[2], south:16-to[2], up:16-to[1], down:from[1]})[side] === 0) f.cullface = side
    el.faces[side] = f
  }
  elements.push(el)
}
function model(id,skins) {
  const textures = {particle:'#brick',brick:block('kiln_bricks_0')}
  for(const el of elements) for(const {texture} of Object.values(el.faces)){
    const key = texture.slice(1)
    textures[key] ??= block(skins[key])
    if (!skins[key] && key!=='brick') throw Error('Unknown skin ' + key)
  }
  save('models/block/' + id, [
    '{','  "parent": "minecraft:block/block",','  "ambientocclusion": false,',
    '  "textures": '+ JSON.stringify(textures) + ',','  "elements": [',
    elements.map(el=>'    ' + JSON.stringify(el)).join(',\n'),'  ]','}'
  ].join('\n'))
  elements.length = 0
}
function item(id,parent=id) {
  save('models/item/' + id,{parent:block(parent)})
}
const variants = bricks.map((_,i) => {
  const id = 'kiln_bricks_' + i
  save('models/block/' + id,{parent:'minecraft:block/cube_bottom_top',textures:{
    side:block(id),top:block('kiln_pavers'),bottom:block('kiln_pavers')}})
  return {model:block(id)}
})
const brickStates = {'shape=full':variants}
for (const [i,side] of ['north','east','south','west'].entries()) {
  brickStates['shape='+side] = {model:block('kiln_shoulder'),...(i && {y:i*90})}
}
save('blockstates/kiln_bricks',{variants:brickStates})
item('kiln_bricks','kiln_bricks_0')

// Four pitched courses rise to the flue. Front edges are picked out in
// ochre; there are ash deposits on the back of the uppermost tread.
sprite('kiln_haunch',clay,`
ccbc2bbcdcb3ccbc
baba2abbcbb3bbac
99aa38a999a29aa9
3323423233333333
aba3cdbcdc2cdbdd
aa92bbccbb2cbcbc
a9939aaaaa39aa99
2333234323433433
44b3bbb55a534bbb
2332389898923332
abcc53bbccd2bcda
3343329aaa923443
cd3cddbcb3ccdbac
3323444333344433
bbbc2bddccc3bbbc
399923aaa9939a99`)
sprite('kiln_tread',clay,`
dddc3bddece3dddc
bbbc3bccbcc3bbbb
abca3bbccba3bbba
9aaa2aabaab299aa
dc3cccbbc3ddcccb
bc2bbcbbb2ccbccb
ba2acbbba3bcbabb
aa39aaaa939aaa99
dcdcd3ddcbcac3cd
bcbbc2cbbbab53bc
aaaba2baaa4523ab
9aa992a999442299
aa56cb63ccbb5aba
ab45bb53abb5aabb
9a4545429934389a
9923332123322288`)
for (let i=0; i<4; i++) {
  box([i,i*2,i*4],[16-i,i*2+2,16],'side',{up:'tread',down:i===0?'paving':false})
}
model('kiln_shoulder',{side:'kiln_haunch',tread:'kiln_tread',paving:'kiln_pavers'})

// Dark deposits on the flue mouth. Distinct end grain prevents the crown
// from looking like a shrinking stack of identical masonry blocks.
sprite('kiln_coping',clay,`
9bbacbb33abcbbba
badccbb23bcccaba
dcbbcba43bcbaacc
bcaddc5223444bbc
aaab54312122343b
ba5543220101124b
abb432000000123a
3333210000001123
2432110000001222
abb4320000000124
bc54321110111234
ba6533122232344a
993b543233334aab
cc3bca422aaaccbc
cb3baba32babbbcb
993aa9923aa99aa9`)
sprite('kiln_shaft',clay,`
4323323334432343
1012221312312122
0001010001001001
2010000000001001
0011010001000000
0000000100000000
1000010000000001
0000000000000000
0000000000000000
0000000000000000
0000000000000000
0000000000000000
0000000000000000
0000000000000000
0000000000000000
0000000000000000`)
function ring(y,h,i) {
  const end = 16-i
  const faces = {up:'coping',down:'brick'}
  for (const z of [i,10]) box([i,y,z],[end,y+h,z===i?6:end],'brick',{
    ...faces,[z===i?'south':'north']:'shaft'})
  for(const x of [i,10]) box([x,y,6],[x===i?6:end,y+h,10],'brick',{
    ...faces,[x===i?'east':'west']:'shaft',south:false,north:false})
}
ring(0,3,0)
ring(3,2,1)
ring(5,2,2)
ring(7,6,4)
ring(13,3,3)
model('kiln_crown',{coping:'kiln_coping',shaft:'kiln_shaft'})
save('blockstates/kiln_crown',{variants:{'':{model:block('kiln_crown')}}})
item('kiln_crown')

// Each line of the masonry meets the cut-out in the model. A lighter
// voussoir at the top, and an ash-dusted sill just above the intake slots.
sprite('kiln_arch',clay,`
abcc55576554abbb
ba365d3ed35c53ab
a35cb23ca24bc53a
35c492....24dc52
6da4........3ac6
5b3..........4ba
3a............23
db............bd
c4............4a
92............39
dc............bc
b4............3a
92............29
5666655555556665
2334434434434432
89399889a9898989`)
sprite('kiln_shelf',clay,`
dcecdcdbcdcbccdc
abbabb9babbababa
5467665555566675
4333433333344344
bb............dc
aa............bb
89............99
bc............bc
aa............ba
98............89
cc............bc
b9............ab
98............99
3566655656566653
3554544444544553
2332333333323332`)

// A low burning coal bed. The heat moves through the same cracks in the
// coals; the position of the pieces stays fixed across animation frames.
const fire = [
  '161418 1a171a 201c1e 272125 30292a 342e30 3d3536 453e3e 514749 655956 77675d 867367',
  '1b1417 251a1c 302021 402527 502a25 602d25 753328 8f3421 ab4024 cc5122 ed742d f4903e',
  '29171b 3c1b1c 55201b 702519 902b16 b43b17 d85319 f76c1e ff8b2c ffac38 ffd659 ffeb9c',
  '351a19 51221a 762b16 983211 bc4311 e55c12 fb7b1a ff9c23 ffbb34 ffdd62 fff1aa fffbd0'
]
const flame = rows(`
0000000000000000
1110000000100011
1001000000000111
1000000000000001
1110011120101101
1121011230001121
2222133431112322
3342345651223343
3434567652246532
3465688864568743
5777879a98789a85
76a798a98989a966
877a789a98999887
6766565677565687
5564565676564567
4443556556564554`)
const coal = rows(`
1144413256212342
3432145876234125
5465546745565284
4789555623447596
7589765512654277
5497674357135885
1565329786448766
8671123638596584
6756667136877525
7879987125375467
3537558886124985
7644734886576686
3577685356712543
6735465322247421
1316726272787524
1122213524431121`)
// The side chamber never sees the open fire, only its reflected light.
sprite('kiln_residual_heat','181519 24191b 2b1c1c 31201f 3b2421 452623 532c26 623026 6e3325 813724 963921 b2441c',flame)
for(let heat=0;heat<4;heat++) for(const [part,pattern] of [['fire',flame],['coals',coal]]) {
  const id = 'kiln_' + part + '_' + heat
  const frames = heat ? [0,1,2,3] : [0]
  sprite(id,fire[heat],frames.flatMap(frame => pattern.map((line,y) =>
    [...line].map((digit,x) => {
      const n = parseInt(digit,16)
      if (!heat || n <= 1) return digit
      const wave = (x*3+frame+Math.floor(y/3))%4
      const value = n + [0,1,0,-1][wave]*(n<7?1:2)
      return Math.max(0,Math.min(11,value)).toString(16)
    }).join(''))))
  if(heat) writeFileSync(new URL('textures/block/'+id+'.png.mcmeta',root),
    JSON.stringify({animation:{frametime:heat===1?8:4,interpolate:true}})+'\n')
}

// The same refractory-clay pot seen in reflected light at four heat levels.
const pot = [
  '2a2224 372c29 4c3932 604639 775744 967159 b89972 dab88a',
  '422327 5d2d28 73372a 87432d a45837 b77344 d79763 eabe84',
  '70281b 89331a a1431c b95520 d66e22 ef8b2f f9af42 fecd60',
  '8f331a ad4219 c94e18 d8631d ea7822 f99530 ffb941 ffe179'
]
const bowl = rows(`
4335233343465364
0555655554566554
1552111111126551
1451000000015521
1551000000014501
0351000000015501
1551000000015501
0643211122136501
3567555656556742
1211322221133110
1344432332334320
0111223222222110
0124544434445210
0222323211122230
1444355454344331
0033323211123210`)
pot.forEach((ramp,n)=>sprite('kiln_pot_'+n,ramp,bowl))
const glazes = [
  '766253 847461 a08e75 b1a086 c9b999 d6c8a8 e8dbb9 f6eacf',
  '803622 99432b b05535 c47544 d7925d e7ae74 f1c58e ffdca4',
  'b83f16 d34913 de5b15 f67519 ff9622 ffaf2c ffd757 ffe882',
  'f38515 ffa422 ffc132 ffdb43 ffeb74 fff6a3 fffbca fffde0'
]
const grains = rows(`
3213142541652354
3422332345463444
5223442443435434
3222555445535323
2314565645354654
3545547656534352
4453545544555434
3544455434334345
4235512355653544
3402353525345344
2651344454644543
4255634564256634
3235433445365423
2563446534376534
2555544423456543
4443343434433344`)
const melt = rows(`
1111111111111111
1111111111111111
1112223333443111
1135445666665211
1123456765765311
1145545676655311
1234556665654321
1223456655554321
1133455565453211
1333344566543111
1123455665544111
1112344445544211
1111222333332111
1111122322222111
1111111111111111
1111111111111111`)
glazes.forEach((ramp,n)=>sprite('kiln_batch_'+n,ramp,n<2?grains:melt))

// Both workstations have a deep vaulted reveal. Only the firebox uses
// corbels; the cooling chamber needs clearance above a long-necked flask.
function shell(kiln,hot) {
  box([0,0,11],[16,16,16],'brick',{up:'paving',down:'paving',north:'fire'})
  box([0,0,0],[16,3,11],'brick',{up:'coals',down:'paving',north:'front'})
  const ceiling=kiln?13:14
  box([0,ceiling,0],[16,16,11],'brick',{up:'paving',down:'fire',north:'front'})
  function jambs(x,y,top) {
    box([0,y,0],[x,top,11],'brick',{north:'front',east:'fire',down:'fire',up:false})
    box([16-x,y,0],[16,top,11],'brick',{north:'front',west:'fire',down:'fire',up:false})
  }
  jambs(2,3,kiln?10:14)
  if (kiln) {
    jambs(3,10,11)
    jambs(4,11,12)
    jambs(6,12,13)
    // A key stone, vent slots and a proud hearth lip.
    box([7,13,-.6],[9,16,0],['front',7,0],{south:false})
    for(const x of [3,6,9,12]) box([x,1,-.05],[x+1,2,0],['coals',x,14],{south:false},hot)
  } else {
    box([1,14,-.65],[15,16,0],['front',1,2],{south:false})
  }
  box([1,2,-1],[15,3,0],['front',1,13],{south:false})
}

function crucible(loaded,hot,molten) {
  // The out-turned pot rim leaves a one-pixel well in the empty stage.
  box([2,3,1],[14,4,10],'coals',{},hot)
  for(const x of [2,12]) box([x,4,3],[x+2,5,7],'coals',{},hot)
  box([5,4,3],[11,5,7],'pot')
  box([4,5,2],[12,7,8],'pot')
  for(const z of [1,8]) box([3,7,z],[13,8,z+1],'pot',{},hot)
  for(const x of [3,12]) box([x,7,2],[x+1,8,8],'pot',{},hot)
  if (molten) {
    box([4,7,2],[12,8.78,8],'batch',{},true)
  } else if(loaded) {
    box([4,7,2],[12,8.35,8],'batch',{},hot)
    box([5,8.35,3],[11,9,7],'batch',{},hot)
  }
}
function orient(id) {
  const variants = {}
  for (const [i,facing] of ['north','east','south','west'].entries()) {
    for(let stage=0;stage<=4;stage++) variants['facing='+facing+',stage='+stage]={
      model:block(id+'_'+stage),...(i&&{y:i*90})}
  }
  save('blockstates/'+id,{variants})
  item(id,id+'_0')
}
for(let n=0;n<=4;n++) {
  const heat=Math.max(0,n-1)
  const skins={front:'kiln_arch',paving:'kiln_pavers',fire:'kiln_fire_'+heat,
    coals:'kiln_coals_'+heat,pot:'kiln_pot_'+heat,batch:'kiln_batch_'+heat}
  shell(true,heat>0)
  crucible(n>0,heat>0,n===4)
  model('glass_kiln_'+n,skins)
}
orient('glass_kiln')

// Glass collar and rolled lip for both sizes of vessel.
const vessels = rows(`
7766544366333322
6685533255523332
6575533244333222
5564422244222221
7.3.56..........
6...4...........
5...............
4...............
7653356435332233
7..35..36.....3.
6..34..24....3..
443243224..3....
6754365465357643
5..34..24..35..3
4..24..34..24..2
4331322143313321`)
sprite('kiln_vessel_cold','29372c 415441 597459 77926d a2b586 c3cb99 e0dbac f6ebc8 fff6df',vessels)
sprite('kiln_vessel_hot','8a2f1e a83c20 c84e1d df611f f27122 fc8e2d ffa745 ffc95d fff3b0',vessels)
function vessel(tall,hot) {
  const foot=tall?3:4, size=tall?7:5, neck=foot+size
  flaskBody(elements,[8,foot+size/2,5],size,{lit:hot})
  const finish=(r,base,end,u,v,cap=true)=> {
    const caps=cap ? {up:['bottle',.4,12.4],down:['bottle',4.4,12.4]} : {up:false,down:false}
    box([8-r,base,5-r],[8+r,end,5+r],['bottle',u,v],caps,hot)
  }
  const lip=neck+(tall?2.5:2)
  finish(tall?1.25:1,neck,neck+.3,2,2)
  finish(tall?1:.75,neck+.3,lip,3,1,false)
  finish(tall?1.52:1.25,lip,lip+.75,0,0)
}
for(let n=0;n<=4;n++) {
  const hot = n===1 || n===3
  shell(false,hot)
  if(n<3) box([2,3,1],[14,4,10],'pot')
  if(n>0) vessel(n>2,hot)
  model('annealing_chamber_'+n,{planes:hot?'flask_planes_hot':'flask_planes',front:'kiln_shelf',paving:'kiln_pavers',pot:'kiln_pot_0',
    fire:hot?'kiln_residual_heat':'kiln_fire_0',coals:'kiln_pot_0',bottle:'kiln_vessel_'+(hot?'hot':'cold')})
}
orient('annealing_chamber')
