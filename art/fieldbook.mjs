// Native UI artwork. Coordinates are GUI pixels. Run with node art/fieldbook.mjs.
import { encode } from './pixels.mjs'

function surface(w,h,seed) {
  const colors = new Map(), rows=Array.from({length:h},()=>Array(w).fill('.'))
  const rand = n => { seed=(Math.imul(seed,1664525)+1013904223)>>>0; return Math.floor(seed*n/4294967296) }
  function pixel(x,y,color) {
    if (x<0 || x>=w || y<0 || y>=h) return
    if (!colors.has(color)) colors.set(color,colors.size.toString(36))
    rows[y][x] = colors.get(color)
  }
  function box(x,y,width,height,color) {
    for(let j=y;j<y+height;j++) for(let i=x;i<x+width;i++) pixel(i,j,color)
  }
  function cut(x,y,width,height,c,color) {
    for(let j=0;j<height;j++) {
      const d=Math.max(0,c-Math.min(j,height-j-1))
      box(x+d,y+j,width-d*2,1,color)
    }
  }
  function stroke(x,y,xx,yy,color) {
    const n=Math.max(1,Math.abs(xx-x),Math.abs(yy-y))
    for(let i=0;i<=n;i++) pixel(Math.round(x+(xx-x)*i/n),Math.round(y+(yy-y)*i/n),color)
  }
  function save(name) { encode('gui/fieldbook/'+name, [...colors.keys()].join(' '), rows) }
  return {rand,pixel,box,cut,stroke,save}
}

const cover='172c2b 224741 306258 4b8370 825235 b48445 e7b765 f7d788 f3e0b1 c6ab7a 916446'
encode('item/plant_guide',cover,[
  '................',
  '.....00000000...',
  '....1133333360..',
  '...13312222650..',
  '..132112232210..',
  '.0321152272210..',
  '.0611272762210..',
  '.0511257622210..',
  '.0111126222360..',
  '.0111122226500..',
  '.0100000000880..',
  '.0a88889889900..',
  '.009994499000...',
  '..00004400......',
  '......4.........',
  '................'
])

function volume() {
  const {rand,pixel,box,cut,stroke,save}=surface(400,234,5162)
  // Squared-off leather boards, double gilt edge and inset page sections.
  cut(0,1,400,233,5,'232622')
  cut(1,2,398,230,5,'234542')
  cut(2,2,396,229,4,'386457')
  cut(3,3,394,226,4,'224740')
  cut(4,4,392,224,3,'916b3f')
  cut(5,5,390,222,3,'473126')
  for(const side of [0,1]) {
    const base=side?200:7
    for(let i=0;i<193;i++) {
      const x=base+i, d=side?i:192-i
      const top=6+(d<5?3:d<12?2:d<22?1:0)+(d>189?1:0)
      const bottom=223+(d<10?2:d<23?1:0)-(d>189?1:0)
      for(let y=top;y<bottom+5;y++) {
        let c=side?'f9eccb':'f4e6c3'
        if(y===top)c='fff5da'
        if(y>bottom)c=['','ad8a5c','e2c591','c79d69','8e643d'][y-bottom]
        if(d<11&&y>top&&y<=bottom)c=['866341','b99361','cbad77','dabc8c','e2cb98','e8d29e','ebd7a9','efdbaf','efdfb5','f1e2bd','f1e3bf'][d]
        if(d===192)c='caac78'
        else if(d===191)c='e4cc96'
        pixel(x,y,c)
      }
    }
    // Sparse paper fibres concentrated along the margins.
    for(let i=0;i<560;i++) {
      const x=base+2+rand(187),y=9+rand(212)
      if(Math.abs(x-200)<12) continue
      const margin=x<16 || x>383 || y<16 || y>214
      if(!margin&&rand(5)>0)continue
      box(x,y,rand(3)+1,1,margin?'e6d2a5':side?'f2e2bd':'eddcb4')
    }
    const edge=side?399:0,sign=side?-1:1
    for(const y0 of [0,233]) {
      const dy=y0===0?1:-1
      for(let i=0;i<16;i++)for(let k=0;k<16;k++){
        if (i+k>16 || i+k<5 || i<1 || k<1)continue
        pixel(edge+sign*i,y0+dy*k,i+k===16?'745333':i+k===15||i===1||k===1?'efc771':'bd8d4f')
      }
      pixel(edge+sign*5,y0+dy*5,'835d35')
      pixel(edge+sign*4,y0+dy*5,'ffdf8c')
    }
  }
  // Shaded gutter and four pairs of hand stitches.
  for(let y of [26,79,142,195]) for(let i of [y,y+7]) {
    box(195,i,10,2,'b9986a')
    box(196,i,8,1,'77553a')
    stroke(197,i-1,202,i,'e2c692')
    box(195,i,2,2,'5b4636')
    box(203,i,2,2,'5b4636')
  }
  for(let x=210;x<221;x++) {
    const height=12+Math.abs(x-215)
    box(x,216,1,height,x===210||x===220?'772e21':'a64e32')
  }
  save('volume')
}
volume()

