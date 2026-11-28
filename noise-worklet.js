/* NeuroSound continuous noise processor. */
class NeuroNoise extends AudioWorkletProcessor {
 constructor(options){super();this.kind=options.processorOptions.kind;this.z=[0,0,0,0,0,0,0];this.last=0;this.running=true;this.port.onmessage=e=>{if(e.data==='stop')this.running=false};}
 process(inputs,outputs){if(!this.running)return false;const out=outputs[0][0];if(!out)return true;for(let i=0;i<out.length;i++){const w=Math.random()*2-1;let v=w;if(this.kind==='pink'){const z=this.z;z[0]=.99886*z[0]+w*.0555179;z[1]=.99332*z[1]+w*.0750759;z[2]=.969*z[2]+w*.153852;z[3]=.8665*z[3]+w*.3104856;z[4]=.55*z[4]+w*.5329522;z[5]=-.7616*z[5]-w*.016898;v=(z[0]+z[1]+z[2]+z[3]+z[4]+z[5]+z[6]+w*.5362)*.11;z[6]=w*.115926;}else if(this.kind==='brown'){const k=Math.exp(-2*Math.PI*12/sampleRate);this.last=k*this.last+(1-k)*w;v=this.last*6;}out[i]=Math.max(-1,Math.min(1,v));}return true;}
}
registerProcessor('neuro-noise',NeuroNoise);