import { writeFileSync } from 'node:fs'
import { encode } from './pixels.mjs'

// Worn radial grooves, a dark feed hole north of the axle and a socket for the handle.
encode('block/millstone', '28262b 414046 565458 706d6a 85817b 9f978b b8b0a3 d1c7b5', [
  '3445344434533445',
  '4455454654534344',
  '3434566676654444',
  '3437654545476334',
  '4455434565456543',
  '3454353006554654',
  '4364544007554573',
  '3565544225362364',
  '3465344225521264',
  '3354565654554553',
  '3456455545464544',
  '4446634535436433',
  '3433665544666444',
  '4334456666633334',
  '3434543443543344',
  '3343445443444444'
])

const textures = {
  particle: '#stone', stone: 'alkimicraft:block/millstone', bed: 'alkimicraft:block/quarried_stone', wood: 'minecraft:block/stripped_spruce_log',
  board: 'minecraft:block/spruce_planks', dark: 'minecraft:block/dark_oak_planks',
  grip: 'minecraft:block/stripped_oak_log', end: 'minecraft:block/stripped_oak_log_top'
}
const base = [], wheel = []
function box(parts, from, to, material, overrides = {}) {
  const faces = {}
  for (const side of ['north', 'south', 'west', 'east', 'up', 'down']) {
    const texture = overrides[side] ?? material
    if (texture) faces[side] = { texture: '#' + texture }
  }
  parts.push({ from, to, faces })
}

// Two trestles, one catch tray. Keep the top and outlet coordinates in
// sync with GrindingTableRenderer so feed and tray contents stay visible.
for(const x of [1.5,11.5]) box(base,[x,0,3],[x+3,6,13],'wood',{up:false,down:'dark'})
box(base,[1,6,2],[15,8,14],'board',{down:'dark'})
box(base,[4,5,0],[12,6,3],'dark',{up:'grip'})
box(base,[4,6,0],[12,7,1],'wood',{down:false})
box(base,[6,8,1],[10,10,2],'dark',{south:false})

// Three slices give the mill its clipped corners. The darker joint is
// painted on the skirt instead of duplicating each slice for a thin seam.
for(const [x,z,back] of [[4,2,4],[2,4,12],[4,12,14]]){
  for(const upper of [false,true]){
    const skin=upper?'stone':'bed'
    box(upper?wheel:base,[x,upper?10:8,z],[16-x,upper?13:10,back],skin,{
      north:z<8 && skin,south:back>8 && skin,down:false,up:upper && skin
    })
  }
}
box(wheel,[11,13,7],[13,16,9],'grip',{up:'end',down:false})

function write(name, elements) {
  const file = new URL('../src/main/resources/assets/alkimicraft/models/' + name + '.json', import.meta.url)
  const parts = elements.map(part => JSON.stringify(part)).join(',\n    ')
  writeFileSync(file, `{
  "parent": "minecraft:block/block",
  "textures": ${JSON.stringify(textures)},
  "elements": [
    ${parts}
  ]
}
`)
}
write('block/grinding_table', base)
write('block/millstone', wheel)
write('item/grinding_table', [...base, ...wheel])
