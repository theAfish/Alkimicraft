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
export function encode(name, palette, rows) {
  const height = rows.length, width = rows[0].length, stride = width * 4 + 1
  // A palette entry may include an alpha channel for translucent materials.
  const colors = palette.split(' ').map(c => parseInt(c.length === 8 ? c : c + 'ff',16))
  const pixels = Buffer.alloc(height * stride)
  rows.forEach((row,y) => {
    if (row.length !== width) throw Error(name + ': ' + row)
    for (let x=0; x<width; x++) {
      if (row[x] === '.') continue
      const index = parseInt(row[x],36)
      if (!colors[index]) throw Error(name + ': ' + row[x])
      pixels.writeUInt32BE(colors[index], stride*y + 1 + 4*x)
    }
  })
  const file = join(textures, name + '.png')
  mkdirSync(dirname(file), {recursive:true})
  writeFileSync(file,Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),
    chunk('IHDR',Buffer.concat([num(width),num(height),Buffer.from([8,6,0,0,0])])),
    chunk('IDAT',deflateSync(pixels)),chunk('IEND',Buffer.alloc(0))]))
}
