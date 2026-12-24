// Original 16px block sprites. Run from anywhere with Node 22+.
// Coordinates are in texture pixels, so the last plant row sits exactly on the ground.
import { mkdirSync, writeFileSync } from 'node:fs'
import { crc32, deflateSync } from 'node:zlib'
import { fileURLToPath } from 'node:url'
import { dirname, join } from 'node:path'
const textures = fileURLToPath(new URL('../src/main/resources/assets/alkimicraft/textures/', import.meta.url))
const num = v => { const b = Buffer.alloc(4); b.writeUInt32BE(v); return b }
function chunk(tag, data) {
  const body = Buffer.concat([Buffer.from(tag), data])
  return Buffer.concat([num(data.length), body, num(crc32(body))])
}
function encode(name, palette, rows) {
  const colors = palette.split(' ').map(c => parseInt(c + 'ff',16))
  const pixels = Buffer.alloc(16 * 65)
  if (rows.length !== 16) throw Error(name)
  rows.forEach((row,y) => {
    if (row.length !== 16) throw Error(name + ': ' + row)
    for (let x=0; x<16; x++) {
      if (row[x] === '.') continue
      const index = parseInt(row[x],36)
      if (!colors[index]) throw Error(name + ': ' + row[x])
      pixels.writeUInt32BE(colors[index], 65*y + 1 + 4*x)
    }
  })
  const file = join(textures, name + '.png')
  mkdirSync(dirname(file), {recursive:true})
  writeFileSync(file,Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),
    chunk('IHDR',Buffer.concat([num(16),num(16),Buffer.from([8,6,0,0,0])])),
    chunk('IDAT',deflateSync(pixels)),chunk('IEND',Buffer.alloc(0))]))
}
const grid = () => Array.from({length:16},()=>Array(16).fill('.'))
function sprite(path, colors, design, position='bottom') {
  const map = grid(), rows = design.trim().split(/\s+/)
  const width = Math.max(...rows.map(s=>s.length))
  if (width>16 || rows.length>16) throw Error(path+': invalid dimensions')
  const x = Math.floor((16-width)/2), y = position==='bottom' ? 16-rows.length : Math.floor((16-rows.length)/2)
  rows.forEach((line,j)=>[...line].forEach((pixel,i)=>map[y+j][x+i]=pixel))
  encode(path,colors,map)
}
function species(id, colors, seed, frames, layer='bottom') {
  sprite('item/'+id,colors,seed,'center')
  frames.forEach((frame,n)=>sprite('block/'+id+'_'+n,colors,frame,layer))
}

// Dark bracts, paired ochre anthers. The bud stays small against the ash.
species('emberbud','392f32 524448 78615a 9c8164 893d24 cc5728 ea892e ffcc55',`
......23.
.....2761
.....4650
..63..40.
.3720....
.451..32.
.01..2650
.....540.
`,[
`
..5..
.214.
.1203
..01.
`,`
....5..
.3.652.
.2154.3
..14221
..210..
...00..
`,`
.....6....
....754.6.
..3.6554..
..214541.3
3..1221.21
.321.1221.
..101101..
....00....
`,`
.......7.....
....6.67.6...
....5567.5...
.....46754...
..3..25441.32
..221.114021.
3..120.1021..
.321.21210.3.
..012.10221..
....11010....
......00.....
`])

// A cutout carpet seen vertically. Tiny rust pinheads appear only on the ripe cushion.
species('cindermoss','36272a 503336 69443e 875342 aa6240 ce783b f5b950',`
...45....
..463..4.
..21..53.
.3....1..
....45..3
.42.521..
.21..1.4.
`,[
`
..3..
.21.2
.1321
....3
`,`
....2....
..32.33..
.232213.2
..122.13.
3.121320.
.21...2..
.....21..
`,`
.....3..2...
...32..321..
..2132132.3.
.322122.2123
..21.231132.
3212312.01..
.21132.2132.
..321.2312..
.12.213.1.3.
.....2...2..
`,`
.......23.......
...23.23211.3...
..36430222321...
.2352121.232.32.
.211122.3211361.
3.2301233311252.
..332213210012..
.221121231.2112.
..13.331023331..
...3.211342211..
.23.12023612.3..
..23311215213...
...111..212.....
......23.1......
.......2........
`], 'center')

