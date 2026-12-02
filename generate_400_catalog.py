import os
import json
import shutil
from PIL import Image, ImageDraw, ImageFont

BASE_DIR = r"C:\Users\Usuario\.gemini\antigravity\scratch\TienditaPOS"
WEB_IMG_DIR = os.path.join(BASE_DIR, "web", "img")
RES_DIR = os.path.join(BASE_DIR, "src", "application", "recursos")
PROD_IMG_DIR = os.path.join(RES_DIR, "productos")
os.makedirs(PROD_IMG_DIR, exist_ok=True)
os.makedirs(WEB_IMG_DIR, exist_ok=True)

# 1. Crear logotipo oficial para reportes JasperReports y Tickets
def crear_logo():
    logo_path = os.path.join(RES_DIR, "logo_tiendita.png")
    img = Image.new("RGBA", (240, 240), (15, 23, 42, 255))
    draw = ImageDraw.Draw(img)
    # Borde esmeralda redondeado
    draw.rounded_rectangle([8, 8, 232, 232], radius=36, fill=(15, 23, 42, 255), outline=(16, 185, 129, 255), width=8)
    # Icono toldo de tiendita
    draw.rounded_rectangle([42, 48, 198, 92], radius=12, fill=(16, 185, 129, 255))
    draw.rectangle([54, 92, 186, 162], fill=(255, 255, 255, 255))
    draw.rectangle([98, 114, 142, 162], fill=(15, 23, 42, 255))
    try:
        font_big = ImageFont.truetype("arialbd.ttf", 26)
        font_sm = ImageFont.truetype("arial.ttf", 14)
    except Exception:
        font_big = ImageFont.load_default()
        font_sm = ImageFont.load_default()
    draw.text((120, 188), "TIENDITA POS", fill=(255, 255, 255, 255), font=font_big, anchor="mm")
    draw.text((120, 212), "ABARROTES & QR", fill=(52, 211, 153, 255), font=font_sm, anchor="mm")
    img.save(logo_path)
    print("Logo creado:", logo_path)

crear_logo()

# Mapeo de imagenes reales existentes en web/img/
EXISTING_REAL_IMAGES = {
    "PROD_PEPSI1L": "pepsi_1l.jpg",
    "PROD_PEPSI600": "pepsi_600ml.jpg",
    "PROD_PEPSI15L": "pepsi_15l.jpg",
    "PROD_PEPSI25L": "pepsi_25l.jpg",
    "PROD_PEPSI3L": "pepsi_3l.jpg",
    "PROD_PEPSI_BLACK": "pepsi_black.jpg",
    "PROD_COCA600": "coca_600ml.jpg",
    "PROD_COCA15L": "coca_15l.jpg",
    "PROD_COCA25L": "coca_25l.jpg",
    "PROD_SPRITE600": "sprite_600ml.jpg",
    "PROD_FANTA600": "fanta_600ml.jpg",
    "PROD_MANZANITA600": "manzanita_600ml.jpg",
    "PROD_MIRINDA600": "mirinda_600ml.jpg",
    "PROD_AGUA_EPURA": "agua_epura.jpg",
    "PROD_BONAFONT": "agua_bonafont.jpg",
    "PROD_SABRITAS_SAL": "sabritas_sal.jpg",
    "PROD_SABRITAS_LIMON": "sabritas_limon.jpg",
    "PROD_DORITOS_NACHO": "doritos_nacho.jpg",
    "PROD_DORITOS_DINAMITA": "doritos_dinamita.jpg",
    "PROD_RUFFLES_QUESO": "ruffles_queso.jpg",
    "PROD_CHEETOS_TORCIDITOS": "cheetos_torciditos.jpg",
    "PROD_CHEETOS_FLAMIN": "cheetos_flamin.jpg",
    "PROD_FRITOS_LIMON": "fritos_limon.jpg",
    "PROD_TOSTITOS_VERDE": "tostitos_verde.jpg",
    "PROD_CACAHUATES_KARATE": "cacahuates_karate.jpg",
    "PROD_CHOKIS": "chokis.jpg",
    "PROD_EMPERADOR_CHOC": "emperador_choc.jpg",
    "PROD_MARIAS_GAMESA": "marias_gamesa.jpg",
    "PROD_OREO": "oreo.jpg",
    "PROD_PRINCIPE": "principe_marinela.jpg",
    "PROD_GANSITO": "gansito.jpg",
    "PROD_PINGUINOS": "pinguinos.jpg",
    "PROD_DONAS_BIMBO": "donas_bimbo.jpg",
    "PROD_LECHE_LALA_ENT": "leche_lala_entera.jpg",
    "PROD_LECHE_LALA_DES": "leche_lala_deslac.jpg",
    "PROD_LECHE_NUTRI": "leche_nutri.jpg",
    "PROD_DANONE_FRESA": "danone_fresa.jpg",
    "PROD_QUESO_PANELA": "queso_panela.jpg",
    "PROD_ATUN_DOLORES": "atun_dolores_agua.jpg",
    "PROD_ATUN_DOL_ACEITE": "atun_dolores_aceite.jpg",
    "PROD_FRIJOLES_COSTENA": "frijoles_costena.jpg",
    "PROD_MAYONESA_MCCORMICK": "mayonesa_mccormick.jpg",
    "PROD_MARUCHAN_POLLO": "maruchan_pollo.jpg",
    "PROD_MARUCHAN_CAMARON": "maruchan_camaron.jpg",
    "PROD_NESCAFE_CLASICO": "cafe_nescafe.jpg",
    "PROD_ACEITE_NUTRIOLI": "aceite_nutrioli.jpg",
    "PROD_ROSA_VENUS": "jabon_rosa_venus.jpg",
    "PROD_JABON_ZOTE": "jabon_zote.jpg",
    "PROD_CLORALEX": "cloralex.jpg",
    "PROD_COLGATE": "colgate_triple.jpg",
}

