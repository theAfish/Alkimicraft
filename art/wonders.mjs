// Original Ash Flats pixel art and block models. Regenerate with Node 22+:
//     node art/wonders.mjs
import { encode } from './pixels.mjs'
import { span } from './texels.mjs'
import './root-sacs.mjs'
import './root-item.mjs'
import { writeFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'

const root = fileURLToPath(new URL('../src/main/resources/assets/alkimicraft/', import.meta.url))
const ref = name => 'alkimicraft:block/' + name
function save(path, value) {
  // Keep generated geometry diffable with one element per line.
  const text = JSON.stringify(value).replaceAll('},{"from"', '},\n{"from"')
  writeFileSync(root + path + '.json', text + '\n')
}
const model = (id, value) => save('models/block/' + id, value)
const states = (id, variants) => save('blockstates/' + id, { variants })
const turn = id => [0, 90, 180, 270].map(y => ({ model: ref(id), y }))
const rows = (...patterns) => patterns.flatMap(s => s.trim().split(/\s+/))
const draw = (path, palette, pixels) => {
  const data = typeof pixels === 'function'
    ? Array.from({length:16}, (_,y) => Array.from({length:16}, (_,x) => pixels(x,y).toString(36)))
    : pixels
  if (data.length !== 16 || !data.every(row => row.length === 16)) throw Error(path + ': ' + data.join(' '))
  encode(path, palette, data)
}
function seed(id, palette, pixels) {
  draw('item/' + id, palette, rows(pixels))
  save('models/item/' + id, { parent: 'minecraft:item/generated', textures: {layer0:'alkimicraft:item/' + id} })
}

// The pale outer skin wears away to a smoky grey where it meets the ash.
const shell = '28272b 37363a 464447 575456 656160 756e68 867d72 968b7d a79c8a bab09c cdc2ac dfd5bf eee6d3'
seed('wind_organ_seed', shell, `
................
.............00.
..........00b80.
........00bba70.
.......0bba860..
......0ca87850..
.....0ba716850..
....0ba510870...
...0ba5007950...
...095106a730...
..0875579840....
..075679630.....
..03567530......
..0123300.......
...0000.........
................`)

// A detached cyst, opalescent sheath still trailing from the umbilicus.
seed('inverted_tree_seed', '19152f 38355a 50608a 6babb7 b8f0de ebfff5 976386 da8671 f5b584 ffe7a3', `
................
.....00000......
...004555400....
..0454333340....
..0432677630....
.053168997320...
.043167886230...
..03216561320...
..0232223320....
...03234320.....
...02003020.....
..020.03.020....
..03..02..03....
..0..020..02....
.....00....0....
................`)

// Speckled, compressed clods. Low contrast and occasional trapped root threads
// allow a player to build an uninterrupted wall with no artificial block borders.
const ash = '393637 423d40 4b4546 544d4c 5f5653 68605b 73675e 8b7867 a48c73'
const ashLayers = rows(`
3333323334445333
2244444322332223
3443355433223343
2322332334444433
4432322312223324
3322324433322244
2333332344444333
3434445322233344
3233333233222223
2222344434443233
3455433332333434
3323322212223343
2232223343344422
2333444554432333
4443323333333444
3322233222222333`)
function mottled(seed, canvas) {
  return (x,y) => {
    let n = (x + 137 * y + seed * 811) * 1664525
    n = Math.imul(n ^ (n >>> 15), 0x45d9f3b)
    const r = (n ^ (n >>> 16)) & 31
    return Math.max(0, Math.min(7, +canvas[y][x] + (r < 5 ? -1 : r > 27 ? 1 : 0)))
  }
}
function boundGrain(phase) {
  const base = mottled(4 + phase, ashLayers)
  return (x,y) => {
    const a=(x + phase*7)%16, b=(y + phase*5)%16
    if ((b===5 && a>=8 && a<=10) || (b===6 && a>=11 && a<=12) || (b===13 && a>=2 && a<=3)) return phase ? 5 : 6
    if ((b===4 && a===7) || (b===12 && a===4)) return phase ? 6 : 7
    return base(a,b)
  }
}
for (let phase=0; phase<2; phase++)
  draw('block/bound_ash' + (phase ? '_b' : ''), ash, boundGrain(phase))
draw('block/bound_ash_top', ash, mottled(6, rows(`
3333322233444333
3444432223344322
3443344432233343
2322334334344333
3322323312223324
4332324243322244
3444332344444333
3334445322233344
3243333213222213
2222344434443233
3355433332333434
3323322122233443
2242223343344422
2333444554432333
4443323333333444
3322233222232333`)))
function column(id, side, end) {
  model(id, {parent:'minecraft:block/cube_column',textures:{side:ref(side),end:ref(end)}})
}
column('bound_ash','bound_ash','bound_ash_top')
column('bound_ash_b','bound_ash_b','bound_ash_top')
states('bound_ash', {'':[...turn('bound_ash'),...turn('bound_ash_b')]})
save('models/item/bound_ash', { parent:ref('bound_ash') })

function axisBlock(id, palette, outer, core) {
  draw('block/' + id, palette, rows(outer))
  draw('block/' + id + '_end',palette,rows(core))
  column(id,id,id + '_end')
  states(id, {'axis=y':{model:ref(id)},'axis=z':{model:ref(id),x:90},'axis=x':{model:ref(id),x:90,y:90}})
}

// Dust settles across the shallow runners. Only a thin fracture shows through.
axisBlock('organ_channel',
  '322f32 393638 403c3e 484345 514b4a 5e5652 6e645c 807466 92836e',`
3322216412233332
2332216512332233
2223315513233222
3233315612323223
3343211652122233
3332221463223333
3222322164311233
2223333165212332
3332221154123333
2433211561233233
3323214612322222
2323215613332333
2232116523332232
2332165212333332
3322155222223332
3222216413233223`,`
2323215312233332
3332215412322233
2223315413233222
3243313512223333
3333221452222233
3322222452123332
3343212164322233
3322330165322332
2232221354223223
2323221442333223
3233213522322222
3323224513332323
2232115412332232
2322144222332332
3332135222233332
3222215313223323`)

// Cool highlights on the low blisters above the ash.
const frost = '16172b 222039 2e2a4a 3d375e 454c73 4e6582 58879b 6eb6bd 9be0d5 d7f7e3 ffffd8 78629b a588c4 d9b1cd f3b68c ffdf9d'
// Narrow, low contrast fibres run with the vein. The tiling row matches at
// every joint, with colour reserved for the thinner tissue and exposed ends.
axisBlock('inverted_root','181926 222235 2a2b41 34374d 3e455c 45596d 507683 659592 96c9bb',`
1233454332233221
1233454332233221
1233454322234321
1233454322234421
1233454322234421
1233554322234321
1234564322234321
1234544322233321
1235433322233321
1235433222333321
1234433222333421
1234433322333421
1234543322333421
1233444332333321
1233454332233221
1233454332233221`,`
1112222222222111
1123334433343211
1233445555543421
1234555444554331
2345555455554432
2345545666555442
2345446776544442
2345456787654442
2344456776545442
2344545665445432
2344544554455432
2345554444554432
1234555555544331
1233444555433321
1123333333333211
1112222222222111`)

// Match the compressed layers of bound ash exactly, with the vein replacing
// just the marked pixels. Glyphs 6 through a run from shadow to highlight.
function rootedAsh(id, lines, phase=0, vein='262638 34354c 405066 4c6b7b 62908e') {
  const grain=boundGrain(phase)
  const marks=rows(lines)
  if (marks.length!==16 || marks.some(row=>row.length!==16)) throw Error('Invalid ash pattern: '+id)
  const offset=ash.split(' ').length - 6
  draw('block/'+id,ash+' '+vein,(x,y)=>marks[y][x]==='.' ? grain(x,y) : offset+parseInt(marks[y][x],36))
}
rootedAsh('organ_channel_soil',`
......68........
......69........
......68........
......678.......
.......68.......
.......679......
........69......
........68......
.......679......
.......68.......
......679.......
.....689........
.....68.........
.....67.........
......68........
......68........`,1,'322f32 403c3e 73675e 9b876d b8a788')
rootedAsh('inverted_root_soil',`
................
................
................
................
................
.........6......
.........76.....
........68......
.......687......
.....6676.76....
....76.67..86...
...76..68...76..
...6..689...6...
..6..6876....6..
....688676...76.
....876687....6.`)
rootedAsh('inverted_root_base',`
....876687....6.
...67..6876..6..
.66....697..67..
6...6..687.76...
...67..68776..66
..67..68976.67..
.6776689976786..
6898768998787666
.668988998787896
...6778866676.67
..67..687...76..
.76...6976...76.
66...68768....6.
....687..76....6
.....76..86.....
....67...67.....`)

// Broad worn surfaces, with the lightest strip along one edge. The dark
// inside of the opening is visible from the side even against pale terrain.
draw('block/organ_flute',shell,rows(`
4566665555554333
4566655555554433
4566655555554433
4566655555544433
4566655555544433
4566655555544433
4566655555444433
4566655555444433
4556655555544433
4556665555544433
4566665555544433
4566676555544433
4566665555444433
4566665555544433
4566665555554433
4566665555554333`))
draw('block/organ_bell',shell,rows(`
aabbbbbaaa999888
aabbbbaaaa999888
9abbbbaaa9998887
9abbbaaaaa998887
9aabaaa999998877
89aaa99998888777
899a999998887776
8899999988887776
7899988888777766
7888888887777665
6788887777766655
6777877777666554
5677776666665554
5666766656554443
4566665555554433
4566665555554333`))
draw('block/organ_bore',shell,(x,y) => y < 6 ? (x < 4 ? 5 : 3) : (x < 4 ? 4 : 2))
draw('block/organ_lip',shell,rows(`
8889999999999888
8889999999999888
899aabbbbbbaaa98
89aabbbccbbbaa98
89abbbccbbbbaa98
89abbbcccbbbaa98
89abbbcccbbaaa98
89aabbbbbbbaaa98
89aaaabbbbbaaa98
899aaaabbbaaa988
899aaaaaaaaa9988
8899aaaaaaa99988
88999aaaaaa99988
7889999999999887
7788889999888877
6777888888887776`))
const pipeTextures = {particle:'organ_flute', stem:'organ_flute', bell:'organ_bell', lip:'organ_lip', bore:'organ_bore'}
const dirs = {n:'north',s:'south',w:'west',e:'east',u:'up',d:'down'}
const textures = table => Object.fromEntries(Object.entries(table).map(([k,v])=>[k,ref(v)]))
function box(elements, from, to, faces, rotation) {
  if (from.some((v,i)=>v<0 || v>=to[i] || to[i]>16)) throw Error('Bad element ' + from + ' ' + to)
  const el = {from, to, faces:{}}
  if (rotation) el.rotation = rotation
  for (const [side,material] of Object.entries(faces)) {
    if (!material) continue
    const [name,window] = typeof material === 'string' ? [material] : material
    const face = {texture:'#' + name}
    // Crop a patch around the material highlight, including partial pixels on
    // the edges of curved petals. Do not squeeze the entire swatch onto a rim.
    if (window) {
      const [a,b,c,d] = window, [w,h] = span(el,dirs[side])
      const x = Math.max(0, Math.min(16-w, (a+c-w)/2))
      const y = Math.max(0, Math.min(16-h, (b+d-h)/2))
      face.uv = a>c ? [x+w,y,x,y+h] : [x,y,x+w,y+h]
    }
    el.faces[dirs[side]] = face
  }
  elements.push(el)
}
function solid(elements, from, to, side, top=side, rotation) {
  box(elements,from,to,{n:side,s:side,e:side,w:side,d:side,u:top},rotation)
}

// The ridges of one continuous membrane share hinge lines. North and south
// UVs run in opposite directions so even the narrow frayed tips line up.
function fold(elements, skin, x, y, z, width, height, curl, flip=false) {
  const left = x-width/2, l=Math.round(width/3), r=width-l
  for (const [a,b,hinge,angle] of [[0,l,l,curl],[l,r,0,0],[r,width,r,-curl]]) {
    const u = flip ? width-a : a, v = flip ? width-b : b
    const slice = {
      from:[left+a,y,z], to:[left+b,y+height,z],
      faces:{north:{texture:'#'+skin,uv:[v,0,u,height]},south:{texture:'#'+skin,uv:[u,0,v,height]}}
    }
    if (angle) slice.rotation = {origin:[left+hinge,y,z],axis:'y',angle}
    elements.push(slice)
  }
}

// A broad blade with a real opening visible from both sides. WindFoldModel
// curves these strips together, including the two walls inside the slit.
const pipes={}
for (const [j,r] of [3,5,6].entries()) {
  for (const tip of [false,true]) {
    const id = 'organ_pipe_' + (j+1) + (tip ? '_tip' : ''), elements=[]
    const levels = tip ? [0,4,8,12,14,16] : [0,8,16]
    const depth = 1 + .5*j
    for (let i=1; i<levels.length; i++) {
      const y=levels[i-1], h=levels[i], skin=tip?'bell':'stem'
      const slit=tip && y<12
      for (const sign of [-1,1]) {
        for (const outer of [false,true]) {
          const x1=8+sign*r*(outer ? .5 : slit ? .2 : 0)
          const x2=8+sign*r*(outer ? 1 : .5)
          const u=Math.min(x1,x2), v=Math.max(x1,x2)
          const faces = {s:[skin,[u,16-h,v,16-y]], n:[skin,[v,16-h,u,16-y]]}
          if (outer) faces[sign>0?'e':'w']=[skin,[8+sign*r-depth,16-h,8+sign*r+depth,16-y]]
          else if (slit) faces[sign>0?'w':'e']=['bore',[0,16-h,8,16-y]]
          if (h===16 && tip) faces.u='bell'
          box(elements,[Math.min(x1,x2),y,8-depth],[Math.max(x1,x2),h,8+depth],faces)
        }
      }
    }
    model(id,{parent:'minecraft:block/block',textures:textures(pipeTextures),elements})
    pipes['thickness=' + (j+1) + ',tip=' + tip]={model:ref(id)}
  }
}
states('organ_pipe',pipes)

function plant(id, skins, build, fruit) {
  const multipart=[]
  for (let age=0; age<4; age++) {
    const key = id + '_' + age, elements=[]
    build(elements,age)
    model(key,{parent:'minecraft:block/block',textures:textures(skins),elements})
    multipart.push({when:{age:String(age)}, apply:turn(key)})
  }
  // PioneerCrown.at(64) marks exactly one harvest. Multipart sections use
  // the same random seed, keeping the pair of seed pods aligned to the crown.
  const key = id + '_fruit', elements=[]
  fruit(elements)
  model(key,{parent:'minecraft:block/block',textures:textures(skins),elements})
  multipart.push({when:{age:'3',pulse:'16',damp:'0|1|2|3'},apply:turn(key)})
  save('blockstates/' + id,{multipart})
}
const sail=rows(`
..............bc
............aba.
..........abb9..
........aaba8...
.......aaba88...
.....9aba8.87...
....9aa97..77...
...89986...76...
...8986...66....
..88976...65....
..78865..655....
..67865.6554....
..5676655544....
...56665544.....
...45555443.....
....3444433.....`)
// Each growth stage has a pixel-sized silhouette. Keep the complete
// outline and perforations even on the smaller, folded reverse blade.
const sails = {...pipeTextures}
for(let age=0;age<4;age++) for(const back of [false,true]){
  const width=6+age*3-Number(back)
  const height=back?[3,5,8,10][age]:[4,8,12,15][age]
  const id='organ_sail' + (age===3 && !back ? '' : '_'+age+(back?'_back':''))
  sails[id]=id
  draw('block/'+id,shell,(x,y)=>x>=width || y>=height ? '.' :
    sail[Math.floor((y+.5)*16/height)][Math.floor((x+.5)*16/width)])
}
plant('wind_organ',sails,(elements,age) => {
  const r = 2 + age
  solid(elements,[8-r,0,8-r+.5],[8+r,1+age*.5,8+r-.5],'stem','bore')
  const size = 6+age*3
  fold(elements,age===3?'organ_sail':'organ_sail_'+age,8,.5,8-r+.8,size,[4,8,12,15][age],45)
  fold(elements,'organ_sail_'+age+'_back',8,.5,8+r-.8,size-1,[3,5,8,10][age],-45,true)
}, elements => {
  for (const [x,z,h] of [[5.25,7.5,8],[9.75,8.5,10]]) {
    const tilt={origin:[x,h,z],axis:'z',angle:x<8?22.5:-22.5}
    solid(elements,[x-1,1.5,z-1],[x+1,h-1,z+1],['bell',[6,6,8,15]])
    solid(elements,[x-1.75,h-2,z-1.5],[x+1.75,h+2,z+1.5],['lip',[1,2,15,15]],'lip',tilt)
    solid(elements,[x-1,h+2,z-1],[x+1,h+3,z+1],['lip',[3,3,10,8]],'lip',tilt)
  }
})

// Low, cold blisters break the ash crust. Fine threads lie flat on the ash.
draw('block/inverted_leaf',frost,rows(`
................
...4............
...44.......45..
....53....443...
..4..432.34.....
..33..43332...4.
....2345543244..
...2454435343...
.434334545532...
....234435343...
...33234423233..
..53.34233...43.
....43...43...4.
...44.....34....
...........5....
................`))
draw('block/inverted_iris',frost,rows(`
5556666666655555
5667777777666655
6678887777776665
6789977778777665
6788777777777666
6777777667777666
6677776666677666
5666666666666655
5666665556666555
5556655555655544
4555555455554444
4445544444544434
3444443444443333
3344333333433332
2333333333332322
2223322222222222`))
draw('block/inverted_seed_case', '583644 805054 ad7060 d19774 eaba87 f5d39e ffe9bb', rows(`
3444444444433333
4455555554444333
4556655555544443
4566555555554443
4555555555554444
4455555444554444
4444544444444443
3444444444444333
3334444433443333
3333443333333332
2333333333333322
2233332233322222
2222222222222221
1222212222111111
1111111111111110
0011110011000000`))
const sensors={sac:'inverted_seed_case',particle:'inverted_root',skin:'inverted_iris',threads:'inverted_leaf'}
function blister(elements,skin,x,y,z,r,h,angle) {
  const rotation = {origin:[x,y,z],axis:'y',angle}
  const flank = [skin,[0,6,16,16]], dome = [skin,[0,0,16,8]]
  // The bases merge inside the crust. Omit their overlapping undersides.
  box(elements,[x-r,y,z-r],[x+r,y+h-1,z+r],{
    n:flank,s:flank,w:flank,e:flank,u:[skin,[0,4,16,10]],d:y>.25?flank:null
  },rotation)
  const rim = r*.65
  box(elements,[x-rim,y+h-1,z-rim],[x+rim,y+h,z+rim],{n:dome,s:dome,w:dome,e:dome,u:dome},rotation)
}
plant('inverted_tree',sensors,(elements,age) => {
  const edge = 4-age*1.25
  box(elements,[edge,0,edge],[16-edge,.12,16-edge],{u:['threads',[0,0,16,16]]})
  blister(elements,'skin',7.5,0,8,1.5+.5*age,2.5+.75*age,22.5)
  if (age>=1) blister(elements,'skin',10.5,0,6,1.25+.25*age,2+age*.375,-22.5)
  if (age>=2) blister(elements,'skin',5,0,10.75,1.75,2.25,45)
  if (age===3) blister(elements,'skin',11,0,10.5,1.5,2.75,-22.5)
}, elements => {
  blister(elements,'sac',6.5,3.5,7.25,1.75,4.5,-22.5)
  blister(elements,'sac',9.5,3.25,9,1.5,3.5,45)
})
