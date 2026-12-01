import json

catalogo_50 = [
    # 1-15: Refrescos y Bebidas
    {"id": "1", "cb": "7501031311644", "qr": "PROD_PEPSI1L", "nombre": "Refresco Pepsi Cola 1L", "cont": "1 L", "cat": "Refrescos y Bebidas", "web_cat": "BEBIDAS", "compra": "17.00", "venta": "23.00", "stock": "20", "min": "5", "img": "img/pepsi_1l.jpg", "desc": "Refresco de cola regular sabor original 1 Litro"},
    {"id": "2", "cb": "7501031302720", "qr": "PROD_PEPSI600", "nombre": "Refresco Pepsi Cola 600ml", "cont": "600 ml", "cat": "Refrescos y Bebidas", "web_cat": "BEBIDAS", "compra": "13.00", "venta": "18.00", "stock": "24", "min": "6", "img": "img/pepsi_600ml.jpg", "desc": "Refresco de cola regular botella PET 600ml"},
    {"id": "3", "cb": "7501031311682", "qr": "PROD_PEPSI15L", "nombre": "Refresco Pepsi Cola 1.5L", "cont": "1.5 L", "cat": "Refrescos y Bebidas", "web_cat": "BEBIDAS", "compra": "20.00", "venta": "27.00", "stock": "18", "min": "5", "img": "img/pepsi_15l.jpg", "desc": "Refresco Pepsi Cola presentación mediana 1.5 Litros"},
    {"id": "4", "cb": "7501031310258", "qr": "PROD_PEPSI25L", "nombre": "Refresco Pepsi Cola 2.5L", "cont": "2.5 L", "cat": "Refrescos y Bebidas", "web_cat": "BEBIDAS", "compra": "26.00", "venta": "35.00", "stock": "15", "min": "4", "img": "img/pepsi_25l.jpg", "desc": "Refresco familiar Pepsi Cola 2.5 Litros"},
    {"id": "5", "cb": "7501031310098", "qr": "PROD_PEPSI3L", "nombre": "Refresco Pepsi Cola 3L", "cont": "3 L", "cat": "Refrescos y Bebidas", "web_cat": "BEBIDAS", "compra": "32.00", "venta": "43.00", "stock": "12", "min": "4", "img": "img/pepsi_3l.jpg", "desc": "Refresco mega familiar Pepsi Cola 3 Litros"},
    {"id": "6", "cb": "7501022013052", "qr": "PROD_PEPSI_BLACK", "nombre": "Refresco Pepsi Black 600ml", "cont": "600 ml", "cat": "Refrescos y Bebidas", "web_cat": "BEBIDAS", "compra": "13.00", "venta": "18.00", "stock": "16", "min": "5", "img": "img/pepsi_black.jpg", "desc": "Refresco Pepsi Black máximo sabor sin azúcar 600ml"},
    {"id": "7", "cb": "7501055365440", "qr": "PROD_COCA600", "nombre": "Coca Cola Original 600ml", "cont": "600 ml", "cat": "Refrescos y Bebidas", "web_cat": "BEBIDAS", "compra": "14.50", "venta": "19.00", "stock": "28", "min": "6", "img": "img/coca_600ml.jpg", "desc": "Refresco Coca-Cola clásico bien frío 600ml", "promo": "COMBO"},
    {"id": "8", "cb": "7501055310886", "qr": "PROD_COCA15L", "nombre": "Coca Cola Original 1.5L", "cont": "1.5 L", "cat": "Refrescos y Bebidas", "web_cat": "BEBIDAS", "compra": "22.00", "venta": "29.00", "stock": "16", "min": "4", "img": "img/coca_15l.jpg", "desc": "Refresco Coca-Cola Original botella PET 1.5L"},
    {"id": "9", "cb": "7501055300078", "qr": "PROD_COCA25L", "nombre": "Coca Cola Original 2.5L", "cont": "2.5 L", "cat": "Refrescos y Bebidas", "web_cat": "BEBIDAS", "compra": "29.00", "venta": "38.00", "stock": "14", "min": "4", "img": "img/coca_25l.jpg", "desc": "Refresco familiar Coca-Cola Original 2.5 Litros"},
    {"id": "10", "cb": "7501055304748", "qr": "PROD_SPRITE600", "nombre": "Refresco Sprite Lima Limón 600ml", "cont": "600 ml", "cat": "Refrescos y Bebidas", "web_cat": "BEBIDAS", "compra": "13.50", "venta": "18.00", "stock": "15", "min": "5", "img": "img/sprite_600ml.jpg", "desc": "Refresco sabor lima-limón refrescante 600ml"},
    {"id": "11", "cb": "7501055304724", "qr": "PROD_FANTA600", "nombre": "Refresco Fanta Naranja 600ml", "cont": "600 ml", "cat": "Refrescos y Bebidas", "web_cat": "BEBIDAS", "compra": "13.50", "venta": "18.00", "stock": "14", "min": "5", "img": "img/fanta_600ml.jpg", "desc": "Refresco sabor naranja con burbujas 600ml"},
    {"id": "12", "cb": "7501031303031", "qr": "PROD_MANZANITA600", "nombre": "Refresco Manzanita Sol 600ml", "cont": "600 ml", "cat": "Refrescos y Bebidas", "web_cat": "BEBIDAS", "compra": "13.00", "venta": "18.00", "stock": "16", "min": "5", "img": "img/manzanita_600ml.jpg", "desc": "Refresco sabor manzana tradicional 600ml"},
    {"id": "13", "cb": "7501031302819", "qr": "PROD_MIRINDA600", "nombre": "Refresco Mirinda Naranja 600ml", "cont": "600 ml", "cat": "Refrescos y Bebidas", "web_cat": "BEBIDAS", "compra": "13.00", "venta": "18.00", "stock": "15", "min": "5", "img": "img/mirinda_600ml.jpg", "desc": "Refresco sabor naranja intenso 600ml"},
    {"id": "14", "cb": "7501022100123", "qr": "PROD_AGUA_EPURA", "nombre": "Agua Purificada E-Pura 1L", "cont": "1 L", "cat": "Refrescos y Bebidas", "web_cat": "BEBIDAS", "compra": "10.00", "venta": "15.00", "stock": "25", "min": "6", "img": "img/agua_epura.jpg", "desc": "Agua purificada sin sodio 1 Litro"},
    {"id": "15", "cb": "7501017004452", "qr": "PROD_BONAFONT", "nombre": "Agua Purificada Bonafont 1L", "cont": "1 L", "cat": "Refrescos y Bebidas", "web_cat": "BEBIDAS", "compra": "10.50", "venta": "15.50", "stock": "22", "min": "6", "img": "img/agua_bonafont.jpg", "desc": "Agua ligera natural Bonafont 1 Litro"},

    # 16-25: Botanas y Frituras
    {"id": "16", "cb": "7501011115478", "qr": "PROD_SABRITAS_SAL", "nombre": "Papas Sabritas Original Sal 45g", "cont": "45 g", "cat": "Botanas y Frituras", "web_cat": "BOTANAS", "compra": "15.50", "venta": "21.00", "stock": "20", "min": "5", "img": "img/sabritas_sal.jpg", "desc": "Papas fritas clásicas con sal 45g", "promo": "COMBO"},
    {"id": "17", "cb": "7501011115591", "qr": "PROD_SABRITAS_LIMON", "nombre": "Papas Sabritas Limón 45g", "cont": "45 g", "cat": "Botanas y Frituras", "web_cat": "BOTANAS", "compra": "15.50", "venta": "21.00", "stock": "18", "min": "5", "img": "img/sabritas_limon.jpg", "desc": "Papas fritas con sabor a limón y sal 45g"},
    {"id": "18", "cb": "7501011131072", "qr": "PROD_DORITOS_NACHO", "nombre": "Doritos Nacho 58g", "cont": "58 g", "cat": "Botanas y Frituras", "web_cat": "BOTANAS", "compra": "13.00", "venta": "18.00", "stock": "22", "min": "5", "img": "img/doritos_nacho.jpg", "desc": "Totopos de maíz sabor queso nacho y especias 58g", "promo": "2X1"},
    {"id": "19", "cb": "7501011134261", "qr": "PROD_DORITOS_DINAMITA", "nombre": "Doritos Dinamita Chile Limón 65g", "cont": "65 g", "cat": "Botanas y Frituras", "web_cat": "BOTANAS", "compra": "14.00", "venta": "19.00", "stock": "17", "min": "5", "img": "img/doritos_dinamita.jpg", "desc": "Totopos enrollados sabor chile y limón extra picante 65g"},
    {"id": "20", "cb": "7501011130980", "qr": "PROD_RUFFLES_QUESO", "nombre": "Ruffles Queso 50g", "cont": "50 g", "cat": "Botanas y Frituras", "web_cat": "BOTANAS", "compra": "15.00", "venta": "21.00", "stock": "19", "min": "5", "img": "img/ruffles_queso.jpg", "desc": "Papas onduladas sabor a queso cheddar 50g"},
    {"id": "21", "cb": "7501011130973", "qr": "PROD_CHEETOS_TORCIDITOS", "nombre": "Cheetos Torciditos 55g", "cont": "55 g", "cat": "Botanas y Frituras", "web_cat": "BOTANAS", "compra": "11.00", "venta": "15.00", "stock": "24", "min": "6", "img": "img/cheetos_torciditos.jpg", "desc": "Fritura de maíz inflado sabor queso suave 55g"},
    {"id": "22", "cb": "7501011132642", "qr": "PROD_CHEETOS_FLAMIN", "nombre": "Cheetos Flamin Hot 52g", "cont": "52 g", "cat": "Botanas y Frituras", "web_cat": "BOTANAS", "compra": "11.50", "venta": "16.00", "stock": "20", "min": "5", "img": "img/cheetos_flamin.jpg", "desc": "Fritura picante e intensa sabor Flamin Hot 52g"},
    {"id": "23", "cb": "7501011124019", "qr": "PROD_FRITOS_LIMON", "nombre": "Fritos Sal y Limón 57g", "cont": "57 g", "cat": "Botanas y Frituras", "web_cat": "BOTANAS", "compra": "11.50", "venta": "16.00", "stock": "16", "min": "5", "img": "img/fritos_limon.jpg", "desc": "Tiras de maíz fritas con sal y toque de limón 57g"},
    {"id": "24", "cb": "7501011127027", "qr": "PROD_TOSTITOS_VERDE", "nombre": "Tostitos Salsa Verde 65g", "cont": "65 g", "cat": "Botanas y Frituras", "web_cat": "BOTANAS", "compra": "14.50", "venta": "20.00", "stock": "15", "min": "5", "img": "img/tostitos_verde.jpg", "desc": "Totopos de maíz ideales con salsa verde 65g"},
    {"id": "25", "cb": "7501000140228", "qr": "PROD_CACAHUATES_KARATE", "nombre": "Cacahuates Japoneses Karate 150g", "cont": "150 g", "cat": "Botanas y Frituras", "web_cat": "BOTANAS", "compra": "12.50", "venta": "17.50", "stock": "18", "min": "5", "img": "img/cacahuates_karate.jpg", "desc": "Cacahuates estilo japonés crujientes con salsa de soya 150g"},

    # 26-33: Galletas y Pan Dulce
    {"id": "26", "cb": "7501000153075", "qr": "PROD_CHOKIS", "nombre": "Galletas Chokis Chocolate 76g", "cont": "76 g", "cat": "Galletas y Pan Dulce", "web_cat": "GALLETAS", "compra": "14.50", "venta": "20.00", "stock": "16", "min": "5", "img": "img/chokis.jpg", "desc": "Galletas con auténticas chispas de chocolate Gamesa 76g"},
    {"id": "27", "cb": "7501000153105", "qr": "PROD_EMPERADOR_CHOC", "nombre": "Galletas Emperador Chocolate 101g", "cont": "101 g", "cat": "Galletas y Pan Dulce", "web_cat": "GALLETAS", "compra": "15.00", "venta": "21.00", "stock": "18", "min": "5", "img": "img/emperador_choc.jpg", "desc": "Galletas sandwich rellenas de crema de chocolate 101g"},
    {"id": "28", "cb": "7501000111457", "qr": "PROD_MARIAS_GAMESA", "nombre": "Galletas Marías Gamesa 170g", "cont": "170 g", "cat": "Galletas y Pan Dulce", "web_cat": "GALLETAS", "compra": "14.00", "venta": "19.00", "stock": "20", "min": "6", "img": "img/marias_gamesa.jpg", "desc": "Galletas tradicionales Marías ideales para merendar 170g"},
    {"id": "29", "cb": "7501000142307", "qr": "PROD_OREO", "nombre": "Galletas Oreo Clásica 114g", "cont": "114 g", "cat": "Galletas y Pan Dulce", "web_cat": "GALLETAS", "compra": "15.50", "venta": "21.50", "stock": "17", "min": "5", "img": "img/oreo.jpg", "desc": "Galletas de cacao rellenas con crema de vainilla 114g"},
    {"id": "30", "cb": "7501030467024", "qr": "PROD_PRINCIPE", "nombre": "Galletas Príncipe Chocolate 106g", "cont": "106 g", "cat": "Galletas y Pan Dulce", "web_cat": "GALLETAS", "compra": "16.00", "venta": "22.00", "stock": "15", "min": "5", "img": "img/principe_marinela.jpg", "desc": "Galletas rellenas sabor chocolate Marinela 106g"},
    {"id": "31", "cb": "7501000159015", "qr": "PROD_GANSITO", "nombre": "Pastelito Gansito Marinela 50g", "cont": "50 g", "cat": "Galletas y Pan Dulce", "web_cat": "GALLETAS", "compra": "12.00", "venta": "17.00", "stock": "25", "min": "6", "img": "img/gansito.jpg", "desc": "Pastelito relleno de crema y mermelada cubierto de chocolate 50g"},
    {"id": "32", "cb": "7501000159022", "qr": "PROD_PINGUINOS", "nombre": "Pastelitos Pingüinos Marinela 80g", "cont": "80 g", "cat": "Galletas y Pan Dulce", "web_cat": "GALLETAS", "compra": "16.00", "venta": "23.00", "stock": "20", "min": "5", "img": "img/pinguinos.jpg", "desc": "Dos pastelitos de chocolate rellenos de crema 80g"},
    {"id": "33", "cb": "7501000159046", "qr": "PROD_DONAS_BIMBO", "nombre": "Donas Azucaradas Bimbo 105g", "cont": "105 g", "cat": "Galletas y Pan Dulce", "web_cat": "GALLETAS", "compra": "17.50", "venta": "24.00", "stock": "15", "min": "5", "img": "img/donas_bimbo.jpg", "desc": "Paquete de donas suaves escarchadas con azúcar 105g"},

    # 34-38: Lácteos y Derivados
    {"id": "34", "cb": "7501020512345", "qr": "PROD_LECHE_LALA_ENT", "nombre": "Leche Lala Entera 1L", "cont": "1 L", "cat": "Lácteos y Derivados", "web_cat": "LÁCTEOS", "compra": "21.00", "venta": "27.50", "stock": "18", "min": "6", "img": "img/leche_lala_entera.jpg", "desc": "Leche pasteurizada entera ultrapurificada 1 Litro"},
    {"id": "35", "cb": "7501020512352", "qr": "PROD_LECHE_LALA_DES", "nombre": "Leche Lala Deslactosada 1L", "cont": "1 L", "cat": "Lácteos y Derivados", "web_cat": "LÁCTEOS", "compra": "22.00", "venta": "29.00", "stock": "15", "min": "5", "img": "img/leche_lala_deslac.jpg", "desc": "Leche deslactosada de fácil digestión 1 Litro"},
    {"id": "36", "cb": "7501020521019", "qr": "PROD_LECHE_NUTRI", "nombre": "Nutri Clásica Pasteurizada 1L", "cont": "1 L", "cat": "Lácteos y Derivados", "web_cat": "LÁCTEOS", "compra": "17.00", "venta": "22.50", "stock": "20", "min": "5", "img": "img/leche_nutri.jpg", "desc": "Producto lácteo combinado adicionado con vitaminas 1 Litro"},
    {"id": "37", "cb": "7501032398517", "qr": "PROD_DANONE_FRESA", "nombre": "Yoghurt Danone Bebible Fresa 220g", "cont": "220 g", "cat": "Lácteos y Derivados", "web_cat": "LÁCTEOS", "compra": "10.50", "venta": "14.50", "stock": "16", "min": "5", "img": "img/danone_fresa.jpg", "desc": "Yoghurt bebible con pulpa de fresa natural 220g"},
    {"id": "38", "cb": "7501020531513", "qr": "PROD_QUESO_PANELA", "nombre": "Queso Panela Nochebuena 400g", "cont": "400 g", "cat": "Lácteos y Derivados", "web_cat": "LÁCTEOS", "compra": "54.00", "venta": "68.00", "stock": "10", "min": "3", "img": "img/queso_panela.jpg", "desc": "Queso panela fresco artesanal 400g"},

    # 39-46: Enlatados y Despensa
    {"id": "39", "cb": "7501045401234", "qr": "PROD_ATUN_DOLORES", "nombre": "Atún Dolores en Agua 140g", "cont": "140 g", "cat": "Enlatados y Despensa", "web_cat": "DESPENSA", "compra": "16.50", "venta": "22.00", "stock": "24", "min": "6", "img": "img/atun_dolores_agua.jpg", "desc": "Lomo sólido de atún aleta amarilla en agua 140g", "promo": "DESCUENTO"},
    {"id": "40", "cb": "7501045401241", "qr": "PROD_ATUN_DOL_ACEITE", "nombre": "Atún Dolores en Aceite 140g", "cont": "140 g", "cat": "Enlatados y Despensa", "web_cat": "DESPENSA", "compra": "16.50", "venta": "22.00", "stock": "20", "min": "5", "img": "img/atun_dolores_aceite.jpg", "desc": "Lomo sólido de atún en aceite de soya 140g"},
    {"id": "41", "cb": "7501017001420", "qr": "PROD_FRIJOLES_COSTENA", "nombre": "Frijoles Refritos La Costeña 580g", "cont": "580 g", "cat": "Enlatados y Despensa", "web_cat": "DESPENSA", "compra": "14.50", "venta": "19.50", "stock": "18", "min": "5", "img": "img/frijoles_costena.jpg", "desc": "Frijoles negros refritos sazonados tradicionales 580g"},
    {"id": "42", "cb": "7501005111124", "qr": "PROD_MAYONESA_MCCORMICK", "nombre": "Mayonesa McCormick con Limón 390g", "cont": "390 g", "cat": "Enlatados y Despensa", "web_cat": "DESPENSA", "compra": "29.00", "venta": "38.50", "stock": "15", "min": "4", "img": "img/mayonesa_mccormick.jpg", "desc": "Mayonesa con toque de jugo de limón 390g"},
    {"id": "43", "cb": "7501000911767", "qr": "PROD_MARUCHAN_POLLO", "nombre": "Sopa Maruchan Pollo 64g", "cont": "64 g", "cat": "Enlatados y Despensa", "web_cat": "DESPENSA", "compra": "12.00", "venta": "17.00", "stock": "36", "min": "8", "img": "img/maruchan_pollo.jpg", "desc": "Sopa instantánea de fideos ramen sabor pollo 64g"},
    {"id": "44", "cb": "7501000911781", "qr": "PROD_MARUCHAN_CAMARON", "nombre": "Sopa Maruchan Camarón Habanero 64g", "cont": "64 g", "cat": "Enlatados y Despensa", "web_cat": "DESPENSA", "compra": "12.00", "venta": "17.00", "stock": "30", "min": "8", "img": "img/maruchan_camaron.jpg", "desc": "Sopa instantánea sabor camarón picante con habanero 64g"},
    {"id": "45", "cb": "7501058617838", "qr": "PROD_CAFE_NESCAFE", "nombre": "Café Soluble Nescafé Clásico 120g", "cont": "120 g", "cat": "Enlatados y Despensa", "web_cat": "DESPENSA", "compra": "52.00", "venta": "68.00", "stock": "12", "min": "4", "img": "img/cafe_nescafe.jpg", "desc": "Café 100% puro soluble sabor y aroma clásico 120g"},
    {"id": "46", "cb": "7501039120616", "qr": "PROD_ACEITE_NUTRIOLI", "nombre": "Aceite Puro de Soya Nutrioli 850ml", "cont": "850 ml", "cat": "Enlatados y Despensa", "web_cat": "DESPENSA", "compra": "32.00", "venta": "42.00", "stock": "16", "min": "4", "img": "img/aceite_nutrioli.jpg", "desc": "Aceite puro de soya comestible con omega 3 y 6 850ml"},

    # 47-50: Higiene y Limpieza
    {"id": "47", "cb": "7501035912345", "qr": "PROD_JABON_ROSA", "nombre": "Jabón Rosa Venus 100g", "cont": "100 g", "cat": "Higiene y Limpieza", "web_cat": "LIMPIEZA", "compra": "8.50", "venta": "12.50", "stock": "25", "min": "6", "img": "img/jabon_rosa_venus.jpg", "desc": "Jabón de tocador neutro con perfume floral 100g"},
    {"id": "48", "cb": "7501026027909", "qr": "PROD_JABON_ZOTE", "nombre": "Jabón Zote Blanco 200g", "cont": "200 g", "cat": "Higiene y Limpieza", "web_cat": "LIMPIEZA", "compra": "13.00", "venta": "18.00", "stock": "22", "min": "5", "img": "img/jabon_zote.jpg", "desc": "Jabón de lavandería en barra con aceite de coco 200g"},
    {"id": "49", "cb": "7501025400505", "qr": "PROD_CLORALEX", "nombre": "Cloralex El Rendidor 950ml", "cont": "950 ml", "cat": "Higiene y Limpieza", "web_cat": "LIMPIEZA", "compra": "14.00", "venta": "19.50", "stock": "20", "min": "5", "img": "img/cloralex.jpg", "desc": "Blanqueador y desinfectante líquido multiusos 950ml"},
    {"id": "50", "cb": "7509546055533", "qr": "PROD_COLGATE", "nombre": "Crema Dental Colgate Triple Acción 75ml", "cont": "75 ml", "cat": "Higiene y Limpieza", "web_cat": "LIMPIEZA", "compra": "17.50", "venta": "24.00", "stock": "18", "min": "5", "img": "img/colgate_triple.jpg", "desc": "Pasta de dientes con flúor protección anticaries 75ml"}
]

