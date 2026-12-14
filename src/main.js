import * as THREE from 'three';
import './style.css';

const $ = (id) => document.getElementById(id);
const canvas = $('game-canvas');
const scene = new THREE.Scene();
scene.background = new THREE.Color(0x9eb3b7);
scene.fog = new THREE.Fog(0x9eb3b7, 95, 245);
const camera = new THREE.PerspectiveCamera(62, 1, 0.1, 480);
const renderer = new THREE.WebGLRenderer({canvas, antialias:true, powerPreference:'high-performance'});
renderer.outputColorSpace = THREE.SRGBColorSpace;
renderer.toneMapping = THREE.ACESFilmicToneMapping;
renderer.toneMappingExposure = 1.05;
renderer.shadowMap.enabled = false;

scene.add(new THREE.HemisphereLight(0xe8f2fa, 0x596b54, 2.0));
const sun = new THREE.DirectionalLight(0xffe0b8, 2.0);
sun.position.set(-70,120,60); scene.add(sun);
const mat = {
  grass:new THREE.MeshStandardMaterial({color:0x657b59,roughness:1}),
  road:new THREE.MeshStandardMaterial({color:0x303a3e,roughness:1}),
  curb:new THREE.MeshStandardMaterial({color:0x9a9b90,roughness:1}),
  line:new THREE.MeshBasicMaterial({color:0xd8d0aa}),
  tree:new THREE.MeshStandardMaterial({color:0x456c4b,roughness:1}),
  trunk:new THREE.MeshStandardMaterial({color:0x584536}),
  dark:new THREE.MeshStandardMaterial({color:0x172125,roughness:.6}),
  glass:new THREE.MeshStandardMaterial({color:0x263f4a,roughness:.2,metalness:.25}),
  tire:new THREE.MeshStandardMaterial({color:0x111619,roughness:.95}),
  rim:new THREE.MeshStandardMaterial({color:0xbac5c3,metalness:.6,roughness:.3})
};
function box(parent,w,h,d,material,x,y,z){
 const m=new THREE.Mesh(new THREE.BoxGeometry(w,h,d),material);
 m.position.set(x,y,z);parent.add(m);return m;
}
const ground=new THREE.Mesh(new THREE.PlaneGeometry(500,500),mat.grass);
ground.rotation.x=-Math.PI/2;ground.position.y=-.18;scene.add(ground);
const city=new THREE.Group();scene.add(city);
for(let i=-2;i<=2;i++){
 const v=new THREE.Mesh(new THREE.PlaneGeometry(14,500),mat.road);v.rotation.x=-Math.PI/2;v.position.set(i*62,-.06,0);city.add(v);
 const h=new THREE.Mesh(new THREE.PlaneGeometry(14,500),mat.road);h.rotation.set(-Math.PI/2,0,Math.PI/2);h.position.set(0,-.055,i*62);city.add(h);
 const l1=new THREE.Mesh(new THREE.BoxGeometry(.15,.025,500),mat.line);l1.position.set(i*62,.012,0);city.add(l1);
 const l2=new THREE.Mesh(new THREE.BoxGeometry(500,.025,.15),mat.line);l2.position.set(0,.012,i*62);city.add(l2);
}
for(let i=-2;i<=2;i++)for(const side of [-1,1]){
 const a=new THREE.Mesh(new THREE.PlaneGeometry(2.4,500),mat.curb);a.rotation.x=-Math.PI/2;a.position.set(i*62+side*8.3,-.015,0);city.add(a);
 const b=new THREE.Mesh(new THREE.PlaneGeometry(500,2.4),mat.curb);b.rotation.x=-Math.PI/2;b.position.set(0,-.014,i*62+side*8.3);city.add(b);
}
const buildingColors=[0x9b8b7b,0x7e9090,0xc1b49d,0x87938e,0x7c7a75,0xb39e88];
let seed=24681;
function rnd(){seed=(seed*1664525+1013904223)>>>0;return seed/4294967296;}
for(let gx=-2;gx<=2;gx++)for(let gz=-2;gz<=2;gz++){
 for(let k=0;k<3;k++){
  const sx=(rnd()>.5?1:-1),sz=(rnd()>.5?1:-1);
  const x=gx*62+sx*(17+rnd()*10),z=gz*62+sz*(17+rnd()*10);
  const w=7+rnd()*8,d=7+rnd()*8,h=8+rnd()*25;
  const material=new THREE.MeshStandardMaterial({color:buildingColors[Math.floor(rnd()*buildingColors.length)],roughness:.92});
  const b=box(city,w,h,d,material,x,h/2-.08,z);
  b.rotation.y=(rnd()-.5)*.1;
  box(city,w*.82,.16,d*.82,mat.dark,x,h+.02,z);
 }
}
for(let i=0;i<46;i++){
 const gx=Math.floor(rnd()*5)-2,gz=Math.floor(rnd()*5)-2;
 const x=gx*62+(rnd()>.5?1:-1)*(17+rnd()*9),z=gz*62+(rnd()>.5?1:-1)*(17+rnd()*9);
 const trunk=new THREE.Mesh(new THREE.CylinderGeometry(.18,.26,2.3,5),mat.trunk);trunk.position.set(x,1.15,z);city.add(trunk);
 const crown=new THREE.Mesh(new THREE.ConeGeometry(1.8,4.1,6),mat.tree);crown.position.set(x,4.0,z);crown.scale.setScalar(.8+rnd()*.4);city.add(crown);
}
const lampMat=new THREE.MeshStandardMaterial({color:0x2b3839,roughness:.6});
for(let road=-2;road<=2;road++)for(let k=-3;k<=3;k++)for(const side of [-1,1]){
 const x=road*62+side*10,z=k*62+13;
 const pole=new THREE.Mesh(new THREE.CylinderGeometry(.07,.12,4.8,5),lampMat);pole.position.set(x,2.4,z);city.add(pole);
 box(city,.62,.13,.22,mat.dark,x,4.8,z);
}
const car=new THREE.Group();scene.add(car);
const paint=new THREE.MeshStandardMaterial({color:0x9cdb40,metalness:.45,roughness:.28});
box(car,2.0,.62,4.1,paint,0,.73,0);
box(car,1.85,.2,1.25,paint,0,1.04,-1.18);
box(car,1.52,.72,1.82,mat.glass,0,1.34,.22);
box(car,1.58,.12,1.62,paint,0,1.73,.22);
const wheels=[];
for(const x of [-1,1])for(const z of [-1.3,1.3]){
 const w=new THREE.Mesh(new THREE.CylinderGeometry(.4,.4,.24,14),mat.tire);w.rotation.z=Math.PI/2;w.position.set(x,.45,z);car.add(w);wheels.push(w);
 const r=new THREE.Mesh(new THREE.CylinderGeometry(.21,.21,.25,12),mat.rim);r.rotation.z=Math.PI/2;r.position.copy(w.position);car.add(r);
}
for(const x of [-.7,.7]){
 const head=new THREE.Mesh(new THREE.BoxGeometry(.38,.12,.05),new THREE.MeshBasicMaterial({color:0xfff0cf}));head.position.set(x,.86,-2.08);car.add(head);
 const tail=new THREE.Mesh(new THREE.BoxGeometry(.38,.12,.05),new THREE.MeshBasicMaterial({color:0xc83f35}));tail.position.set(x,.8,2.08);car.add(tail);
}
car.position.set(0,0,6);