# 20 Categorias con 2 Subcategorias cada una (40 Subcategorias) y 10 productos por subcategoria = 400 productos
CATALOG_SPEC = [
    ("Refrescos y Gaseosas", "Bebidas carbonatadas y refrescos fríos", "#0284c7", [
        ("Refrescos de Cola", "Refrescos sabor cola en todas sus presentaciones", [
            ("PROD_PEPSI1L", "7501031311644", "Refresco Pepsi Cola 1L", "1 L", 17.00, 23.00, 20, 5),
            ("PROD_PEPSI600", "7501031310012", "Refresco Pepsi Cola 600ml", "600 ml", 13.00, 18.00, 24, 6),
            ("PROD_PEPSI15L", "7501031311682", "Refresco Pepsi Cola 1.5L", "1.5 L", 20.00, 27.00, 18, 5),
            ("PROD_PEPSI25L", "7501031310258", "Refresco Pepsi Cola 2.5L", "2.5 L", 26.00, 35.00, 15, 4),
            ("PROD_PEPSI3L", "7501031310098", "Refresco Pepsi Cola 3L", "3 L", 32.00, 43.00, 12, 4),
            ("PROD_PEPSI_BLACK", "7501022013052", "Refresco Pepsi Black 600ml", "600 ml", 13.00, 18.00, 16, 5),
            ("PROD_COCA600", "7501055365440", "Coca Cola Original 600ml", "600 ml", 14.50, 19.00, 28, 6),
            ("PROD_COCA15L", "7501055310886", "Coca Cola Original 1.5L", "1.5 L", 22.00, 29.00, 16, 4),
            ("PROD_COCA25L", "7501055300078", "Coca Cola Original 2.5L", "2.5 L", 29.00, 38.00, 14, 4),
            ("PROD_COCA_LATA", "7501055300122", "Coca Cola Lata 355ml", "355 ml", 11.50, 16.00, 30, 8),
        ]),
        ("Refrescos de Sabores", "Refrescos frutales, lima-limón y manzana", [
            ("PROD_SPRITE600", "7501055304748", "Refresco Sprite Lima Limón 600ml", "600 ml", 13.50, 18.00, 15, 5),
            ("PROD_FANTA600", "7501055304724", "Refresco Fanta Naranja 600ml", "600 ml", 13.50, 18.00, 14, 5),
            ("PROD_MANZANITA600", "7501031303031", "Refresco Manzanita Sol 600ml", "600 ml", 13.00, 18.00, 16, 5),
            ("PROD_MIRINDA600", "7501031302819", "Refresco Mirinda Naranja 600ml", "600 ml", 13.00, 18.00, 15, 5),
            ("PROD_SIDRAL_600", "7501055305202", "Sidral Mundet Manzana 600ml", "600 ml", 14.00, 19.00, 18, 5),
            ("PROD_SQUIRT_600", "7501031304106", "Refresco Squirt Toronja 600ml", "600 ml", 13.50, 18.00, 14, 4),
            ("PROD_FRESCA_600", "7501055304908", "Refresco Fresca Toronja 600ml", "600 ml", 13.50, 18.50, 12, 4),
            ("PROD_JARRITOS_TAM", "7501020601015", "Jarritos Tamarindo 600ml", "600 ml", 11.00, 15.50, 16, 5),
            ("PROD_JARRITOS_PINA", "7501020601022", "Jarritos Piña 600ml", "600 ml", 11.00, 15.50, 14, 5),
            ("PROD_7UP_600", "7501031305110", "Refresco 7Up Lima Limón 600ml", "600 ml", 13.00, 18.00, 16, 5),
        ])
    ]),
    ("Aguas y Bebidas Hidratantes", "Agua purificada, mineral y bebidas isotónicas", "#0ea5e9", [
        ("Agua Purificada y Mineral", "Aguas naturales y minerales embotelladas", [
            ("PROD_AGUA_EPURA", "7501086801046", "Agua Purificada E-Pura 1L", "1 L", 10.00, 15.00, 25, 6),
            ("PROD_BONAFONT", "758104100422", "Agua Purificada Bonafont 1L", "1 L", 10.50, 15.50, 22, 6),
            ("PROD_CIEL_1L", "7501055310883", "Agua Purificada Ciel 1L", "1 L", 10.00, 14.50, 24, 6),
            ("PROD_EPURA_15L", "7501022100154", "Agua Purificada E-Pura 1.5L", "1.5 L", 12.00, 17.50, 18, 5),
            ("PROD_BONAFONT_2L", "7501017004483", "Agua Purificada Bonafont 2L", "2 L", 15.00, 21.00, 14, 4),
            ("PROD_PENAFIEL_MIN", "7501071120015", "Agua Mineral Peñafiel 600ml", "600 ml", 12.00, 17.00, 20, 5),
            ("PROD_CIEL_15L", "7501055304721", "Agua Purificada Ciel 1.5L", "1.5 L", 12.50, 18.00, 18, 5),
            ("PROD_TOPOCHICO_600", "7501055359011", "Agua Mineral Topo Chico 600ml", "600 ml", 13.50, 19.00, 15, 4),
            ("PROD_CIEL_600", "7501055307906", "Agua Purificada Ciel 600ml", "600 ml", 8.00, 12.00, 30, 8),
            ("PROD_GARRAFON_EPURA", "7501022100994", "Garrafón Agua E-Pura 20L", "20 L", 32.00, 45.00, 10, 3),
        ]),
        ("Sueros e Isotónicos", "Bebidas rehidratantes y deportivas", [
            ("PROD_ELECTROLIT_COCO", "7501125104411", "Electrolit Suero Coco 625ml", "625 ml", 18.00, 25.00, 18, 5),
            ("PROD_ELECTROLIT_FRESA", "7501125104220", "Electrolit Suero Fresa 625ml", "625 ml", 18.00, 25.00, 18, 5),
            ("PROD_ELECTROLIT_UVA", "7501125104237", "Electrolit Suero Uva 625ml", "625 ml", 18.00, 25.00, 15, 5),
            ("PROD_SUEROX_FRESA", "7506105608016", "Suero Oral Suerox Fresa-Kiwi 630ml", "630 ml", 16.50, 23.00, 16, 5),
            ("PROD_SUEROX_MORA", "7506105608023", "Suero Oral Suerox Mora Azul 630ml", "630 ml", 16.50, 23.00, 14, 4),
            ("PROD_GATORADE_PONCHE", "7501031340019", "Gatorade Ponche de Frutas 600ml", "600 ml", 17.00, 24.00, 20, 5),
            ("PROD_GATORADE_NARANJA", "7501031340026", "Gatorade Naranja 600ml", "600 ml", 17.00, 24.00, 18, 5),
            ("PROD_POWERADE_MORAS", "7501055320014", "Powerade Moras 600ml", "600 ml", 16.50, 23.00, 20, 5),
            ("PROD_POWERADE_UVA", "7501055320021", "Powerade Uva 600ml", "600 ml", 16.50, 23.00, 16, 5),
            ("PROD_GATORADE_1L", "7501031340101", "Gatorade Azul Berry 1L", "1 L", 24.00, 33.00, 12, 4),
        ])
    ]),
    ("Jugos, Néctares y Tés", "Jugos frutales, tés helados y bebidas energéticas", "#f59e0b", [
        ("Jugos y Néctares", "Jugos y néctares en tetrapak o botella", [
            ("PROD_JUMEX_MANGO", "7501013100112", "Néctar Jumex Mango 450ml", "450 ml", 12.50, 18.00, 20, 5),
            ("PROD_JUMEX_DURAZNO", "7501013100129", "Néctar Jumex Durazno 450ml", "450 ml", 12.50, 18.00, 18, 5),
            ("PROD_JUMEX_MANZANA", "7501013100136", "Jugo Jumex Manzana 1L", "1 L", 21.00, 29.00, 14, 4),
            ("PROD_BOING_MANGO", "7501014500110", "Bebida Boing Mango 500ml", "500 ml", 12.00, 17.00, 22, 6),
            ("PROD_BOING_GUAYABA", "7501014500127", "Bebida Boing Guayaba 500ml", "500 ml", 12.00, 17.00, 20, 6),
            ("PROD_BOING_FRESA", "7501014500134", "Bebida Boing Fresa 250ml", "250 ml", 8.00, 12.00, 26, 6),
            ("PROD_DELVALLE_NAR", "7501055331010", "Jugo Del Valle Naranja 413ml", "413 ml", 13.00, 18.50, 16, 5),
            ("PROD_DELVALLE_MANGO", "7501055331027", "Néctar Del Valle Mango 1L", "1 L", 22.00, 30.00, 12, 4),
            ("PROD_PAU_PAU_FRUT", "7501013105551", "Jugo Pau Pau Frutas 200ml", "200 ml", 7.00, 10.50, 24, 6),
            ("PROD_ADES_SOYA", "7501005110112", "Bebida AdeS Natural 946ml", "946 ml", 24.00, 33.00, 10, 3),
        ]),
        ("Tés Fríos y Energizantes", "Tés listos para beber y bebidas energizantes", [
            ("PROD_FUZETEA_VERDE", "7501055342016", "Fuze Tea Té Verde Limón 600ml", "600 ml", 14.00, 20.00, 18, 5),
            ("PROD_FUZETEA_NEGRO", "7501055342023", "Fuze Tea Té Negro Durazno 600ml", "600 ml", 14.00, 20.00, 16, 5),
            ("PROD_ARIZONA_MANGO", "613008730112", "Té Helado Arizona Mango 680ml", "680 ml", 16.00, 23.00, 15, 4),
            ("PROD_ARIZONA_SANDIA", "613008730129", "Té Helado Arizona Sandía 680ml", "680 ml", 16.00, 23.00, 14, 4),
            ("PROD_MONSTER_ORIG", "70847811169", "Bebida Energética Monster Verde 473ml", "473 ml", 28.00, 39.00, 16, 4),
            ("PROD_MONSTER_ULTRA", "70847811206", "Monster Energy Ultra Blanco 473ml", "473 ml", 28.00, 39.00, 14, 4),
            ("PROD_REDBULL_250", "9002490100070", "Red Bull Energy Drink 250ml", "250 ml", 31.00, 44.00, 12, 4),
            ("PROD_VIVE100_ORIG", "7702001051011", "Energizante Vive 100 Original 300ml", "300 ml", 12.00, 17.00, 20, 6),
            ("PROD_VOLT_BLUE", "7503025511015", "Bebida Energética Volt Blue 473ml", "473 ml", 16.00, 22.00, 18, 5),
            ("PROD_PREDATOR_473", "7501055388011", "Energizante Predator Gold 473ml", "473 ml", 17.00, 24.00, 14, 4),
        ])
    ]),
    ("Botanas Saladas y Frituras", "Papas fritas, totopos y frituras empaquetadas", "#eab308", [
        ("Papas Fritas y Onduladas", "Papas fritas clásicas, con limón y onduladas", [
            ("PROD_SABRITAS_SAL", "7501011101456", "Papas Sabritas Original Sal 45g", "45 g", 15.50, 21.00, 20, 5),
            ("PROD_SABRITAS_LIMON", "7501011115591", "Papas Sabritas Limón 45g", "45 g", 15.50, 21.00, 18, 5),
            ("PROD_SABRITAS_ADOBO", "7501011115614", "Papas Sabritas Adobadas 45g", "45 g", 15.50, 21.00, 16, 5),
            ("PROD_SABRITAS_HAB", "7500478028504", "Papas Sabritas Receta Crujiente Sal 45g", "45 g", 16.00, 22.00, 14, 4),
            ("PROD_RUFFLES_QUESO", "7501011104099", "Ruffles Queso 50g", "50 g", 15.00, 21.00, 19, 5),
            ("PROD_RUFFLES_SAL", "7501011130997", "Ruffles Original Sal 50g", "50 g", 15.00, 21.00, 15, 5),
            ("PROD_CHIPS_JALAPENO", "7501000266010", "Papas Chips Barcel Jalapeño 46g", "46 g", 14.50, 20.00, 18, 5),
            ("PROD_CHIPS_FUEGO", "7501000266027", "Papas Chips Barcel Fuego 46g", "46 g", 14.50, 20.00, 17, 5),
            ("PROD_CHIPS_SAL", "7501000266034", "Papas Chips Barcel Sal de Mar 46g", "46 g", 14.50, 20.00, 16, 5),
            ("PROD_PRINGLES_ORIG", "38000138416", "Pringles Original Lata 124g", "124 g", 36.00, 49.00, 10, 3),
        ]),
        ("Totopos y Frituras de Maíz", "Totopos enchilados, quesos y frituras de maíz", [
            ("PROD_DORITOS_NACHO", "7501011123588", "Doritos Nacho 58g", "58 g", 13.00, 18.00, 22, 5),
            ("PROD_DORITOS_DINAMITA", "7501011134261", "Doritos Dinamita Chile Limón 65g", "65 g", 14.00, 19.00, 17, 5),
            ("PROD_DORITOS_INCOG", "7501011131064", "Doritos Nacho Mediano 146g", "146 g", 24.00, 32.00, 16, 5),
            ("PROD_CHEETOS_TORCIDITOS", "7501011130975", "Cheetos Torciditos 55g", "55 g", 11.00, 15.00, 24, 6),
            ("PROD_CHEETOS_FLAMIN", "7501011132642", "Cheetos Flamin Hot 52g", "52 g", 11.50, 16.00, 20, 5),
            ("PROD_CHEETOS_POFFS", "7501011130920", "Cheetos Bolitas Queso 100g", "100 g", 14.50, 20.00, 16, 5),
            ("PROD_FRITOS_LIMON", "7500478006090", "Fritos Sal y Limón 57g", "57 g", 11.50, 16.00, 16, 5),
            ("PROD_FRITOS_CHORIZO", "7501011124026", "Fritos Chorizo y Chipotle 57g", "57 g", 11.50, 16.00, 14, 5),
            ("PROD_TOSTITOS_VERDE", "7501011127027", "Tostitos Salsa Verde 65g", "65 g", 14.50, 20.00, 15, 5),
            ("PROD_TAKIS_FUEGO", "7500810046272", "Takis Fuego Barcel 62g", "62 g", 13.00, 18.00, 24, 6),
        ])
    ]),
    ("Semillas, Nueces y Botanas Dulces", "Cacahuates, semillas, palomitas y chicharrones", "#ca8a04", [
        ("Cacahuates y Semillas", "Cacahuates japoneses, enchilados y mixtos", [
            ("PROD_CACAHUATES_KARATE", "7501000140228", "Cacahuates Japoneses Karate 150g", "150 g", 12.50, 17.50, 18, 5),
            ("PROD_HOTNUTS_ORIG", "7501000240119", "Hot Nuts Enchilados Barcel 90g", "90 g", 13.00, 18.00, 20, 5),
            ("PROD_KACANG_FLAMIN", "7501011155015", "Cacahuates Kacang Flamin Hot 70g", "70 g", 13.50, 19.00, 16, 5),
            ("PROD_KACANG_SAL", "7501011155022", "Cacahuates Kacang Salados 70g", "70 g", 13.00, 18.00, 15, 5),
            ("PROD_MAFER_SURTIDO", "7501011160019", "Cacahuates Mafer Surtido 65g", "65 g", 14.00, 19.50, 14, 4),
            ("PROD_MAFER_JAP", "7501011160026", "Cacahuates Mafer Japonés 65g", "65 g", 13.50, 19.00, 14, 4),
            ("PROD_PISTACHES_WON", "014113910018", "Pistaches Tostados Salados 42g", "42 g", 22.00, 30.00, 10, 3),
            ("PROD_PEPITAS_VERDE", "7501000240225", "Semillas de Calabaza Saladas 60g", "60 g", 12.00, 17.00, 15, 4),
            ("PROD_GIRASOL_SOL", "7501020700117", "Semillas de Girasol Tostadas 70g", "70 g", 10.00, 14.50, 16, 4),
            ("PROD_NUECES_MIX", "7501011165014", "Mix de Nueces y Arándanos 50g", "50 g", 18.00, 25.00, 12, 4),
        ]),
        ("Palomitas y Chicharrones", "Palomitas para microondas y botanas crujientes", [
            ("PROD_ACTII_MANTEQ", "7501006511011", "Palomitas Act II Mantequilla 87g", "87 g", 13.00, 18.50, 22, 6),
            ("PROD_ACTII_EXTRA", "7501006511028", "Palomitas Act II Extra Mantequilla 87g", "87 g", 13.50, 19.00, 20, 6),
            ("PROD_ACTII_CHILE", "7501006511035", "Palomitas Act II Chile y Limón 87g", "87 g", 13.50, 19.00, 16, 5),
            ("PROD_ACTII_BOLSA", "7501006511042", "Palomitas Act II Caramelo Listas 100g", "100 g", 16.00, 22.00, 14, 4),
            ("PROD_CHURRUMAIS", "7501011120011", "Churrumais Limoncito Sabritas 46g", "46 g", 9.00, 13.00, 24, 6),
            ("PROD_RANCHERITOS", "7501011122015", "Rancheritos Sabritas 56g", "56 g", 12.00, 16.50, 18, 5),
            ("PROD_SABRITONES", "7501011123012", "Sabritones Chile y Limón 150g", "150 g", 26.00, 36.00, 10, 3),
            ("PROD_CHICHARRON_BAR", "7501000255014", "Chicharrón de Cerdo Barcel 70g", "70 g", 22.00, 30.00, 12, 4),
            ("PROD_RUNNER_FUEGO", "7501000277115", "Runners Barcel Fuego 58g", "58 g", 11.50, 16.00, 16, 5),
            ("PROD_CRUJITOS_QUESO", "7501011125016", "Crujitos Queso y Chile 45g", "45 g", 10.00, 14.00, 20, 5),
        ])
    ]),
    ("Galletas", "Galletas dulces, con chocolate, rellenas y saladas", "#9333ea", [
        ("Galletas con Chocolate y Rellenas", "Galletas con chispas, crema y cubierta", [
            ("PROD_CHOKIS", "7500478014569", "Galletas Chokis Chocolate 76g", "76 g", 14.50, 20.00, 16, 5),
            ("PROD_EMPERADOR_CHOC", "7500478014019", "Galletas Emperador Chocolate 101g", "101 g", 15.00, 21.00, 18, 5),
            ("PROD_EMPERADOR_COMB", "7500478015121", "Galletas Emperador Combinado 101g", "101 g", 15.00, 21.00, 16, 5),
            ("PROD_EMPERADOR_LIM", "7500478002894", "Galletas Emperador Bolita/Limón 171g", "171 g", 20.00, 27.00, 14, 4),
            ("PROD_OREO", "7622210827845", "Galletas Oreo Clásica 114g", "114 g", 15.50, 21.50, 17, 5),
            ("PROD_PRINCIPE", "7501000128167", "Galletas Príncipe Chocolate 106g", "106 g", 16.00, 22.00, 15, 5),
            ("PROD_ARCOIRIS", "7501000153204", "Galletas Arcoíris Bombón 75g", "75 g", 14.00, 19.50, 16, 5),
            ("PROD_TRIKITRAKES", "7501030467055", "Galletas Triki Trakes 85g", "85 g", 14.50, 20.00, 15, 4),
            ("PROD_SPONCH", "7501030467086", "Galletas Sponch Marinela 90g", "90 g", 14.50, 20.00, 16, 4),
            ("PROD_CHOKIS_CHOCOB", "7501000153082", "Galletas Chokis Chocobase 84g", "84 g", 15.50, 21.50, 14, 4),
        ]),
        ("Galletas Tradicionales y Saladas", "Galletas marías, canelitas, saladas y surtido", [
            ("PROD_MARIAS_GAMESA", "7500478010592", "Galletas Marías Gamesa 170g", "170 g", 14.00, 19.00, 20, 6),
            ("PROD_CANELITAS", "7501030497981", "Galletas Canelitas Marinela 120g", "120 g", 15.00, 21.00, 18, 5),
            ("PROD_POLVORONES", "7501030467123", "Polvorones Marinela 104g", "104 g", 14.50, 20.00, 16, 5),
            ("PROD_BARRITAS_FRESA", "7501000133055", "Barritas Fresa Marinela 67g", "67 g", 12.00, 17.00, 20, 5),
            ("PROD_BARRITAS_PINA", "7501030427209", "Barritas Piña Marinela 67g", "67 g", 12.00, 17.00, 16, 5),
            ("PROD_SALADITAS_GAM", "7501000111600", "Galletas Saladitas Gamesa 137g", "137 g", 14.00, 19.50, 20, 6),
            ("PROD_CRACKETS", "7501000111655", "Galletas Crackets Gamesa 130g", "130 g", 14.00, 19.50, 16, 5),
            ("PROD_HABANERAS_INT", "7501000111709", "Galletas Habaneras Integrales 117g", "117 g", 15.00, 21.00, 12, 4),
            ("PROD_ANIMALITOS_GAM", "7501000111808", "Galletas Animalitos Gamesa 200g", "200 g", 12.00, 17.00, 18, 5),
            ("PROD_FLORENTINAS", "7501000111907", "Galletas Florentinas Cajeta 84g", "84 g", 15.00, 21.00, 14, 4),
        ])
    ]),
    ("Pan Dulce y Panadería Empacada", "Pastelitos individuales, pan de caja y bollería", "#db2777", [
        ("Panecillos y Pastelitos", "Pastelitos rellenos y pan dulce individual", [
            ("PROD_GANSITO", "7501000153107", "Pastelito Gansito Marinela 50g", "50 g", 12.00, 17.00, 25, 6),
            ("PROD_PINGUINOS", "7501000153800", "Pastelitos Pingüinos Marinela 80g", "80 g", 16.00, 23.00, 20, 5),
            ("PROD_CHOCORROLES", "7503030199254", "Chocorroles Marinela 80g", "80 g", 16.00, 23.00, 18, 5),
            ("PROD_SUBMARINOS_CHOC", "7501030470021", "Submarinos Chocolate Marinela 105g", "105 g", 17.00, 24.00, 14, 4),
            ("PROD_SUBMARINOS_FRESA", "7501030470038", "Submarinos Fresa Marinela 105g", "105 g", 17.00, 24.00, 14, 4),
            ("PROD_NAPOLITANO", "7501030470045", "Panqué Napolitano Marinela 70g", "70 g", 14.00, 20.00, 16, 4),
            ("PROD_NITO_BIMBO", "7501000112010", "Panecillo Nito Bimbo 62g", "62 g", 13.00, 18.00, 20, 5),
            ("PROD_ROLES_GLASEADOS", "7501000112027", "Roles de Canela Glaseados 135g", "135 g", 18.00, 25.00, 14, 4),
            ("PROD_CONCHAS_BIMBO", "7501000112034", "Conchas Vainilla Bimbo 2 pzas", "120 g", 17.00, 24.00, 16, 5),
            ("PROD_BIGOTES_CHOC", "7501000112041", "Bigotes Chocolate Tía Rosa 60g", "60 g", 13.50, 19.00, 18, 5),
        ]),
        ("Pan de Caja, Bollería y Tostado", "Pan blanco, integral, donas, mantecadas y tostado", [
            ("PROD_DONAS_BIMBO", "7501000112425", "Donas Azucaradas Bimbo 105g", "105 g", 17.50, 24.00, 15, 5),
            ("PROD_MANTECADAS_VAIN", "7501000112401", "Mantecadas Vainilla Bimbo 125g", "125 g", 19.00, 26.00, 16, 5),
            ("PROD_PAN_BLANCO_BIMBO", "7501000112201", "Pan Blanco Grande Bimbo 680g", "680 g", 36.00, 48.00, 14, 4),
            ("PROD_PAN_INTEGRAL_BIM", "7501000112218", "Pan Integral Grande Bimbo 680g", "680 g", 39.00, 52.00, 12, 4),
            ("PROD_MEDIAS_NOCHES", "7501000112225", "Medias Noches Bimbo 8 pzas", "340 g", 29.00, 40.00, 12, 4),
            ("PROD_BIMBOLLOS", "7501000112232", "Bimbollos Clásicos 8 pzas", "450 g", 34.00, 46.00, 12, 4),
            ("PROD_PAN_TOSTADO", "7501000112249", "Pan Tostado Clásico Bimbo 210g", "210 g", 25.00, 34.00, 15, 4),
            ("PROD_DORADITAS_TR", "7501000112300", "Doraditas Tía Rosa 110g", "110 g", 16.00, 22.00, 16, 5),
            ("PROD_TORTILLINAS_12", "7501000112409", "Tortillinas Tía Rosa 12 pzas", "306 g", 20.00, 28.00, 18, 5),
            ("PROD_REBANADAS_BIMBO", "7501000112508", "Rebanadas Bimbo Mantequilla 55g", "55 g", 11.00, 15.50, 20, 5),
        ])
    ]),
    ("Lácteos y Refrigerados", "Leches, yoghurts, quesos frescos y cremas", "#2563eb", [
        ("Leches Líquidas y Sabores", "Leche entera, deslactosada, light y saborizadas", [
            ("PROD_LECHE_LALA_ENT", "7501020515343", "Leche Lala Entera 1L", "1 L", 21.00, 27.50, 18, 6),
            ("PROD_LECHE_LALA_DES", "7501020512352", "Leche Lala Deslactosada 1L", "1 L", 22.00, 29.00, 15, 5),
            ("PROD_LECHE_LALA_LIG", "7501020512369", "Leche Lala Light 1L", "1 L", 21.50, 28.00, 14, 5),
            ("PROD_LECHE_NUTRI", "7501020521019", "Nutri Clásica Pasteurizada 1L", "1 L", 17.00, 22.50, 20, 5),
            ("PROD_ALPURA_CLASICA", "7501055900015", "Leche Alpura Clásica 1L", "1 L", 21.00, 27.50, 16, 5),
            ("PROD_ALPURA_DESLAC", "7501055900022", "Leche Alpura Deslactosada 1L", "1 L", 22.50, 29.50, 14, 5),
            ("PROD_SANTACLARA_ENT", "7501055350018", "Leche Santa Clara Entera 1L", "1 L", 24.00, 32.00, 12, 4),
            ("PROD_HERSHEY_CHOC_200", "7501024501116", "Leche Hershey's Chocolate 200ml", "200 ml", 11.00, 15.50, 24, 6),
            ("PROD_YOMI_LALA_CHOC", "7501020515551", "Yomi Lala Chocolate 190ml", "190 ml", 10.00, 14.00, 22, 6),
            ("PROD_CLAVEL_EVAP", "7501058610010", "Leche Evaporada Carnation Clavel 360g", "360 g", 19.00, 26.00, 18, 5),
        ]),
        ("Yoghurts, Cremas y Quesos", "Yoghurt bebible, crema ácida y quesos frescos", [
            ("PROD_DANONE_FRESA", "7501032398517", "Yoghurt Danone Bebible Fresa 220g", "220 g", 10.50, 14.50, 16, 5),
            ("PROD_DANONE_MANZANA", "7501032398524", "Yoghurt Danone Bebible Manzana 220g", "220 g", 10.50, 14.50, 14, 4),
            ("PROD_YOPLAIT_FRESA", "7501040080015", "Yoghurt Yoplait Bebible Fresa 242g", "242 g", 11.50, 16.00, 15, 5),
            ("PROD_ACTIVIA_CIRUELA", "7501032399019", "Yoghurt Activia Ciruela Pasa 225g", "225 g", 13.00, 18.00, 12, 4),
            ("PROD_QUESO_PANELA", "7501020531513", "Queso Panela Nochebuena 400g", "400 g", 54.00, 68.00, 10, 3),
            ("PROD_QUESO_OAXACA", "7501020531520", "Queso Oaxaca Lala 200g", "200 g", 34.00, 46.00, 12, 4),
            ("PROD_CREMA_LALA_200", "7501020540018", "Crema Lala Acidificada 200ml", "200 ml", 15.00, 21.00, 18, 5),
            ("PROD_CREMA_ALPURA_450", "7501055940011", "Crema Alpura Clásica 426ml", "426 ml", 28.00, 38.00, 12, 4),
            ("PROD_PHILADELPHIA_180", "7622210100115", "Queso Crema Philadelphia 180g", "180 g", 32.00, 44.00, 10, 3),
            ("PROD_MANTEQUILLA_GLORIA", "7501020550017", "Mantequilla Sin Sal Gloria 90g", "90 g", 21.00, 29.00, 14, 4),
        ])
    ]),
    ("Carnes Frías y Salchichonería", "Jamones, salchichas, chorizo y quesos para sándwich", "#dc2626", [
        ("Jamones y Salchichas", "Jamón de pierna/pavo y salchichas de pavo", [
            ("PROD_JAMON_FUD_290", "7501040001010", "Jamón de Pavo Virginia FUD 290g", "290 g", 34.00, 46.00, 14, 4),
            ("PROD_JAMON_FUD_450", "7501040001027", "Jamón de Pierna FUD 450g", "450 g", 52.00, 69.00, 10, 3),
            ("PROD_JAMON_SANRAFAEL", "7501040002017", "Jamón Real de Pavo San Rafael 250g", "250 g", 38.00, 51.00, 10, 3),
            ("PROD_JAMON_KIR_250", "7501040003014", "Jamón Clásico Kir 250g", "250 g", 24.00, 33.00, 14, 4),
            ("PROD_SALCHICHA_FUD", "7501040004011", "Salchicha de Pavo FUD 500g", "500 g", 33.00, 45.00, 16, 5),
            ("PROD_SALCHICHA_VIENA", "7501040004028", "Salchicha Viena San Rafael 500g", "500 g", 38.00, 52.00, 12, 4),
            ("PROD_SALCHICHA_ZWAN", "7501057701017", "Salchicha de Pavo Zwan 500g", "500 g", 35.00, 48.00, 12, 4),
            ("PROD_PECHUGA_FUD", "7501040001058", "Pechuga de Pavo FUD Cuida-t 250g", "250 g", 42.00, 56.00, 10, 3),
            ("PROD_MORTADELA_FUD", "7501040005018", "Mortadela Clásica FUD 250g", "250 g", 20.00, 28.00, 12, 4),
            ("PROD_SALCHICHA_ASAR", "7501040006015", "Salchicha para Asar Bafar 800g", "800 g", 46.00, 62.00, 10, 3),
        ]),
        ("Chorizo, Tocino y Quesos Maduros", "Embutidos para cocinar y rebanadas tipo americano", [
            ("PROD_CHORIZO_FUD", "7501040007012", "Chorizo de Cerdo FUD 200g", "200 g", 24.00, 33.00, 14, 4),
            ("PROD_CHORIZO_CHATA", "7501039100014", "Chorizo de Puerco Chata 250g", "250 g", 28.00, 38.00, 12, 4),
            ("PROD_TOCINO_FUD", "7501040008019", "Tocino Ahumado FUD 250g", "250 g", 45.00, 60.00, 10, 3),
            ("PROD_QUESO_AMER_LALA", "7501020532015", "Queso Tipo Americano Lala 144g", "144 g", 22.00, 30.00, 16, 5),
            ("PROD_QUESO_AMER_KRAFT", "7501006701016", "Queso Singles Kraft 144g", "144 g", 26.00, 35.00, 14, 4),
            ("PROD_QUESO_MANCHEGO", "7501020532053", "Queso Manchego Rebanado Lala 200g", "200 g", 42.00, 56.00, 10, 3),
            ("PROD_PEPPERONI_FUD", "7501040009016", "Pepperoni Rebanado FUD 100g", "100 g", 26.00, 35.00, 10, 3),
            ("PROD_JAMON_SERRANO", "7501057709013", "Jamón Serrano Zwan 100g", "100 g", 48.00, 65.00, 8, 2),
            ("PROD_QUESO_PUERCO", "7501040009511", "Queso de Puerco FUD 250g", "250 g", 24.00, 33.00, 10, 3),
            ("PROD_CHORIZO_PAVO", "7501057703011", "Chorizo de Pavo Zwan 200g", "200 g", 25.00, 34.00, 12, 4),
        ])
    ]),
    ("Enlatados y Conservas", "Atún, sardinas, frijoles, chiles y vegetales en lata/pouch", "#059669", [
        ("Pescados y Mariscos Enlatados", "Atún en agua, en aceite, ensaladas y sardinas", [
            ("PROD_ATUN_DOLORES", "7501045401234", "Atún Dolores en Agua 140g", "140 g", 16.50, 22.00, 24, 6),
            ("PROD_ATUN_DOL_ACEITE", "7501045401241", "Atún Dolores en Aceite 140g", "140 g", 16.50, 22.00, 20, 6),
            ("PROD_ATUN_TUNY_AGUA", "7501045402019", "Atún Tuny Clásico en Agua 140g", "140 g", 15.50, 21.00, 22, 6),
            ("PROD_ATUN_TUNY_ACEITE", "7501045402026", "Atún Tuny Clásico en Aceite 140g", "140 g", 15.50, 21.00, 20, 6),
            ("PROD_ATUN_MAZATUN", "7501045403016", "Atún Mazatún en Agua 130g", "130 g", 14.00, 19.00, 18, 5),
            ("PROD_ATUN_POUCH_CHIP", "7501045404013", "Atún Dolores Pouch Chipotle 74g", "74 g", 14.50, 20.00, 15, 4),
            ("PROD_ENSALADA_ATUN", "7501045405010", "Ensalada de Atún con Elote Dolores 135g", "135 g", 19.00, 26.00, 14, 4),
            ("PROD_SARDINA_GUAYMEX", "7501045406017", "Sardinas en Tomate Guaymex 425g", "425 g", 24.00, 33.00, 16, 4),
            ("PROD_ATUN_EL_DORADO", "7501045407014", "Atún El Dorado en Agua 130g", "130 g", 12.50, 17.50, 20, 5),
            ("PROD_CHIPOTLE_ATUN", "7501045408011", "Atún Tuny con Chipotle 135g", "135 g", 18.00, 24.50, 15, 4),
        ]),
        ("Vegetales, Chiles y Frijoles", "Frijoles refritos, chiles jalapeños y elotes", [
            ("PROD_FRIJOLES_COSTENA", "7501017005114", "Frijoles Bayos La Costeña 430g", "430 g", 14.00, 19.50, 22, 6),
            ("PROD_FRIJOLES_NEGROS", "7501017005121", "Frijoles Negros Refritos La Costeña 430g", "430 g", 14.00, 19.50, 20, 6),
            ("PROD_FRIJOLES_ISADORA", "7501039105019", "Frijoles Refritos Isadora Pouch 430g", "430 g", 15.00, 21.00, 18, 5),
            ("PROD_JALAPENOS_COSTENA", "7501017006012", "Chiles Jalapeños en Raja La Costeña 220g", "220 g", 12.00, 17.00, 22, 6),
            ("PROD_CHIPOTLES_COSTENA", "7501017006029", "Chiles Chipotles Adobados La Costeña 220g", "220 g", 16.00, 22.00, 18, 5),
            ("PROD_ELOTE_HERDEZ_220", "7501003110013", "Elote Dorado Herdez 220g", "220 g", 13.50, 18.50, 20, 5),
            ("PROD_ENSALADA_VERD_HER", "7501003110020", "Ensalada de Verduras Herdez 220g", "220 g", 13.00, 18.00, 18, 5),
            ("PROD_CHICHAROS_HERDEZ", "7501003110037", "Chícharos con Zanahoria Herdez 220g", "220 g", 13.00, 18.00, 16, 5),
            ("PROD_CHAMPI_HERDEZ", "7501003110044", "Champiñones Rebanados Herdez 186g", "186 g", 20.00, 28.00, 14, 4),
            ("PROD_DURAZNOS_ALMIBAR", "7501017007019", "Duraznos en Almíbar La Costeña 800g", "800 g", 44.00, 59.00, 10, 3),
        ])
    ]),
    ("Despensa Seca y Granos", "Arroz, frijol en grano, pastas, aceites, azúcar y harinas", "#d97706", [
        ("Arroz, Frijol y Pastas", "Granos básicos y sopas de pasta seca", [
            ("PROD_ARROZ_VERDEVALLE", "7501071301018", "Arroz Súper Extra Verde Valle 900g", "900 g", 26.00, 35.00, 20, 5),
            ("PROD_FRIJOL_VERDEVALLE", "7501071301025", "Frijol Negro Verde Valle 900g", "900 g", 34.00, 46.00, 18, 5),
            ("PROD_LENTEJAS_VV", "7501071301032", "Lentejas Seleccionadas Verde Valle 500g", "500 g", 22.00, 30.00, 15, 4),
            ("PROD_SOPA_FIDEOS_MOD", "7501018310011", "Pasta Fideo Mediano La Moderna 200g", "200 g", 7.50, 11.00, 35, 10),
            ("PROD_SOPA_LETRAS_MOD", "7501018310028", "Pasta Letras La Moderna 200g", "200 g", 7.50, 11.00, 30, 8),
            ("PROD_SOPA_CODO_MOD", "7501018310035", "Pasta Codo No.2 La Moderna 200g", "200 g", 7.50, 11.00, 32, 8),
            ("PROD_SPAGHETTI_MOD", "7501018310042", "Spaghetti La Moderna 200g", "200 g", 8.00, 11.50, 28, 8),
            ("PROD_SPAGHETTI_BARILLA", "7501018320010", "Spaghetti Barilla No.5 500g", "500 g", 21.00, 29.00, 14, 4),
            ("PROD_ARROZ_SOS_1KG", "7501071302015", "Arroz SOS Grueso 1kg", "1 kg", 24.00, 33.00, 18, 5),
            ("PROD_MACARRON_KRAFT", "021000658831", "Macarrones con Queso Kraft 206g", "206 g", 22.00, 30.00, 15, 4),
        ]),
        ("Harinas, Azúcar y Aceites", "Aceites comestibles, harinas, sal y azúcar", [
            ("PROD_ACEITE_NUTRIOLI", "7501039121545", "Aceite Vegetal Nutrioli 946ml", "946 ml", 38.00, 49.00, 18, 5),
            ("PROD_ACEITE_123_1L", "7501026001011", "Aceite Vegetal 1-2-3 1L", "1 L", 34.00, 45.00, 20, 5),
            ("PROD_ACEITE_CAPULLO", "7501005110518", "Aceite Canola Capullo 845ml", "845 ml", 40.00, 53.00, 14, 4),
            ("PROD_AZUCAR_ZULKA_1KG", "7501079000012", "Azúcar Estándar Zulka 1kg", "1 kg", 25.00, 34.00, 22, 6),
            ("PROD_SAL_LAFINA_1KG", "7501032900017", "Sal Refinada La Fina 1kg", "1 kg", 14.00, 20.00, 20, 5),
            ("PROD_HARINA_MASECA_1KG", "7501057000011", "Harina de Maíz Maseca 1kg", "1 kg", 18.00, 24.50, 20, 6),
            ("PROD_HARINA_SELECTA_1KG", "7501018350017", "Harina de Trigo Selecta 1kg", "1 kg", 19.00, 26.00, 16, 5),
            ("PROD_HOTCAKES_PRONTO", "7501005111010", "Harina Hot Cakes Pronto 800g", "800 g", 30.00, 41.00, 14, 4),
            ("PROD_REXAL_POLVO", "7501003310017", "Polvo para Hornear Rexal 100g", "100 g", 12.00, 17.00, 15, 4),
            ("PROD_AVENA_3MIN_500G", "7501000610018", "Maizena Fécula de Maíz Natural 160g", "160 g", 13.00, 18.50, 18, 5),
        ])
    ]),
    ("Sopas Instantáneas y Comida Rápida", "Sopas en vaso, sobres, purés y caldos concentrados", "#ef4444", [
        ("Vasos y Sobres Instantáneos", "Sopas instantáneas listas con agua caliente", [
            ("PROD_MARUCHAN_POLLO", "0041789001918", "Sopa Instantánea Maruchan Pollo 64g", "64 g", 11.50, 16.00, 30, 8),
            ("PROD_MARUCHAN_CAMARON", "041789002120", "Sopa Instantánea Maruchan Camarón 64g", "64 g", 11.50, 16.00, 28, 8),
            ("PROD_MARUCHAN_HAB", "041789002137", "Sopa Maruchan Camarón Limón Habanero 64g", "64 g", 12.00, 17.00, 24, 6),
            ("PROD_MARUCHAN_RES", "041789002144", "Sopa Instantánea Maruchan Res 64g", "64 g", 11.50, 16.00, 22, 6),
            ("PROD_NISSIN_POLLO", "7501077400012", "Sopa Nissin Cup Noodles Pollo 64g", "64 g", 11.00, 15.50, 20, 5),
            ("PROD_NISSIN_CAMARON", "7501077400029", "Sopa Nissin Cup Noodles Camarón 64g", "64 g", 11.00, 15.50, 20, 5),
            ("PROD_KNORR_SOPA_FIDEOS", "7501005112017", "Sopa Knorr Fideos con Pollo 95g", "95 g", 12.00, 17.00, 18, 5),
            ("PROD_KNORR_CREMA_ELOTE", "7501005112024", "Crema de Elote Knorr 65g", "65 g", 14.00, 19.50, 15, 4),
            ("PROD_YATEKOMO_ORIG", "7501077405017", "Fideos Orientales Ramen Pollo 85g", "85 g", 16.00, 22.00, 14, 4),
            ("PROD_PURE_PAPA_IDAHO", "029700001014", "Puré de Papa Instantáneo 113g", "113 g", 22.00, 30.00, 12, 3),
        ]),
        ("Purés, Caldos y Sazonadores", "Purés de tomate, cubos de caldo y sazonadores", [
            ("PROD_PURE_DELFUERTE_210", "7501003120012", "Puré de Tomate Del Fuerte 210g", "210 g", 8.00, 11.50, 28, 8),
            ("PROD_PURE_DELFUERTE_1KG", "7501003120029", "Puré de Tomate Del Fuerte 1kg", "1 kg", 23.00, 31.00, 14, 4),
            ("PROD_KNORR_SUIZA_8", "7501005113014", "Caldo de Pollo Knorr Suiza 8 cubos", "88 g", 15.00, 21.00, 24, 6),
            ("PROD_KNORR_TOMATE_8", "7501005113021", "Tomate con Pollo Knorr 8 cubos", "88 g", 15.00, 21.00, 20, 6),
            ("PROD_RICO_POLLO_8", "7501059210018", "Caldo Rico Pollo 8 cubos", "88 g", 13.00, 18.00, 18, 5),
            ("PROD_MAGGI_JUGO_100", "7501058620019", "Jugo Sazonador Maggi 100ml", "100 ml", 26.00, 35.00, 14, 4),
            ("PROD_SALSA_INGLESA_CB", "7501058620026", "Salsa Inglesa Crosse & Blackwell 145ml", "145 ml", 25.00, 34.00, 14, 4),
            ("PROD_MOLE_DONAMARIA", "7501003130011", "Mole Rojo Doña María Vaso 235g", "235 g", 30.00, 41.00, 16, 4),
            ("PROD_CALDO_RES_KNORR", "7501005113038", "Caldo de Res Knorr 8 cubos", "88 g", 15.00, 21.00, 14, 4),
            ("PROD_CONSOMATE_8", "7501058630018", "Consomate Maggi 8 cubos", "88 g", 14.00, 19.50, 18, 5),
        ])
    ]),
    ("Salsas, Aderezos y Condimentos", "Mayonesas, cátsup, mostazas y salsas picantes", "#ea580c", [
        ("Mayonesas, Cátsup y Mostazas", "Aderezos básicos para cocina y botanas", [
            ("PROD_MAYONESA_MCCORMICK", "7501003331234", "Mayonesa McCormick con Limón 390g", "390 g", 36.00, 46.00, 14, 4),
            ("PROD_MAYONESA_MC_190", "7501003331241", "Mayonesa McCormick con Limón 190g", "190 g", 22.00, 29.00, 18, 5),
            ("PROD_MAYONESA_HELLMANN", "7501005114011", "Mayonesa Hellmann's Clásica 390g", "390 g", 38.00, 49.00, 12, 4),
            ("PROD_CATSUP_HEINZ_397", "013000001052", "Salsa Cátsup Heinz 397g", "397 g", 26.00, 35.00, 18, 5),
            ("PROD_CATSUP_CLEMENTE", "7501052410018", "Salsa Cátsup Clemente Jacques 340g", "340 g", 18.00, 25.00, 20, 5),
            ("PROD_CATSUP_COSTENA", "7501017008016", "Salsa Cátsup La Costeña 320g", "320 g", 17.00, 24.00, 18, 5),
            ("PROD_MOSTAZA_MCCORMICK", "7501003332019", "Mostaza McCormick 210g", "210 g", 16.00, 22.00, 16, 4),
            ("PROD_ADEREZO_RANCH", "7501003333016", "Aderezo Ranch McCormick 250ml", "250 ml", 28.00, 38.00, 10, 3),
            ("PROD_VINAGRE_CLEMENTE", "7501052420017", "Vinagre Blanco Clemente Jacques 500ml", "500 ml", 14.00, 20.00, 14, 4),
            ("PROD_MERMELADA_MC_FRES", "7501003334013", "Mermelada de Fresa McCormick 270g", "270 g", 29.00, 39.00, 12, 4),
        ]),
        ("Salsas Picantes y Botanas", "Salsas picantes embotelladas y para taquear", [
            ("PROD_VALENTINA_AMAR", "7501029000012", "Salsa Picante Valentina Amarilla 370ml", "370 ml", 15.00, 21.00, 24, 6),
            ("PROD_VALENTINA_NEGRA", "7501029000029", "Salsa Picante Valentina Negra 370ml", "370 ml", 17.00, 24.00, 18, 5),
            ("PROD_SALSA_BUFALO", "7501003140010", "Salsa Clásica Búfalo 380g", "380 g", 18.00, 25.00, 16, 5),
            ("PROD_SALSA_BOTANERA", "7501017009013", "Salsa Botanera Clásica 354ml", "354 ml", 14.00, 20.00, 20, 5),
            ("PROD_SALSA_VERDE_HER", "7501003141017", "Salsa Verde Herdez 210g", "210 g", 14.00, 19.50, 22, 6),
            ("PROD_SALSA_ROJA_HER", "7501003141024", "Salsa Casera Herdez 210g", "210 g", 14.00, 19.50, 20, 6),
            ("PROD_SALSA_GUACAMOLE", "7501003141031", "Salsa Guacamole Herdez 240g", "240 g", 22.00, 30.00, 14, 4),
            ("PROD_TAJIN_CLASICO", "7501092400019", "Chile en Polvo Tajín Clásico 142g", "142 g", 26.00, 36.00, 18, 5),
            ("PROD_MIGUELITO_100", "7501035600011", "Polvo Miguelito Original 100g", "100 g", 12.00, 17.00, 18, 5),
            ("PROD_CHAMOY_MEGA", "7501029001019", "Chamoy Líquido Mega 370ml", "370 ml", 16.00, 22.50, 16, 4),
        ])
    ]),
    ("Café, Té y Bebidas Calientes", "Café soluble, crema para café, chocolate en polvo y tés", "#78350f", [
        ("Café Soluble y Molido", "Café instantáneo, descafeinado y sustituto de crema", [
            ("PROD_NESCAFE_CLASICO", "7501058617453", "Café Nescafé Clásico Frasco 120g", "120 g", 68.00, 86.00, 12, 3),
            ("PROD_NESCAFE_42G", "7501058617460", "Café Nescafé Clásico Frasco 42g", "42 g", 29.00, 39.00, 18, 5),
            ("PROD_NESCAFE_DECAF", "7501058617477", "Café Nescafé Descafeinado 120g", "120 g", 74.00, 94.00, 10, 3),
            ("PROD_NESCAFE_DOLCA", "7501058617484", "Café Nescafé Dolca 170g", "170 g", 66.00, 84.00, 12, 4),
            ("PROD_CAFE_LEGAL_180", "7501022000014", "Café Legal Mezclado 180g", "180 g", 42.00, 56.00, 14, 4),
            ("PROD_CAFE_ORO_170", "7501000400018", "Café Oro Soluble 170g", "170 g", 58.00, 75.00, 12, 4),
            ("PROD_COFFEEMATE_400", "7501058640017", "Coffee Mate Clásico Polvo 400g", "400 g", 52.00, 68.00, 14, 4),
            ("PROD_COFFEEMATE_SOBRE", "7501058640024", "Coffee Mate Caja 10 Sobres", "50 g", 18.00, 25.00, 16, 5),
            ("PROD_NESCAFE_SOBRE_10", "7501058617507", "Nescafé Stick Caja 10 Sobres", "20 g", 22.00, 30.00, 20, 5),
            ("PROD_CAPPUCCINO_NES", "7501058641014", "Nescafé Cappuccino Vainilla Sobre 20g", "20 g", 9.00, 13.00, 24, 6),
        ]),
        ("Chocolate en Polvo y Tés", "Chocolates para leche y tés de hierbas en sobre", [
            ("PROD_CHOCOMILK_350", "7501024505015", "Choco Milk Clásico Lata 350g", "350 g", 44.00, 58.00, 14, 4),
            ("PROD_NESQUIK_357", "7501058650016", "Nesquik Chocolate Polvo 357g", "357 g", 45.00, 59.00, 14, 4),
            ("PROD_CALCTOSE_400", "7501024506012", "Calc-T-ose Chocolate 400g", "400 g", 46.00, 60.00, 12, 4),
            ("PROD_ABUELITA_6TAB", "7501058660015", "Chocolate Abuelita 6 Tablillas 540g", "540 g", 64.00, 84.00, 12, 4),
            ("PROD_IBARRA_6TAB", "7501003500012", "Chocolate Ibarra 6 Tablillas 540g", "540 g", 58.00, 76.00, 10, 3),
            ("PROD_TE_MANZANILLA_MC", "7501003340016", "Té de Manzanilla McCormick 25 sobres", "25 g", 24.00, 33.00, 16, 4),
            ("PROD_TE_LIMON_MC", "7501003340023", "Té de Limón McCormick 25 sobres", "25 g", 24.00, 33.00, 14, 4),
            ("PROD_TE_HIERBABUENA", "7501003340030", "Té de Hierbabuena McCormick 25 sobres", "25 g", 24.00, 33.00, 12, 4),
            ("PROD_ATOLE_MAIZENA_CHOC", "7501005115018", "Atole Maizena Chocolate 47g", "47 g", 10.00, 14.50, 24, 6),
            ("PROD_ATOLE_MAIZENA_VAIN", "7501005115025", "Atole Maizena Vainilla 47g", "47 g", 10.00, 14.50, 24, 6),
        ])
    ]),
    ("Cereales y Avenas", "Cereales de caja, hojuelas, avena y barras nutritivas", "#f97316", [
        ("Cereales de Caja", "Cereales infantiles y clásicos para desayuno", [
            ("PROD_ZUCARITAS_490", "7501008001011", "Cereal Zucaritas Kellogg's 490g", "490 g", 46.00, 61.00, 14, 4),
            ("PROD_CORNFLAKES_500", "7501008001028", "Cereal Corn Flakes Kellogg's 500g", "500 g", 42.00, 56.00, 14, 4),
            ("PROD_CHOCOKRISPIS_530", "7501008001035", "Cereal Choco Krispis 530g", "530 g", 48.00, 64.00, 12, 4),
            ("PROD_FROOTLOOPS_370", "7501008001042", "Cereal Froot Loops 370g", "370 g", 47.00, 62.00, 12, 4),
            ("PROD_NESQUIK_CER_490", "7501058670014", "Cereal Nesquik Nestlé 490g", "490 g", 46.00, 61.00, 12, 4),
            ("PROD_TRIX_420", "7501058670021", "Cereal Trix Frutas Nestlé 420g", "420 g", 46.00, 61.00, 10, 3),
            ("PROD_ALLBRAN_410", "7501008001059", "Cereal All-Bran Flakes 410g", "410 g", 48.00, 64.00, 10, 3),
            ("PROD_SPECIALK_410", "7501008001066", "Cereal Special K Original 410g", "410 g", 50.00, 66.00, 10, 3),
            ("PROD_ZUCARITAS_IND", "7501008001509", "Cereal Zucaritas Vaso Individual 35g", "35 g", 11.00, 16.00, 20, 5),
            ("PROD_CHOCOKRISPIS_IND", "7501008001516", "Cereal Choco Krispis Vaso 35g", "35 g", 11.00, 16.00, 20, 5),
        ]),
        ("Avenas y Barras de Cereal", "Avena en hojuelas, granolas y barras para llevar", [
            ("PROD_AVENA_QUAKER_475", "7501761800015", "Avena en Hojuelas Quaker 475g", "475 g", 24.00, 33.00, 16, 4),
            ("PROD_AVENA_QUAKER_MANZ", "7501761800022", "Avena Instantánea Manzana Canela 310g", "310 g", 28.00, 38.00, 14, 4),
            ("PROD_GRANOLA_QUAKER", "7501761800039", "Granola Quaker Miel y Almendras 360g", "360 g", 38.00, 50.00, 12, 4),
            ("PROD_BARRA_BRANFRUT", "7501030480016", "Barra Bran Frut Fresa Bimbo 40g", "40 g", 9.00, 13.00, 24, 6),
            ("PROD_BARRA_BRAN_PINA", "7501030480023", "Barra Bran Frut Piña Bimbo 40g", "40 g", 9.00, 13.00, 20, 6),
            ("PROD_BARRA_SPECIALK", "7501008002018", "Barra Special K Frutos Rojos 23g", "23 g", 10.00, 14.50, 20, 5),
            ("PROD_BARRA_QUAKER_CHOC", "7501761801012", "Barra Stila Quaker Chocolate 34g", "34 g", 10.50, 15.00, 20, 5),
            ("PROD_BARRA_NATURE_VAL", "016000264694", "Barra Nature Valley Avena y Miel 42g", "42 g", 12.00, 17.00, 18, 5),
            ("PROD_AVENA_3MIN_BOLSA", "7501071305016", "Avena Integral Verde Valle 400g", "400 g", 18.00, 25.00, 15, 4),
            ("PROD_BARRA_ALLBRAN", "7501008002025", "Barra All-Bran Chocolate Pasas 40g", "40 g", 10.00, 14.50, 18, 5),
        ])
    ]),
    ("Dulcería y Confitería", "Chocolates, bombones, chicles, caramelos y dulces picosos", "#ec4899", [
        ("Chocolates y Bombones", "Barras de chocolate, bombones cubiertos y paletas", [
            ("PROD_CARLOSV_ORIG", "7501058680013", "Chocolate Carlos V Stick 18g", "18 g", 8.00, 12.00, 36, 10),
            ("PROD_BUBULUBU", "7501000280016", "Bubulubu Ricolino 35g", "35 g", 9.50, 14.00, 30, 8),
            ("PROD_PALETA_PAYASO", "7501000280023", "Paleta Payaso Ricolino 45g", "45 g", 14.00, 20.00, 24, 6),
            ("PROD_KRANKY", "7501000280030", "Kranky Chocolate Ricolino 35g", "35 g", 10.00, 14.50, 24, 6),
            ("PROD_HERSHEY_LECHE", "7501024501017", "Chocolate Hershey's con Leche 40g", "40 g", 15.00, 21.00, 22, 6),
            ("PROD_SNICKERS_52", "7506174500018", "Chocolate Snickers Barra 52g", "52 g", 17.00, 24.00, 24, 6),
            ("PROD_MILKYWAY_52", "7506174500025", "Chocolate Milky Way 52g", "52 g", 17.00, 24.00, 20, 5),
            ("PROD_MYMS_CHOC", "7506174500032", "Chocolates M&M's Chocolate 47g", "47 g", 18.00, 25.00, 20, 5),
            ("PROD_MYMS_CACA", "7506174500049", "Chocolates M&M's Cacahuate 49g", "49 g", 18.00, 25.00, 18, 5),
            ("PROD_KINDER_DELICE", "8000500033715", "Kinder Délice Pastelito Chocolate 39g", "39 g", 16.00, 22.50, 22, 6),
        ]),
        ("Caramelos, Gomas y Picosos", "Mazapanes, tamarindos, chicles y gomitas", [
            ("PROD_MAZAPAN_DELAROSA", "724869000017", "Mazapán De la Rosa Gigante 50g", "50 g", 7.00, 11.00, 36, 10),
            ("PROD_PULPARINDO_ORIG", "724869000109", "Pulparindo Tamarindo Clásico 14g", "14 g", 5.00, 8.00, 40, 10),
            ("PROD_PELON_PELORICO", "7501024509015", "Pelón Pelo Rico Tamarindo 35g", "35 g", 10.00, 14.50, 28, 8),
            ("PROD_LUCAS_MUECAS", "7506174505013", "Lucas Muecas Chamoy 25g", "25 g", 9.00, 13.50, 24, 6),
            ("PROD_SKWINKLES_CHAMO", "7506174505020", "Skwinkles Rellenos Chamoy 26g", "26 g", 9.00, 13.50, 24, 6),
            ("PROD_PANDITAS_CLAS", "7501000281013", "Gomitas Panditas Clásicos 65g", "65 g", 12.00, 17.00, 22, 6),
            ("PROD_TRIDENT_YERBA", "7622210200013", "Chicles Trident Yerbabuena 18s", "25 g", 12.00, 17.00, 30, 8),
            ("PROD_TRIDENT_MENTA", "7622210200020", "Chicles Trident Menta 18s", "25 g", 12.00, 17.00, 28, 8),
            ("PROD_HALLS_MENTA", "7622210300010", "Pastillas Halls Menta 9s", "25 g", 9.00, 13.50, 32, 8),
            ("PROD_HALLS_MIEL", "7622210300027", "Pastillas Halls Miel Limón 9s", "25 g", 9.00, 13.50, 28, 8),
        ])
    ]),
    ("Cuidado Personal e Higiene", "Jabones de tocador, shampoo, desodorantes y cuidado bucal", "#14b8a6", [
        ("Jabones, Shampoo y Desodorantes", "Aseo corporal y capilar diario", [
            ("PROD_ROSA_VENUS", "7501026004623", "Jabón de Tocador Rosa Venus 100g", "100 g", 10.00, 14.00, 30, 8),
            ("PROD_JABON_ZEST_135", "7501025400019", "Jabón Corporal Zest Aqua 135g", "135 g", 16.00, 22.00, 20, 5),
            ("PROD_JABON_DOVE_135", "7501005116015", "Jabón Humectante Dove Original 135g", "135 g", 24.00, 33.00, 16, 4),
            ("PROD_JABON_PALMOLIVE", "7509546000015", "Jabón Palmolive Naturals Avena 120g", "120 g", 15.00, 21.00, 18, 5),
            ("PROD_SHAMPOO_HS_375", "7500435019507", "Shampoo Head & Shoulders Limpieza 375ml", "375 ml", 58.00, 76.00, 12, 3),
            ("PROD_SHAMPOO_SEDAL_340", "7501005116503", "Shampoo Sedal Rizos Definidos 340ml", "340 ml", 42.00, 56.00, 14, 4),
            ("PROD_SHAMPOO_CAPRICE", "7509546010014", "Shampoo Caprice Naturals Manzana 750ml", "750 ml", 44.00, 59.00, 12, 4),
            ("PROD_DESOD_REXONA_MEN", "7501005117012", "Desodorante Rexona Men Aerosol 150ml", "150 ml", 46.00, 62.00, 14, 4),
            ("PROD_DESOD_DOVE_FEM", "7501005117029", "Desodorante Dove Roll-On Original 50ml", "50 ml", 38.00, 51.00, 14, 4),
            ("PROD_DESOD_OBO_BARRA", "7501026005019", "Desodorante Stefano Black Barra 55g", "55 g", 34.00, 46.00, 12, 4),
        ]),
        ("Cuidado Bucal y Afeitado", "Pastas dentales, cepillos, rastrillos y pañuelos", [
            ("PROD_COLGATE", "7509546051239", "Crema Dental Colgate Triple Acción 75ml", "75 ml", 17.50, 24.00, 18, 5),
            ("PROD_COLGATE_MAX_100", "7509546051246", "Crema Dental Colgate Máxima Protección 100ml", "100 ml", 24.00, 33.00, 16, 4),
            ("PROD_CREST_COMPLETA", "7500435100014", "Pasta Dental Crest Complete 100ml", "100 ml", 25.00, 34.00, 14, 4),
            ("PROD_CEPILLO_COLGATE", "7509546055015", "Cepillo Dental Colgate Premier Clean", "1 pza", 14.00, 20.00, 24, 6),
            ("PROD_CEPILLO_ORALB", "7500435105019", "Cepillo Dental Oral-B Indicator 35", "1 pza", 22.00, 30.00, 18, 5),
            ("PROD_ENJUAGUE_LISTERINE", "7501009001012", "Enjuague Bucal Listerine Cool Mint 250ml", "250 ml", 48.00, 64.00, 10, 3),
            ("PROD_RASTRILLO_GILLETTE", "7500435110013", "Rastrillo Gillette Prestobarba 3 (2 pzas)", "2 pzas", 38.00, 52.00, 14, 4),
            ("PROD_RASTRILLO_BIC_1", "7501014000016", "Rastrillo Bic Confort 2 Hojas", "1 pza", 10.00, 14.50, 30, 8),
            ("PROD_KLEENEX_BOLSILLO", "7501017300011", "Pañuelos Kleenex Bolsillo 10 pzas", "1 paq", 6.00, 9.50, 30, 8),
            ("PROD_TOALLAS_SABA_10", "7501017310010", "Toallas Femeninas Saba Buenas Noches 10 pzas", "10 pzas", 28.00, 38.00, 16, 4),
        ])
    ]),
    ("Limpieza del Hogar y Lavandería", "Detergentes, suavizantes, cloro y limpiadores líquidos", "#0d9488", [
        ("Detergentes y Suavizantes", "Jabón de lavandería, detergentes en polvo y suavizantes", [
            ("PROD_JABON_ZOTE", "7501026000014", "Jabón de Lavandería Zote Rosa 400g", "400 g", 18.00, 24.00, 20, 6),
            ("PROD_JABON_ZOTE_BLA", "7501026000021", "Jabón de Lavandería Zote Blanco 400g", "400 g", 18.00, 24.00, 16, 5),
            ("PROD_DET_ROMA_1KG", "7501026001516", "Detergente en Polvo Roma 1kg", "1 kg", 32.00, 42.00, 18, 5),
            ("PROD_DET_FOCA_1KG", "7501026001523", "Detergente Biodegradable Foca 1kg", "1 kg", 34.00, 45.00, 16, 5),
            ("PROD_DET_ARIEL_800", "7500435120012", "Detergente Ariel Doble Poder 800g", "800 g", 36.00, 48.00, 14, 4),
            ("PROD_DET_ACE_800", "7500435120029", "Detergente Ace Limpieza 800g", "800 g", 34.00, 45.00, 14, 4),
            ("PROD_DET_MAS_COLOR", "7501007500012", "Detergente Líquido Más Color 1L", "1 L", 44.00, 58.00, 12, 4),
            ("PROD_SUAVITEL_850", "7509546020013", "Suavizante Suavitel Fresca Primavera 850ml", "850 ml", 26.00, 35.00, 16, 5),
            ("PROD_DOWNY_750", "7500435125017", "Suavizante Downy Libre Enjuague 750ml", "750 ml", 38.00, 50.00, 12, 4),
            ("PROD_BLANCA_NIEVES", "7501026001530", "Detergente Blanca Nieves 500g", "500 g", 17.00, 23.00, 18, 5),
        ]),
        ("Cloro, Desinfectantes y Trastes", "Cloro, limpiadores multiusos y lavatrastes", [
            ("PROD_CLORALEX", "7501025405113", "Blanqueador Cloralex El Rendidor 1L", "1 L", 17.00, 23.00, 16, 5),
            ("PROD_PINOL_1L", "7501025405205", "Limpiador Desinfectante Pinol Original 1L", "1 L", 26.00, 35.00, 16, 5),
            ("PROD_FABULOSO_LAV", "7509546030012", "Limpiador Fabuloso Lavanda 1L", "1 L", 24.00, 33.00, 18, 5),
            ("PROD_FABULOSO_MAR", "7509546030029", "Limpiador Fabuloso Frescura Mar 1L", "1 L", 24.00, 33.00, 16, 5),
            ("PROD_AXION_LIMON_750", "7509546040011", "Lavatrastes Líquido Axion Limón 750ml", "750 ml", 32.00, 43.00, 14, 4),
            ("PROD_SALVO_LIMON_900", "7500435130011", "Lavatrastes Líquido Salvo Limón 900ml", "900 ml", 38.00, 50.00, 14, 4),
            ("PROD_AXION_PASTA", "7509546040028", "Lavatrastes Pasta Axion Limón 400g", "400 g", 22.00, 30.00, 16, 4),
            ("PROD_FIBRA_SCOTCH", "051141335018", "Fibra Esponja Scotch-Brite Cero Rayas", "1 pza", 16.00, 22.00, 22, 6),
            ("PROD_PATO_PURIFIC", "7501032910016", "Limpiador Sanitario Pato Purific 500ml", "500 ml", 28.00, 38.00, 12, 4),
            ("PROD_RAID_CASA_JARDIN", "7501032920015", "Insecticida Raid Casa y Jardín 400ml", "400 ml", 62.00, 82.00, 10, 3),
        ])
    ]),
    ("Papelería, Pilas y Hogar", "Papel higiénico, servilletas, desechables, pilas y encendedores", "#64748b", [
        ("Papel Higiénico y Servilletas", "Rollos de papel higiénico, servilletas y toallas", [
            ("PROD_PETALO_4R", "7501017320019", "Papel Higiénico Pétalo Rendimax 4 Rollos", "4 rollos", 26.00, 35.00, 20, 6),
            ("PROD_REGIO_4R", "7501035900012", "Papel Higiénico Regio Luxury 4 Rollos", "4 rollos", 32.00, 43.00, 16, 5),
            ("PROD_SUAVEL_4R", "7501017320026", "Papel Higiénico Suavel Manzanilla 4 Rollos", "4 rollos", 22.00, 30.00, 22, 6),
            ("PROD_ELITE_4R", "7501035900029", "Papel Higiénico Elite Ultra Suave 4 Rollos", "4 rollos", 29.00, 39.00, 16, 5),
            ("PROD_VOGUE_4R", "7501943400018", "Papel Higiénico Vogue Aroma 4 Rollos", "4 rollos", 24.00, 33.00, 18, 5),
            ("PROD_SERVILLETAS_ELITE", "7501035910011", "Servilletas Elite 200 Hojas", "200 pzas", 19.00, 26.00, 20, 6),
            ("PROD_SERVILLETAS_PET", "7501017330018", "Servilletas Pétalo Clásicas 180 Hojas", "180 pzas", 18.00, 25.00, 18, 5),
            ("PROD_TOALLAS_PETALO", "7501017340017", "Servo Toallas Cocina Pétalo 1 Rollo", "1 rollo", 22.00, 30.00, 16, 4),
            ("PROD_KLEENEX_CAJA", "7501017350016", "Pañuelos Faciales Kleenex Caja 90 Hojas", "90 hojas", 25.00, 34.00, 14, 4),
            ("PROD_PAPEL_INDIVIDUAL", "7501017320095", "Papel Higiénico Individual Suavel", "1 rollo", 6.50, 10.00, 36, 10),
        ]),
        ("Desechables, Pilas y Encendedores", "Vasos, platos, papel aluminio, pilas y útiles", [
            ("PROD_VASOS_REYMA_25", "7501234100011", "Vasos Desechables Reyma #8 (25 pzas)", "25 pzas", 18.00, 25.00, 18, 5),
            ("PROD_PLATOS_REYMA_20", "7501234100028", "Platos Desechables Reyma #8 (20 pzas)", "20 pzas", 20.00, 28.00, 16, 5),
            ("PROD_ALUMINIO_REYNOLDS", "010900001015", "Papel Aluminio Reynolds 7.6m", "7.6 m", 32.00, 44.00, 12, 4),
            ("PROD_BOLSAS_BASURA", "7501234200018", "Bolsas para Basura Grandes 10 pzas", "10 pzas", 22.00, 30.00, 16, 5),
            ("PROD_PILAS_DURACELL_AA", "041333001012", "Pilas Duracell Alcalinas AA (2 pzas)", "2 pzas", 38.00, 52.00, 15, 4),
            ("PROD_PILAS_DURACELL_AAA", "041333001029", "Pilas Duracell Alcalinas AAA (2 pzas)", "2 pzas", 38.00, 52.00, 14, 4),
            ("PROD_PILAS_ENERGIZER_AA", "039800010018", "Pilas Energizer Max AA (2 pzas)", "2 pzas", 34.00, 46.00, 14, 4),
            ("PROD_ENCENDEDOR_BIC", "070330600010", "Encendedor Bic Clásico Grande", "1 pza", 14.00, 20.00, 30, 8),
            ("PROD_CERILLOS_TALISMAN", "7501034500011", "Cerillos Talismán Caja 50 Luces", "1 caja", 4.00, 7.00, 40, 10),
            ("PROD_PLUMA_BIC_AZUL", "7501014510010", "Bolígrafo Bic Punto Mediano Azul", "1 pza", 6.00, 10.00, 30, 8),
        ])
    ]),
    ("Bebés y Mascotas", "Pañales, toallitas, papillas y alimento para perros y gatos", "#8b5cf6", [
        ("Pañales y Toallitas para Bebé", "Cuidado e higiene infantil y papillas Gerber", [
            ("PROD_HUGGIES_CH_14", "7501943410017", "Pañales Huggies Ultraconfort Et.3 (14s)", "14 pzas", 64.00, 85.00, 10, 3),
            ("PROD_KLEENBEBE_G_14", "7501017360015", "Pañales KleenBebé Suavelastic Et.4 (14s)", "14 pzas", 58.00, 78.00, 12, 3),
            ("PROD_CHICOLASTIC_14", "7501017360022", "Pañales Chicolastic Classic Et.3 (14s)", "14 pzas", 48.00, 65.00, 12, 3),
            ("PROD_TOALLITAS_HUGGIES", "7501943420016", "Toallitas Húmedas Huggies Supreme 80s", "80 pzas", 32.00, 44.00, 14, 4),
            ("PROD_TOALLITAS_KLEENB", "7501017370014", "Toallitas Húmedas KleenBebé 80s", "80 pzas", 28.00, 38.00, 14, 4),
            ("PROD_GERBER_MANZANA", "7501058690012", "Papilla Gerber Etapa 2 Manzana 113g", "113 g", 14.00, 19.50, 20, 5),
            ("PROD_GERBER_PERA", "7501058690029", "Papilla Gerber Etapa 2 Pera 113g", "113 g", 14.00, 19.50, 18, 5),
            ("PROD_GERBER_PLATANO", "7501058690036", "Papilla Gerber Etapa 2 Plátano 113g", "113 g", 14.00, 19.50, 18, 5),
            ("PROD_TALCO_MENNEN_100", "7509546060019", "Talco para Bebé Mennen Clásico 100g", "100 g", 28.00, 38.00, 10, 3),
            ("PROD_ACEITE_JOHNSON", "7501009010014", "Aceite para Bebé Johnson's 100ml", "100 ml", 34.00, 46.00, 10, 3),
        ]),
        ("Alimento para Mascotas", "Croquetas y sobres para perro y gato", [
            ("PROD_PEDIGREE_SOBRE_RES", "7506174510017", "Sobre Pedigree Carne de Res 100g", "100 g", 11.00, 15.50, 28, 8),
            ("PROD_PEDIGREE_SOBRE_POL", "7506174510024", "Sobre Pedigree Pollo Adulto 100g", "100 g", 11.00, 15.50, 26, 8),
            ("PROD_PEDIGREE_CACHORRO", "7506174510031", "Sobre Pedigree Cachorro Res 100g", "100 g", 11.50, 16.00, 20, 6),
            ("PROD_PEDIGREE_2KG", "7506174511014", "Croquetas Pedigree Adulto Carne 2kg", "2 kg", 108.00, 142.00, 8, 2),
            ("PROD_DOGCHOW_2KG", "7501072200013", "Croquetas Purina Dog Chow Adulto 2kg", "2 kg", 115.00, 150.00, 8, 2),
            ("PROD_WHISKAS_SOBRE_SAL", "7506174520016", "Sobre Whiskas Salmón Gato 85g", "85 g", 11.00, 15.50, 24, 6),
            ("PROD_WHISKAS_SOBRE_POL", "7506174520023", "Sobre Whiskas Pollo en Salsa 85g", "85 g", 11.00, 15.50, 22, 6),
            ("PROD_WHISKAS_15KG", "7506174521013", "Croquetas Whiskas Carne y Leche 1.5kg", "1.5 kg", 96.00, 128.00, 8, 2),
            ("PROD_CATCHOW_15KG", "7501072210012", "Croquetas Purina Cat Chow 1.5kg", "1.5 kg", 102.00, 135.00, 8, 2),
            ("PROD_CAMPEON_2KG", "7501072220011", "Croquetas Campeón Perro Adulto 2kg", "2 kg", 84.00, 112.00, 10, 3),
        ])
    ]),
]

