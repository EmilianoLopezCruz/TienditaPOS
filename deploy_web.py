import os
import zipfile
import urllib.request
import json

web_dir = r"C:\Users\Usuario\.gemini\antigravity\scratch\TienditaPOS\web"
zip_path = r"C:\Users\Usuario\.gemini\antigravity\scratch\TienditaPOS\site.zip"

with zipfile.ZipFile(zip_path, 'w', zipfile.ZIP_DEFLATED) as z:
    for root, dirs, files in os.walk(web_dir):
        for f in files:
            full_path = os.path.join(root, f)
            rel_path = os.path.relpath(full_path, web_dir)
            z.write(full_path, rel_path)

print("Zipped web folder, size:", os.path.getsize(zip_path), "bytes")

req = urllib.request.Request(
    'https://ship.page/deploy',
    data=open(zip_path, 'rb').read(),
    headers={'Content-Type': 'application/zip'},
    method='POST'
)

try:
    with urllib.request.urlopen(req, timeout=30) as response:
        res = json.loads(response.read().decode('utf-8'))
        print("Deployment URL:", res.get('url'))
        print("Slug:", res.get('slug'))
        print("Claim URL:", res.get('claim_url'))
        
        url_publica = res.get('url').rstrip('/')
        with open(r"C:\Users\Usuario\.gemini\antigravity\scratch\TienditaPOS\deployed_url.txt", 'w', encoding='utf-8') as out:
            out.write(url_publica)
except Exception as e:
    print("Deployment error:", e)