# Write web/productos.json
web_productos = []
for p in catalogo_50:
    web_productos.append({
        "codigoQr": p["qr"],
        "codigoBarras": p["cb"],
        "nombre": p["nombre"],
        "categoria": p["web_cat"],
        "contenido": p["cont"],
        "precio": float(p["venta"]),
        "disponible": True,
        "promo": p.get("promo", None),
        "imagen": p["img"]
    })

web_data = {
    "tiendas": {
        "tiendita": {
            "nombre": "Tiendita de la Esquina",
            "slogan": "Portal Oficial de Verificación de Precios y Promociones",
            "direccion": "Tu tiendita de confianza",
            "color": "#10b981",
            "productos": web_productos,
            "promociones": [
                {
                    "tipo": "COMBO",
                    "titulo": "¡Combo Botana + Refresco!",
                    "detalle": "Por solo $10 pesos más llévate unas Sabritas Original 45g al comprar tu Coca Cola 600ml.",
                    "precioCombo": "$29.00 MXN",
                    "ahorro": "Ahorras $11.00",
                    "justificacion": "Promoción activa: Combo especial para compras vespertinas.",
                    "badgeClass": "badge-combo"
                },
                {
                    "tipo": "2X1",
                    "titulo": "¡2x1 en Doritos Nacho 58g!",
                    "detalle": "Lleva 2 paquetes de Doritos Nacho 58g por el precio de 1 solo paquete.",
                    "precioCombo": "$18.00 MXN (2 piezas)",
                    "ahorro": "50% de descuento en la 2da pieza",
                    "justificacion": "Promoción activa: Oferta por volumen para maximizar ahorro familiar.",
                    "badgeClass": "badge-2x1"
                },
                {
                    "tipo": "DESCUENTO",
                    "titulo": "15% de Descuento en Despensa",
                    "detalle": "15% de descuento directo en caja en Atún Dolores y productos básicos seleccionados.",
                    "precioCombo": "$18.70 MXN (antes $22.00)",
                    "ahorro": "Descuento directo",
                    "justificacion": "Promoción activa: Descuento directo en canasta básica semanal.",
                    "badgeClass": "badge-desc"
                }
            ]
        }
    }
}

with open(r"C:\Users\Usuario\.gemini\antigravity\scratch\TienditaPOS\web\productos.json", "w", encoding="utf-8") as f:
    json.dump(web_data, f, ensure_ascii=False, indent=2)

print("web/productos.json updated with 50 products!")
