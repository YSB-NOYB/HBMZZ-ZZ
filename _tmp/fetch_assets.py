import json, os, hashlib, sys, time
import urllib.request
missing = json.load(open("_tmp/missing_assets.json"))
base = os.path.expanduser("~/.gradle/caches/minecraft/assets/objects")
ok = fail = 0
for name, h, size in missing:
    p = os.path.join(base, h[:2], h)
    if os.path.exists(p) and os.path.getsize(p) == size:
        ok += 1
        continue
    os.makedirs(os.path.dirname(p), exist_ok=True)
    url = "https://resources.download.minecraft.net/%s/%s" % (h[:2], h)
    for attempt in range(3):
        try:
            req = urllib.request.Request(url, headers={"User-Agent": "curl/8.0"})
            with urllib.request.urlopen(req, timeout=20) as r:
                data = r.read()
            if hashlib.sha1(data).hexdigest() != h:
                print("HASH MISMATCH", name); break
            with open(p, "wb") as f:
                f.write(data)
            ok += 1
            break
        except Exception as e:
            if attempt == 2:
                fail += 1
                print("FAIL", name, e)
            time.sleep(1)
print("done ok=%d fail=%d" % (ok, fail))