// A night plate for the working models. Keep the centre quiet and the
// foreground clear of the model's feet, even at the smallest book width.
function workshop() {
  const {rand,pixel,box,stroke,save}=surface(176,152,571)
  const sky=['15262c','193036','1e393e','244447','2b5050','345958','42635c']
  for(let y=0;y<152;y++) for(let x=0;x<176;x++) {
    const light=6.4-Math.hypot((x-88)*.65,y-85)/15
    const shade=Math.max(0,Math.floor(light+rand(4)*.105))
    pixel(x,y,sky[Math.min(6,shade)])
  }
  for(let i=0;i<78;i++){
    const x=rand(170)+3,y=rand(99)+4
    if(i%16===0){box(x-1,y,3,1,'669185');box(x,y-1,1,3,'669185')}
    pixel(x,y,i%6===0?'ecc37a':'53827b')
  }
  // Meridian and graduations, printed in faded verdigris.
  for(let i=0;i<360;i++){
    const r=i*Math.PI/180
    for(let j=0;j<=(i%30===0?4:i%6===0?1:0);j++){
      const t=63+j
      pixel(88+Math.round(Math.cos(r)*t),75+Math.round(Math.sin(r)*t),
        j>1?'82a489':j>0?'5b8676':'37615d')
    }
  }
  for(let x=0;x<176;x++){
    const d=Math.min(x,175-x)
    const ridge=Math.floor(101+Math.sin(x*.17)*4+Math.sin(x*.38)*2+rand(2)+Math.min(d*.47,14))
    box(x,ridge,1,152-ridge,'284547')
    const bank=Math.floor(110+Math.cos(x*.19)*3+rand(2)+Math.min(17,d*.6))
    box(x,bank,1,152-bank,'203337')
    box(x,Math.floor(129+4*Math.sin(x*.11)+rand(2)),1,26,'16272c')
  }
  for(let i=0;i<105;i++)box(rand(174),133+rand(18),1+rand(4),1,'213739')
  for(const side of [1,-1]){
    for(let i=0;i<10;i++){
      const x=(side===1?0:175)+side*(rand(26)+3),y=141+rand(6)
      const h=9+rand(20),dx=side*(3+rand(6))
      stroke(x,y,x+dx,y-h,'557061')
      stroke(x,y,x-dx,y-h+5,'36564f')
      if(i%3===0) {
        stroke(x+dx,y-h,x+dx+side*3,y-h-5,'c58c50')
        stroke(x+dx+side,y-h,x+dx+side*4,y-h-5,'efca79')
      }
    }
  }
  for(const x of [2,173])for(const y of [2,149]){
    const dx=x>88?-1:1,dy=y>76?-1:1
    stroke(x,y,x+dx*12,y,'ac8352');stroke(x,y,x,y+dy*12,'ac8352')
    stroke(x,y+dy*6,x+dx*6,y,'ac8352')
    pixel(x+dx*2,y+dy*2,'f3d589')
  }
  save('workshop')
}
workshop()

