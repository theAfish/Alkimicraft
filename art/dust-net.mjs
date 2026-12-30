// The centre 12 columns repeat vertically so stacked panels share a weave.
// The strips on the left and right wrap around the stakes as lashings.
import { encode } from './pixels.mjs'
import { cord } from './workshop-palette.mjs'

const rope = [
  '..2...2...3.....',
  '32.3.2.1.3.2.323',
  '21..2...3...2.21',
  '10.2.3.2.2.3.201',
  '..1...2...2.....',
  '...2.1.3.1.3.1..',
  '....2...2...2...',
  '23.3.2.1.3.2.132',
  '111...2...2...11',
  '...2.3.2.1.2.3..',
  '....1...2...2...',
  '...1.2.1.2.2.1..',
  '322...1...2...23',
  '21.2.3.1.2.2.121',
  '10..1...2...1.01',
  '...1.2.3.2.1.2..'
]
const palette = cord + ' 302e33 454247 5a5658 746f6c'
for (let stage = 0; stage <= 4; stage++) {
  const grid = rope.map((row, y) => [...row].map((pixel, x) => {
    if (!stage || x < 2 || x > 13) return pixel
    // Clumps build up in the lower diamonds first, leaving holes in the weave.
    const level = 16 - y + (x * 7 + y * 3) % 5 - 2
    if (level > 4 * stage || (pixel === '.' && (x + y * 7) % 4 === 0)) return pixel
    const dark = (x * 13 + y * 7 + x * y) % 3
    return String((pixel === '.' ? 4 : 5) + dark)
  }))
  encode('block/dust_net_' + stage, palette, grid)
}
