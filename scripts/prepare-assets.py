"""Download unmodified, credited recordings into a staging folder; fail closed."""
import hashlib, json, pathlib, urllib.request, urllib.parse, subprocess, sys, tempfile, shutil
ROOT=pathlib.Path(__file__).resolve().parents[1]
records=json.loads((ROOT/'assets/manifest.json').read_text())['recordings']
out=ROOT/'verified-audio'
if out.exists(): raise SystemExit('Refuse to overwrite verified-audio; remove it explicitly before retry')
with tempfile.TemporaryDirectory(dir=ROOT) as tmp:
    staged=pathlib.Path(tmp)/'audio'; staged.mkdir()
    result=[]
    for r in records:
        url=r['url']
        if urllib.parse.urlparse(url).hostname not in {'upload.wikimedia.org','raw.githubusercontent.com'}: raise ValueError('Unexpected source host')
        req=urllib.request.Request(url,headers={'User-Agent':'NeuroSound-License-Verification/1.0 (https://github.com/NarendraY11/NeuroSound)'})
        with urllib.request.urlopen(req,timeout=60) as response:
            if urllib.parse.urlparse(response.geturl()).scheme!='https' or urllib.parse.urlparse(response.geturl()).hostname not in {'upload.wikimedia.org','raw.githubusercontent.com'}: raise ValueError('Unexpected redirect')
            data=response.read(65_000_001)
        if not 100<len(data)<=65_000_000: raise ValueError(r['id']+' invalid length')
        if r['bytes'] and r['bytes']!=len(data): raise ValueError(r['id']+' length mismatch')
        sha1=hashlib.sha1(data).hexdigest()
        if r['sha1'] and r['sha1']!=sha1: raise ValueError(r['id']+' checksum mismatch')
        if r['type']=='wav' and not (data[:4]==b'RIFF' and data[8:12]==b'WAVE'): raise ValueError('invalid WAV header')
        if r['type']=='ogg' and data[:4]!=b'OggS': raise ValueError('invalid OGG header')
        filename=r['filename']
        if pathlib.Path(filename).name!=filename: raise ValueError('unsafe filename')
        path=staged/filename; path.write_bytes(data)
        probe=json.loads(subprocess.check_output(['ffprobe','-v','error','-show_streams','-show_format','-of','json',str(path)]))
        audio=[s for s in probe['streams'] if s.get('codec_type')=='audio']
        if len(audio)!=1: raise ValueError('expected exactly one audio stream')
        codec=audio[0]['codec_name']
        if r['type']=='wav' and not codec.startswith('pcm_'): raise ValueError('WAV not PCM')
        if r['type']=='ogg' and codec not in {'vorbis','opus'}: raise ValueError('unexpected OGG codec')
        duration=float(probe['format']['duration'])
        if not 0<duration<7200: raise ValueError('invalid duration')
        subprocess.run(['ffmpeg','-nostdin','-v','error','-xerror','-i',str(path),'-f','null','-'],check=True)
        result.append({**r,'bytes':len(data),'sha1':sha1,'sha256':hashlib.sha256(data).hexdigest(),'codec':codec,'sampleRate':audio[0]['sample_rate'],'channels':audio[0]['channels'],'durationSeconds':duration,'licenseStatus':'source metadata; legal review before public hosting'})
        print(r['id'],codec,len(data),round(duration,2),flush=True)
    (staged/'verified-manifest.json').write_text(json.dumps(result,indent=2))
    (staged/'CREDITS.md').write_text('# Audio credits\n\n'+'\n\n'.join(f"## {r['name']}\n{r['credit']}\n\n{r['license']} — {r['licenseUrl']}\n\nSource: {r['source']}\n\nOriginal distribution file: {r['url']}\n\nNo modifications by NeuroSound." for r in result))
    shutil.move(str(staged),str(out))
print('All recording files passed byte/header/decode checks. Staged only; not published.')