// Seven inks per panorama, from sky to near foreground. Distinct silhouettes
// for ash, sheltered sand, rain pools, wetland, mineral ledges and the late grove.
const palettes={
  ash:  '51434c 805257 c16b50 e7965c ffd485 754745 53383c 382f38 25262c 3f393c 574747 ffbc60',
  dune: '719299 92aba0 bfc0a0 e3c88d fff0bf c38e59 ab754c 86533d 67402e b27843 dfad65 f5d28a',
  rain: '344854 516177 727c80 9b9280 e7bb7e 66616a 494c5e 373d49 292f36 3b5651 547461 81a48b',
  pool: '527f89 71a4a5 9ec5ad d4d6a9 f8e5a7 849980 536e62 3f524a 2f423e 587456 859456 bcb775',
  night:'1b2439 273a51 375674 5e858d e9edc6 314e5d 233942 202b39 171e30 263e4c 37545e 678e8d',
  rock: '80758a b28a82 d79e75 edc284 ffdf98 97675c 765452 544045 3b363c 5c4845 856051 bf825e',
  grove:'376971 66968a a0ba91 dcce99 fff0b9 698267 4e6754 314d41 223a36 4e6a42 83914d c0b65a',
  salt: '786379 9d7688 c68575 e8b383 fff5c8 a36562 774e53 5e444a 452c37 75494a a76552 d29b62',
  stars:'132939 203954 335275 7a7094 fff2c7 494a68 393657 262441 161d30 27364b 41635f c5ae7b'
}
function landscape(name,seed) {
  const {rand,pixel,box,cut,stroke,save}=surface(176,88,seed)
  const [a,b,c,d,sun,far,mid,near,shadow,low,grass,fleck]=palettes[name].split(' ')
  const dark=name==='night'||name==='stars'
  const wet=['rain','pool','night','salt'].includes(name)
  const forest=name==='grove'||name==='stars'
  for (const [y,h,tone] of [[0,17,a],[17,12,b],[29,14,c],[43,45,d]]) {
    box(0,y,176,h,tone)
    if(y>0)for(let i=0;i<32;i++) box(rand(176),y-rand(3),1+rand(9),1,tone)
  }
  if (dark) for(let i=0;i<46;i++) {
    const x=rand(176),y=rand(35)
    if(!rand(12)){box(x-1,y,3,1,d);box(x,y-1,1,3,d)}
    pixel(x,y,i%4===0?sun:d)
  }
  const sx=name==='ash'||wet?143:32
  if(name!=='rain') {
    cut(sx-9,14,18,18,5,sun)
    if(dark)cut(sx-6,12,16,16,4,a)
    else {box(sx-13,27,22,1,c);box(sx+1,30,16,1,c)}
  }
  if(!dark) for(let i=0;i<12;i++) {
    let x=rand(186)-16,y=rand(34)+2
    const hue=name==='rain'?a:y<17?b:y<29?c:d
    box(x,y,10+rand(28),1,hue);box(x+4,y-2,8+rand(14),2,hue)
    box(x+9,y-3,5+rand(6),1,hue)
  }
  for(let x=0;x<176;x++){
    const farY=43+Math.round(4*Math.sin((x+seed)*.086)+2*Math.cos(.21*x)+rand(2))
    box(x,farY,1,60,far)
    const y=50+Math.round(6*Math.sin(.09*x+seed)+3*Math.cos(.034*x))
    box(x,y,1,50,mid)
  }
  if (name==='ash'||name==='rain'||name==='rock') {
    // Cinder cone with a broken rim, lava tongue and a wind-driven plume.
    const peak=name==='rock'?144:34
    for(let i=-46;i<=46;i++) {
      const y=23+Math.round(Math.max(0,Math.abs(i)-7)*.76)+rand(3)
      box(peak+i,y,1,62-y,near)
      if(Math.abs(i)%5<2)box(peak+i,y+2,1,8+rand(12),shadow)
      if(Math.abs(i)<7)pixel(peak+i,y,name==='rain'?mid:'e57844')
    }
    for(let i=0;i<11;i++) {
      const x=peak+4+Math.floor(i*.63)
      box(x,24+i,2,1,i<5?'f58d41':'b35539')
    }
    for(let i=0;i<7;i++) cut(peak-1-i*4,18-i*2,8+i*2,5,1,far)
  }
  // Sandy ridges catch the light on the windward edge.
  for(let x=0;x<176;x++) {
    let y=Math.round(54+6*Math.sin(.05*x+seed)+2*Math.cos(.1*x))
    if(wet)y=Math.min(y,56)
    box(x,y,1,88-y,near)
    box(x,y,1,1+rand(2),mid)
    if(name==='dune') box(x,y,1,1,d)
  }
  if(forest) {
    for(const [cx,y0,r] of [[13,20,18],[44,37,10],[128,31,10],[168,16,22]]){
      box(cx-2,y0,5,68-y0,shadow)
      stroke(cx+1,y0+23,cx-r,y0+9,shadow)
      stroke(cx+1,y0+20,cx+r,y0+2,shadow)
      for(let i=0;i<20;i++){
        const x=cx+rand(2*r)-r,y=y0+rand(r+6)-r/2|0
        cut(x-5,y,9+rand(13),9+rand(7),3,i%5===0?low:near)
        if(i%3===0)box(x-2,y,7,1,grass)
      }
    }
  }
  if(wet) {
    box(0,56,176,19,dark?'396575':name==='salt'?'a48068':'598884')
    for(let i=0;i<100;i++){
      const x=rand(176),y=56+rand(18)
      box(x,y,rand(9)+1,1,Math.abs(x-sx)<(y-53)*.8?sun:i%3===0?near:dark?'588993':'87aea0')
    }
  }
  for(let x=0;x<176;x++) {
    const edge=Math.abs(x-88)
    const y=(wet?72:69)-Math.round(Math.max(0,edge-40)*.19+Math.sin((x+seed)*.14)*1.2)
    box(x,y,1,88-y,low)
    if(!rand(3))box(x,y,2,1,grass)
    if(edge>53&&!rand(4)){
      const tall=1+rand(wet?14:7)
      stroke(x,y,x+Math.floor(tall/3),y-tall,shadow)
      if(wet) box(x+Math.floor(tall/3),y-tall,2,4,fleck)
    }
    const bottom=78-Math.floor(Math.max(0,edge-48)*.33)+rand(4)
    box(x,bottom,1,23,shadow)
  }
  for(let i=0;i<105;i++) {
    const x=rand(176),y=75+rand(13)
    box(x,y,1+rand(4),1,rand(3)?low:grass)
  }
  if(name==='rain')for(let i=0;i<54;i++){
    const x=rand(176), y=rand(55)
    stroke(x,y,x-1,y+3,c)
  }
  if(name==='ash')for(let i=0;i<40;i++)pixel(rand(176),rand(70),i%7===0?'fd9849':mid)
  save(name)
}
Object.keys(palettes).forEach((name,i)=>landscape(name,93+311*i))

