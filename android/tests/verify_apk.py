import zipfile,json,hashlib,pathlib
apk=pathlib.Path("android/app/build/outputs/apk/debug/app-debug.apk")
with zipfile.ZipFile(apk) as z:
    assert z.testzip() is None
    base="assets/www/"
    html=z.read(base+"index.html").decode()
    for token in ['id="home"','id="explore"','id="studio"','id="memory"','id="more"','href="/native-player"','id="batchReaction"','id="sceneVideo"']:
        assert token in html, token
    for f in ["app.js","style.css","quality-tools.js","ambient-scenes.js","noise-worklet.js","journey-tools.js","lumi.svg"]:
        assert base+f in z.namelist(),f
    for name,count in [("audio",8),("visuals",2)]:
        items=json.loads(z.read(base+name+"/manifest.json"))
        assert len(items)==count
        for item in items:
            info=z.getinfo(base+item["url"].lstrip("/"))
            data=z.read(info)
            assert len(data)==item["bytes"] and hashlib.sha1(data).hexdigest()==item["sha1"],item["id"]
            assert info.compress_type==zipfile.ZIP_STORED,item["id"]
    assert "classes.dex" in z.namelist()
print("APK verified: full interface, 8 original audio assets, 2 original videos, native classes")
