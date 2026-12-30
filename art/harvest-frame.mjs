// Eight pixels of split wood, followed by end grain, rope, leather and flint.
import { pixels, axes } from './texels.mjs'
import { encode } from './pixels.mjs'
import { writeFileSync } from 'node:fs'

const wood = '352c2c 473b36 5d493e 79604d 937557 b59974'
const rope = '664d39 83694f ad9064 d9c095'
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
// Select the material swatch, then cut the exact number of texels for each face.
const end=[8,0], peg=[12,0], drum=[8,4], strap=[12,10], edge=[8,10]
function box(from,to,material,overrides={},rotation) {
  const el={from,to,...(rotation && {rotation}),faces:{}}
  for(const [dir,[u]] of Object.entries(axes)){
    const patch=overrides[dir]??material
    if(!patch) continue
    const [x,y,grain]=patch
    el.faces[dir]=pixels(el,dir,'frame',x,y,u===grain?90:0)
  }
  elements.push(el)
}

// Rollers have a single drum with a wound surface. The moving line and
// knife are still drawn independently by HarvestFrameRenderer.
for(const x of [4,12]) {
  const wood=[x===4?0:4,0,1]
  box([x-2,0,2],[x+2,2,14],[wood[0],0,2],{north:end,south:end})
  box([x-1.5,2,7],[x+1.5,9,11],wood,{up:false,down:false})
  box([x-2.5,11,6],[x+2.5,15,10],drum,{west:peg,east:peg,down:false})
}
box([1,9,7],[15,11,11],[0,1,0],{west:end,east:end})
box([.5,12,7],[15.5,14,9],[4,1,0],{west:peg,east:peg})
box([7,12,9],[9,14,14],[0,4,2],{north:false,south:peg})
box([7,8,12],[9,12,14],strap,{up:false})
box([6,7,14],[10,9,16],[0,4,0],{west:end,east:end})
box([6,8.5,6],[10,10.5,7],edge,{south:false})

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
