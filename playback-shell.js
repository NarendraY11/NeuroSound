'use strict';
(function(){
const $=id=>document.getElementById(id),media={recordAudio:$('recordAudio'),music:$('music')};
let selected='generated',page=location.hash.slice(1)||'home',running=false,sessionOwner=null;
const source=a=>!!a.getAttribute('src'),loaded=id=>id==='generated'?running:source(media[id]);
const title=id=>id==='recordAudio'?$('recordTitle').textContent:id==='music'?($('music').dataset.filename||'Local audio'):$('playerTitle').textContent;
const clock=t=>Number.isFinite(t)&&t>=0?Math.floor(t/60)+':'+String(Math.floor(t%60)).padStart(2,'0'):'–:–';
const session=navigator.mediaSession;
function action(k,fn){try{session?.setActionHandler(k,fn)}catch{}}
function clearSession(){if(!session)return;for(const k of ['play','pause','stop','seekbackward','seekforward','seekto'])action(k,null);try{session.metadata=null;session.playbackState='none';session.setPositionState()}catch{}sessionOwner=null}
function move(a,t){if(!Number.isFinite(t)||!Number.isFinite(a.duration)||!a.seekable.length)return;let best=null,dist=Infinity;for(let i=0;i<a.seekable.length;i++){let v=Math.max(a.seekable.start(i),Math.min(a.seekable.end(i),t));if(Math.abs(v-t)<dist){best=v;dist=Math.abs(v-t)}}try{if(best!==null)a.currentTime=best}catch{}}
function system(id){if(!session)return;if(id==='generated'||!loaded(id)){if(sessionOwner)clearSession();return}const a=media[id];if(sessionOwner!==id||session.metadata?.title!==title(id)){sessionOwner=id;try{session.metadata=new MediaMetadata({title:title(id),artist:'NeuroSound',artwork:[{src:location.origin+'/icon.svg',sizes:'any',type:'image/svg+xml'}]})}catch{}action('play',()=>{if(selected===id&&source(a))a.play().catch(()=>{})});action('pause',()=>a.pause());action('stop',()=>stop());action('seekbackward',x=>move(a,a.currentTime-(x.seekOffset||15)));action('seekforward',x=>move(a,a.currentTime+(x.seekOffset||15)));action('seekto',x=>move(a,x.seekTime))}
try{session.playbackState=a.paused||a.ended?'paused':'playing';if(Number.isFinite(a.duration)&&a.duration>0)session.setPositionState({duration:a.duration,position:Math.max(0,Math.min(a.duration,a.currentTime||0)),playbackRate:a.playbackRate||1})}catch{}
}
function refresh(){const id=selected,a=media[id],has=loaded(id);$('generatedPanel').hidden=id!=='generated';$('recordPlayer').hidden=id!=='recordAudio'||(!source(media.recordAudio)&&$('recordPlayer').hidden);$('localMediaPanel').hidden=id!=='music';$('mini').hidden=page==='player'||!has;$('miniToggle').hidden=id==='generated'||!has;
if(id==='generated'){$('miniTitle').textContent=title(id)}else if(has){$('miniTitle').textContent=title(id);$('miniText').textContent=(a.paused?'Paused':'Playing')+' · '+clock(a.currentTime)+' / '+clock(a.duration);$('miniToggle').textContent=a.paused?'▶':'Ⅱ';$('miniToggle').setAttribute('aria-label',a.paused?'Resume audio':'Pause audio')}system(id)}
function select(id){if(id!=='generated'&&!media[id])return;if(selected!==id&&sessionOwner)clearSession();selected=id;refresh()}
function stop(){const id=selected;if(id==='generated'){if(running)$('stop').click()}else if(id==='recordAudio')$('recordStop').click();else{const a=media.music;a.pause();try{a.currentTime=0}catch{}}if(id!=='generated'){select('generated');if(page==='player')go('library')}refresh()}
$('miniOpen').onclick=()=>go('player');$('miniStop').onclick=stop;$('miniToggle').onclick=()=>{const a=media[selected];if(!a||!source(a))return;if(a.paused||a.ended)a.play().catch(()=>{});else a.pause();refresh()};
$('localStop').onclick=stop;$('openLocal').onclick=()=>{if(source(media.music)){if(running||starting)stop();if(source(media.recordAudio))$('recordStop').click();select('music');go('player')}};
for(const [id,a] of Object.entries(media)){for(const ev of ['play','playing','pause','ended','timeupdate','durationchange','emptied','loadedmetadata','error'])a.addEventListener(ev,()=>{if(ev==='play'&&source(a))select(id);if(id==='music')$('openLocal').hidden=!source(a);if(selected===id)refresh()});if(typeof MutationObserver!=='undefined')new MutationObserver(()=>{if(id==='music')$('openLocal').hidden=!source(a);if(selected===id)refresh()}).observe(a,{attributes:true,attributeFilter:['src']})}
$('recordStop').addEventListener('click',()=>{if(selected==='recordAudio'){select('generated');if(page==='player')go('library')}});
window.NeuroPlayback={select,refresh,route(p){page=p;refresh()},generated(v){running=!!v;refresh()}};
refresh();
})();