import math, struct, io, wave, threading
from http.server import ThreadingHTTPServer, SimpleHTTPRequestHandler
from playwright.sync_api import sync_playwright, expect

def fixture():
    f=io.BytesIO()
    with wave.open(f,'wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(8000)
        w.writeframes(b''.join(struct.pack('<h',int(300*math.sin(2*math.pi*200*i/8000))) for i in range(8000*20)))
    return f.getvalue()

server=ThreadingHTTPServer(('127.0.0.1',0),SimpleHTTPRequestHandler)
threading.Thread(target=server.serve_forever,daemon=True).start()
base=f'http://127.0.0.1:{server.server_port}'
with sync_playwright() as p:
    browser=p.chromium.launch(args=['--autoplay-policy=no-user-gesture-required'])
    ctx=browser.new_context(**p.devices['Pixel 7'])
    page=ctx.new_page()
    errors=[]
    page.on('pageerror',lambda e: errors.append(str(e)))
    page.goto(base)
    expect(page.locator('#onboard')).to_be_visible()
    page.locator('#onSkip').click()
    page.locator('#heroPlay').click()
    expect(page.locator('#safetyDialog')).to_be_visible()
    page.locator('#confirmListen').click()
    expect(page.locator('#playerStatus')).to_have_text('Listening',timeout=10000)
    page.locator('nav button[data-go=home]').click()
    expect(page.locator('#mini')).to_be_visible()
    page.locator('#miniStop').click()
    expect(page.locator('#mini')).to_be_hidden()
    page.goto(base+'/#library')
    page.locator('#file').set_input_files({'name':'fixture.wav','mimeType':'audio/wav','buffer':fixture()})
    expect(page.locator('#localMediaPanel')).to_be_visible()
    expect(page.locator('#localTitle')).to_have_text('fixture.wav')
    toggle=page.locator('[data-transport=music] [data-part=toggle]')
    toggle.click()
    expect(toggle).to_have_attribute('aria-label','Pause',timeout=10000)
    page.locator('nav button[data-go=home]').click()
    expect(page.locator('#mini')).to_be_visible()
    assert page.locator('#music').evaluate('(a)=>!a.paused')
    page.locator('#miniToggle').click()
    assert page.locator('#music').evaluate('(a)=>a.paused')
    page.locator('#miniToggle').click()
    expect(page.locator('#miniToggle')).to_have_attribute('aria-label','Pause audio')
    page.locator('#miniOpen').click()
    expect(page.locator('#localMediaPanel')).to_be_visible()
    page.locator('#localStop').click()
    expect(page.locator('#library')).to_be_visible()
    assert page.locator('#music').evaluate('(a)=>a.paused')
    assert not errors, errors
    browser.close()
server.shutdown()
print('Mobile browser smoke passed')