# Verificar conteos exactos
total_cats = len(CATALOG_SPEC)
total_subs = sum(len(subs) for _, _, _, subs in CATALOG_SPEC)
total_prods = sum(len(prods) for _, _, _, subs in CATALOG_SPEC for _, _, prods in subs)
print(f"Categorias: {total_cats}, Subcategorias: {total_subs}, Productos: {total_prods}")
assert total_cats == 20, f"Esperadas 20 categorias, obtenidas {total_cats}"
assert total_subs == 40, f"Esperadas 40 subcategorias, obtenidas {total_subs}"
assert total_prods == 400, f"Esperados 400 productos, obtenidos {total_prods}"

# Verificar unicidad de codigos QR y codigos de barras
seen_qr = set()
seen_cb = set()
for cat_nom, _, _, subs in CATALOG_SPEC:
    for sub_nom, _, prods in subs:
        for qr, cb, nom, cont, p_c, p_v, st, min_st in prods:
            if qr in seen_qr:
                raise ValueError(f"QR duplicado: {qr}")
            if cb in seen_cb:
                raise ValueError(f"CB duplicado: {cb}")
            seen_qr.add(qr)
            seen_cb.add(cb)

# Generar o copiar imagen para cada uno de los 400 productos
def generar_imagen_producto(qr, nom, cont, cat_nom, color_hex, p_v):
    img_name = None
    if qr in EXISTING_REAL_IMAGES:
        real_file = EXISTING_REAL_IMAGES[qr]
        src_path = os.path.join(WEB_IMG_DIR, real_file)
        if os.path.exists(src_path):
            dst_path = os.path.join(PROD_IMG_DIR, real_file)
            shutil.copy2(src_path, dst_path)
            img_name = real_file

    if not img_name:
        safe_qr = qr.lower() + ".png"
        dst_res = os.path.join(PROD_IMG_DIR, safe_qr)
        dst_web = os.path.join(WEB_IMG_DIR, safe_qr)

        # Generar tarjeta visual limpia de producto 320x320
        r = int(color_hex[1:3], 16)
        g = int(color_hex[3:5], 16)
        b = int(color_hex[5:7], 16)
        im = Image.new("RGB", (320, 320), (248, 250, 252))
        d = ImageDraw.Draw(im)
        # Encabezado de color de categoria
        d.rounded_rectangle([14, 14, 306, 306], radius=24, fill=(255, 255, 255), outline=(226, 232, 240), width=3)
        d.rounded_rectangle([14, 14, 306, 86], radius=24, fill=(r, g, b))
        d.rectangle([14, 62, 306, 86], fill=(r, g, b))

        try:
            f_cat = ImageFont.truetype("arialbd.ttf", 13)
            f_nom = ImageFont.truetype("arialbd.ttf", 19)
            f_sub = ImageFont.truetype("arial.ttf", 15)
            f_prc = ImageFont.truetype("arialbd.ttf", 28)
        except Exception:
            f_cat = f_nom = f_sub = f_prc = ImageFont.load_default()

        d.text((160, 50), cat_nom.upper()[:28], fill=(255, 255, 255), font=f_cat, anchor="mm")

        # Envolver nombre en 2-3 lineas
        words = nom.split()
        lines = []
        cur = ""
        for w in words:
            test = (cur + " " + w).strip()
            if len(test) <= 22:
                cur = test
            else:
                if cur:
                    lines.append(cur)
                cur = w
        if cur:
            lines.append(cur)

        y = 132
        for ln in lines[:3]:
            d.text((160, y), ln, fill=(15, 23, 42), font=f_nom, anchor="mm")
            y += 26

        d.rounded_rectangle([85, 212, 235, 240], radius=12, fill=(241, 245, 249))
        d.text((160, 226), cont, fill=(71, 85, 105), font=f_sub, anchor="mm")
        d.text((160, 274), f"${p_v:.2f} MXN", fill=(21, 128, 61), font=f_prc, anchor="mm")

        im.save(dst_res)
        im.save(dst_web)
        img_name = safe_qr

    return img_name

