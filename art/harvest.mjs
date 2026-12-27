import { encode } from './pixels.mjs'

// The lower red-brown mat hangs together when lifted. Only a few gold capsules remain.
encode('item/moss', '30242a 503336 69443e 875342 aa6240 ce783b f5b950 985034', [
  '................',
  '................',
  '........6..5....',
  '.....54.35.3....',
  '...4524342445...',
  '..534745353236..',
  '..245343474242..',
  '.43312423453475.',
  '.24543313234132.',
  '.32124432212230.',
  '..023122210230..',
  '...1101010010...',
  '....0..1..0.....',
  '.......0........',
  '................',
  '................'
])

const rows = Array.from({length: 32}, (_, y) => Array.from({length: 64}, (_, x) => {
  if (y < 18) return '012132'[(y + x * 2) % 6]
  if (y < 25) return [5, 6, 13, 14].includes(x) ? '2' : '455676'[(y * 3 + x) % 6]
  return y === 27 ? 'b' : '889989a8'[(x + y * 3) % 8]
}).join(''))
encode('entity/harvest_frame', '8e6d45 b99c68 dcc292 f4deb1 533322 845439 a87745 c59158 41404c 656373 878793 cbcbd3', rows)
