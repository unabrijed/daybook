'use strict';
const $=selector=>document.querySelector(selector);
const plot=$('#plot'), tips=$('#tooltip');
const series=[
 [404820,413700,412500,421250,414820,424450,431510,429000,434500,419220,416400,422250,419900,429100,443500,442900,452300,441660,439420,446160,448200,441990,459210,468940,466200,478420,473900,479430,475010,486240],
 [223500,228820,225800,225200,221900,233500,231500,249410,247970,245920,244400,237500,239950,238660,234480,229980,229210,247300,246380,243200,238820,237900,248000,253400,264200,259100,268520,260940,259200,254011]
];
let selected=0,days=30,points=[],values=[],active=0;
const date=new Date();
date.setHours(12,0,0,0);
function stamp(i){
  const d=new Date(date);
  d.setDate(date.getDate()+i-29);
  return d.toLocaleDateString('en-GB',{day:'numeric',month:'short'});
}
function money(v){
  return (v<0?'−':'')+(selected?'$':'£')+(Math.abs(v)/100).toLocaleString('en-GB',{minimumFractionDigits:2,maximumFractionDigits:2});
}
function mark(i,show){
  active=Math.max(0,Math.min(i,days-1));
  const [x,y]=points[active];
  for(const name of ['#halo','#point']){
    $(name).setAttribute('cx',x);
    $(name).setAttribute('cy',y);
  }
  $('#cursor').setAttribute('d',show?'M'+x+' '+y+'V'+plot.clientHeight:'');
  const text=stamp(30-days+active)+' · '+money(values[active]);
  plot.setAttribute('aria-valuenow',active+1);
  plot.setAttribute('aria-valuetext',text);
  tips.hidden=!show;
  if(show){
    tips.textContent=text;
    const pad=tips.offsetWidth/2;
    tips.style.left=Math.max(pad,Math.min(x,plot.clientWidth-pad))+'px';
    tips.style.bottom=plot.clientHeight-y+13+'px';
  }
}
function draw(){
  values=series[selected].slice(-days);
  const low=Math.min(...values),high=Math.max(...values),w=plot.clientWidth,h=plot.clientHeight;
  points=values.map((value,i)=>[5+(w-10)*i/(days-1),14+(h-34)*(high-value)/(high-low||1)]);
  const d='M'+points.map(p=>p.join(' ')).join(' L');
  $('#grid').setAttribute('d',[.1,.37,.64,.91].map(r=>'M0 '+(r*h)+'H'+w).join(' '));
  $('#line').setAttribute('d',d);
  $('#area').setAttribute('d',d+'V'+h+'H5Z');
  const n=w<400?4:6;
  $('.axis').replaceChildren(...Array.from({length:n},(_,i)=>{
    const span=document.createElement('span');
    span.textContent=stamp(30-days+Math.round(i*(days-1)/(n-1)));
    return span;
  }));
  const diff=values.at(-1)-values[0];
  $('#delta').textContent=(diff>=0?'↗ +':'↘ ')+money(diff);
  $('#compare').textContent='over '+days+' days';
  plot.setAttribute('aria-valuemax',days);
  mark(days-1,false);
}
function render(){
  const history=location.hash==='#history';
  for(const a of document.querySelectorAll('.web-nav a')){
    if(a.hash===(history?'#history':'#overview')) a.setAttribute('aria-current','page');
    else a.removeAttribute('aria-current');
  }
  $('#heading').textContent=history?'Balance history':'Your balance log';
  $('#logTitle').textContent=history?'All 30 entries':'Recent entries';
  $('#all').hidden=history;
  $('#label').textContent=selected?'Checking account · USD':'Everyday account · GBP';
  const data=series[selected];
  $('#amount').textContent=money(data.at(-1));
  for(const b of document.querySelectorAll('[data-index]')) b.setAttribute('aria-pressed',+b.dataset.index===selected);
  for(const b of document.querySelectorAll('[data-days]')) b.setAttribute('aria-pressed',+b.dataset.days===days);
  $('#rows').replaceChildren(...Array.from({length:history?30:5},(_,j)=>{
    const i=29-j,tr=document.createElement('tr'),diff=data[i]-data[i-1];
    tr.insertCell().textContent=stamp(i);
    tr.insertCell().textContent=money(data[i]);
    const cell=tr.insertCell();
    cell.textContent=i?(diff>0?'+':'')+money(diff):'—';
    if(diff<0) cell.className='loss';
    return tr;
  }));
  draw();
}
for(const b of document.querySelectorAll('[data-index]')) b.onclick=()=>{selected=+b.dataset.index;render()};
for(const b of document.querySelectorAll('[data-days]')) b.onclick=()=>{days=+b.dataset.days;render()};
for(const b of document.querySelectorAll('[data-guide]')) b.onclick=()=>$('dialog').showModal();
$('#close').onclick=()=>$('dialog').close();
function pointAt(e){mark(Math.round((e.clientX-plot.getBoundingClientRect().left-5)/(plot.clientWidth-10)*(days-1)),true)}
plot.onpointermove=plot.onpointerdown=pointAt;
plot.onpointerleave=e=>{if(e.pointerType==='mouse')mark(days-1,false)};
plot.onblur=()=>mark(days-1,false);
plot.onkeydown=e=>{
  const pos={ArrowLeft:active-1,ArrowRight:active+1,ArrowUp:active+1,ArrowDown:active-1,Home:0,End:days-1}[e.key];
  if(pos!==undefined){e.preventDefault();mark(pos,true)}
};
window.onhashchange=()=>{render();window.scrollTo(0,0)};
render();
new ResizeObserver(draw).observe(plot);