# Construir lista plana con IDs relacionales exactos
categorias_list = []
subcategorias_list = []
productos_list = []

cat_id = 1
sub_id = 1
prod_id = 1

for cat_nom, cat_desc, color_hex, subs in CATALOG_SPEC:
    categorias_list.append((cat_id, cat_nom, cat_desc))
    for sub_nom, sub_desc, prods in subs:
        subcategorias_list.append((sub_id, cat_id, cat_nom, sub_nom, sub_desc))
        for qr, cb, nom, cont, p_c, p_v, st, min_st in prods:
            img_name = generar_imagen_producto(qr, nom, cont, cat_nom, color_hex, p_v)
            desc = f"{nom} ({cont}) - {sub_nom}"
            productos_list.append((
                prod_id, cb, qr, nom, cont, cat_id, cat_nom, sub_id, sub_nom,
                p_c, p_v, st, min_st, "1", desc, img_name
            ))
            prod_id += 1
        sub_id += 1
    cat_id += 1

print(f"Imagenes generadas/verificadas para {len(productos_list)} productos.")

# 2. Generar database/TienditaPOS.sql completo (con Subcategorias, Devoluciones, IVA, 20 Cat, 40 Sub, 400 Prod y 8 Vistas)
def esc_sql(s):
    return str(s).replace("'", "''")

