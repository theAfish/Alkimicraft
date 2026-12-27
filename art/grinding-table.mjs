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
  particle: '#stone', stone: 'alkimicraft:block/millstone', bed: 'minecraft:block/andesite',
  seam: 'minecraft:block/deepslate', wood: 'minecraft:block/stripped_spruce_log',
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

// Four pegged trestle legs and the plank top.
for (const x of [1.5, 11.5]) {
  for (const z of [2.5, 10.5]) {
    box(base, [x, 0, z], [x + 3, 6, z + 3], 'wood', { up: false, down: 'dark' })
  }
  box(base, [x + .5, 2, 5.5], [x + 2.5, 3.5, 10.5], 'dark', { north: false, south: false })
}
box(base, [4.5, 4, 11], [11.5, 6, 13], 'dark', { west: false, east: false, up: false })
box(base, [1, 6, 2], [15, 8, 14], 'board', { down: 'dark' })

// A three-sided catch tray sits just below the outlet of the fixed stone.
box(base, [4, 5, 0], [12, 6, 3], 'dark', { up: 'grip' })
box(base, [4, 6, 0], [12, 7, .5], 'wood', { down: false })
for (const x of [4, 11]) box(base, [x, 6, .5], [x + 1, 8, 2], 'board', { down: false, south: false })
box(base, [6, 8, 1.5], [10, 10, 2], 'dark', { south: false })
box(base, [6.5, 8, 1], [9.5, 8.5, 1.5], 'wood', { south: false })

// Each slab is one horizontal slice of a stepped circle. Only the upper stone turns.
const slices = [[5, 2, 3], [3, 3, 5], [2, 5, 11], [3, 11, 13], [5, 13, 14]]
for (const [x, z, back] of slices) {
  const visible = { north: z < 8, south: back > 8 }
  function stone(parts, low, high, material, top) {
    box(parts, [x, low, z], [16 - x, high, back], material, {
      north: visible.north && material, south: visible.south && material, down: false, up: top
    })
  }
  stone(base, 8, 10, 'bed', false)
  stone(base, 10, 10.5, 'seam', false)
  stone(wheel, 10.5, 13, 'stone', 'stone')
}
box(wheel, [7.25, 13, 7.25], [8.75, 13.75, 8.75], 'dark', { up: 'wood', down: false })
box(wheel, [11, 13, 7], [13, 13.5, 9], 'dark', { down: false })
box(wheel, [11.25, 13.5, 7.25], [12.75, 16, 8.75], 'grip', { up: 'end', down: false })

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