function lens(material, base, fleck, grain) {
  // A polished brass field lens. One precomputed sprite per substrate, at GUI scale.
  const {rand,pixel,box,save}=surface(71,71,507)
  for (let y=-34;y<=34;y++) for(let x=-34;x<=34;x++) {
    const d=Math.hypot(x,y), lit=(x+y)<-6
    if (d>34.25) continue
    const rim=d>33.3?'412a29':d>32.3?lit?'ffeaac':'c29655':d>31.3?lit?'e5b464':'9a643b':
      d>30.3?'6f462e':d>29.5?'40282a':d>28.6?grain:base
    pixel(35+x,35+y,rim)
  }
  for(let k=0;k<118;k++) {
    const x=rand(55)-27, y=rand(55)-27
    if(Math.hypot(x,y)>26) continue
    box(35+x,35+y,rand(3)+1,rand(2)+1,rand(3)?grain:fleck)
  }
  for(let x=-23;x<-8;x++) {
    const y=Math.round(35-Math.sqrt(27*27-x*x))
    if(x<-17 || x>-14) box(35+x,y,1,2,'e4d3ac')
  }
  save('lens_'+material)

  const bed=surface(176,88,780)
  bed.box(0,0,176,88,base)
  for (let i=0;i<630;i++) {
    const x=bed.rand(176), y=bed.rand(88)
    bed.box(x,y,1+bed.rand(4),1+bed.rand(2),bed.rand(3)?grain:fleck)
  }
  for(let i=0;i<20;i++){
    const x=bed.rand(176), y=bed.rand(88)
    bed.box(x,y,4,1,grain)
    bed.box(x+2,y-1,2,1,fleck)
  }
  bed.save('bed_'+material)
}
lens('ash','81716a','a58e79','75605b')
lens('rock','686568','93908a','5b5656')
lens('sand','dbbd87','efda9c','c6a872')

function pool(clean) {
  const {box,pixel,stroke,save}=surface(16,16,746)
  // Water sits in a one-block hollow. No bucket is needed to reach the first rain.
  for (let x=0;x<16;x++) {
    const top=x<4 || x>11 ? 7:12
    box(x,top,1,16-top,'916038')
    box(x,top,1,14-top,'d0a061')
    box(x,top,1,1,'f0d59b')
  }
  box(4,8,8,4,clean?'36798a':'755733')
  box(4,8,8,1,clean?'8ac9c6':'b3a04a')
  box(5,10,3,1,clean?'5c9fb2':'907037')
  pixel(1,9,'8b5d3b'); pixel(12,12,'efc88a'); pixel(8,13,'f3d996')
  if(clean) {
    for(let [cx,cy] of [[6,4],[11,2]]) {
      box(cx-1,cy,3,1,'6dadaf')
      box(cx,cy-1,1,3,'568ea3')
    }
  } else {
    box(4,1,7,2,'6b6866'); box(2,2,12,2,'494446')
    box(6,0,3,2,'87827c')
    for(let x of [4,8,12])stroke(x,5,x-1,6,'7a858b')
  }
  save(clean?'clear_pool':'rain_pool')
}
pool(true)
pool(false)
