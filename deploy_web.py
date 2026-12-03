import base64
import io
import json
import os
import urllib.error
import urllib.request
import zipfile
from PIL import Image

ROOT = r"C:\Users\Usuario\.gemini\antigravity\scratch\TienditaPOS"
web_dir = os.path.join(ROOT, "web")
zip_path = os.path.join(ROOT, "site.zip")
bundle_path = os.path.join(web_dir, "img_bundle.json")

# Construir img_bundle.json para respetar el límite de 100 archivos de ship.page
# manteniendo las 400 miniaturas reales disponibles en la web pública.
img_dir = os.path.join(web_dir, "img")
prod_res_dir = os.path.join(ROOT, "src", "application", "recursos", "productos")
scan_dirs = [d for d in (img_dir, prod_res_dir) if os.path.isdir(d)]
seen_names = set()
bundle = {}
for sdir in scan_dirs:
    for fname in sorted(os.listdir(sdir)):
        low = fname.lower()
        if not low.endswith((".jpg", ".jpeg", ".png")) or low == "logo_tiendita.png" or fname in seen_names:
            continue
        seen_names.add(fname)
        fpath = os.path.join(sdir, fname)
        try:
            with Image.open(fpath) as im:
                im = im.convert("RGB")
                im.thumbnail((150, 150))
                buf = io.BytesIO()
                im.save(buf, format="JPEG", quality=62, optimize=True)
                b64 = base64.b64encode(buf.getvalue()).decode("ascii")
                bundle[f"img/{fname}"] = "data:image/jpeg;base64," + b64
        except Exception as ex:
            print("Warn img:", fname, ex)

# Asegurar logo actualizado en web/img/logo_tiendita.png para publicacion
src_logo = os.path.join(ROOT, "src", "application", "recursos", "logo_tiendita.png")
dst_logo = os.path.join(img_dir, "logo_tiendita.png")
if os.path.isfile(src_logo):
    os.makedirs(img_dir, exist_ok=True)
    import shutil
    shutil.copy2(src_logo, dst_logo)

with open(bundle_path, "w", encoding="utf-8") as bf:
    json.dump(bundle, bf, separators=(",", ":"))
print(f"img_bundle.json creado: {len(bundle)} imágenes ({os.path.getsize(bundle_path)} bytes)")

include_files = [
    "index.html",
    "producto.html",
    "styles.css",
    "app.js",
    "productos.json",
    "img_bundle.json",
    os.path.join("img", "placeholder.svg"),
    os.path.join("img", "logo_tiendita.png"),
]

with zipfile.ZipFile(zip_path, "w", zipfile.ZIP_DEFLATED) as z:
    for rel in include_files:
        full_path = os.path.join(web_dir, rel)
        if os.path.isfile(full_path):
            z.write(full_path, rel.replace("\\", "/"))

print("Zipped web folder (archivos:", len(include_files), "), size:", os.path.getsize(zip_path), "bytes")

req = urllib.request.Request(
    "https://ship.page/deploy",
    data=open(zip_path, "rb").read(),
    headers={"Content-Type": "application/zip"},
    method="POST",
)

try:
    with urllib.request.urlopen(req, timeout=45) as response:
        res = json.loads(response.read().decode("utf-8"))
        print("Deployment URL:", res.get("url"))
        print("Slug:", res.get("slug"))
        print("Claim URL:", res.get("claim_url"))

        url_publica = res.get("url").rstrip("/")
        with open(os.path.join(ROOT, "deployed_url.txt"), "w", encoding="utf-8") as out:
            out.write(url_publica)
except urllib.error.HTTPError as he:
    print("Deployment HTTP error:", he.code, he.read().decode("utf-8", "ignore"))
except Exception as e:
    print("Deployment error:", e)
