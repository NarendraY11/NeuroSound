import {readFile,writeFile,mkdir,copyFile} from 'node:fs/promises';
import {createHash} from 'node:crypto';
import {resolve} from 'node:path';
const dir=resolve('public-release'),shell=['index.html','app.js','style.css','sw.js','manifest.webmanifest','icon.svg','lumi.svg','noise-worklet.js','media-player.js','ambient-scenes.js','playback-shell.js','journey-tools.js','excellence-core.js'];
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