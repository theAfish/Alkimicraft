import { encode } from './pixels.mjs'
import { writeFileSync } from 'node:fs'

// The four quadrants of a bell share this membrane. Pale specks hang in the
// blue cavity between the descending veins. The last rows colour the fringe.
const body = `
1112233221112311
2123443432123422
3235554453234532
4346754456346654
5467865567468755
6579754468579766
7688754357468757
6798643446488667
5687633535577556
5576534943466456
4466423432355444
5457432323465445
6568543345586656
7879876576987787
989a9887789a8999
79a8765678a98767
  `.trim().split(/\s+/)

// A narrow wave travels down the membrane, followed by a quiet interval.
const frames = Array.from({length: 12}, (_, t) => body.map((row, y) =>
  row.replace(/[3-9]/g, (tone, x) => {
    const distance = Math.abs(y - (t*2 - 3) + (x%5 === 0 ? 1 : 0))
    return Math.min(10, +tone + Math.max(0, 3-distance)).toString(36)
  })))
encode('block/inverted_sac', '242541 2e3656 385472 477491 5396a3 68b6bb 80d6cf a2e6db bef4e1 d7fff0 f1fff9', frames.flat())
writeFileSync(new URL('../src/main/resources/assets/alkimicraft/textures/block/inverted_sac.png.mcmeta', import.meta.url),
  JSON.stringify({animation:{frametime:6, interpolate:true}})+'\n')
