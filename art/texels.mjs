// Minecraft face coordinates are normalized to 16 even for rectangular atlases.
// Work in native sprite pixels and in sixteenths of a block until the last step.
export const axes = {
  west:[2,1], east:[2,1], down:[0,2], up:[0,2], north:[0,1], south:[0,1]
}
export function span(element, side, rotation = 0) {
  const lengths = element.to.map((v,i) => Math.abs(v - element.from[i]))
  const r = element.rotation
  if (r?.rescale) for(let i=0;i<3;i++) {
    if ('xyz'[i] !== r.axis) lengths[i] /= Math.cos(r.angle * Math.PI / 180)
  }
  const dims = axes[side].map(i=>lengths[i])
  return rotation % 180 ? dims.reverse() : dims
}

export function pixels(element, side, texture, x=0, y=0, rotation=0, size=16) {
  const [w,h] = span(element,side,rotation)
  if (x<0 || y<0 || x+w>size+1e-6 || y+h>size+1e-6)
    throw Error(`UV overflow ${texture} ${side} at ${x},${y} + ${w}x${h}`)
  const uv = [x,y,x+w,y+h].map(p => +(16*p/size).toFixed(6))
  return {texture:'#'+texture,uv,...(rotation && {rotation})}
}
