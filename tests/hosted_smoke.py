import json, os, pathlib, threading, re, subprocess
from functools import partial
from http.server import ThreadingHTTPServer, SimpleHTTPRequestHandler
from playwright.sync_api import sync_playwright, expect

root=pathlib.Path("public-release").resolve()
# Python's simple HTTP server omits byte-range support, which can make
# Chromium estimate OGG duration from a partial stream. Serve real ranges.
class RangeHandler(SimpleHTTPRequestHandler):
    def send_head(self):
        self.remaining=None
        header=self.headers.get("Range")
        path=self.translate_path(self.path)
        if not header or not os.path.isfile(path):
            return super().send_head()
        size=os.path.getsize(path)
        m=re.fullmatch(r"bytes=(\d*)-(\d*)",header.strip())
        if not m or not (m.group(1) or m.group(2)):
            self.send_error(416); return None
        if m.group(1):
            start=int(m.group(1)); end=min(size-1,int(m.group(2))) if m.group(2) else size-1
        else:
            start=max(0,size-int(m.group(2))); end=size-1
        if start>=size or start>end:
            self.send_error(416); return None
        f=open(path,"rb"); f.seek(start); self.remaining=end-start+1
        self.send_response(206); self.send_header("Content-type",self.guess_type(path))
        self.send_header("Accept-Ranges","bytes"); self.send_header("Content-Range",f"bytes {start}-{end}/{size}")
        self.send_header("Content-Length",str(self.remaining)); self.end_headers(); return f
    def copyfile(self, source, outputfile):
        if self.remaining is None: return super().copyfile(source,outputfile)
        try:
            while self.remaining:
                chunk=source.read(min(65536,self.remaining))
                if not chunk: break
                outputfile.write(chunk); self.remaining-=len(chunk)
        except (BrokenPipeError,ConnectionResetError):
            pass

server=ThreadingHTTPServer(("127.0.0.1",0),partial(RangeHandler,directory=str(root)))
threading.Thread(target=server.serve_forever,daemon=True).start()
base=f"http://127.0.0.1:{server.server_port}"
with sync_playwright() as p:
    browser=p.chromium.launch(args=["--autoplay-policy=no-user-gesture-required"])
    page=browser.new_page(**p.devices["Pixel 7"])
    errors=[]
    page.on("pageerror",lambda e: errors.append(str(e)))
    page.goto(base)
    page.locator("#onSkip").click()
    results=page.evaluate("""async () => {
        const entries=await (await fetch('/audio/manifest.json')).json(),result=[];
        for(const r of entries){
            if(!r.url.startsWith('/audio/'))throw Error('Not first party');
            const audio=new Audio();audio.muted=true;audio.preload='metadata';
            await new Promise((resolve,reject)=>{const t=setTimeout(()=>reject(Error(r.id+' timeout')),20000);audio.onloadedmetadata=()=>{clearTimeout(t);resolve()};audio.onerror=()=>{clearTimeout(t);reject(Error(r.id+' decode error'))};audio.src=r.url});
            await audio.play();if(!Number.isFinite(audio.duration)||audio.duration<=0)throw Error(r.id+' invalid duration');
            result.push([r.id,audio.duration]);audio.pause();audio.removeAttribute('src');audio.load();
        }
        return result;
    }""")
    assert len(results)==10,results
    expected={"mozart":354,"beethoven":390.592,"rain":124.578,"stream":145.529,"birds":129.805,"wind":14.840,"guitar":167,"flute":146,"bachprelude":163,"bachfugue":116}
    for r in json.loads((root/"audio/manifest.json").read_text()):
        path=root/r["url"].lstrip("/")
        data=json.loads(subprocess.check_output(["ffprobe","-v","error","-show_streams","-show_format","-of","json",str(path)]))
        tracks=[s for s in data["streams"] if s["codec_type"]=="audio"]
        assert len(tracks)==1, r["id"]
        duration=float(data["format"]["duration"])
        assert abs(duration-expected[r["id"]])<2, (r["id"],duration,expected[r["id"]])
        observed=dict(results)[r["id"]]
        assert abs(duration-observed)<2, (r["id"],duration,observed)
    print("All ten browser durations match ffprobe and source catalogue within 2 seconds")
    page.locator('nav button[data-go=home]').click()
    page.locator('#home [data-listen=rainstudy]').click()
    if page.locator('#safetyDialog').is_visible(): page.locator('#confirmListen').click()
    expect(page.locator('#playerStatus')).to_have_text('Listening',timeout=20000)
    page.locator('[data-scene-tools=generated] [data-scene-expand]').click()
    expect(page.locator('#sceneVideo')).to_be_visible()
    page.locator('#sceneVideo').click()
    video=page.locator('#sceneDialog video')
    expect(video).to_have_count(1)
    page.wait_for_function("document.querySelector('#sceneDialog video')?.currentTime > 0.1",timeout=25000)
    assert video.evaluate('(v)=>v.muted && v.loop')
    page.emulate_media(reduced_motion="reduce")
    expect(page.locator('#sceneDialog video')).to_have_count(0)
    page.locator('#sceneClose').click()
    page.locator('#playerToggle').click()
    page.emulate_media(reduced_motion="no-preference")
    assert not errors,errors
    reports={}
    for name in ["home","explore","studio","library","memory","more"]:
        page.evaluate("(p)=>go(p)",name)
        page.add_script_tag(path="node_modules/axe-core/axe.min.js")
        result=page.evaluate("""async () => { const r=await axe.run({runOnly:{type:'tag',values:['wcag2a','wcag2aa','wcag21a','wcag21aa','wcag22aa']}});return r.violations.map(v=>({id:v.id,impact:v.impact,description:v.description,nodes:v.nodes.map(n=>({target:n.target,summary:n.failureSummary}))})); }""")
        reports[name]=result
    pathlib.Path("accessibility-report.json").write_text(json.dumps(reports,indent=2))
    print("ACCESSIBILITY FINDINGS",json.dumps({k:[(v["id"],v["impact"],len(v["nodes"])) for v in vs] for k,vs in reports.items()}))
    assert not any(reports.values()), reports
    print("HOSTED RECORDINGS",json.dumps(results))
    print("Hosted audio, actual rain mix, muted video and reduced motion passed")
    browser.close()
server.shutdown()