sql_lines = []
sql_lines.append("""-- ========================================================
-- PROYECTO INTEGRADOR FINAL: PUNTO DE VENTA "TIENDITA DE LA ESQUINA"
-- MOTOR: Microsoft SQL Server (Transact-SQL)
-- CUMPLE: 20 Categorías, 40 Subcategorías, 400 Productos, IVA, Devoluciones y Vistas para JasperReports
-- ========================================================

IF NOT EXISTS (SELECT name FROM sys.databases WHERE name = N'TienditaPOS')
BEGIN
    CREATE DATABASE TienditaPOS;
END
GO

USE TienditaPOS;
GO

-- 1. Eliminar vistas previas si existen
IF OBJECT_ID('dbo.VistaResumenEjecutivo', 'V') IS NOT NULL DROP VIEW dbo.VistaResumenEjecutivo;
IF OBJECT_ID('dbo.VistaDevolucionesDetalladas', 'V') IS NOT NULL DROP VIEW dbo.VistaDevolucionesDetalladas;
IF OBJECT_ID('dbo.VistaResumenVentas', 'V') IS NOT NULL DROP VIEW dbo.VistaResumenVentas;
IF OBJECT_ID('dbo.VistaSubcategorias', 'V') IS NOT NULL DROP VIEW dbo.VistaSubcategorias;
IF OBJECT_ID('dbo.VistaResumenCortes', 'V') IS NOT NULL DROP VIEW dbo.VistaResumenCortes;
IF OBJECT_ID('dbo.VistaAuditoriaInventario', 'V') IS NOT NULL DROP VIEW dbo.VistaAuditoriaInventario;
IF OBJECT_ID('dbo.VistaVentasDetalladas', 'V') IS NOT NULL DROP VIEW dbo.VistaVentasDetalladas;
IF OBJECT_ID('dbo.VistaConsultaClienteQR', 'V') IS NOT NULL DROP VIEW dbo.VistaConsultaClienteQR;
IF OBJECT_ID('dbo.VistaProductosPOS', 'V') IS NOT NULL DROP VIEW dbo.VistaProductosPOS;
GO

-- 2. Eliminar tablas previas en orden inverso de dependencias
IF OBJECT_ID('dbo.Detalle_Devoluciones', 'U') IS NOT NULL DROP TABLE dbo.Detalle_Devoluciones;
IF OBJECT_ID('dbo.Devoluciones', 'U') IS NOT NULL DROP TABLE dbo.Devoluciones;
IF OBJECT_ID('dbo.Promociones_Productos', 'U') IS NOT NULL DROP TABLE dbo.Promociones_Productos;
IF OBJECT_ID('dbo.Promociones', 'U') IS NOT NULL DROP TABLE dbo.Promociones;
IF OBJECT_ID('dbo.Tienda_Catalogo', 'U') IS NOT NULL DROP TABLE dbo.Tienda_Catalogo;
IF OBJECT_ID('dbo.Cuentas_Tienda', 'U') IS NOT NULL DROP TABLE dbo.Cuentas_Tienda;
IF OBJECT_ID('dbo.Movimientos_Inventario', 'U') IS NOT NULL DROP TABLE dbo.Movimientos_Inventario;
IF OBJECT_ID('dbo.Detalle_Ventas', 'U') IS NOT NULL DROP TABLE dbo.Detalle_Ventas;
IF OBJECT_ID('dbo.Ventas', 'U') IS NOT NULL DROP TABLE dbo.Ventas;
IF OBJECT_ID('dbo.Cortes_Caja', 'U') IS NOT NULL DROP TABLE dbo.Cortes_Caja;
IF OBJECT_ID('dbo.Productos', 'U') IS NOT NULL DROP TABLE dbo.Productos;
IF OBJECT_ID('dbo.Subcategorias', 'U') IS NOT NULL DROP TABLE dbo.Subcategorias;
IF OBJECT_ID('dbo.Categorias', 'U') IS NOT NULL DROP TABLE dbo.Categorias;
GO

-- 3. Creación de Tablas Relacionales
CREATE TABLE Categorias (
    id_categoria INT IDENTITY(1,1) PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL UNIQUE,
    descripcion VARCHAR(180) NULL,
    estado BIT NOT NULL DEFAULT 1
);
GO

CREATE TABLE Subcategorias (
    id_subcategoria INT IDENTITY(1,1) PRIMARY KEY,
    id_categoria INT NOT NULL,
    nombre VARCHAR(80) NOT NULL,
    descripcion VARCHAR(180) NULL,
    estado BIT NOT NULL DEFAULT 1,
    CONSTRAINT FK_Subcategorias_Categorias FOREIGN KEY (id_categoria)
        REFERENCES Categorias(id_categoria),
    CONSTRAINT UQ_Subcategoria_Nombre UNIQUE (id_categoria, nombre)
);
GO

CREATE TABLE Productos (
    id_producto INT IDENTITY(1,1) PRIMARY KEY,
    codigo_barras VARCHAR(30) NOT NULL UNIQUE,
    codigo_qr VARCHAR(100) NOT NULL UNIQUE,
    nombre VARCHAR(120) NOT NULL,
    descripcion VARCHAR(255) NULL,
    contenido_neto VARCHAR(50) NULL,
    precio_compra DECIMAL(10,2) NOT NULL CHECK (precio_compra >= 0),
    precio_venta DECIMAL(10,2) NOT NULL CHECK (precio_venta >= 0),
    stock_actual INT NOT NULL DEFAULT 0 CHECK (stock_actual >= 0),
    stock_minimo INT NOT NULL DEFAULT 5 CHECK (stock_minimo >= 0),
    estado BIT NOT NULL DEFAULT 1,
    imagen VARCHAR(200) NULL,
    id_categoria INT NOT NULL,
    id_subcategoria INT NULL,
    CONSTRAINT FK_Productos_Categorias FOREIGN KEY (id_categoria)
        REFERENCES Categorias(id_categoria),
    CONSTRAINT FK_Productos_Subcategorias FOREIGN KEY (id_subcategoria)
        REFERENCES Subcategorias(id_subcategoria)
);
GO

CREATE TABLE Cuentas_Tienda (
    id_cuenta INT IDENTITY(1,1) PRIMARY KEY,
    usuario VARCHAR(60) NOT NULL UNIQUE,
    correo VARCHAR(120) NULL,
    password_hash VARCHAR(128) NOT NULL,
    nombre_tienda VARCHAR(120) NOT NULL,
    slug_tienda VARCHAR(80) NOT NULL UNIQUE,
    slogan VARCHAR(180) NULL DEFAULT 'Precios Vigentes, Promociones y Lista Virtual',
    color_tema VARCHAR(20) NOT NULL DEFAULT '#10b981',
    rol VARCHAR(20) NOT NULL DEFAULT 'DUENO',
    estado BIT NOT NULL DEFAULT 1,
    fecha_creacion DATETIME NOT NULL DEFAULT GETDATE()
);
GO

CREATE TABLE Tienda_Catalogo (
    id_cuenta INT NOT NULL,
    id_producto INT NOT NULL,
    precio_venta DECIMAL(10,2) NOT NULL CHECK (precio_venta >= 0),
    stock_actual INT NOT NULL DEFAULT 0 CHECK (stock_actual >= 0),
    activo BIT NOT NULL DEFAULT 1,
    CONSTRAINT PK_Tienda_Catalogo PRIMARY KEY (id_cuenta, id_producto),
    CONSTRAINT FK_TC_Cuenta FOREIGN KEY (id_cuenta) REFERENCES Cuentas_Tienda(id_cuenta) ON DELETE CASCADE,
    CONSTRAINT FK_TC_Producto FOREIGN KEY (id_producto) REFERENCES Productos(id_producto) ON DELETE CASCADE
);
GO

CREATE TABLE Promociones (
    id_promocion INT IDENTITY(1,1) PRIMARY KEY,
    id_cuenta INT NOT NULL DEFAULT 1,
    titulo VARCHAR(120) NOT NULL,
    descripcion VARCHAR(255) NOT NULL,
    tipo VARCHAR(30) NOT NULL CHECK (tipo IN ('2X1', '3X2', 'DESCUENTO', 'COMBO', 'PRECIO ESPECIAL', 'PRECIO_ESPECIAL', 'LIQUIDACION', 'LIQUIDACIÓN')),
    descuento_porcentaje DECIMAL(5,2) NULL,
    precio_combo DECIMAL(10,2) NULL,
    fecha_inicio DATE NOT NULL,
    fecha_fin DATE NOT NULL,
    estado BIT NOT NULL DEFAULT 1,
    CONSTRAINT FK_Promo_Cuenta FOREIGN KEY (id_cuenta) REFERENCES Cuentas_Tienda(id_cuenta)
);
GO

CREATE TABLE Promociones_Productos (
    id_promocion INT NOT NULL,
    id_producto INT NOT NULL,
    CONSTRAINT PK_Promociones_Productos PRIMARY KEY (id_promocion, id_producto),
    CONSTRAINT FK_PP_Promocion FOREIGN KEY (id_promocion) REFERENCES Promociones(id_promocion) ON DELETE CASCADE,
    CONSTRAINT FK_PP_Producto FOREIGN KEY (id_producto) REFERENCES Productos(id_producto) ON DELETE CASCADE
);
GO

CREATE TABLE Cortes_Caja (
    id_corte INT IDENTITY(1,1) PRIMARY KEY,
    fecha_apertura DATETIME NOT NULL DEFAULT GETDATE(),
    fecha_cierre DATETIME NULL,
    saldo_inicial DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    total_ventas_sistema DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    dinero_real_caja DECIMAL(10,2) NULL,
    diferencia DECIMAL(10,2) NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'ABIERTO' CHECK (estado IN ('ABIERTO', 'CERRADO')),
    observaciones VARCHAR(255) NULL
);
GO

CREATE TABLE Ventas (
    folio INT IDENTITY(1,1) PRIMARY KEY,
    fecha_hora DATETIME NOT NULL DEFAULT GETDATE(),
    subtotal DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    iva DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    descuento DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    total DECIMAL(10,2) NOT NULL DEFAULT 0.00 CHECK (total >= 0),
    monto_pagado DECIMAL(10,2) NOT NULL,
    cambio DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    metodo_pago VARCHAR(20) NOT NULL DEFAULT 'EFECTIVO' CHECK (metodo_pago IN ('EFECTIVO', 'TRANSFERENCIA')),
    estado VARCHAR(25) NOT NULL DEFAULT 'COMPLETADA' CHECK (estado IN ('COMPLETADA', 'DEVUELTA_PARCIAL', 'DEVUELTA_TOTAL')),
    id_corte INT NOT NULL,
    CONSTRAINT FK_Ventas_Cortes FOREIGN KEY (id_corte)
        REFERENCES Cortes_Caja(id_corte),
    CONSTRAINT CHK_Ventas_Pago CHECK (monto_pagado >= total)
);
GO

CREATE TABLE Detalle_Ventas (
    id_detalle INT IDENTITY(1,1) PRIMARY KEY,
    folio_venta INT NOT NULL,
    id_producto INT NOT NULL,
    cantidad INT NOT NULL CHECK (cantidad > 0),
    cantidad_devuelta INT NOT NULL DEFAULT 0 CHECK (cantidad_devuelta >= 0),
    precio_unitario DECIMAL(10,2) NOT NULL CHECK (precio_unitario >= 0),
    subtotal DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    CONSTRAINT FK_Detalle_Venta FOREIGN KEY (folio_venta)
        REFERENCES Ventas(folio) ON DELETE CASCADE,
    CONSTRAINT FK_Detalle_Producto FOREIGN KEY (id_producto)
        REFERENCES Productos(id_producto)
);
GO

CREATE TABLE Devoluciones (
    id_devolucion INT IDENTITY(1,1) PRIMARY KEY,
    folio_venta INT NOT NULL,
    fecha_hora DATETIME NOT NULL DEFAULT GETDATE(),
    tipo_devolucion VARCHAR(20) NOT NULL CHECK (tipo_devolucion IN ('PARCIAL', 'TOTAL')),
    monto_reembolsado DECIMAL(10,2) NOT NULL CHECK (monto_reembolsado >= 0),
    motivo VARCHAR(255) NOT NULL,
    CONSTRAINT FK_Devoluciones_Ventas FOREIGN KEY (folio_venta)
        REFERENCES Ventas(folio)
);
GO

CREATE TABLE Detalle_Devoluciones (
    id_detalle_dev INT IDENTITY(1,1) PRIMARY KEY,
    id_devolucion INT NOT NULL,
    id_producto INT NOT NULL,
    cantidad INT NOT NULL CHECK (cantidad > 0),
    precio_unitario DECIMAL(10,2) NOT NULL,
    subtotal_reembolsado DECIMAL(10,2) NOT NULL,
    CONSTRAINT FK_DetDev_Devolucion FOREIGN KEY (id_devolucion)
        REFERENCES Devoluciones(id_devolucion) ON DELETE CASCADE,
    CONSTRAINT FK_DetDev_Producto FOREIGN KEY (id_producto)
        REFERENCES Productos(id_producto)
);
GO

CREATE TABLE Movimientos_Inventario (
    id_movimiento INT IDENTITY(1,1) PRIMARY KEY,
    id_producto INT NOT NULL,
    tipo_movimiento VARCHAR(25) NOT NULL CHECK (tipo_movimiento IN ('ENTRADA', 'SALIDA_VENTA', 'DEVOLUCION', 'MERMA_ROBO', 'AJUSTE_INVENTARIO')),
    cantidad INT NOT NULL CHECK (cantidad > 0),
    stock_anterior INT NOT NULL,
    stock_nuevo INT NOT NULL,
    fecha_hora DATETIME NOT NULL DEFAULT GETDATE(),
    motivo VARCHAR(255) NULL,
    folio_venta INT NULL,
    CONSTRAINT FK_Mov_Producto FOREIGN KEY (id_producto)
        REFERENCES Productos(id_producto),
    CONSTRAINT FK_Mov_Venta FOREIGN KEY (folio_venta)
        REFERENCES Ventas(folio)
);
GO

-- 4. Vistas SQL para el Coordinador y JasperReports
CREATE VIEW VistaProductosPOS AS
SELECT 
    p.id_producto,
    p.codigo_barras,
    p.codigo_qr,
    p.nombre AS nombre_producto,
    p.contenido_neto,
    c.nombre AS categoria,
    p.precio_compra,
    p.precio_venta,
    p.stock_actual,
    p.stock_minimo,
    p.estado,
    p.descripcion,
    ISNULL(s.nombre, 'General') AS subcategoria,
    ISNULL(p.imagen, '') AS imagen,
    p.id_categoria,
    ISNULL(p.id_subcategoria, 0) AS id_subcategoria
FROM Productos p
INNER JOIN Categorias c ON p.id_categoria = c.id_categoria
LEFT JOIN Subcategorias s ON p.id_subcategoria = s.id_subcategoria;
GO

CREATE VIEW VistaSubcategorias AS
SELECT
    s.id_subcategoria,
    s.id_categoria,
    c.nombre AS categoria,
    s.nombre AS subcategoria,
    s.descripcion,
    s.estado
FROM Subcategorias s
INNER JOIN Categorias c ON s.id_categoria = c.id_categoria;
GO

CREATE VIEW VistaConsultaClienteQR AS
SELECT 
    p.codigo_qr,
    p.codigo_barras,
    p.nombre,
    c.nombre AS categoria,
    p.contenido_neto,
    p.descripcion,
    p.precio_venta,
    CASE 
        WHEN p.stock_actual > 0 AND p.estado = 1 THEN 'DISPONIBLE'
        ELSE 'TEMPORALMENTE AGOTADO'
    END AS disponibilidad,
    ISNULL(pr.titulo, 'Sin promociones vigentes') AS titulo_promocion,
    ISNULL(pr.descripcion, 'Precio regular de venta') AS detalle_promocion,
    ISNULL(pr.tipo, 'NINGUNA') AS tipo_promocion
FROM Productos p
INNER JOIN Categorias c ON p.id_categoria = c.id_categoria
LEFT JOIN Promociones_Productos pp ON p.id_producto = pp.id_producto
LEFT JOIN Promociones pr ON pp.id_promocion = pr.id_promocion 
    AND pr.estado = 1 
    AND CAST(GETDATE() AS DATE) BETWEEN pr.fecha_inicio AND pr.fecha_fin;
GO

CREATE VIEW VistaVentasDetalladas AS
SELECT 
    v.folio,
    v.fecha_hora,
    v.metodo_pago,
    p.id_producto,
    p.codigo_barras,
    p.nombre AS producto,
    c.nombre AS categoria,
    ISNULL(s.nombre, 'General') AS subcategoria,
    d.cantidad,
    d.cantidad_devuelta,
    d.precio_unitario,
    d.subtotal,
    v.subtotal AS subtotal_ticket,
    v.iva,
    v.descuento,
    v.total AS total_ticket,
    v.estado AS estado_venta,
    v.id_corte
FROM Ventas v
INNER JOIN Detalle_Ventas d ON v.folio = d.folio_venta
INNER JOIN Productos p ON d.id_producto = p.id_producto
INNER JOIN Categorias c ON p.id_categoria = c.id_categoria
LEFT JOIN Subcategorias s ON p.id_subcategoria = s.id_subcategoria;
GO

CREATE VIEW VistaResumenVentas AS
SELECT
    v.folio,
    v.fecha_hora,
    v.subtotal,
    v.iva,
    v.descuento,
    v.total,
    v.monto_pagado,
    v.cambio,
    v.metodo_pago,
    v.estado,
    v.id_corte,
    ISNULL(SUM(d.cantidad), 0) AS total_piezas
FROM Ventas v
LEFT JOIN Detalle_Ventas d ON v.folio = d.folio_venta
GROUP BY
    v.folio, v.fecha_hora, v.subtotal, v.iva, v.descuento,
    v.total, v.monto_pagado, v.cambio, v.metodo_pago, v.estado, v.id_corte;
GO

CREATE VIEW VistaDevolucionesDetalladas AS
SELECT
    dev.id_devolucion,
    dev.folio_venta,
    dev.fecha_hora,
    dev.tipo_devolucion,
    dev.monto_reembolsado,
    dev.motivo,
    p.id_producto,
    p.codigo_barras,
    p.nombre AS producto,
    c.nombre AS categoria,
    dd.cantidad,
    dd.precio_unitario,
    dd.subtotal_reembolsado
FROM Devoluciones dev
INNER JOIN Detalle_Devoluciones dd ON dev.id_devolucion = dd.id_devolucion
INNER JOIN Productos p ON dd.id_producto = p.id_producto
INNER JOIN Categorias c ON p.id_categoria = c.id_categoria;
GO

CREATE VIEW VistaAuditoriaInventario AS
SELECT 
    m.id_movimiento,
    m.fecha_hora,
    p.codigo_barras,
    p.nombre AS producto,
    m.tipo_movimiento,
    m.cantidad,
    m.stock_anterior,
    m.stock_nuevo,
    CASE 
        WHEN m.tipo_movimiento IN ('MERMA_ROBO', 'AJUSTE_INVENTARIO') THEN (m.cantidad * p.precio_compra)
        ELSE 0.00
    END AS costo_perdida_estimada,
    m.motivo,
    m.folio_venta
FROM Movimientos_Inventario m
INNER JOIN Productos p ON m.id_producto = p.id_producto;
GO

CREATE VIEW VistaResumenCortes AS
SELECT 
    c.id_corte,
    c.fecha_apertura,
    c.fecha_cierre,
    c.saldo_inicial,
    c.total_ventas_sistema,
    ISNULL(c.dinero_real_caja, 0.00) AS dinero_real_caja,
    ISNULL(c.diferencia, 0.00) AS diferencia,
    c.estado,
    c.observaciones,
    COUNT(v.folio) AS total_tickets_cobrados
FROM Cortes_Caja c
LEFT JOIN Ventas v ON c.id_corte = v.id_corte
GROUP BY 
    c.id_corte, c.fecha_apertura, c.fecha_cierre, c.saldo_inicial, 
    c.total_ventas_sistema, c.dinero_real_caja, c.diferencia, c.estado, c.observaciones;
GO

CREATE VIEW VistaResumenEjecutivo AS
SELECT
    YEAR(v.fecha_hora) AS anio,
    MONTH(v.fecha_hora) AS mes,
    DATENAME(MONTH, v.fecha_hora) + ' ' + CAST(YEAR(v.fecha_hora) AS VARCHAR(4)) AS periodo_mensual,
    COUNT(v.folio) AS num_tickets,
    ISNULL(SUM(v.subtotal), 0.00) AS total_subtotal,
    ISNULL(SUM(v.iva), 0.00) AS total_iva,
    ISNULL(SUM(v.descuento), 0.00) AS total_descuentos,
    ISNULL(SUM(v.total), 0.00) AS total_ingresos
FROM Ventas v
GROUP BY YEAR(v.fecha_hora), MONTH(v.fecha_hora), DATENAME(MONTH, v.fecha_hora);
GO
""")

