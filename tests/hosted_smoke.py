import json, os, pathlib, threading
from functools import partial
from http.server import ThreadingHTTPServer, SimpleHTTPRequestHandler
from playwright.sync_api import sync_playwright, expect

root=pathlib.Path("public-release").resolve()
server=ThreadingHTTPServer(("127.0.0.1",0),partial(SimpleHTTPRequestHandler,directory=str(root)))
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
    assert len(results)==8,results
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
    print("HOSTED RECORDINGS",json.dumps(results))
    print("Hosted audio, actual rain mix, muted video and reduced motion passed")
    browser.close()
server.shutdown()
