'use strict';
/* Original, dependency-free controls using HTMLMediaElement. Native audio remains as fallback. */
(function(){
const ICONS={"play":"<svg viewBox=\"0 0 24 24\" aria-hidden=\"true\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.8\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M8 5l12 7-12 7z\" fill=\"currentColor\" stroke=\"none\"/></svg>","pause":"<svg viewBox=\"0 0 24 24\" aria-hidden=\"true\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.8\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M9 5v14M15 5v14\" stroke-width=\"3.5\"/></svg>","back":"<svg viewBox=\"0 0 24 24\" aria-hidden=\"true\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.8\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M4 11a8 8 0 1 1 2 6M4 4v7h7\"/></svg>","forward":"<svg viewBox=\"0 0 24 24\" aria-hidden=\"true\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.8\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M20 11a8 8 0 1 0-2 6M20 4v7h-7\"/></svg>","volume":"<svg viewBox=\"0 0 24 24\" aria-hidden=\"true\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.8\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M3 9h4l5-4v14l-5-4H3zM16 9a4 4 0 0 1 0 6M19 6a8 8 0 0 1 0 12\"/></svg>","mute":"<svg viewBox=\"0 0 24 24\" aria-hidden=\"true\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.8\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M3 9h4l5-4v14l-5-4H3zM16 9l5 6m0-6-5 6\"/></svg>","stop":"<svg viewBox=\"0 0 24 24\" aria-hidden=\"true\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.8\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><rect x=\"6\" y=\"6\" width=\"12\" height=\"12\" rx=\"2\" fill=\"currentColor\" stroke=\"none\"/></svg>"};
const finite=n=>Number.isFinite(n)&&n>=0;
const limit=(n,a,b)=>Math.max(a,Math.min(b,n));
function format(s){if(!finite(s))return '–:–';s=Math.floor(s);return Math.floor(s/60)+':'+String(s%60).padStart(2,'0')}
function spoken(s){s=Math.max(0,Math.floor(s||0));return Math.floor(s/60)+' minutes '+s%60+' seconds'}
function setup(audio,root){
 const part=k=>root.querySelector('[data-part="'+k+'"]');
 const seek=part('seek'),toggle=part('toggle'),back=part('back'),forward=part('forward'),volume=part('volume'),mute=part('mute'),state=part('state'),elapsed=part('elapsed'),duration=part('duration'),volText=part('volText');
 if([seek,toggle,back,forward,volume,mute,state,elapsed,duration,volText].some(x=>!x))return;
 let scrubbing=false,busy=false,message='',waiting=false;
 function source(){return !!(audio.getAttribute('src')||audio.currentSrc)}
 function total(){return finite(audio.duration)&&audio.duration>0?audio.duration:0}
 function canSeek(){return total()>0&&audio.seekable&&audio.seekable.length>0}
 function update(){
  const exists=source(),d=total(),t=d?limit(audio.currentTime||0,0,d):0,paused=audio.paused||audio.ended;
  toggle.disabled=!exists||busy;toggle.innerHTML=ICONS[paused?'play':'pause'];toggle.setAttribute('aria-label',paused?'Play':'Pause');
  root.dataset.playing=String(!paused);
  seek.disabled=!canSeek();back.disabled=forward.disabled=!canSeek();seek.max=String(d||1);
  if(!scrubbing){seek.value=String(t);elapsed.textContent=format(t);seek.setAttribute('aria-valuetext',spoken(t)+(d?' of '+spoken(d):''))}
  duration.textContent=d?format(d):'–:–';
  let end=0;try{for(let i=0;i<audio.buffered.length;i++){if(audio.buffered.start(i)<=t+.2&&audio.buffered.end(i)>=t){end=audio.buffered.end(i);break}}}catch{}
  const pos=d?Number(seek.value)/d*100:0;
  seek.style.setProperty('--played',limit(pos,0,100)+'%');seek.style.setProperty('--buffered',d?limit(Math.max(end/d*100,pos),0,100)+'%':'0%');
  const v=audio.muted?0:Math.round(audio.volume*100);volume.value=String(v);volume.style.setProperty('--played',v+'%');volText.textContent=v+'%';mute.innerHTML=ICONS[audio.muted||v===0?'mute':'volume'];mute.setAttribute('aria-pressed',String(audio.muted));mute.setAttribute('aria-label',audio.muted?'Unmute':'Mute');
  volume.disabled=!exists;mute.disabled=!exists;
  const status=message||(!exists?'Choose a recording to listen.':audio.error?'Audio unavailable. Try another recording.':busy||waiting?'Loading audio…':audio.ended?'Track finished':audio.seeking?'Seeking…':paused?'Ready to listen':'Playing');
  if(state.textContent!==status)state.textContent=status;
 }
 function moveTo(value){if(!canSeek())return;let t=limit(value,0,total());try{const ranges=audio.seekable;let best=null,dist=Infinity;for(let i=0;i<ranges.length;i++){const x=limit(t,ranges.start(i),ranges.end(i));if(Math.abs(x-t)<dist){best=x;dist=Math.abs(x-t)}}if(best!==null)audio.currentTime=best;message=''}catch{message='Seeking is unavailable for this source.'}update()}
 seek.addEventListener('input',()=>{scrubbing=true;const t=Number(seek.value);elapsed.textContent=format(t);seek.setAttribute('aria-valuetext',spoken(t)+' of '+spoken(total()));seek.style.setProperty('--played',(total()?t/total()*100:0)+'%')});
 seek.addEventListener('change',()=>{const t=Number(seek.value);scrubbing=false;moveTo(t)});
 for(const ev of ['pointercancel','blur'])seek.addEventListener(ev,()=>{scrubbing=false;update()});
 back.onclick=()=>moveTo(audio.currentTime-15);forward.onclick=()=>moveTo(audio.currentTime+15);
 toggle.onclick=async()=>{if(!source()||busy)return;message='';if(!audio.paused&&!audio.ended){audio.pause();update();return}busy=true;update();try{if(audio.ended&&canSeek())moveTo(0);await audio.play()}catch{message='Could not start audio. Tap play to retry.'}finally{busy=false;update()}};
 volume.addEventListener('input',()=>{message='';try{const wanted=Number(volume.value)/100;audio.volume=wanted;audio.muted=wanted===0;if(Math.abs(audio.volume-wanted)>.02&&wanted>0)message='Use your device volume buttons.'}catch{message='Use your device volume buttons.'}update()});
 mute.onclick=()=>{audio.muted=!audio.muted;if(!audio.muted&&audio.volume===0)audio.volume=.10;update()};
 for(const ev of ['loadedmetadata','durationchange','timeupdate','progress','play','pause','ended','volumechange','seeking','seeked','canplay','playing','waiting','stalled','emptied','loadstart','error'])audio.addEventListener(ev,()=>{if(['waiting','stalled','loadstart'].includes(ev))waiting=true;if(['playing','canplay','pause','ended','error','emptied'].includes(ev))waiting=false;if(['loadstart','emptied'].includes(ev)){message='';scrubbing=false;busy=false}update()});
 // A source attribute change can precede media events, particularly on slow networks.
 if(typeof MutationObserver!=='undefined')new MutationObserver(update).observe(audio,{attributes:true,attributeFilter:['src']});
 update();audio.controls=false;audio.hidden=true;root.hidden=false;return {update,moveTo};
}
if(typeof module!=='undefined'&&module.exports)module.exports={setup,format};
if(typeof document!=='undefined')for(const root of document.querySelectorAll('[data-transport]')){const audio=document.getElementById(root.dataset.transport);if(audio)try{setup(audio,root)}catch(e){audio.hidden=false;audio.controls=true;root.hidden=true;console.warn('NeuroSound custom player fallback',e)}}
})();