sql_lines.append("-- 5. Inserción de 20 Categorías\n")
sql_lines.append("INSERT INTO Categorias (nombre, descripcion, estado) VALUES\n")
cat_vals = []
for _, c_nom, c_desc in categorias_list:
    cat_vals.append(f"('{esc_sql(c_nom)}', '{esc_sql(c_desc)}', 1)")
sql_lines.append(",\n".join(cat_vals) + ";\nGO\n\n")

sql_lines.append("-- 6. Inserción de 40 Subcategorías (2 mínimo por categoría)\n")
sql_lines.append("INSERT INTO Subcategorias (id_categoria, nombre, descripcion, estado) VALUES\n")
sub_vals = []
for _, c_id, _, s_nom, s_desc in subcategorias_list:
    sub_vals.append(f"({c_id}, '{esc_sql(s_nom)}', '{esc_sql(s_desc)}', 1)")
sql_lines.append(",\n".join(sub_vals) + ";\nGO\n\n")

sql_lines.append("-- 7. Inserción de 400 Productos del Catálogo\n")
# Insert in batches of 50 for SQL Server clarity
for start in range(0, len(productos_list), 50):
    batch = productos_list[start:start+50]
    sql_lines.append("INSERT INTO Productos (codigo_barras, codigo_qr, nombre, descripcion, contenido_neto, precio_compra, precio_venta, stock_actual, stock_minimo, estado, imagen, id_categoria, id_subcategoria) VALUES\n")
    p_vals = []
    for (_, cb, qr, nom, cont, c_id, _, s_id, _, p_c, p_v, st, min_st, est, desc, img_name) in batch:
        p_vals.append(f"('{esc_sql(cb)}', '{esc_sql(qr)}', '{esc_sql(nom)}', '{esc_sql(desc)}', '{esc_sql(cont)}', {p_c:.2f}, {p_v:.2f}, {st}, {min_st}, {est}, '{esc_sql(img_name)}', {c_id}, {s_id})")
    sql_lines.append(",\n".join(p_vals) + ";\nGO\n\n")

