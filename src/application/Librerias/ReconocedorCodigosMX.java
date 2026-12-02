package application.Librerias;

import application.controller.CPrincipal.DatosProductoDeducidos;
import application.modelo.Categoria;
import application.modelo.Producto;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Resuelve códigos de barras mexicanos comunes (EAN-13, EAN-8, UPC-A) hacia los
 * productos del catálogo mediante alias reales de empaques y consulta en línea a
 * Open Food Facts cuando se escanea un producto nuevo.
 */
public class ReconocedorCodigosMX {

    private static final Map<String, String> ALIAS_A_QR = Map.ofEntries(
            // Aguas Purificadas y Minerales (Ciel, Bonafont, E-Pura)
            Map.entry("7501055307906", "PROD_CIEL_600"),
            Map.entry("7501055310920", "PROD_CIEL_600"),
            Map.entry("7501055311104", "PROD_CIEL_600"),
            Map.entry("7501055310883", "PROD_CIEL_1L"),
            Map.entry("7501055308675", "PROD_CIEL_1L"),
            Map.entry("7501055311111", "PROD_CIEL_1L"),
            Map.entry("7501055304721", "PROD_CIEL_15L"),
            Map.entry("7501055354696", "PROD_CIEL_15L"),
            Map.entry("7501055332670", "PROD_GARRAFON_EPURA"),
            Map.entry("7501055305681", "PROD_GARRAFON_EPURA"),
            Map.entry("758104100422", "PROD_BONAFONT"),
            Map.entry("0758104100422", "PROD_BONAFONT"),
            Map.entry("7501017004452", "PROD_BONAFONT"),
            Map.entry("7501086801046", "PROD_AGUA_EPURA"),
            Map.entry("7501022100123", "PROD_AGUA_EPURA"),

            // Refrescos comunes (Coca-Cola, Pepsi, Sprite, Fanta)
            Map.entry("75007614", "PROD_COCA600"),
            Map.entry("7501055300075", "PROD_COCA600"),
            Map.entry("7501055365440", "PROD_COCA600"),
            Map.entry("7501055310886", "PROD_COCA15L"),
            Map.entry("7501055300078", "PROD_COCA25L"),
            Map.entry("7501055300122", "PROD_COCA_LATA"),
            Map.entry("7501031310012", "PROD_PEPSI600"),
            Map.entry("7501031302720", "PROD_PEPSI600"),
            Map.entry("7501031311644", "PROD_PEPSI1L"),
            Map.entry("7501031302737", "PROD_PEPSI1L"),
            Map.entry("7501031310138", "PROD_PEPSI1L"),
            Map.entry("7501031311682", "PROD_PEPSI15L"),
            Map.entry("7501031310258", "PROD_PEPSI25L"),
            Map.entry("7501031310098", "PROD_PEPSI3L"),

            // Papitas y Frituras (Sabritas, Doritos, Ruffles, Cheetos, Fritos, Takis)
            Map.entry("7501011101456", "PROD_SABRITAS_SAL"),
            Map.entry("7501011115478", "PROD_SABRITAS_SAL"),
            Map.entry("7500478017065", "PROD_SABRITAS_SAL"),
            Map.entry("7500478028504", "PROD_SABRITAS_HAB"),
            Map.entry("7501011123588", "PROD_DORITOS_NACHO"),
            Map.entry("7501011131072", "PROD_DORITOS_NACHO"),
            Map.entry("7501011131064", "PROD_DORITOS_INCOG"),
            Map.entry("7501011104099", "PROD_RUFFLES_QUESO"),
            Map.entry("7500478044221", "PROD_RUFFLES_QUESO"),
            Map.entry("7501011167469", "PROD_RUFFLES_QUESO"),
            Map.entry("7501011130980", "PROD_RUFFLES_QUESO"),
            Map.entry("7501011130975", "PROD_CHEETOS_TORCIDITOS"),
            Map.entry("7501011130973", "PROD_CHEETOS_TORCIDITOS"),
            Map.entry("7501011130920", "PROD_CHEETOS_POFFS"),
            Map.entry("7500478006090", "PROD_FRITOS_LIMON"),
            Map.entry("7501011124019", "PROD_FRITOS_LIMON"),
            Map.entry("7500810046272", "PROD_TAKIS_FUEGO"),
            Map.entry("7503034673767", "PROD_TAKIS_FUEGO"),
            Map.entry("7501030424536", "PROD_TAKIS_FUEGO"),
            Map.entry("7501000277016", "PROD_TAKIS_FUEGO"),

            // Galletas y Pan Dulce (Gamesa, Oreo, Marinela, Bimbo)
            Map.entry("7500478014569", "PROD_CHOKIS"),
            Map.entry("7500478018581", "PROD_CHOKIS"),
            Map.entry("7500478008933", "PROD_CHOKIS"),
            Map.entry("7501000153075", "PROD_CHOKIS"),
            Map.entry("7500478014019", "PROD_EMPERADOR_CHOC"),
            Map.entry("7500478022492", "PROD_EMPERADOR_CHOC"),
            Map.entry("7501000153105", "PROD_EMPERADOR_CHOC"),
            Map.entry("7500478015121", "PROD_EMPERADOR_COMB"),
            Map.entry("7501000153112", "PROD_EMPERADOR_COMB"),
            Map.entry("7500478002894", "PROD_EMPERADOR_LIM"),
            Map.entry("7500478010592", "PROD_MARIAS_GAMESA"),
            Map.entry("7501000633357", "PROD_MARIAS_GAMESA"),
            Map.entry("7501000625062", "PROD_MARIAS_GAMESA"),
            Map.entry("7501000111457", "PROD_MARIAS_GAMESA"),
            Map.entry("7622210827845", "PROD_OREO"),
            Map.entry("7622210827937", "PROD_OREO"),
            Map.entry("7501000142307", "PROD_OREO"),
            Map.entry("7501000128167", "PROD_PRINCIPE"),
            Map.entry("7501030453208", "PROD_PRINCIPE"),
            Map.entry("7503034672104", "PROD_PRINCIPE"),
            Map.entry("7501030467024", "PROD_PRINCIPE"),
            Map.entry("7501000133055", "PROD_BARRITAS_FRESA"),
            Map.entry("7501030467489", "PROD_BARRITAS_FRESA"),
            Map.entry("7501030467154", "PROD_BARRITAS_FRESA"),
            Map.entry("7501030427209", "PROD_BARRITAS_PINA"),
            Map.entry("7501030497981", "PROD_CANELITAS"),
            Map.entry("7501000153107", "PROD_GANSITO"),
            Map.entry("7750727738825", "PROD_GANSITO"),
            Map.entry("7501000159015", "PROD_GANSITO"),
            Map.entry("7501000153800", "PROD_PINGUINOS"),
            Map.entry("7501030475743", "PROD_PINGUINOS"),
            Map.entry("7501030461548", "PROD_PINGUINOS"),
            Map.entry("7501000159022", "PROD_PINGUINOS"),
            Map.entry("7503030199254", "PROD_CHOCORROLES"),
            Map.entry("75002275", "PROD_CHOCORROLES"),
            Map.entry("7501030480723", "PROD_CHOCORROLES"),
            Map.entry("7501000112425", "PROD_DONAS_BIMBO"),
            Map.entry("7501000159046", "PROD_DONAS_BIMBO"),
            Map.entry("7501000112401", "PROD_MANTECADAS_VAIN"),
            Map.entry("7501000106325", "PROD_MANTECADAS_VAIN"),
            Map.entry("7501030419389", "PROD_MANTECADAS_VAIN"),

            // Lácteos, Sopas y Sueros
            Map.entry("7501020515343", "PROD_LECHE_LALA_ENT"),
            Map.entry("7501020520088", "PROD_LECHE_LALA_ENT"),
            Map.entry("7501020512345", "PROD_LECHE_LALA_ENT"),
            Map.entry("0041789001918", "PROD_MARUCHAN_POLLO"),
            Map.entry("041789001918", "PROD_MARUCHAN_POLLO"),
            Map.entry("041789002113", "PROD_MARUCHAN_POLLO"),
            Map.entry("7501125104411", "PROD_ELECTROLIT_COCO"),
            Map.entry("7501125104213", "PROD_ELECTROLIT_COCO"),
            Map.entry("7501125104268", "PROD_ELECTROLIT_COCO")
    );

