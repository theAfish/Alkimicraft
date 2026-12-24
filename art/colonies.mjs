// The mesh chooses four 8px quarters from this sheet. The base sprite stays
// at 16px per block. Row pairs contain four different hand-picked grain patterns.
import { encode } from './pixels.mjs'

const patterns = [
  ['23211233','11233221','22132321','11212213','23321222','33123112','22012322','11121133'],
  ['12233211','33232100','22301132','23122323','31132212','22111331','11232212','21321023'],
  ['32102132','12111012','23322111','11223321','32122232','33312121','22132310','12113221'],
  ['32211312','23211213','12133122','11322132','23123301','21011121','12321322','22233211']
]
const palettes = {
  cindermoss: '342629 4d3032 6b4240 88523d',
  rock_lichen: '6b462d 915926 bf782f de9836',
  sand_crust: '243c36 325744 477959 74975b'
}
const width = [0, 2, 4, 5, 7]
for (const [name, palette] of Object.entries(palettes)) {
  const sheet = Array.from({length:64}, () => Array(128).fill('.'))
  for (let k = 0; k < 4; k++) {
    const pattern = patterns[k]
    for (let tile = 1; tile <= 25; tile++) {
      const w = width[Math.floor(tile / 5)], h = width[tile % 5]
      const i = 32*k + tile
      for (let v = 0; v < 8; v++) for (let u = 0; u < 8; u++) {
        const grain = pattern[v][u]
        // Preserve the exact width on the seam. Feather the two interior edges.
        const fringe = u===7 || v===7 ? 0 : grain==='1' ? -1 : grain==='3' ? 1 : 0
        const arm = w && v < w + fringe || h && u < h + fringe
        if (tile!==25 && !arm) continue
        const rim = tile!==25 && v >= w-1 && u >= h-1
        sheet[8*(i>>4)+v][8*(i&15)+u] = rim ? '0112'[+grain] : grain
      }
    }
  }
  encode('block/colonies/'+name,palette,sheet)
}