# Ajustar algunos productos con bajo stock para que el reporte inv_bajo_stock muestre resultados reales desde el día 1
sql_lines.append("""-- Productos de muestra en nivel de alerta (bajo stock) para reportes e indicadores
UPDATE Productos SET stock_actual = 2 WHERE id_producto IN (5, 29, 77, 155, 244, 319);
UPDATE Productos SET stock_actual = 0 WHERE id_producto IN (118, 388);
GO

-- 7b. Cuentas de Tienda por defecto (clave dueños: 123456 | admin: admin123)
INSERT INTO Cuentas_Tienda (usuario, correo, password_hash, nombre_tienda, slug_tienda, slogan, color_tema, rol, estado) VALUES
('tiendita', 'dueno@tiendita.mx', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 'Tiendita de la Esquina', 'tiendita', 'Verificador Oficial de Precios, Promociones y Lista Virtual', '#10b981', 'DUENO', 1),
('abarrotes', 'ventas@laguadalupe.mx', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 'Abarrotes La Guadalupe', 'abarrotes-la-guadalupe', 'Abarrotes, Lácteos y Ofertas de Tu Colonia', '#0284c7', 'DUENO', 1),
('admin', 'admin@tienditapos.mx', '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 'Tiendita de la Esquina', 'admin-general', 'Administrador General — Acceso a Todas las Tiendas', '#7c3aed', 'ADMIN', 1);
GO

INSERT INTO Tienda_Catalogo (id_cuenta, id_producto, precio_venta, stock_actual, activo)
SELECT 1, id_producto, precio_venta, stock_actual, estado FROM Productos;
INSERT INTO Tienda_Catalogo (id_cuenta, id_producto, precio_venta, stock_actual, activo)
SELECT 2, id_producto, ROUND(precio_venta + 1.00, 2), stock_actual, estado FROM Productos WHERE id_producto <= 120;
INSERT INTO Tienda_Catalogo (id_cuenta, id_producto, precio_venta, stock_actual, activo)
SELECT 3, id_producto, precio_venta, stock_actual, estado FROM Productos;
GO

-- 8. Promociones Activas
INSERT INTO Promociones (id_cuenta, titulo, descripcion, tipo, descuento_porcentaje, precio_combo, fecha_inicio, fecha_fin, estado) VALUES
(1, '¡Combo Botana + Refresco!', 'Por solo $10 pesos más llévate unas Sabritas Original 45g al comprar tu Coca Cola 600ml', 'COMBO', NULL, 29.00, '2026-01-01', '2027-12-31', 1),
(1, '¡2x1 en Doritos Nacho!', 'Lleva 2 paquetes de Doritos Nacho 58g por el precio de 1', '2X1', 50.00, 18.00, '2026-01-01', '2027-12-31', 1),
(1, '15% de Descuento en Despensa', '15% de descuento directo en Atún Dolores en Agua 140g', 'DESCUENTO', 15.00, 18.70, '2026-01-01', '2027-12-31', 1),
(2, '¡2x1 en Pepsi 1L Guadalupe!', 'Llévate 2 refrescos Pepsi 1L al precio de 1 en Abarrotes La Guadalupe', '2X1', 50.00, 24.00, '2026-01-01', '2027-12-31', 1);
GO

INSERT INTO Promociones_Productos (id_promocion, id_producto)
SELECT 1, id_producto FROM Productos WHERE codigo_qr IN ('PROD_COCA600', 'PROD_SABRITAS_SAL');
INSERT INTO Promociones_Productos (id_promocion, id_producto)
SELECT 2, id_producto FROM Productos WHERE codigo_qr = 'PROD_DORITOS_NACHO';
INSERT INTO Promociones_Productos (id_promocion, id_producto)
SELECT 3, id_producto FROM Productos WHERE codigo_qr = 'PROD_ATUN_DOLORES';
INSERT INTO Promociones_Productos (id_promocion, id_producto)
SELECT 4, id_producto FROM Productos WHERE codigo_qr = 'PROD_PEPSI1L';
GO

-- 9. Cortes de Caja, Ventas Históricas y Devolución de Muestra (para JasperReports)
INSERT INTO Cortes_Caja (fecha_apertura, fecha_cierre, saldo_inicial, total_ventas_sistema, dinero_real_caja, diferencia, estado, observaciones) VALUES
(DATEADD(DAY, -35, GETDATE()), DATEADD(DAY, -35, DATEADD(HOUR, 8, GETDATE())), 350.00, 186.00, 536.00, 0.00, 'CERRADO', 'Turno mes anterior cuadrado'),
(DATEADD(DAY, -2, GETDATE()), DATEADD(DAY, -2, DATEADD(HOUR, 8, GETDATE())), 350.00, 145.50, 495.50, 0.00, 'CERRADO', 'Turno previo cerrado correctamente'),
(GETDATE(), NULL, 350.00, 102.00, NULL, NULL, 'ABIERTO', 'Turno activo del día');
GO

-- Ventas históricas (mes pasado, hace 2 días y hoy)
INSERT INTO Ventas (fecha_hora, subtotal, iva, descuento, total, monto_pagado, cambio, metodo_pago, estado, id_corte) VALUES
(DATEADD(DAY, -35, GETDATE()), 160.34, 25.66, 0.00, 186.00, 200.00, 14.00, 'EFECTIVO', 'COMPLETADA', 1),
(DATEADD(DAY, -2, GETDATE()), 125.43, 20.07, 11.00, 145.50, 150.00, 4.50, 'EFECTIVO', 'DEVUELTA_PARCIAL', 2),
(GETDATE(), 87.93, 14.07, 0.00, 102.00, 102.00, 0.00, 'TRANSFERENCIA', 'COMPLETADA', 3);
GO

INSERT INTO Detalle_Ventas (folio_venta, id_producto, cantidad, cantidad_devuelta, precio_unitario, subtotal) VALUES
(1, 1, 2, 0, 23.00, 46.00),
(1, 7, 4, 0, 19.00, 76.00),
(1, 61, 2, 0, 21.00, 42.00),
(1, 181, 1, 0, 22.00, 22.00),
(2, 7, 2, 0, 19.00, 38.00),
(2, 61, 2, 1, 21.00, 31.00),
(2, 141, 2, 0, 27.50, 55.00),
(2, 101, 1, 0, 21.50, 21.50),
(3, 1, 2, 0, 23.00, 46.00),
(3, 71, 2, 0, 18.00, 36.00),
(3, 101, 1, 0, 20.00, 20.00);
GO

INSERT INTO Devoluciones (folio_venta, fecha_hora, tipo_devolucion, monto_reembolsado, motivo) VALUES
(2, DATEADD(DAY, -2, DATEADD(HOUR, 1, GETDATE())), 'PARCIAL', 21.00, 'Cliente cambió paquete de Sabritas por otro sabor');
GO

INSERT INTO Detalle_Devoluciones (id_devolucion, id_producto, cantidad, precio_unitario, subtotal_reembolsado) VALUES
(1, 61, 1, 21.00, 21.00);
GO

INSERT INTO Movimientos_Inventario (id_producto, tipo_movimiento, cantidad, stock_anterior, stock_nuevo, motivo, folio_venta) VALUES
(1, 'ENTRADA', 22, 0, 22, 'Resurtido inicial Pepsi 1L', NULL),
(1, 'SALIDA_VENTA', 2, 22, 20, 'Venta Ticket #3', 3),
(61, 'DEVOLUCION', 1, 19, 20, 'Devolución parcial Ticket #2', 2);
GO
""")