// A tussock with narrow, interrupted cream awns. A low stubble remains after cutting.
species('plumegrass','484626 696532 8b843d a6984d 896034 b58a49 d5bb77 f4e1aa',`
.......7..
......65..
.6..7.4...
.55.6...7.
..4.5..64.
....4..4..
.76...5...
..4....4..
`,[
`
..2..
3.1.3
.212.
..01.
`,`
......3.
..3..2..
..1..1.3
3.2.12.2
.211112.
..1020..
..0100..
`,`
.......6..
...6..55..
..55..4...
..4...4..3
..5..5..2.
3.4..4..1.
.2.4.4.2.3
.1.5.2122.
.211111.3.
..112012..
...1001...
...0100...
`,`
..........7...
.........76...
....7...766...
...76...65...7
..76....5...76
..65...54..76.
..5....4...5..
..4.3..4..54..
.34.1..5..4..3
..25.2.4.4..2.
..14.1.1.422..
3..2521121..3.
.22111211132..
...1101011....
....01001.....
`])

// The fleshy leaf cutting grows into a squat rosette. A single flower opens above it.
species('ochre_rosette','303b35 496054 68826a a2ad78 8e4837 bf603d e38b43 ffce77 ffe4a5',`
.......65.
......6324
.....63220
..54.33210
..3212210.
5.321210..
4321210.54
.42110.320
..100.110.
...4......
`,[
`
5..3..5
.32132.
..101..
`,`
...53.5..
.5.2321.5
.2312123.
532121235
..01110..
`,`
......65.....
......4......
..5.5.1.54...
.432132132.5.
..5322121231.
53.0123210.35
.43221212234.
...1010101...
`,`
.........6.....
........6876...
........575....
.......54......
.......4.......
..54.5.1.5..5..
..32432312432..
.5122123212215.
.4320132310234.
53.1321121231.5
.4322101012234.
...110121011...
......010......
`])

// Three small downward bells; blue tips turn to turquoise droplets at night.
const frost='304a49 45685c 638979 8eb8a2 517799 8db3c8 d6ecdf faf8df 3bbec0 98f4ee'
species('frostbell',frost,`
..6...5..
.531.62..
..10.41.3
.....0.21
.65....0.
.42.63...
....10...
`,[
`
.3..
.12.
.01.
`,`
....32.
...2..1
...1...
.3.2.3.
..121..
..001..
`,`
....23...
...2..1..
...1.55..
...2.64..
...1.....
...1..3..
.3.1.2...
.21121.3.
..10122..
...100...
`,`
......32....
.....2..1...
.....1.66...
....2..754..
....1.5656..
....2...8...
...31.......
..5.1..23...
.66.2.2..3..
.55411..66..
..8.11.5764.
3...01..89..
.23.11.32...
..110121....
...1001.....
`])
sprite('item/dewdrop',frost,`
....6....
....58...
...589...
...8984..
..879884.
.4898884.
.4888854.
..45854..
...444...
`,'center')

// A loose handful of ash with charcoal flakes. Keep its edge readable on dark ground.
sprite('item/plant_ash','25232a 36343d 4c4952 69646a 858083 a6a19c',`
.......44....
....3.4541...
.....342231..
...233413420.
..4332123210.
.254211322120
.32213422110.
01122101100..
..000.00..1..
`,'center')

// Same grain locations at every level. Warm sand pixels surface gradually as
// the darker inclusions are exhausted. The terrain generator chooses the base state.
const ash = [
  '272629 2e2d31 333235 39383b 424042 4c4949',
  '373335 454043 524b49 5d5551 75685b 968360',
  '5b5046 766659 8b795f 99866e b09b78 c6ad81',
  '928263 b19c72 c6b17f cdb989 d8c58f e4d49c'
]
for (let variant = 0; variant < 4; variant++) {
  let seed = 13578 + 931*variant
  const pick = n => {
    seed = (Math.imul(1664525,seed)+1013904223)>>>0
    return Math.floor(n*seed/4294967296)
  }
  const grains = grid()
  for (let y=0; y<16; y++) for (let x=0; x<16; x++) grains[y][x] = '1122222333'[pick(10)]
  for (let i=0;i<19;i++) {
    const x=pick(16),y=pick(16),bright=pick(2)
    grains[y][x] = bright ? '4' : '0'
    grains[y][(x+1)%16] = bright ? '3' : '1'
    if (pick(3)===0) grains[(y+1)%16][x] = bright ? '3' : '1'
  }
  for (let i=0;i<4;i++) grains[pick(16)][pick(16)] = '5'
  ash.forEach((palette,level)=>encode('block/ash_block'+(variant?'_'+variant:'')+(level?'_clean_'+level:''),palette,grains))
}
