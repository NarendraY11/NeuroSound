import pathlib, json, threading, re, struct
from functools import partial
from http.server import ThreadingHTTPServer, SimpleHTTPRequestHandler
from xml.etree import ElementTree as ET
from html.parser import HTMLParser
from playwright.sync_api import sync_playwright, expect

root=pathlib.Path("public-release")
origin="https://neurosound-olive.vercel.app"
ns={"s":"http://www.sitemaps.org/schemas/sitemap/0.9"}
urls=[x.text for x in ET.parse(root/"sitemap.xml").findall("s:url/s:loc",ns)]
assert len(urls)==26 and len(set(urls))==26
assert origin+"/sitemap.xml" in (root/"robots.txt").read_text()
png=(root/"social-preview.png").read_bytes()
assert png[:8]==b"\x89PNG\r\n\x1a\n" and struct.unpack(">II",png[16:24])==(1200,630)
titles=set()
for url in urls:
    path=url.removeprefix(origin).strip("/")
    src=(root/(path+".html" if path else "index.html")).read_text()
    assert f'<link rel="canonical" href="{url}">' in src, url
    title=re.search(r"<title>(.*?)</title>",src).group(1)
    assert title not in titles
    titles.add(title)
    assert '<meta name="description"' in src and 'og:image' in src
    for script in re.findall(r'<script type="application/ld\+json">(.*?)</script>',src):
        json.loads(script)
    if path: assert src.count("<h1>")==1 and 'class="discover-cta"' in src
    if path.startswith("hi/"): assert 'hreflang="en"' in src and '<html lang="hi">' in src
home=(root/"index.html").read_text()
for url in urls[1:]: assert 'href="/'+url.removeprefix(origin+"/")+'"' in home,url
class CleanHandler(SimpleHTTPRequestHandler):
    def translate_path(self,path):
        p=super().translate_path(path)
        if not pathlib.Path(p).exists() and pathlib.Path(p+".html").is_file(): return p+".html"
        return p
server=ThreadingHTTPServer(("127.0.0.1",0),partial(CleanHandler,directory=str(root.resolve())))
threading.Thread(target=server.serve_forever,daemon=True).start()
base=f"http://127.0.0.1:{server.server_port}"
with sync_playwright() as p:
    browser=p.chromium.launch()
    page=browser.new_page(**p.devices["Pixel 7"])
    errors=[]
    page.on("pageerror",lambda e:errors.append(str(e)))
    for url in urls[1:]:
        path=url.removeprefix(origin)
        assert page.goto(base+path).status==200
        assert page.locator("h1").is_visible()
        assert page.locator(".discover-cta").is_visible()
        assert page.evaluate("document.documentElement.scrollWidth <= innerWidth+1"),path
    page.goto(base+"/brown-noise")
    page.locator(".discover-cta").click()
    expect(page.locator("#player")).to_be_visible()
    expect(page.locator("#playerTitle")).to_have_text("Deep focus")
    assert page.evaluate("!active && !starting")
    expect(page.locator("#playerToggle")).to_have_attribute("aria-label","Play session")
    page.locator("#playerToggle").click()
    if page.locator("#safetyDialog").is_visible(): page.locator("#confirmListen").click()
    expect(page.locator("#playerStatus")).to_have_text("Listening",timeout=10000)
    page.locator("#playerToggle").click()
    page.goto(base+"/music/mozart-k448")
    page.locator(".discover-cta").click()
    expect(page.locator("#library")).to_be_visible()
    assert page.evaluate("document.getElementById('recordAudio').paused")
    assert not errors,errors
    page.goto(base+"/science/binaural-beats")
    page.add_script_tag(path="node_modules/axe-core/axe.min.js")
    result=page.evaluate("async()=> (await axe.run({runOnly:{type:'tag',values:['wcag2a','wcag2aa','wcag21a','wcag21aa']}})).violations.map(x=>x.id)")
    assert not result,result
    browser.close()
server.shutdown()
print("Discovery checks passed: 26 canonical URLs, 25 pages, sitemap, PNG social card, deep links, mobile width, no autoplay and automated accessibility.")