sql_path = os.path.join(BASE_DIR, "database", "TienditaPOS.sql")
with open(sql_path, "w", encoding="utf-8") as f:
    f.write("".join(sql_lines))
print("SQL generado:", sql_path)

# 3. Generar application/modelo/CatalogoDatosIniciales.java (para respaldo completo de 20 cat, 40 sub y 400 prods)
java_lines = []
java_lines.append("""package application.modelo;

import application.Librerias.ListCrud;

/**
 * Catálogo maestro de respaldo (20 categorías, 40 subcategorías y 400 productos)
 * utilizado cuando el motor SQL Server no está disponible al arranque.
 */
public class CatalogoDatosIniciales {

    public static void cargarCategorias(ListCrud<Categoria> listacategoria) {
        if (listacategoria == null || listacategoria.cantidad() > 0) return;
""")
for c_id, c_nom, c_desc in categorias_list:
    java_lines.append(f'        listacategoria.agregar(new Categoria("{c_id}", "{c_nom}", "{c_desc}", "1"));\n')
java_lines.append("""    }

    public static void cargarSubcategorias(ListCrud<Subcategoria> listasubcategoria) {
        if (listasubcategoria == null || listasubcategoria.cantidad() > 0) return;
""")
for s_id, c_id, c_nom, s_nom, s_desc in subcategorias_list:
    java_lines.append(f'        listasubcategoria.agregar(new Subcategoria("{s_id}", "{c_id}", "{c_nom}", "{s_nom}", "{s_desc}", "1"));\n')
java_lines.append("""    }

    public static void cargarProductos(ListCrud<Producto> listaproducto) {
        if (listaproducto == null || listaproducto.cantidad() > 0) return;
        cargarBloque0(listaproducto);
        cargarBloque1(listaproducto);
        cargarBloque2(listaproducto);
        cargarBloque3(listaproducto);
    }
""")

# Split into 4 methods of 100 products each to keep methods compact & under JVM bytecode limit
for b_idx in range(4):
    start = b_idx * 100
    chunk = productos_list[start:start+100]
    java_lines.append(f"\n    private static void cargarBloque{b_idx}(ListCrud<Producto> listaproducto) {{\n")
    for (pid, cb, qr, nom, cont, c_id, c_nom, s_id, s_nom, p_c, p_v, st, min_st, est, desc, img_name) in chunk:
        nom_e = nom.replace('"', '\\"')
        desc_e = desc.replace('"', '\\"')
        java_lines.append(
            f'        listaproducto.agregar(new Producto("{pid}", "{cb}", "{qr}", "{nom_e}", "{cont}", '
            f'"{c_nom}", "{p_c:.2f}", "{p_v:.2f}", "{st}", "{min_st}", "{est}", "{desc_e}", '
            f'"{c_id}", "{s_id}", "{s_nom}", "{img_name}"));\n'
        )
    java_lines.append("    }\n")

java_lines.append("}\n")

java_cat_path = os.path.join(BASE_DIR, "src", "application", "modelo", "CatalogoDatosIniciales.java")
with open(java_cat_path, "w", encoding="utf-8") as f:
    f.write("".join(java_lines))
print("Java CatalogoDatosIniciales.java generado:", java_cat_path)

# 4. Actualizar web/productos.json con los 400 productos y sus imágenes reales/generadas
web_prods = []
promo_qrs = {
    "PROD_COCA600": "COMBO",
    "PROD_SABRITAS_SAL": "COMBO",
    "PROD_DORITOS_NACHO": "2X1",
    "PROD_ATUN_DOLORES": "DESCUENTO",
}
for (pid, cb, qr, nom, cont, c_id, c_nom, s_id, s_nom, p_c, p_v, st, min_st, est, desc, img_name) in productos_list:
    web_prods.append({
        "codigoQr": qr,
        "codigoBarras": cb,
        "nombre": nom,
        "categoria": c_nom.upper(),
        "subcategoria": s_nom,
        "contenido": cont,
        "precio": round(p_v, 2),
        "stock": st,
        "disponible": st > 0,
        "promo": promo_qrs.get(qr, None),
        "imagen": f"img/{img_name}"
    })

web_json = {
    "tiendas": {
        "tiendita": {
            "nombre": "Tiendita de la Esquina",
            "slogan": "Portal Oficial de Verificación de Precios, Promociones y Lista Virtual",
            "direccion": "Tu tiendita de confianza",
            "color": "#10b981",
            "productos": web_prods,
            "promociones": [
                {
                    "tipo": "COMBO",
                    "titulo": "¡Combo Refresco + Botana!",
                    "detalle": "Por solo $10 pesos más llévate unas Sabritas Original 45g al comprar tu Coca Cola 600ml",
                    "precioCombo": "29.00",
                    "ahorro": "Ahorras $11.00",
                    "justificacion": "Promoción destacada del mes",
                    "productosAfectados": ["PROD_COCA600", "PROD_SABRITAS_SAL"],
                    "badgeClass": "badge-combo"
                },
                {
                    "tipo": "2X1",
                    "titulo": "¡2x1 en Doritos Nacho!",
                    "detalle": "Lleva 2 paquetes de Doritos Nacho 58g por el precio de 1",
                    "precioCombo": "18.00",
                    "ahorro": "2da pieza GRATIS",
                    "justificacion": "Oferta especial de fin de semana",
                    "productosAfectados": ["PROD_DORITOS_NACHO"],
                    "badgeClass": "badge-2x1"
                },
                {
                    "tipo": "DESCUENTO",
                    "titulo": "15% OFF en Despensa",
                    "detalle": "15% de descuento directo en caja en Atún Dolores en Agua 140g",
                    "precioCombo": "18.70",
                    "ahorro": "15% de descuento",
                    "justificacion": "Ahorro directo en canasta básica",
                    "productosAfectados": ["PROD_ATUN_DOLORES"],
                    "badgeClass": "badge-desc"
                }
            ]
        }
    }
}

json_path = os.path.join(BASE_DIR, "web", "productos.json")
with open(json_path, "w", encoding="utf-8") as f:
    json.dump(web_json, f, ensure_ascii=False, indent=2)
print("web/productos.json actualizado con 400 productos!")
