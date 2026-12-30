// Low charcoal brazier with a broad shallow pan of sand. Use node art/sand-bath.mjs.
import {writeFileSync} from 'node:fs'
import {encode} from './pixels.mjs'
import {axes, pixels} from './texels.mjs'
const root = new URL('../src/main/resources/assets/alkimicraft/', import.meta.url)
const save = (name, data) => writeFileSync(new URL(name+'.json',root), data+'\n')
const json = (name,data) => save(name,JSON.stringify(data,null,2))
const block = name => 'alkimicraft:block/'+name
const palette = '211d21 312728 493430 644139 815044 995b47 b57956 c9966d 352e34 464049 5a5253 76645c 8c7863 a28c71 bea986 dac395 f1dbab'
encode('block/bath_clay',palette,[
  '87898989989a9988','abaa99aab99a9aba','9898898898988999','2332443343443332',
  '6556565566665655','5445544555445544','3444435445445443','3234333443433343',
  '1122233222222321','2233332222223222','3444445445444343','3344433344344433',
  '2223333434322323','2122222222221222','8898989898989889','999aa9a9aaa99aa9'
])
encode('block/bath_sand',palette,[
  'bcbbbcbcbcccbccb','ccccddcdccccdccc','cdedddddddeddddc','bdeeefffeefeefdc',
  'cdedfefgefeffedc','bdeeffffffeeeedb','cdeffefefeffefdc','bdeeffeeeefgffdc',
  'cdeefgfeefefeedc','bdefefefefffefdc','cdeeffffgfeeefdb','cdefefeeefefefdc',
  'bdeeeefeefeefedc','ccdedededededdcc','cccdcddcccccdccb','bbccbbcbccbbbccb'
])
const embers = [
 '0000000000000000','1110011100110011','2111212121112111','2311233114512213',
 '2213312265212141','3124623551431653','4357582365154784','4535788465556785',
 '1334551113265532','1212311211142111','1188112118111188','1811881811818811',
 '2112122132121222','1245352342567212','3567685657788764','2121213113131122'
]
encode('block/bath_fire','211b1c 392524 672e22 9a3920 bf4b24 e6732b f69936 ffc956 fff1a3',embers)
encode('block/bath_cold','161416 201c1e 262124 30292a 393030 403735 524644 60544b 716259',embers)
function model(lit) {
  const elements=[]
  function box(from,to,tex='clay',top=tex) {
    const e={from,to,faces:{}}
    for (const [side,[u,v]] of Object.entries(axes)) {
      if(tex==='coal' && (side==='up' || side==='down')) continue
      e.faces[side]=pixels(e,side,side==='up'?top:tex,from[u],side==='up'?from[v]:16-to[v])
    }
    elements.push(e)
  }
  // Clay legs with soot-darkened bases, air slots between the four corner piers.
  for (let x of [2,11]) for(let z of [2,11]) box([x,0,z],[x+3,3,z+3])
  box([1,3,1],[15,5,15])
  box([3,5,3],[13,11,13],'coal')
  for(let x of [2,11]) for(let z of [2,11]) box([x,5,z],[x+3,11,z+3])
  for(let p of [6,9]) {
    for(let z of [2,13]) box([p,5,z],[p+1,11,z+1])
    for(let x of [2,13]) box([x,5,p],[x+1,11,p+1])
  }
  box([1,11,1],[15,12,15])
  box([2,12,2],[14,14,14])
  box([1,14,1],[15,15,15])
  box([0,15,0],[16,16,16],'clay','sand')
  const textures={particle:'#clay',clay:block('bath_clay'),coal:block(lit?'bath_fire':'bath_cold'),sand:block('bath_sand')}
  const id=lit?'sand_bath_lit':'sand_bath'
  save('models/block/'+id,[
    '{','  "parent": "minecraft:block/block",','  "ambientocclusion": false,',
    '  "textures": '+JSON.stringify(textures)+',','  "elements": [',
    elements.map(e=>'    '+JSON.stringify(e)).join(',\n'),'  ]','}'
  ].join('\n'))
}
model(true)
model(false)
json('models/item/sand_bath',{parent:block('sand_bath')})
json('blockstates/sand_bath',{variants:{'lit=false':{model:block('sand_bath')},'lit=true':{model:block('sand_bath_lit')}}})
