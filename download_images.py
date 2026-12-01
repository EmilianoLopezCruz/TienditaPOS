import urllib.request
import urllib.parse
import json
import os

out_dir = r"C:\Users\Usuario\.gemini\antigravity\scratch\TienditaPOS\web\img"
os.makedirs(out_dir, exist_ok=True)

# List of all 50 products with their target image filename and specific search query
products = [
    # Refrescos y Bebidas
    ("pepsi_1l.jpg", "pepsi 1.5", "pepsi"), # fallback query if needed
    ("pepsi_600ml.jpg", "pepsi 600ml", "pepsi 600"),
    ("pepsi_15l.jpg", "pepsi 1.5l", "pepsi 1.5"),
    ("pepsi_25l.jpg", "pepsi 2.5l", "pepsi 2.5"),
    ("pepsi_3l.jpg", "pepsi 3l", "pepsi 3"),
    ("pepsi_black.jpg", "pepsi black 600ml", "pepsi black"),
    ("coca_600ml.jpg", "coca cola original 600ml", "coca cola 600"),
    ("coca_15l.jpg", "coca cola original 1.5l", "coca cola 1.5"),
    ("coca_25l.jpg", "coca cola original 2.5l", "coca cola 2.5"),
    ("sprite_600ml.jpg", "refresco sprite 600ml", "sprite 600"),
    ("fanta_600ml.jpg", "refresco fanta naranja 600ml", "fanta 600"),
    ("manzanita_600ml.jpg", "refresco manzanita sol 600ml", "manzanita sol"),
    ("mirinda_600ml.jpg", "refresco mirinda 600ml", "mirinda 600"),
    ("agua_epura.jpg", "agua purificada epura 1l", "agua epura"),
    ("agua_bonafont.jpg", "agua bonafont 1l", "agua bonafont"),
    
    # Botanas y Frituras
    ("sabritas_sal.jpg", "sabritas sal 45g", "sabritas sal"),
    ("sabritas_limon.jpg", "sabritas limon 45g", "sabritas limon"),
    ("doritos_nacho.jpg", "doritos nacho 58g", "doritos nacho"),
    ("doritos_dinamita.jpg", "doritos dinamita", "doritos dinamita"),
    ("ruffles_queso.jpg", "ruffles queso 50g", "ruffles queso"),
    ("cheetos_torciditos.jpg", "cheetos torciditos 55g", "cheetos torciditos"),
    ("cheetos_flamin.jpg", "cheetos flamin hot", "cheetos flamin"),
    ("fritos_limon.jpg", "fritos sal limon", "fritos limon"),
    ("tostitos_verde.jpg", "tostitos salsa verde", "tostitos verde"),
    ("cacahuates_karate.jpg", "cacahuates karate japones", "cacahuates karate"),
    
    # Galletas y Pan Dulce
    ("chokis.jpg", "galletas chokis chocolate", "galletas chokis"),
    ("emperador_choc.jpg", "galletas emperador chocolate", "emperador chocolate"),
    ("marias_gamesa.jpg", "galletas marias gamesa 170g", "galletas marias"),
    ("oreo.jpg", "galletas oreo original", "galletas oreo"),
    ("principe_marinela.jpg", "galletas principe chocolate", "principe marinela"),
    ("gansito.jpg", "pastelito gansito marinela", "gansito marinela"),
    ("pinguinos.jpg", "pastelitos pinguinos marinela", "pinguinos marinela"),
    ("donas_bimbo.jpg", "donas azucaradas bimbo", "donas bimbo"),
    
    # Lácteos y Derivados
    ("leche_lala_entera.jpg", "leche lala entera 1l", "leche lala entera"),
    ("leche_lala_deslac.jpg", "leche lala deslactosada 1l", "leche lala deslactosada"),
    ("leche_nutri.jpg", "leche nutri clasica 1l", "nutri clasica"),
    ("danone_fresa.jpg", "yoghurt danone fresa bebible", "danone fresa bebible"),
    ("queso_panela.jpg", "queso panela nochebuena", "queso panela"),
    
    # Enlatados y Despensa
    ("atun_dolores_agua.jpg", "atun dolores agua 140g", "atun dolores agua"),
    ("atun_dolores_aceite.jpg", "atun dolores aceite 140g", "atun dolores aceite"),
    ("frijoles_costena.jpg", "frijoles negros la costena 580g", "frijoles la costena"),
    ("mayonesa_mccormick.jpg", "mayonesa mccormick limon 390g", "mayonesa mccormick limon"),
    ("maruchan_pollo.jpg", "sopa maruchan pollo", "maruchan pollo"),
    ("maruchan_camaron.jpg", "sopa maruchan camaron habanero", "maruchan camaron"),
    ("cafe_nescafe.jpg", "cafe nescafe clasico 120g", "nescafe clasico"),
    ("aceite_nutrioli.jpg", "aceite nutrioli 850ml", "aceite nutrioli"),
    
    # Higiene y Limpieza
    ("jabon_rosa_venus.jpg", "jabon rosa venus 100g", "rosa venus"),
    ("jabon_zote.jpg", "jabon zote blanco 200g", "zote blanco"),
    ("cloralex.jpg", "cloralex el rendidor 950ml", "cloralex rendidor"),
    ("colgate_triple.jpg", "pasta dental colgate triple accion", "colgate triple accion")
]

headers = {'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36'}

def fetch_image(filename, primary_query, fallback_query):
    dest = os.path.join(out_dir, filename)
    if os.path.exists(dest) and os.path.getsize(dest) > 1000:
        print(f"Already exists: {filename}")
        return True

    for q in [primary_query, fallback_query]:
        url = f"https://www.chedraui.com.mx/api/catalog_system/pub/products/search?ft={urllib.parse.quote(q)}&_from=0&_to=3"
        try:
            req = urllib.request.Request(url, headers=headers)
            with urllib.request.urlopen(req, timeout=10) as r:
                data = json.loads(r.read().decode('utf-8'))
                if data and len(data) > 0 and data[0].get('items'):
                    img_url = data[0]['items'][0]['images'][0]['imageUrl']
                    img_req = urllib.request.Request(img_url, headers=headers)
                    with urllib.request.urlopen(img_req, timeout=10) as ir:
                        content = ir.read()
                        with open(dest, 'wb') as f:
                            f.write(content)
                        print(f"Downloaded {filename} ({len(content)} bytes) using '{q}' -> {data[0].get('productName')}")
                        return True
        except Exception as e:
            # try next query
            pass
    print(f"FAILED: {filename}")
    return False

success = 0
for filename, q1, q2 in products:
    if fetch_image(filename, q1, q2):
        success += 1

print(f"\nDone! Successfully obtained {success}/{len(products)} images.")
