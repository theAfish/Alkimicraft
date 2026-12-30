// Verify world-space pixel density using the actual PNG dimensions, not just
// normalized UV rectangles. A rotated face swaps axes. A rotated part does not.
import { readdirSync, readFileSync, existsSync } from 'node:fs'
import { span } from './texels.mjs'
import { fileURLToPath } from 'node:url'
import { join } from 'node:path'

const root = fileURLToPath(new URL('../src/main/resources/assets/alkimicraft/',import.meta.url))
const files = readdirSync(join(root,'models'),{recursive:true}).filter(f=>f.endsWith('.json'))
const sizes = new Map()
function size(id, textures) {
  for(let i=0;id?.startsWith('#') && i<12;i++) id=textures[id.slice(1)]
  if(id==='minecraft:block/water_flow') return [32,32]
  if(!id?.startsWith('alkimicraft:')) return [16,16]
  if(!sizes.has(id)){
    const file=join(root,'textures',id.split(':')[1]+'.png')
    const png=readFileSync(file)
    const w=png.readUInt32BE(16), h=png.readUInt32BE(20)
    const animation=existsSync(file+'.mcmeta') && JSON.parse(readFileSync(file+'.mcmeta')).animation
    sizes.set(id,animation?[animation.width??w,animation.height??w]:[w,h])
  }
  return sizes.get(id)
}
const models = new Map(files.map(f=>[f.replaceAll('\\','/').slice(0,-5),JSON.parse(readFileSync(join(root,'models',f)))]))
const issues=[], scaled=[]
let count=0
for(const [name,model] of models){
  let m=model, textures={...m.textures}
  while(!m.elements && m.parent?.startsWith('alkimicraft:')) {
    m=models.get(m.parent.split(':')[1])
    if(!m) throw Error('Missing parent for '+name)
    textures={...m.textures,...textures}
  }
  let bad=0, other=0, worst=1
  for(const el of m.elements??[]) for(const [side,f] of Object.entries(el.faces)) {
    const [w,h]=span(el,side,f.rotation)
    if(!w || !h) throw Error('Degenerate face '+name+' '+side)
    const [sx,sy]=size(f.texture,textures)
    // Implicit UVs come from the original cuboid before any rotation or rescale.
    const [u,v,r,b]=f.uv??[0,0,...span({from:el.from,to:el.to},side)]
    const x=Math.abs(r-u)*sx/(16*w), y=Math.abs(b-v)*sy/(16*h)
    // The stacked item and its edges have the same miniature scale on the full-size rack.
    const item=/^block\/drying_rack_(wet|dry)[1-4]$/.test(name) && /^#(wet|dry)(Edge)?$/.test(f.texture)
    const expected=item?16/10:1
    if (f.uv?.some(n=>n<0 || n>16)) throw Error('Out-of-bounds UV '+name)
    count++
    if(Math.abs(x-y)>.001 || !x || !y){
      worst=Math.max(worst,x/y,y/x)
      bad++
    } else if(Math.abs(x-expected)>.002) other++
  }
  if(bad) issues.push([name,bad,worst.toFixed(2)])
  if(other) scaled.push([name,other])
}
for(const [name,bad,ratio] of issues) console.error(name,bad,'stretched faces, worst',ratio)
console.log(models.size,'models,',count,'faces including local inheritance,',issues.length,'models with stretched pixels')
if(scaled.length) console.log('Uniform non-unit scale:',scaled.map(([s,n])=>s+' ('+n+')').join(', '))
if(issues.length || scaled.length) process.exitCode=1
