import {readFile,writeFile,mkdir,copyFile} from 'node:fs/promises';
import {createHash} from 'node:crypto';
import {resolve} from 'node:path';
const dir=resolve('public-release'),shell=['index.html','app.js','style.css','sw.js','manifest.webmanifest','icon.svg','lumi.svg','lumi-sleep.svg','lumi-focus.svg','noise-worklet.js','media-player.js','ambient-scenes.js','playback-shell.js','journey-tools.js','excellence-core.js','quality-tools.js','release-tools.js','hindi.js','art-piano.svg','art-guitar.svg','art-flute.svg','art-nature.svg','discovery.css','google0f84d5571ae49af4.html'];
await mkdir(dir,{recursive:true});await mkdir(resolve(dir,'audio'),{recursive:true});
for(const name of shell)await copyFile(name,resolve(dir,name));
const src=await readFile('app.js','utf8'),match=src.match(/const RECORDINGS=(\[[^\n]+\]);/);if(!match)throw Error('catalogue missing');
const records=JSON.parse(match[1]);
for(const r of records){
 if(r.commonsFile&&!r.sha1){const q=new URL('https://commons.wikimedia.org/w/api.php');for(const [k,v] of Object.entries({action:'query',titles:'File:'+r.commonsFile,prop:'imageinfo',iiprop:'url|size|sha1|timestamp',iilimit:'1',format:'json',formatversion:'2'}))q.searchParams.set(k,v);const resp=await fetch(q,{signal:AbortSignal.timeout(30000),headers:{'User-Agent':'NeuroSound/0.9 (https://github.com/NarendraY11/NeuroSound)'}});if(!resp.ok)throw Error('Commons metadata '+resp.status);const data=await resp.json(),info=data.query?.pages?.[0]?.imageinfo?.[0];if(!info||info.timestamp.slice(0,16)!==r.commonsTime.slice(0,16))throw Error('Unexpected Commons revision '+r.id);let sha=info.sha1;if(!/^[a-f0-9]{40}$/i.test(sha)){let n=0n;for(const c of sha.toLowerCase())n=n*36n+BigInt(parseInt(c,36));sha=n.toString(16).padStart(40,'0')}r.sha1=sha;r.bytes=info.size;r.url=info.url;}

 if(!/^[a-z0-9-]+$/.test(r.id)||!['ogg','wav'].includes(r.type)||!r.bytes||!r.sha1)throw Error('Unverified recording '+r.id);
 const url=new URL(r.url);if(url.protocol!=='https:'||!['upload.wikimedia.org','raw.githubusercontent.com'].includes(url.hostname))throw Error('Unexpected source');
 const response=await fetch(url,{redirect:'error',signal:AbortSignal.timeout(90000),headers:{'User-Agent':'NeuroSound/0.9 (https://github.com/NarendraY11/NeuroSound)'}});
 if(!response.ok)throw Error(r.id+' HTTP '+response.status);
 const bytes=Buffer.from(await response.arrayBuffer());if(bytes.length!==r.bytes||createHash('sha1').update(bytes).digest('hex')!==r.sha1)throw Error('Integrity failure '+r.id);
 const name=r.id+'-'+r.sha1.slice(0,12)+'.'+r.type;await writeFile(resolve(dir,'audio',name),bytes);
 r.sourceUrl=r.url;r.url='/audio/'+name;
 console.log('VERIFIED STATIC AUDIO',r.id,bytes.length,r.sha1);
}
await writeFile(resolve(dir,'app.js'),src.replace(match[0],'const RECORDINGS='+JSON.stringify(records)+';'));
await writeFile(resolve(dir,'audio','manifest.json'),JSON.stringify(records,null,2));
await writeFile(resolve(dir,'audio','credits.txt'),records.map(r=>[r.name,r.credit,r.license+' '+r.licenseUrl,r.source,r.sourceUrl,'No changes to the original distribution bytes.'].join('\n')).join('\n\n'));
console.log('All '+records.length+' original recordings staged for same-origin static hosting.');
const videos=[{"id":"rain","file":"Raindrops against the window in the night city, Las Palmas.webm","minute":"2018-03-02T21:57","credit":"slavikfi (Vjatseslav Robtsenkov), via Pixabay / Wikimedia Commons","source":"https://commons.wikimedia.org/wiki/File:Raindrops_against_the_window_in_the_night_city,_Las_Palmas.webm","license":"CC0 1.0"},{"id":"stream","file":"Running Stream Of Water.webm","minute":"2017-02-02T11:05","credit":"jLasWilson, via Pixabay / Wikimedia Commons","source":"https://commons.wikimedia.org/wiki/File:Running_Stream_Of_Water.webm","license":"CC0 1.0","sha1":"c5c62f7bb546e0a3ae54c4ca573e331ce284b054","bytes":12647000}];
await mkdir(resolve(dir,'visuals'),{recursive:true});
for(const v of videos){const q=new URL('https://commons.wikimedia.org/w/api.php');for(const [k,value] of Object.entries({action:'query',titles:'File:'+v.file,prop:'imageinfo',iiprop:'url|size|sha1|timestamp',iilimit:'1',format:'json',formatversion:'2'}))q.searchParams.set(k,value);const reply=await fetch(q,{signal:AbortSignal.timeout(30000),headers:{'User-Agent':'NeuroSound/0.9 (https://github.com/NarendraY11/NeuroSound)'}});if(!reply.ok)throw Error('Video metadata HTTP '+reply.status);const info=(await reply.json()).query?.pages?.[0]?.imageinfo?.[0];if(!info||info.timestamp.slice(0,16)!==v.minute||info.size>20000000)throw Error('Unexpected video revision '+v.id);let sha=info.sha1;if(!/^[a-f0-9]{40}$/i.test(sha)){let n=0n;for(const ch of sha.toLowerCase())n=n*36n+BigInt(parseInt(ch,36));sha=n.toString(16).padStart(40,'0')}if(v.sha1&&sha!==v.sha1||v.bytes&&info.size!==v.bytes)throw Error('Pinned visual mismatch');const url=new URL(info.url);if(url.hostname!=='upload.wikimedia.org'||url.protocol!=='https:')throw Error('Invalid visual URL');const resp=await fetch(url,{redirect:'error',signal:AbortSignal.timeout(90000)});if(!resp.ok)throw Error('Video HTTP '+resp.status);const data=Buffer.from(await resp.arrayBuffer());if(data.length!==info.size||createHash('sha1').update(data).digest('hex')!==sha||data.subarray(0,4).toString('hex')!=='1a45dfa3')throw Error('Visual validation failed');await writeFile(resolve(dir,'visuals',v.id+'.webm'),data);v.sha1=sha;v.bytes=data.length;v.url='/visuals/'+v.id+'.webm';console.log('VERIFIED STATIC VIDEO',v.id,v.bytes,v.sha1)}
await writeFile(resolve(dir,'visuals','manifest.json'),JSON.stringify(videos,null,2));

await import('./build-discovery.mjs');
