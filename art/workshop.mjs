// Run before art/grinding-table.mjs. All local skins use a 16 x 16 grid.
import { writeFileSync } from 'node:fs'
import { encode } from './pixels.mjs'
import { loam } from './workshop-palette.mjs'

const rock = '302d2c 423e3d 514e4e 605d5a 716d67 817d74 999285 b4a992'
encode('block/quarried_stone',rock,[
  '5433454344445544',
  '3455643455344353',
  '3444543433465433',
  '5443344444354445',
  '4334453344444334',
  '3453444443344563',
  '2121101112211211',
  '4455654445465454',
  '4344443344344444',
  '3433343434334533',
  '2223333243233322',
  '4455444655454453',
  '3434454434433444',
  '3343443333454334',
  '4233433423334343',
  '3223322232323232'
])

// The horizontal joints align with the courses at y = 5 and 10.
encode('block/stacked_stone',rock,[
  '1111111111111111',
  '1235652145542352',
  '1344543145441341',
  '1234423034431331',
  '1223211023321231',
  '1101111000001121',
  '1354431455324651',
  '2454421444323542',
  '3433210344323442',
  '2223211123212321',
  '1100011110000001',
  '1455665421345521',
  '2444544330553442',
  '2234433321444431',
  '4223232210223321',
  '2122111001121211'
])
encode('block/stacked_stone_top',rock,[
  '2222222222222222',
  '2455554332445532',
  '2556654431466653',
  '2554545430455443',
  '2435545430554543',
  '2344454320455433',
  '2344433211433322',
  '2112110010011122',
  '2345552155454432',
  '2466543055565542',
  '2544543044545443',
  '2545543045545443',
  '2445433143445542',
  '2333332034434332',
  '2223221123333222',
  '2222222222222222'
])
encode('block/barren_loam',loam,[
  '3423322133544323',
  '2234123323423122',
  '3224433761212234',
  '3442332612432433',
  '4123344224443132',
  '3212331133233563',
  '3543213242312161',
  '2431234532432232',
  '3232444331323423',
  '2323321133442721',
  '3246722223422612',
  '3346125432213323',
  '4232343311243442',
  '3123432123466333',
  '2332123344211224',
  '2333221422234334'
])

const local = name=>'alkimicraft:block/'+name
const mc = name=>'minecraft:block/'+name
function save(name, data) {
  writeFileSync(new URL('../src/main/resources/assets/alkimicraft/models/'+name+'.json',import.meta.url),data+'\n')
}
function model(name,textures,elements) {
  const parts=elements.map(e=>'    '+JSON.stringify(e)).join(',\n')
  save(name.includes('/')?name:'block/'+name,[
    '{','  "parent": "minecraft:block/block",','  "textures": '+JSON.stringify(textures)+',',
    '  "elements": [',parts,'  ]','}'
  ].join('\n'))
}
// Default face UVs are a crop at world scale. Use false for hidden faces.
function box(from,to,material,overrides={},rotation) {
  const faces={}
  for(const dir of ['north','south','west','east','up','down']){
    const id=overrides[dir]??material
    if(id) faces[dir]={texture:'#'+id}
  }
  return {from,to,rotation,faces}
}
save('block/barren_loam',JSON.stringify({parent:mc('cube_all'),textures:{all:local('barren_loam')}},null,2))
encode('block/sedimentary_rock','7e5a47 926e56 ab8868 b79876 c7ac82 d4bd92 e1cb9d ead9ae',[
  '6667766766666766',
  '5656666665566666',
  '4555554445555554',
  '1221101112211111',
  '3454444443454444',
  '4556566655555565',
  '5555556655445555',
  '4544455554444434',
  '3444444444443433',
  '5666766666776655',
  '5556666656666555',
  '3455444444555444',
  '0111221100011211',
  '3444554443344433',
  '5555666555555545',
  '4455555444544444'
])
save('block/sedimentary_rock',JSON.stringify({parent:mc('cube_bottom_top'),textures:{
  side:local('sedimentary_rock'),top:mc('sandstone_top'),bottom:mc('sandstone_bottom')
}},null,2))

