'use strict';
(function(){
const $=id=>document.getElementById(id), modes=['routineMode','routineFocus','routineBreak','routineCycles','routineSleep'];
let plan=null,interval=0;
function duration(){return Number($('routineMode').value==='sleep'?$('routineSleep').value:$('routineFocus').value)*60}
function format(seconds){return Math.floor(seconds/60)+':'+String(seconds%60).padStart(2,'0')}
function ui(){const mode=$('routineMode').value;$('focusOptions').hidden=mode==='sleep';$('sleepOptions').hidden=mode!=='sleep';for(const k of modes)$(k).disabled=!!plan;$('routineStart').disabled=!!plan;$('routineCancel').disabled=!plan;$('timerChip').hidden=!plan;if(!plan)$('routineTime').textContent=format(duration())}
function finish(msg){clearInterval(interval);interval=0;plan=null;ui();$('routineStatus').textContent=msg}
function tick(){if(!plan)return;const now=Date.now(),seconds=Math.max(0,Math.ceil((plan.end-now)/1000));$('routineTime').textContent=format(seconds);$('timerChip').textContent=format(seconds);if(seconds>0)return;if(plan.phase==='sleep'){$('miniStop').click();finish('Wind-down timer ended. Stop requested.');return}if(plan.phase==='focus'){$('miniStop').click();if(plan.cycle>=plan.cycles){finish('Focus routine complete.');return}plan.phase='break';plan.end=now+plan.breakSeconds*1000;$('routineStatus').textContent='Break '+plan.cycle+' / '+plan.cycles+' · audio stopped';return}plan.cycle++;plan.phase='focus';plan.end=now+plan.focusSeconds*1000;$('routineStatus').textContent='Focus '+plan.cycle+' / '+plan.cycles+' · choose audio if you wish'}
for(const k of modes)$(k).onchange=()=>{if(!plan)ui()};
$('routineStart').onclick=()=>{if(plan)return;const mode=$('routineMode').value;plan={phase:mode,cycle:1,cycles:Number($('routineCycles').value),focusSeconds:Number($('routineFocus').value)*60,breakSeconds:Number($('routineBreak').value)*60,end:Date.now()+duration()*1000};$('routineStatus').textContent=mode==='sleep'?'Wind-down timer running':'Focus 1 / '+plan.cycles;ui();tick();interval=setInterval(tick,250)};
$('routineCancel').onclick=()=>finish('Timer cancelled. Audio unchanged.');
document.addEventListener('visibilitychange',tick);
$('builderPlay').onclick=()=>{const layers={};for(const b of document.querySelectorAll('[data-builder-kind]')){const k=b.dataset.builderKind;layers[k]=b.checked?Number(document.querySelector('[data-builder-level="'+k+'"]').value):0}if(!Object.values(layers).some(x=>x>0)){$('builderStatus').textContent='Choose at least one audible layer.';return}sessionPresets.customJourney={title:'My noise mix',desc:'Your selected noise layers',category:'Relax',art:'forest',mode:'noise',noise:'off',min:Number($('builderDuration').value),scene:'aurora',layers};$('builderStatus').textContent='Mix ready.';requestPreset('customJourney')};
ui();
})();