const checkpoints=[];
const checkpointGroup=new THREE.Group();scene.add(checkpointGroup);
const route=[new THREE.Vector3(0,1,-53),new THREE.Vector3(58,1,-62),new THREE.Vector3(62,1,56),new THREE.Vector3(-62,1,62),new THREE.Vector3(-62,1,-62)];
route.forEach((p,i)=>{
 const ring=new THREE.Mesh(new THREE.TorusGeometry(4,.22,7,28),new THREE.MeshBasicMaterial({color:0xc8f169,transparent:true,opacity:.84,side:THREE.DoubleSide}));
 ring.position.copy(p);ring.rotation.x=Math.PI/2;ring.userData.index=i;checkpointGroup.add(ring);checkpoints.push(ring);
});
const state={speed:0,yaw:0,steer:0,throttle:0,brake:0,started:false,paused:false,challenge:false,checkpoint:0,quality:'medium',shake:true,time:0};
const keys={};const touch={};
let last=performance.now();
function resize(){
 const w=innerWidth,h=innerHeight;camera.aspect=w/h;camera.fov=w/h<1?70:62;camera.updateProjectionMatrix();
 renderer.setPixelRatio(Math.min(devicePixelRatio||1,state.quality==='high'?1.45:state.quality==='medium'?1.2:.85));
 renderer.setSize(w,h,false);
}
addEventListener('resize',resize);resize();
function toast(message){const el=$('toast');el.textContent=message;el.classList.add('show');clearTimeout(toast.timer);toast.timer=setTimeout(()=>el.classList.remove('show'),1650);}
function screen(id){['start','pause-screen','settings-screen'].forEach(x=>$(x).classList.toggle('hidden',x!==id));}
function hud(on){['topbar','speed','map-wrap','controls'].forEach(x=>$(x).classList.toggle('hidden',!on));$('challenge').classList.toggle('hidden',!on||!state.challenge);}
function start(challenge){
 state.started=true;state.paused=false;state.challenge=challenge;state.checkpoint=0;state.speed=0;state.yaw=0;state.steer=0;car.position.set(0,0,6);car.rotation.y=0;
 $('challenge-text').textContent=challenge?'Reach the first checkpoint':'Free drive — explore the city';$('checkpoint-count').textContent='0 / 5 CHECKPOINTS';
 checkpointGroup.visible=challenge;screen('');hud(true);toast(challenge?'CHECKPOINT RUN STARTED':'FREE DRIVE · EXPLORE THE CITY');
}
function pause(){if(!state.started)return;state.paused=true;screen('pause-screen');hud(false);}
function resume(){state.paused=false;screen('');hud(true);}
function reset(){state.speed=0;state.yaw=0;car.position.set(0,0,6);car.rotation.y=0;toast('CAR RESET');}
$('drive').addEventListener('click',()=>start(false));
$('challenge-start').addEventListener('click',()=>start(true));
$('pause').addEventListener('click',pause);
$('resume').addEventListener('click',resume);
$('exit').addEventListener('click',()=>{state.started=false;state.paused=false;state.speed=0;hud(false);screen('start')});
$('settings-open').addEventListener('click',()=>screen('settings-screen'));
$('settings-back').addEventListener('click',()=>screen('pause-screen'));
$('reset').addEventListener('click',reset);
$('horn').addEventListener('click',()=>toast('BEEP BEEP'));
$('quality').addEventListener('change',e=>{state.quality=e.target.value;resize();toast(state.quality.toUpperCase()+' GRAPHICS APPLIED');});
$('shake').addEventListener('change',e=>state.shake=e.target.checked);
function hold(id,prop,value){
 const el=$(id);
 const down=e=>{e.preventDefault();touch[prop]=value;el.classList.add('active');try{el.setPointerCapture(e.pointerId)}catch{}};
 const up=e=>{e.preventDefault();touch[prop]=0;el.classList.remove('active')};
 el.addEventListener('pointerdown',down);el.addEventListener('pointerup',up);el.addEventListener('pointercancel',up);el.addEventListener('lostpointercapture',up);
}
hold('left','steer',-1);hold('right','steer',1);hold('gas','throttle',1);hold('brake','brake',1);
addEventListener('keydown',e=>{keys[e.key.toLowerCase()]=true;if(['ArrowUp','ArrowDown','ArrowLeft','ArrowRight',' '].includes(e.key))e.preventDefault();if(e.key==='Escape'&&state.started){state.paused?resume():pause();}});
addEventListener('keyup',e=>{keys[e.key.toLowerCase()]=false;});
function drive(dt){
 const forward=keys.w||keys.arrowup,back=keys.s||keys.arrowdown,left=keys.a||keys.arrowleft,right=keys.d||keys.arrowright;
 const throttle=Math.max(touch.throttle||0,forward?1:0),brake=Math.max(touch.brake||0,back?1:0);
 const steer=(touch.steer||0)+(right?1:0)-(left?1:0);
 if(throttle)state.speed+=19*dt;else if(brake)state.speed-=23*dt;else state.speed*=Math.pow(.983,dt*60);
 if(state.speed<0&&throttle)state.speed=Math.min(0,state.speed+10*dt);
 if(state.speed>0&&brake)state.speed=Math.max(0,state.speed-27*dt);
 state.speed=THREE.MathUtils.clamp(state.speed,-10,43);
 const factor=THREE.MathUtils.clamp(Math.abs(state.speed)/7,0,1);
 state.yaw+=THREE.MathUtils.clamp(steer,-1,1)*factor*(state.speed>=0?1:-1)*1.65*dt;
 const dist=state.speed*dt;car.position.x+=Math.sin(state.yaw)*dist;car.position.z-=Math.cos(state.yaw)*dist;car.rotation.y=state.yaw;
 wheels.forEach(w=>w.rotation.x+=dist/.4);
}
const desired=new THREE.Vector3(),look=new THREE.Vector3();
function cameraFollow(dt){
 const forward=new THREE.Vector3(Math.sin(state.yaw),0,-Math.cos(state.yaw));
 desired.copy(car.position).addScaledVector(forward,-9.5);desired.y=4.3+Math.min(Math.abs(state.speed)*.012,1.2);
 camera.position.lerp(desired,1-Math.pow(.001,dt));
 look.copy(car.position).addScaledVector(forward,4);look.y=1.15;camera.lookAt(look);
}
function updateHud(){
 const km=Math.round(Math.abs(state.speed)*3.6);
 $('speed-value').textContent=String(km).padStart(3,'0');
 $('gear').textContent=state.speed<-.25?'R':state.speed<.5?'N':'D';
 $('rpm').textContent=Math.round(900+Math.abs(state.speed)*95).toLocaleString()+' RPM';
 $('speed-fill').style.width=Math.min(100,km/160*100)+'%';
}
const map=$('mini-map'),ctx=map.getContext('2d');
function drawMap(){
 const w=map.width,h=map.height;ctx.clearRect(0,0,w,h);ctx.fillStyle='#17262a';ctx.fillRect(0,0,w,h);
 ctx.strokeStyle='#73827e';ctx.lineWidth=5;
 for(let i=0;i<5;i++){const p=12+i*24;ctx.beginPath();ctx.moveTo(p,0);ctx.lineTo(p,h);ctx.stroke();ctx.beginPath();ctx.moveTo(0,p);ctx.lineTo(w,p);ctx.stroke();}
 const x=w/2+car.position.x*.34,z=h/2+car.position.z*.34;
 ctx.fillStyle='#c8f169';ctx.beginPath();ctx.arc(x,z,4,0,Math.PI*2);ctx.fill();
 ctx.strokeStyle='#c8f169';ctx.lineWidth=2;ctx.beginPath();ctx.moveTo(x,z);ctx.lineTo(x+Math.sin(state.yaw)*11,z-Math.cos(state.yaw)*11);ctx.stroke();
}
function updateChallenge(dt){
 if(!state.challenge||state.checkpoint>=checkpoints.length)return;
 const cp=checkpoints[state.checkpoint];cp.rotation.z+=dt*.7;
 if(car.position.distanceTo(cp.position)<7){
  state.checkpoint++;$('checkpoint-count').textContent=state.checkpoint+' / 5 CHECKPOINTS';
  if(state.checkpoint>=5){$('challenge-text').textContent='Route complete — city champion';toast('ROUTE COMPLETE · NICE DRIVING');}
  else{$('challenge-text').textContent='Checkpoint '+(state.checkpoint+1)+': keep moving';toast('CHECKPOINT '+state.checkpoint+' / 5');}
 }
}
function frame(now){
 requestAnimationFrame(frame);const dt=Math.min((now-last)/1000,.035);last=now;
 if(state.started&&!state.paused){drive(dt);updateChallenge(dt);cameraFollow(dt);updateHud();state.time+=dt;if(state.shake&&Math.abs(state.speed)>25)camera.position.y+=Math.sin(state.time*22)*.018;}
 else{car.rotation.y+=dt*.025;cameraFollow(dt);}
 drawMap();renderer.render(scene,camera);
}
checkpointGroup.visible=false;requestAnimationFrame(frame);
document.addEventListener('visibilitychange',()=>{if(document.hidden&&state.started&&!state.paused)pause();});