// Connected roots remain directional. Only the four sides parallel to the
// branch show its trace. The two offsets separate these decals from the soil.
const empty='................'
encode('block/root_trace','544034 684e39 876544 a88557 c29f69 d6b77e',[
  '..12............',
  '441122..........',
  '320.34..........',
  '.....2..........',
  empty,
  empty,
  empty,
  empty,
  empty,
  '......33........',
  '.....342123.....',
  '.....231432.....',
  '.....4..23......',
  '........3.......',
  empty,empty
])
const rootSkin={root:local('root_trace'),particle:local('sand_clods')}
function decal(from,to,sides) {
  const faces={}
  for(const [side,[uv,rotation]] of Object.entries(sides)) faces[side]={texture:'#root',cullface:side,uv,rotation}
  return {from,to,faces}
}
// Small knots have a 6 x 6 patch at the bottom of the same sprite.
const center=[[5,8,11,14]]
model('rooted_sand',rootSkin,[
  decal([-.025,5,5],[16.025,11,11],{east:center,west:center}),
  decal([5,-.025,5],[11,16.025,11],{up:center,down:center}),
  decal([5,5,-.025],[11,11,16.025],{north:center,south:center})
])
model('poplar_branch',rootSkin,[
  decal([-.065,6,0],[16.065,10,6],{west:[[0,0,6,4]],east:[[6,0,0,4]]}),
  decal([6,-.065,0],[10,16.065,6],{up:[[0,0,6,4],90],down:[[0,0,6,4],270]})
])
const courses=[]
for(let i=0;i<3;i++){
  const inset=i+1
  courses.push(box([inset,5*i,inset],[16-inset,5*i+5,16-inset],'rock',{up:'top',down:i===0 && 'rock'}))
  model('stone_pile_'+(i+1),{rock:local('stacked_stone'),top:local('stacked_stone_top'),particle:'#rock'},courses)
}

function rim(min,base,top,width,wall,lip,overhang) {
  const max=16-min
  const sides={up:lip,down:overhang && wall}
  return [
    ...[min,max-width].map(z=>box([min,base,z],[max,top,z+width],wall,sides)),
    ...[min,max-width].map(x=>box([x,base,min+width],[x+width,top,max-width],wall,
      {...sides,north:false,south:false}))
  ]
}
model('stone_mortar',{rock:local('quarried_stone'),bed:mc('tuff'),lip:mc('polished_andesite'),
  pestle:mc('basalt_side'),particle:'#rock'},[
  box([3,0,3],[13,4,13],'rock',{up:'bed'}),
  ...rim(2,4,9,2,'rock','lip',true),
  box([5.5,4,6.5],[8.5,15,9.5],'pestle',{}, {origin:[7,5.5,8],axis:'z',angle:-22.5})
])

// Planed boards, dark joints, and two through pegs under the lintel.
encode('block/press_wood','352d2b 4b3932 614c40 77604c 896f55 a18967 b59972 cbb284 8a4b35 b36942',[
  '3334444444333344',
  '4554445555444544',
  '2323333322223322',
  '1212322233222121',
  '8983444353343988',
  '3233333434333332',
  '4234455555544443',
  '3223333334433322',
  '2233333222233332',
  '3344444544444343',
  '4343433333333443',
  '3244433433343343',
  '3233344434433433',
  '2123322222222322',
  '3333433344444333',
  '2233332333222322'
])
encode('block/press_glass','263b43 3e5961 537379 708f8d 9fb5a7 c1c8ac',[
  '2223232223222222',
  '2322223232222332',
  '3322232233222223',
  '3222222232233322',
  '2233322322223222',
  '2322322222232322',
  '3222222332222223',
  '2232332222232233',
  '2222222223222222',
  '2222235543222222',
  '2222234443222222',
  '2222245...322222',
  '222223...4322222',
  '222223....322222',
  '2222223332222222',
  '2222222222222222'
])
const wood={wood:local('press_wood'),frame:local('branchwood'),edge:mc('dark_oak_planks'),
  light:local('rack_sticks'),pin:mc('stripped_dark_oak_log'),particle:'#wood'}
