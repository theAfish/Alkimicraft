// Eight pixels of split wood, followed by end grain, rope, leather and flint.
import { encode } from './pixels.mjs'
import { writeFileSync } from 'node:fs'

const wood = '452e28 61402e 875538 a46d41 be8854 dfae6e'
const rope = '715240 997450 c69b62 f1dcab'
const flint = '272633 464452 646679 878e9f c4cdd0'
encode('block/harvest_frame', [wood, rope, flint].join(' '), [
  '4332412354433211',
  '4321522342132541',
  '4321521343132140',
  '5321421344321100',
  '4531320389897798',
  '4531321387879867',
  '3421432398987678',
  '3420531387878989',
  '3520531298987678',
  '5431421376768676',
  '53314213abbb5332',
  '43214213cbca3221',
  '43213212bccc2110',
  '43314112cdcb4311',
  '53314212eddd3221',
  '43214223bcec2110'
])

const elements = []
const uv = (u, v, w, h, rotation = 0) => ({
  texture: '#frame', uv: [u, v, u + w, v + h], ...(rotation && { rotation })
})
const end = uv(8, 0, 4, 4), peg = uv(12, 0, 4, 4)
const shaft = uv(0, 4, 3, 5), drum = uv(8, 4, 4, 6), cord = uv(12, 4, 4, 5)
const strap = uv(12, 10, 4, 6), edge = uv(8, 10, 4, 6)
function box(from, to, side, overrides = {}, rotation) {
  const faces = {}
  for (const dir of ['north', 'east', 'south', 'west', 'up', 'down']) {
    const face = overrides[dir] ?? side
    if (face) faces[dir] = face
  }
  elements.push({ from, to, ...(rotation && { rotation }), faces })
}

// Runners, braced legs and windlasses. The two ropes leave towards -Z at Y=13.
for (const x of [4, 12]) {
  const leg = x === 4 ? 2 : 11
  const cut = x === 4 ? 0 : 4
  box([leg - 1, 0, 2], [leg + 4, 2, 14], uv(cut, 2, 2, 12, 90), {
    north: end, south: end, up: uv(cut, 2, 4, 12), down: uv(4, 1, 4, 12)
  })
  box([leg, 2, 7], [leg + 3, 9, 11], uv(cut, 4, 3, 7), { up: false, down: false })
  for (const d of [-1, 1]) {
    const z = 9 + d * 3.5
    box([leg + .5, 1.3, z - .75], [leg + 2.5, 6.7, z + .75], shaft,
      { up: end, down: end }, { origin: [leg + 1.5, 4, z], axis: 'x', angle: -45 * d })
  }
  box([leg - .25, 5.5, 6.75], [leg + 3.25, 7, 11.25], cord)
  box([x - 1.5, 11.5, 6.5], [x + 1.5, 14.5, 9.5], drum, { west: false, east: false })
  for (const dx of [-2, 2]) {
    box([x + dx - .5, 11, 5.5], [x + dx + .5, 15.5, 10.5], strap,
      { west: end, east: end, up: uv(2, 4, 1, 5) })
  }
}
box([1, 9, 7], [15, 11, 11], uv(0, 1, 2, 14, 90),
  { west: end, east: end, up: uv(0, 1, 4, 14, 90), down: uv(4, 1, 4, 14, 90) })
// The axle is visible between and outside the reels.
for (const [left, right] of [[.5, 1.5], [6.5, 9.5], [14.5, 15.5]]) {
  box([left, 12, 7], [right, 14, 9], strap, { west: peg, east: peg })
}
// Hand crank on the rear and the spare chipped blade strapped to the front.
box([7, 12, 9], [9, 14, 13.5], shaft, { north: false, south: peg })
box([7, 7.5, 11.5], [9, 12, 13.5], strap, { up: false })
box([6, 7, 13.5], [10, 9, 15.5], uv(0, 4, 2, 4, 90), { west: end, east: end })
box([6, 8.5, 6.25], [10, 10.5, 7], edge, { south: false, west: false, east: false })
for (const x of [5, 10]) box([x, 8.5, 6], [x + 1, 10.75, 7], strap, { south: false })

const model = new URL('../src/main/resources/assets/alkimicraft/models/block/harvest_frame.json', import.meta.url)
const parts = elements.map(part => JSON.stringify(part)).join(',\n    ')
writeFileSync(model, `{
  "parent": "minecraft:block/block",
  "textures": {
    "particle": "#frame",
    "frame": "alkimicraft:block/harvest_frame"
  },
  "elements": [
    ${parts}
  ]
}
`)
