// Count the source quads for the same states as BranchCamp.dense, before culling.
import { readFileSync } from 'node:fs'
import assert from 'node:assert/strict'

const root = new URL('../src/main/resources/assets/alkimicraft/', import.meta.url)
const cache = new Map()
function read(path) {
  if (!cache.has(path)) cache.set(path, JSON.parse(readFileSync(new URL(path+'.json', root))))
  return cache.get(path)
}
function parts(id,state) {
  const {multipart,variants}=read('blockstates/'+id)
  const refs=multipart ? multipart.filter(({when={}})=>Object.entries(when)
    .every(([k,v])=>v.split('|').includes(String(state[k])))).map(p=>p.apply)
    : [variants[Object.entries(state).map(([k,v])=>k+'='+v).join(',')]]
  return refs.map(({model,y=0})=>({
    name:model.split('/').at(-1),y,elements:read('models/'+model.split(':')[1]).elements
  }))
}
function faces(id,state) {
  return parts(id,state).flatMap(p=>p.elements).reduce((n,e)=>n+Object.keys(e.faces).length,0)
}
for (const [i,facing] of ['north','east','south','west'].entries()){
  for(let sticks=0;sticks<=16;sticks++){
    const [frame,...rows]=parts('stick_rack',{facing,sticks})
    assert.equal(frame.name,'stick_rack')
    assert.equal(frame.y,90*i)
    assert.equal(rows.length,Math.ceil(sticks/4))
    for(const [j,row] of rows.entries()){
      assert.equal(row.y,frame.y)
      assert.equal(row.elements.length,1)
      const [{from,to}]=row.elements
      assert.equal(from[1],2+j*2)
      assert.equal((to[2]-from[2])/2,Math.min(4,sticks-j*4))
    }
  }
  for(let tufts=0;tufts<=4;tufts++) for(let progress=0;progress<=6;progress++){
    const [frame,...bunches]=parts('drying_rack',{facing,tufts,progress})
    assert.equal(frame.name,'drying_rack')
    assert.equal(frame.y,90*i)
    assert.equal(bunches.length,tufts?1:0)
    if(!tufts) continue
    const [bunch]=bunches
    assert.equal(bunch.y,frame.y)
    const stage=progress===6?'dry':'wet'
    assert.equal(bunch.name,'drying_rack_'+stage+tufts)
    const item=read('models/item/'+(stage==='dry'?'':'wet_')+'plume_fiber')
    const piece=read('models/block/'+bunch.name)
    assert.equal(piece.textures[stage],item.textures.layer0)
    const sprites=bunch.elements.filter(e=>e.faces.east?.texture==='#'+stage)
    assert.equal(sprites.length,tufts)
    const unit=10/16
    for(const [j,{from,to,faces}] of sprites.entries()){
      assert.equal(to[2]-from[2],to[1]-from[1])
      assert.equal(to[1]-unit,12)
      assert.equal(to[0]-from[0],2*unit)
      assert.deepEqual(faces.east.uv,[0,0,16,16])
      assert.deepEqual(faces.west.uv,[16,0,0,16])
      assert.equal(faces.west.texture,faces.east.texture)
      if(j) assert.equal(from[0]-sprites[j-1].to[0],unit)
    }
    assert.equal(sprites[0].from[0]+sprites.at(-1).to[0],16)
    for(const e of bunch.elements.filter(e=>!e.faces.east)){
      assert.equal(e.from[0],sprites[0].from[0])
      assert.equal(e.to[0],sprites.at(-1).to[0])
      const [edge]=Object.values(e.faces)
      assert.equal(edge.texture,'#'+stage+'Edge')
      assert.equal(Math.abs(edge.uv[0]-edge.uv[2]),3*tufts-1)
    }
  }
}
const deck=faces('branch_deck',{axis:'x',down:false})
const wall=faces('wattle_wall',{axis:'x'})
const roof=faces('branch_roof',{facing:'north'})
const sticks=faces('stick_rack',{facing:'north',sticks:16})
const drying=faces('drying_rack',{facing:'north',tufts:4,progress:0})
assert.equal(deck,6)
assert.equal(wall,6)
assert.equal(faces('branch_post',{}),6)
assert.equal(faces('branch_beam',{axis:'x'}),6)
assert.ok(roof<=11 && sticks<=50 && drying<=66)
console.log('208 oriented rack states passed', {deck,wall,roof,sticks,drying})
console.log('Dense scene quads before culling:',1024*deck+256*(wall+roof+sticks+drying))