const openEnds={down:false,up:false}
function upright(x) {
  const el=box([x,1,4],[x+3,13,12],'frame',openEnds)
  for (const dir of ['north','south']) el.faces[dir].uv=[0,1,3,13]
  return el
}
const press=[
  box([0,0,2],[16,1,14],'wood'),
  upright(0),upright(13),
  box([0,13,3],[16,15,13],'wood',{up:'light'}),
  box([3,6,3],[13,8,13],'edge',{up:'light'}),
  box([3,15,7],[13,16,9],'pin',{down:false})
]
model('plume_press',wood,press)
for(const closed of [false,true]){
  const y=closed?9:10
  const ram=[
    box([6,y+1,6],[10,13,10],'pin',openEnds),
    box([3,y,3],[13,y+1,13],'wood')
  ]
  if(closed) ram.push(box([4,8,4],[12,9,12],'wet',openEnds))
  model(closed?'press_closed':'press_open',{...wood,wet:mc('cyan_terracotta')},ram)
  if(!closed) model('item/plume_press',wood,[...press,...ram])
}
const residue=box([5,7,1],[11,9,3],'dry')
for (const face of Object.values(residue.faces)) face.uv=[8,3,14,5]
residue.faces.east.uv=residue.faces.west.uv=[8,3,10,5]
model('press_out',{dry:local('branch_fiber')},[residue])
const bowl=[box([4,1,4],[12,2,12],'edge',{down:false}),...rim(4,2,5,1,'wood','light',false)]
for(const e of bowl){e.from[2]-=2; e.to[2]-=2}
model('press_bowl',wood,bowl)
// A cutout for the vessel keeps all three levels visible through the glass.
const glass=box([5,1,5],[11,5,11],'glass',{down:false})
glass.faces.up.uv=[5,0,11,6]
model('press_bottle',{glass:local('press_glass')},[glass,box([6,5,6],[10,6,10],'glass',openEnds)])
for(let fill=1;fill<=3;fill++){
  const water={water:local('press_glass')}
  const surface=box([5,2,3],[11,2+fill-.1,9],false,{up:'water'})
  const liquid=box([5.5,2,5.5],[10.5,2+fill,10.5],'water',{up:fill!==3 && 'water',down:false})
  for(const side of ['north','south','east','west']) liquid.faces[side].uv=[0,0,5,fill]
  if(liquid.faces.up) liquid.faces.up.uv=[5,0,10,5]
  model('press_bowl_'+fill,water,[surface])
  model('press_bottle_'+fill,water,[liquid])
}

const rails=[
  ...[0,14].map(z=>box([0,0,z],[16,3,z+2],'wood',{up:'frame'})),
  ...[0,14].map(x=>box([x,0,2],[x+2,3,14],'wood',{up:'frame',north:false,south:false}))
]
model('item/brush_barrier',wood,rails)
model('brush_barrier',wood,[box([0,0,0],[14,3,2],'wood',{up:'frame'})])

// Keep the scatter inside the original 10px patch, leaving its margins transparent.
for(const [name,palette,patch] of [
  ['glasswort','5c3b36 935246 b97654 dba979',[
    '..........','..31......','..10...2..','......10..','..........',
    '....21....','....00....','..2....31.','..0....10.','..........']],
  ['resurrection_grass','574733 856940 b3945b d5bd83',[
    '..........','...3......','..20...32.','..0....1..','..........',
    '....23....','.2..1...2.','.10....30.','.......0..','..........']]
]){
  const blank='.'.repeat(16), pad=[blank,blank,blank]
  encode('block/'+name+'_sown',palette,[...pad,...patch.map(row=>'...'+row+'...'),...pad])
  model(name+'_sown',{seed:local(name+'_sown'),particle:'#seed'},[
    {from:[3,0,3],to:[13,.6,13],faces:{up:{texture:'#seed',tintindex:0}}}
  ])
}

for(const ready of [false,true]){
  const beads=[]
  for(const [x,y] of [[5,10],[11,8]]){
    const r=ready?1:.5
    const body=box([x-r,y-r,5-r],[x+r,y+r,5+r],'dew')
    for(const face of Object.values(body.faces)) face.uv=ready?[8,8,10,10]:[6,9,7,10]
    beads.push(body)
    if(ready){
      const tip=box([x-.5,y+1,4.5],[x+.5,y+2,5.5],'dew',{down:false})
      for(const face of Object.values(tip.faces)) face.uv=[8,9,9,10]
      beads.push(tip)
    }
  }
  model('plume_beads_'+(ready?'ready':'forming'),{dew:'alkimicraft:item/soot_dew'},beads)
}
