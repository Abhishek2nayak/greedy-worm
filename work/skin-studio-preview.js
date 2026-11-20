// Review-only rendering of the options in the Android skin studio.
const studioOptions = {
  face: ['Classic', 'Sleepy', 'Goofy', 'Nerd', 'Star Eyes', 'Toon', 'Smirk'],
  head: ['Classic', 'Third Eye', 'Bullet Shades', 'Thorn Crown', 'Doom Skull', 'Robo', 'Rocket', 'Cat', 'Cyclops'],
  pattern: ['None', 'Trishul', 'Arrows', 'Stars', 'Bolts', 'Flames', 'Skulls', 'Lava Cracks', 'Dots', 'Lava Crack', 'Chevrons', 'Marigold', 'Cricket Ball'],
  spikes: ['None', 'Spikes', 'Fins', 'Hooks', 'Back Ridge', 'Bone Ridge', 'Speed Fins', 'Nimbu-Mirchi', 'Cricket Bats']
}
const icons = {
  None:'×', Trishul:'♆', Arrows:'»', Stars:'★', Bolts:'ϟ', Flames:'♨', Skulls:'☠', 'Lava Cracks':'ϟ', Dots:'∴', 'Lava Crack':'∿', Chevrons:'❯', Marigold:'✿', 'Cricket Ball':'◉',
  Spikes:'▲', Fins:'◢', Hooks:'⤴', 'Back Ridge':'◆', 'Bone Ridge':'◈', 'Speed Fins':'❯', 'Nimbu-Mirchi':'✧', 'Cricket Bats':'▰'
}
const bodyPairs = [
  ['#b54bff','#1fa2ff'],['#b3123f','#6e0a2a'],['#22e39a','#0f9f78'],['#ffc83d','#1e1e24'],
  ['#f4f1e6','#1f3fa8'],['#ff9933','#138808'],['#ff4fa3','#ffd1f0'],['#2ee6d6','#2547eb'],
  ['#3a2a5c','#17121f'],['#e8283c','#fff4f4'],['#8fb339','#2e3b12'],['#ff7a1a','#e0281e']
]
const tints = ['#ffffff','#ffc83d','#ff7a1a','#e8283c','#ff4fa3','#b54bff','#1fa2ff','#2ee6d6','#22e39a','#b6e03a','#d9cdb4','#2a2a2a']
let worm = {face:'Classic',head:'Classic',body:0,style:'Smooth',pattern:'None',spikes:'None',patternTint:0,spikesTint:0}
const storageKey = 'greedy-worm.studio-review.v1'
try { Object.assign(worm, JSON.parse(localStorage.getItem(storageKey))) } catch {}
let category = 'face'
const editor = document.querySelector('#editor')
function dot(ctx,x,y,r,colour){
  ctx.fillStyle=colour
  ctx.beginPath()
  ctx.arc(x,y,r,0,Math.PI*2)
  ctx.fill()
}
function mark(ctx,text,x,y,size,colour){
  ctx.fillStyle=colour
  ctx.font='bold '+size+'px sans-serif'
  ctx.textAlign='center'
  ctx.textBaseline='middle'
  ctx.fillText(text,x,y)
}
function portrait(ctx,x,y,r,face,head){
  ctx.save()
  ctx.translate(x,y)
  ctx.scale(r/50,r/50)
  const [colour,tail]=bodyPairs[worm.body]
  const gradient=ctx.createRadialGradient(-18,-24,2,0,0,53)
  gradient.addColorStop(0,'#f3dffa')
  gradient.addColorStop(.44,colour)
  gradient.addColorStop(1,tail)
  dot(ctx,0,0,49,gradient)
  if(head==='Cat')mark(ctx,'▲   ▲',0,-37,31,colour)
  if(head==='Thorn Crown')mark(ctx,'♛',0,-40,46,'#ffe094')
  if(head==='Doom Skull')mark(ctx,'☠',0,0,85,'#e1ceb5')
  else {
    const eyes=head==='Cyclops'?[0]:[-18,18]
    for(const [index,dx] of eyes.entries()){
      const ey=face==='Goofy'&&index===0?-15:-9
      const radius=head==='Cyclops'?24:face==='Toon'?20:16
      dot(ctx,dx,ey,radius,'#fff8ec')
      dot(ctx,dx+3,ey+2,radius*.55,'#30233a')
      dot(ctx,dx+6,ey-3,3,'white')
      if(face==='Star Eyes')mark(ctx,'★',dx,ey,25,'#ecad28')
      if(face==='Sleepy'){ctx.fillStyle=colour;ctx.fillRect(dx-radius,ey-radius,2*radius,radius)}
      if(face==='Nerd'||head==='Bullet Shades'){ctx.strokeStyle='#19141f';ctx.lineWidth=4;ctx.strokeRect(dx-radius,ey-radius,2*radius,2*radius);ctx.fillRect(-3,ey,6,3)}
    }
    if(head==='Third Eye')dot(ctx,0,-32,8,'#ffc83d')
    if(head==='Robo')mark(ctx,'▰',0,-33,29,'#9dbabc')
    if(head==='Rocket')mark(ctx,'▲',0,-40,34,'#ffb249')
    ctx.beginPath();ctx.arc(face==='Smirk'?8:0,12,14,.12,2.95);ctx.lineWidth=4;ctx.strokeStyle='#392038';ctx.stroke()
  }
  ctx.restore()
}
function renderWorm(){
  const c=document.querySelector('.studio-stage canvas').getContext('2d')
  c.clearRect(0,0,760,600)
  c.fillStyle='#18101c80';c.beginPath();c.ellipse(380,450,280,28,0,0,Math.PI*2);c.fill()
  const [front,tail]=bodyPairs[worm.body]
  const points=[]
  for(let i=0;i<=45;i++){
    const t=i/45
    const x=70+610*t,y=300+90*Math.sin(t*6-.55),r=6+45*Math.min(t*3,1)
    points.push({x,y,r})
    const paint=c.createRadialGradient(x-r*.3,y-r*.45,0,x,y,r)
    paint.addColorStop(0,'#e8d7ef');paint.addColorStop(.28,worm.style==='Stripes'&&i%8<4?tail:front);paint.addColorStop(.85,tail);paint.addColorStop(1,'#3b2448')
    dot(c,x,y,r,paint)
  }
  for(let i=5;i<42;i+=4){
    const {x,y,r}=points[i]
    if(worm.pattern!=='None')mark(c,icons[worm.pattern],x,y,r*.6,tints[worm.patternTint])
    if(worm.spikes!=='None')mark(c,icons[worm.spikes],x,y-r+2,r*.7,tints[worm.spikesTint])
  }
  const end=points.at(-1)
  portrait(c,end.x,end.y,end.r*1.08,worm.face,worm.head)
}
function label(parent,text){
  const heading=document.createElement('h3');heading.textContent=text;parent.append(heading)
}
function setDesign(key,value){
  worm[key]=value
  if(key==='face')worm.head='Classic'
  document.querySelector('#save').textContent='Save design'
  renderEditor()
}
function choice(parent,key,value,title,style){
  const b=document.createElement('button')
  b.className=style
  b.setAttribute('aria-pressed',String(worm[key]===value))
  b.setAttribute('aria-label',title)
  b.onclick=()=>setDesign(key,value)
  parent.append(b)
  return b
}
function swatches(key,values){
  const grid=document.createElement('div');grid.className='swatch-grid';editor.append(grid)
  values.forEach((pair,i)=>{
    const b=choice(grid,key,i,pair.join(' / '),'')
    b.style.background='linear-gradient(135deg,'+pair[0]+' 50%,'+pair.at(-1)+' 50%)'
  })
}
function renderEditor(){
  const scroll=editor.scrollTop
  editor.replaceChildren()
  if(category==='body'){
    label(editor,'Body colours');swatches('body',bodyPairs)
    label(editor,'Body style')
    for(const style of ['Smooth','Stripes'])choice(editor,'style',style,style,'style-choice').textContent=style
  }else{
    const grid=document.createElement('div');grid.className='option-grid';editor.append(grid)
    for(const name of studioOptions[category]){
      const b=choice(grid,category,name,name,'opt')
      if(category==='face'||category==='head'){
        const sample=document.createElement('canvas');sample.width=150;sample.height=122
        portrait(sample.getContext('2d'),75,65,49,category==='face'?name:'Classic',category==='head'?name:'Classic')
        b.append(sample)
        if(category==='face' && worm.head!=='Classic')b.setAttribute('aria-pressed','false')
      }else{
        const icon=document.createElement('b')
        icon.textContent=icons[name];icon.style.color=tints[worm[category+'Tint']];b.append(icon)
      }
      b.append(document.createTextNode(name))
    }
    if(category==='pattern'||category==='spikes'){
      label(editor,'Tint');swatches(category+'Tint',tints.map(c=>[c]))
    }
  }
  editor.scrollTop=scroll
  renderWorm()
}
for(const name of ['Face','Head','Body','Pattern','Spikes']){
  const button=document.createElement('button')
  button.textContent=name;button.setAttribute('aria-pressed',String(name==='Face'))
  const group=document.querySelector('.edit-tabs');group.append(button)
  button.onclick=()=>{category=name.toLowerCase();select(group,button);editor.scrollTop=0;renderEditor()}
}
function pick(items){return items[Math.floor(Math.random()*items.length)]}
document.querySelector('#random').onclick=()=>{
  for(const [key,values] of Object.entries(studioOptions))worm[key]=pick(values)
  worm.body=Math.floor(Math.random()*bodyPairs.length);worm.style=pick(['Smooth','Stripes'])
  worm.patternTint=Math.floor(Math.random()*tints.length);worm.spikesTint=Math.floor(Math.random()*tints.length)
  document.querySelector('#save').textContent='Save design';renderEditor()
}
document.querySelector('#save').onclick=event=>{
  try{localStorage.setItem(storageKey,JSON.stringify(worm));event.target.textContent='✓ Saved in preview'}
  catch{event.target.textContent='Saved for this session'}
}
renderEditor()