    public static String resolverSlugAlias(String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) return null;
        String limpio = codigo.trim();
        String slug = ALIAS_A_QR.get(limpio);
        if (slug != null) return slug;

        String sinCeros = limpio.replaceFirst("^0+", "");
        for (Map.Entry<String, String> entry : ALIAS_A_QR.entrySet()) {
            if (entry.getKey().replaceFirst("^0+", "").equals(sinCeros)) {
                return entry.getValue();
            }
        }
        return null;
    }

    public static DatosProductoDeducidos deducirProducto(String codigoLimpio,
                                                         ListCrud<Producto> listaproducto,
                                                         ListCrud<Categoria> listacategoria) {
        String codeUpper = codigoLimpio.toUpperCase();

        // 1. Verificar tabla de alias hacia productos conocidos en el catálogo
        String aliasSlug = resolverSlugAlias(codigoLimpio);
        if (aliasSlug != null && listaproducto != null) {
            for (Producto p : listaproducto.obtenerTodos()) {
                if (aliasSlug.equalsIgnoreCase(p.getCodigoQr())) {
                    return new DatosProductoDeducidos(
                            codigoLimpio,
                            p.getCodigoQr(),
                            p.getNombre(),
                            p.getContenidoNeto(),
                            p.getCategoria(),
                            p.getPrecioCompra(),
                            p.getPrecioVenta(),
                            p.getStockMinimo()
                    );
                }
            }
        }

        // 2. Reconocimiento específico de presentaciones Pepsi y Coca-Cola por texto/código
        if (codeUpper.contains("PEPSI") || codigoLimpio.startsWith("75010313")) {
            return deducirPepsi(codigoLimpio, codeUpper);
        }
        if (codeUpper.contains("COCA") || "75007614".equals(codigoLimpio)) {
            if (codeUpper.contains("1.5")) {
                return new DatosProductoDeducidos(codigoLimpio, "PROD_COCA15L", "Coca Cola Original 1.5L", "1.5 L", "Refrescos y Gaseosas", "22.00", "29.00", "4");
            }
            if (codeUpper.contains("2.5")) {
                return new DatosProductoDeducidos(codigoLimpio, "PROD_COCA25L", "Coca Cola Original 2.5L", "2.5 L", "Refrescos y Gaseosas", "29.00", "38.00", "4");
            }
            return new DatosProductoDeducidos(codigoLimpio, "PROD_COCA600", "Coca Cola Original 600ml", "600 ml", "Refrescos y Gaseosas", "14.50", "19.00", "6");
        }
        if (codeUpper.contains("CIEL")) {
            if (codeUpper.contains("600")) {
                return new DatosProductoDeducidos(codigoLimpio, "PROD_CIEL_600", "Agua Purificada Ciel 600ml", "600 ml", "Aguas y Bebidas Hidratantes", "8.00", "12.00", "8");
            }
            return new DatosProductoDeducidos(codigoLimpio, "PROD_CIEL_1L", "Agua Purificada Ciel 1L", "1 L", "Aguas y Bebidas Hidratantes", "10.00", "14.50", "6");
        }

        // 3. Consulta rápida en línea a Open Food Facts México para cualquier código numérico real
        if (codigoLimpio.matches("\\d{8,14}")) {
            DatosProductoDeducidos online = consultarOpenFoodFacts(codigoLimpio, listacategoria);
            if (online != null) {
                return online;
            }
        }

        // 4. Respaldo genérico sin conexión o producto no catalogado
        String slug = "PROD_" + codigoLimpio.replaceAll("[^A-Za-z0-9]", "");
        if (slug.length() > 24) slug = slug.substring(0, 24);
        String catDefecto = (listacategoria != null && listacategoria.cantidad() > 0)
                ? listacategoria.obtenerTodos().get(0).getNombre()
                : "Enlatados y Despensa";
        return new DatosProductoDeducidos(codigoLimpio, slug, "Producto " + codigoLimpio, "Pieza", catDefecto, "12.00", "16.50", "5");
    }

    private static DatosProductoDeducidos deducirPepsi(String codigoLimpio, String codeUpper) {
        if (codigoLimpio.equals("7501031311682") || codeUpper.contains("1.5")) {
            return new DatosProductoDeducidos(codigoLimpio, "PROD_PEPSI15L", "Refresco Pepsi Cola 1.5L", "1.5 L", "Refrescos y Gaseosas", "20.00", "27.00", "5");
        }
        if (codigoLimpio.equals("7501031310258") || codeUpper.contains("2.5")) {
            return new DatosProductoDeducidos(codigoLimpio, "PROD_PEPSI25L", "Refresco Pepsi Cola 2.5L", "2.5 L", "Refrescos y Gaseosas", "26.00", "35.00", "4");
        }
        if (codigoLimpio.equals("7501031310098") || codeUpper.contains("3L")) {
            return new DatosProductoDeducidos(codigoLimpio, "PROD_PEPSI3L", "Refresco Pepsi Cola 3L", "3 L", "Refrescos y Gaseosas", "32.00", "43.00", "4");
        }
        if (codigoLimpio.equals("7501031302720") || codigoLimpio.equals("7501031310012") || codeUpper.contains("600")) {
            return new DatosProductoDeducidos(codigoLimpio, "PROD_PEPSI600", "Refresco Pepsi Cola 600ml", "600 ml", "Refrescos y Gaseosas", "13.00", "18.00", "6");
        }
        return new DatosProductoDeducidos(codigoLimpio, "PROD_PEPSI1L", "Refresco Pepsi Cola 1L", "1 L", "Refrescos y Gaseosas", "17.00", "23.00", "5");
    }

    private static DatosProductoDeducidos consultarOpenFoodFacts(String codigo, ListCrud<Categoria> listacategoria) {
        HttpURLConnection conn = null;
        try {
            URL url = URI.create("https://world.openfoodfacts.org/api/v2/product/" + codigo
                    + ".json?fields=product_name,product_name_es,quantity,brands,categories").toURL();
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("User-Agent", "SistemaDeTienda/1.0");
            conn.setConnectTimeout(2200);
            conn.setReadTimeout(2500);

            if (conn.getResponseCode() != 200) return null;

            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
            }
            String json = sb.toString();
            if (!json.contains("\"status\":1")) return null;

            String nomEs = extraerJsonCampo(json, "product_name_es");
            String nomGen = extraerJsonCampo(json, "product_name");
            String marca = extraerJsonCampo(json, "brands");
            String cantidad = extraerJsonCampo(json, "quantity");
            String categorias = extraerJsonCampo(json, "categories");

            String nombreFinal = !nomEs.isEmpty() ? nomEs : nomGen;
            if (nombreFinal.isEmpty()) return null;
            if (!marca.isEmpty() && !nombreFinal.toLowerCase().contains(marca.toLowerCase())) {
                nombreFinal = marca.split(",")[0].trim() + " " + nombreFinal;
            }
            if (!cantidad.isEmpty() && !nombreFinal.toLowerCase().contains(cantidad.toLowerCase())) {
                nombreFinal = nombreFinal + " " + cantidad;
            }
            if (nombreFinal.length() > 80) nombreFinal = nombreFinal.substring(0, 80).trim();

            String contenido = cantidad.isEmpty() ? "Pieza" : cantidad;
            if (contenido.length() > 30) contenido = contenido.substring(0, 30).trim();

            String cat = deducirCategoriaPorTexto(nombreFinal + " " + categorias, listacategoria);
            String slug = "PROD_" + codigo.replaceAll("[^A-Za-z0-9]", "");
            if (slug.length() > 24) slug = slug.substring(0, 24);

            return new DatosProductoDeducidos(codigo, slug, nombreFinal, contenido, cat, "12.00", "18.00", "5");
        } catch (Exception ignored) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private static String extraerJsonCampo(String json, String campo) {
        Matcher m = Pattern.compile("\"" + Pattern.quote(campo) + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").matcher(json);
        if (!m.find()) return "";
        return m.group(1)
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\/", "/")
                .trim();
    }

    private static String deducirCategoriaPorTexto(String texto, ListCrud<Categoria> listacategoria) {
        String low = texto.toLowerCase();
        String preferida = "Enlatados y Despensa";
        if (low.contains("agua") || low.contains("suero") || low.contains("water")) {
            preferida = "Aguas y Bebidas Hidratantes";
        } else if (low.contains("refresco") || low.contains("cola") || low.contains("soda") || low.contains("bebida")) {
            preferida = "Refrescos y Gaseosas";
        } else if (low.contains("jugo") || low.contains("néctar") || low.contains("nectar") || low.contains("té") || low.contains("energy")) {
            preferida = "Jugos, Néctares y Tés";
        } else if (low.contains("papa") || low.contains("botana") || low.contains("fritura") || low.contains("chips") || low.contains("doritos")) {
            preferida = "Botanas Saladas y Frituras";
        } else if (low.contains("galleta") || low.contains("cookie")) {
            preferida = "Galletas";
        } else if (low.contains("pan") || low.contains("pastel") || low.contains("dona")) {
            preferida = "Pan Dulce y Panadería Empacada";
        } else if (low.contains("leche") || low.contains("yogur") || low.contains("queso") || low.contains("lácteo")) {
            preferida = "Lácteos y Refrigerados";
        }

        if (listacategoria != null) {
            for (Categoria c : listacategoria.obtenerTodos()) {
                if (c.getNombre() != null && c.getNombre().equalsIgnoreCase(preferida)) {
                    return c.getNombre();
                }
            }
            if (listacategoria.cantidad() > 0) {
                return listacategoria.obtenerTodos().get(0).getNombre();
            }
        }
        return preferida;
    }
}
