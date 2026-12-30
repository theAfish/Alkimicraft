// The same square blank is seen on the blowpipe, on the shelf, and under
// the retort neck. Coordinates are in sixteenths of a block.
import { pixels } from './texels.mjs'

const signs = [-1,1]
const normals = [['west','east'],['down','up'],['north','south']]
const side = (axis, sign) => normals[axis][sign>0 ? 1 : 0]
const clean = v => +v.toFixed(6)

function element(parts, centre, radii, faces, rotation, lit) {
  const el = {
    from:centre.map((v,i)=>clean(v-radii[i])),
    to:centre.map((v,i)=>clean(v+radii[i])),
    ...(rotation && {rotation}), ...(lit && {shade:false}), faces:{}
  }
  for (const [dir, tile] of Object.entries(faces)) el.faces[dir] = pixels(el,dir,...tile)
  parts.push(el)
}

// Build the four planes of each band and four clipped corners. The inner
// return faces of the corners keep the outline visible at grazing angles.
function course(parts,x,z,base,end,r,cut,wall,bevel,inside,lit=false) {
  const mid=[x,(base+end)/2,z], h=(end-base)/2, d=cut/Math.SQRT2
  element(parts,mid,[r-cut,h,r],{north:wall,south:wall},null,lit)
  element(parts,mid,[r,h,r-cut],{west:wall,east:wall},null,lit)
  for(const sx of signs) for(const sz of signs) {
    const origin=[x+sx*(r-cut),mid[1],z+sz*(r-cut)]
    const centre=[...origin], depth=Math.min(.34,d)
    centre[0]+=sx*(d-depth/2)
    const faces={[side(0,sx)]:bevel,[side(0,-sx)]:inside,north:inside,south:inside}
    element(parts,centre,[depth/2,h,d],faces,{origin:origin.map(clean),axis:'y',angle:-45*sx*sz},lit)
  }
}

// FlaskModel tapers the top quarter and the foot at bake time. Inverting
// the bands on the blowpipe brings the narrow end back against the iron.
export function flaskBody(parts, [x,y,z], size, {skin='planes', solid=false, lit=false}={}) {
  const r=size/2, cut=size*.1125, half=r-cut
  const height=t=>y+(solid ? .5-t : t-.5)*size
  for(const [a,b,row,band] of [[0,.085,9,1],[.085,.17,10,1],[.17,.74,0,6],[.74,1,6,2.5]]) {
    const low=height(a), high=height(b), span=Math.abs(high-low)
    const uv=(u,v)=>[skin,u,v]
    const wall=solid?uv(1,8):uv(4-half,row+(band-span)/2)
    const bevel=solid?uv(2,2):uv(row>8?2:8,row)
    const reverse=solid?bevel:uv(row>8?4:10,row)
    course(parts,x,z,Math.min(low,high),Math.max(low,high),r,cut,wall,bevel,reverse,lit)
  }
  // The heel has an inner surface too. From above we see the thick tint
  // of the base through the walls, even when the flask is empty.
  if (!solid) {
    const level=height(.07)
    element(parts,[x,level,z],[half,0,half],{up:[skin,12-half,12-half]},null,lit)
  }
  const end=[skin,8,solid?0:7]
  const caps={up:end,down:end}
  element(parts,[x,y,z],[half,r,r],caps,null,lit)
  for(const sx of signs) {
    element(parts,[x+sx*(r-cut/2),y,z],[cut/2,r,half],caps,null,lit)
    for (const sz of signs) {
      const origin=[x+sx*half,y,z+sz*half]
      element(parts,origin,[cut/Math.SQRT2,r-.003,cut/Math.SQRT2],caps,
        {origin:origin.map(clean),axis:'y',angle:-45*sx*sz},lit)
    }
  }
}

// A level fill with four small vertical cuts. Cap only the outside of the
// diamond corners and recess their liquid surfaces slightly at the joins.
export function flaskFill(parts, x, z, base, height, radius, cut, row=8) {
  const half=radius-cut, y=base+height/2
  const top=['liquid',0,0], wall=['liquid',0,row]
  element(parts,[x,y,z],[half,height/2,radius],{north:wall,south:wall,up:top,down:top})
  for (const sx of signs) {
    element(parts,[x+sx*(radius-cut/2),y,z],[cut/2,height/2,half],
      {[side(0,sx)]:wall,up:top,down:top})
    for (const sz of signs) {
      const p=[x+sx*half,y,z+sz*half], d=cut/Math.SQRT2
      element(parts,p,[d,height/2-.012,d],{[side(0,sx)]:wall,up:top,down:top},
        {origin:p.map(clean),axis:'y',angle:-45*sx*sz})
    }
  }
}

// Body, shoulder and heel in the left half. Edge return and foot on the right.
// Small, broken highlights leave most of the transparent panes undisturbed.
export const facets = `
bbbaaabc64ed3321
bc7a99ab54fe4221
b7a999aa43fe4321
ba9999ab32ed3321
aa999acb3efe3221
dbbaacae22fe2211
bbbccbbbf5fe5542
ac6babba4eed4432
abbaabba3fedeee3
12120121d3ffff3d
34432e32efebbaee
ebaaabbedfbaabfd
ebaaaaeedbaaaafe
ebaaabaaefbaabfe
debbbabd3eeeeee3
eedddddf23322232`.trim().split(/\s+/)
