package application.modelo;

import application.Librerias.ListCrud;
import application.Librerias.ServicioCuentasBD;
import application.Librerias.TunelEnLinea;
import application.modelo.PromocionSugerida;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class ServidorQR {
    private static HttpServer servidor;
    private static int puerto = 8080;
    private static String ipLocal = "localhost";
    private static volatile ListCrud<Producto> catalogoMemoria;
    private static volatile List<String[]> catalogoSnapshot = Collections.emptyList();
    private static volatile long versionCatalogo = System.currentTimeMillis();
    private static volatile String urlPublicaNube = "";
    private static volatile boolean nubeDisponible = false;
    private static volatile Consumer<String> onUrlPublicaListener = null;
    private static volatile CuentaTienda cuentaActiva = ServicioCuentasBD.cuentaPorDefecto();
    private static volatile boolean promocionesSincronizadas = false;

    private static volatile List<PromocionSugerida> promocionesIA = new ArrayList<>();

    public static synchronized void setCuentaActiva(CuentaTienda cuenta) {
        if (cuenta != null) {
            cuentaActiva = cuenta;
            versionCatalogo = System.currentTimeMillis();
        }
    }

    public static CuentaTienda getCuentaActiva() {
        return cuentaActiva;
    }

    public static synchronized void actualizarPromocionesIA(List<PromocionSugerida> nuevas) {
        promocionesSincronizadas = true;
        if (nuevas == null) {
            promocionesIA = Collections.emptyList();
        } else {
            promocionesIA = new ArrayList<>(nuevas);
        }
        sincronizarCatalogoMemoria();
    }

    public static List<PromocionSugerida> obtenerPromocionesVigentes() {
        List<PromocionSugerida> activas = new ArrayList<>();
        java.time.LocalDate hoy = java.time.LocalDate.now();
        if (promocionesIA != null) {
            for (PromocionSugerida p : promocionesIA) {
                if (p != null && !p.estaVencida(hoy)) {
                    activas.add(p);
                }
            }
        }
        return activas;
    }

    public static synchronized void vincularCatalogo(ListCrud<Producto> lista) {
        catalogoMemoria = lista;
        sincronizarCatalogoMemoria();
    }

    public static synchronized void sincronizarCatalogoMemoria() {
        ListCrud<Producto> ref = catalogoMemoria;
        if (ref == null || ref.cantidad() == 0) {
            catalogoSnapshot = Collections.emptyList();
            return;
        }
        List<String[]> previoSnapshot = catalogoSnapshot;
        List<String[]> nuevoSnapshot = new ArrayList<>();
        java.util.Map<String, String> stocksActuales = new java.util.HashMap<>();
        for (Producto p : ref.obtenerTodos()) {
            nuevoSnapshot.add(convertirProductoAFilaQR(p));
            stocksActuales.put(p.getCodigoQr(), p.getStockActual());
        }
        catalogoSnapshot = Collections.unmodifiableList(nuevoSnapshot);
        versionCatalogo = System.currentTimeMillis();

        if (!previoSnapshot.isEmpty() && TunelEnLinea.esModoRelayActivo()) {
            publicarCambiosRelaySiAplica(previoSnapshot, nuevoSnapshot, stocksActuales);
        }
    }

    private static java.util.Map<String, String> prevStocksRelay = new java.util.HashMap<>();
    private static String prevPromosFirmaRelay = "";

    private static void publicarCambiosRelaySiAplica(
            List<String[]> previo, List<String[]> nuevo, java.util.Map<String, String> stocks) {
        java.util.Map<String, String[]> mapaPrev = new java.util.HashMap<>();
        for (String[] f : previo) {
            mapaPrev.put(f[0], f);
        }

        StringBuilder pJson = new StringBuilder("[");
        int cambios = 0;
        for (String[] f : nuevo) {
            String[] old = mapaPrev.get(f[0]);
            String stk = stocks.getOrDefault(f[0], "0");
            String oldStk = prevStocksRelay.getOrDefault(f[0], stk);
            boolean dif = (old == null)
                    || !f[6].equals(old[6])
                    || !f[7].equals(old[7])
                    || !f[8].equals(old[8])
                    || !f[9].equals(old[9])
                    || !stk.equals(oldStk);
            if (dif) {
                if (cambios > 0) pJson.append(",");
                boolean disp = "DISPONIBLE".equalsIgnoreCase(f[7]) && !"0".equals(stk.trim());
                double pVal = 0.0;
                try { pVal = Double.parseDouble(f[6]); } catch (Exception ignored) {}
                String promoTipoJson = ("NINGUNA".equalsIgnoreCase(f[10]) || f[10].isEmpty())
                        ? "null"
                        : "\"" + escaparJson(f[10]) + "\"";
                pJson.append("{\"c\":\"").append(escaparJson(f[0])).append("\",")
                        .append("\"pr\":").append(String.format(Locale.US, "%.2f", pVal)).append(",")
                        .append("\"s\":").append(parseIntSeguro(stk)).append(",")
                        .append("\"d\":").append(disp).append(",")
                        .append("\"pm\":").append(promoTipoJson).append("}");
                cambios++;
            }
        }
        pJson.append("]");
        prevStocksRelay = new java.util.HashMap<>(stocks);

        List<PromocionSugerida> promosVig = obtenerPromocionesVigentes();
        StringBuilder prJson = new StringBuilder("[");
        for (int i = 0; i < promosVig.size(); i++) {
            PromocionSugerida pr = promosVig.get(i);
            if (i > 0) prJson.append(",");
            String badge = "badge-combo";
            if ("2X1".equalsIgnoreCase(pr.getTipo()) || "3X2".equalsIgnoreCase(pr.getTipo())) badge = "badge-2x1";
            else if ("DESCUENTO".equalsIgnoreCase(pr.getTipo()) || "PRECIO ESPECIAL".equalsIgnoreCase(pr.getTipo())) badge = "badge-desc";
            String[] codigos = pr.getCodigosArray();
            StringBuilder arrCod = new StringBuilder("[");
            for (int k = 0; k < codigos.length; k++) {
                arrCod.append("\"").append(escaparJson(codigos[k])).append("\"");
                if (k < codigos.length - 1) arrCod.append(",");
            }
            arrCod.append("]");
            prJson.append("{\"tipo\":\"").append(escaparJson(pr.getTipo())).append("\",")
                    .append("\"titulo\":\"").append(escaparJson(pr.getTitulo())).append("\",")
                    .append("\"detalle\":\"").append(escaparJson(pr.getDetalle())).append("\",")
                    .append("\"precioCombo\":\"").append(escaparJson(pr.getPrecioCombo())).append("\",")
                    .append("\"ahorro\":\"").append(escaparJson(pr.getJustificacion())).append("\",")
                    .append("\"justificacion\":\"").append(escaparJson(pr.getJustificacion())).append("\",")
                    .append("\"fechaInicio\":\"").append(escaparJson(pr.getFechaInicio())).append("\",")
                    .append("\"fechaFin\":\"").append(escaparJson(pr.getFechaFin())).append("\",")
                    .append("\"vigencia\":\"").append(escaparJson(pr.getVigenciaTexto())).append("\",")
                    .append("\"productosAfectados\":").append(arrCod).append(",")
                    .append("\"badgeClass\":\"").append(badge).append("\"}");
        }
        prJson.append("]");
        String firmaPromos = prJson.toString();
        boolean cambioPromos = !firmaPromos.equals(prevPromosFirmaRelay);
        prevPromosFirmaRelay = firmaPromos;

        if (cambios > 0 || cambioPromos) {
            StringBuilder delta = new StringBuilder("{");
            delta.append("\"v\":").append(versionCatalogo).append(",");
            delta.append("\"slug\":\"").append(escaparJson(obtenerSlugActivo())).append("\"");
            if (cambios > 0) delta.append(",\"p\":").append(pJson);
            if (cambioPromos) delta.append(",\"promos\":").append(firmaPromos);
            delta.append("}");
            TunelEnLinea.publicarDeltaRelayAsync(delta.toString());
        }
    }

    private static int parseIntSeguro(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception e) {
            return 0;
        }
    }

    public static synchronized void iniciar(int puertoEscucha) {
        if (servidor != null) {
            return;
        }
        puerto = puertoEscucha;
        try {
            ipLocal = detectarIpLocal();

            boolean iniciado = false;
            int intentos = 0;
            while (!iniciado && intentos < 5) {
                try {
                    servidor = HttpServer.create(new InetSocketAddress(puerto), 0);
                    iniciado = true;
                } catch (IOException e) {
                    System.err.println("⚠️ Puerto " + puerto + " ocupado, probando puerto " + (puerto + 1) + "...");
                    puerto++;
                    intentos++;
                }
            }

            if (!iniciado) {
                System.err.println("❌ No se pudo iniciar el servidor web QR en ningún puerto.");
                return;
            }

            servidor.createContext("/producto", new ProductoHandler());
            servidor.createContext("/api/live", new LiveApiHandler());
            servidor.createContext("/api/auth/", new AuthHandler());
            servidor.createContext("/productos.json", new ProductosJsonHandler());
            servidor.createContext("/", new WebPortalHandler());

            servidor.setExecutor(Executors.newCachedThreadPool(r -> {
                Thread t = new Thread(r);
                t.setDaemon(true);
                return t;
            }));

            servidor.start();
            System.out.println("Servidor Web QR Local iniciado en: " + obtenerUrlLocal());
            TunelEnLinea.iniciarAsync(puerto, ServidorQR::actualizarUrlPublicaNube);
        } catch (Exception e) {
            System.err.println("❌ Error en servidor QR: " + e.getMessage());
        }
    }

    private static String detectarIpLocal() {
        try {
            String candidataSecundaria = null;
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces != null && interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) {
                    continue;
                }
                String nombre = ni.getDisplayName().toLowerCase();
                boolean esVirtual = nombre.contains("virtual") || nombre.contains("vmware")
                        || nombre.contains("vbox") || nombre.contains("hyper-v")
                        || nombre.contains("wsl") || nombre.contains("docker");

                Enumeration<InetAddress> direcciones = ni.getInetAddresses();
                while (direcciones.hasMoreElements()) {
                    InetAddress addr = direcciones.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress() && addr.isSiteLocalAddress()) {
                        String ip = addr.getHostAddress();
                        if (!esVirtual && (ip.startsWith("192.168.") || ip.startsWith("10."))) {
                            return ip;
                        }
                        if (candidataSecundaria == null && !esVirtual) {
                            candidataSecundaria = ip;
                        }
                    }
                }
            }
            if (candidataSecundaria != null) {
                return candidataSecundaria;
            }
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            return "localhost";
        }
    }

    public static synchronized void detener() {
        TunelEnLinea.detener();
        nubeDisponible = false;
        urlPublicaNube = "";
        if (servidor != null) {
            servidor.stop(0);
            servidor = null;
            System.out.println("Servidor Web QR detenido.");
        }
    }

    public static void actualizarUrlPublicaNube(String nuevaUrl) {
        if (nuevaUrl == null || !nuevaUrl.startsWith("http")) return;
        urlPublicaNube = nuevaUrl.replaceAll("/+$", "");
        nubeDisponible = true;
        Consumer<String> cb = onUrlPublicaListener;
        if (cb != null) {
            cb.accept(urlPublicaNube);
        }
    }

    public static void setOnUrlPublicaActualizada(Consumer<String> listener) {
        onUrlPublicaListener = listener;
        String actual = urlPublicaNube;
        if (listener != null && actual != null && !actual.isEmpty()) {
            listener.accept(actual);
        }
    }

    public static String getIpLocal() {
        return ipLocal;
    }

    public static int getPuerto() {
        return puerto;
    }

    public static void marcarNubeDisponible(boolean disponible) {
        nubeDisponible = disponible;
    }

    public static boolean isNubeDisponible() {
        return nubeDisponible && urlPublicaNube != null && !urlPublicaNube.isEmpty();
    }

    /**
     * Espera hasta {@code timeoutMs} milisegundos a que el túnel HTTPS en línea
     * esté listo y devuelve su URL pública, o cadena vacía si aún no conecta.
     */
    public static String esperarUrlEnLinea(long timeoutMs) {
        String actual = urlPublicaNube;
        if (nubeDisponible && actual != null && !actual.isEmpty()) {
            return actual;
        }
        String obtenida = TunelEnLinea.esperarUrl(timeoutMs);
        if (obtenida != null && !obtenida.isEmpty()) {
            actualizarUrlPublicaNube(obtenida);
            return urlPublicaNube;
        }
        return "";
    }

    /**
     * Devuelve la URL base en línea (túnel HTTPS Cloudflare) cuando está activo
     * para funcionar desde cualquier red o datos móviles en tiempo real; si aún no
     * hay conexión en línea, usa temporalmente la URL local como respaldo.
     */
    public static String obtenerUrlBase() {
        if (nubeDisponible && urlPublicaNube != null && !urlPublicaNube.isEmpty()) {
            return urlPublicaNube;
        }
        return obtenerUrlLocal();
    }

    public static String esperarYobtenerUrlBase(long timeoutMs) {
        String enLinea = esperarUrlEnLinea(timeoutMs);
        return (enLinea != null && !enLinea.isEmpty()) ? enLinea : obtenerUrlBase();
    }

    public static String obtenerSlugActivo() {
        CuentaTienda c = cuentaActiva;
        return (c != null && c.getSlugTienda() != null && !c.getSlugTienda().isEmpty())
                ? c.getSlugTienda() : "tiendita";
    }

    public static String obtenerUrlTiendaActiva() {
        String slug = URLEncoder.encode(obtenerSlugActivo(), StandardCharsets.UTF_8);
        return obtenerUrlBase() + "/?tienda=" + slug;
    }

    public static String esperarYobtenerUrlTiendaActiva(long timeoutMs) {
        String slug = URLEncoder.encode(obtenerSlugActivo(), StandardCharsets.UTF_8);
        return esperarYobtenerUrlBase(timeoutMs) + "/?tienda=" + slug;
    }

    public static String obtenerUrlLocal() {
        String host = (ipLocal != null && !ipLocal.trim().isEmpty()) ? ipLocal.trim() : "localhost";
        return "http://" + host + ":" + puerto;
    }

    public static String obtenerUrlLocalhost() {
        return "http://localhost:" + puerto;
    }

    public static String obtenerUrlProducto(String codigoQr) {
        String cod = (codigoQr == null) ? "" : URLEncoder.encode(codigoQr.trim(), StandardCharsets.UTF_8);
        String slug = URLEncoder.encode(obtenerSlugActivo(), StandardCharsets.UTF_8);
        return obtenerUrlBase() + "/?tienda=" + slug + "&codigo=" + cod;
    }

    public static String obtenerUrlPortalLocalProducto(String codigoQr) {
        String cod = (codigoQr == null) ? "" : URLEncoder.encode(codigoQr.trim(), StandardCharsets.UTF_8);
        String slug = URLEncoder.encode(obtenerSlugActivo(), StandardCharsets.UTF_8);
        return obtenerUrlLocalhost() + "/?tienda=" + slug + "&codigo=" + cod;
    }

    private static String[] promocionPorCodigo(String codigoQr) {
        if (codigoQr == null || codigoQr.trim().isEmpty()) {
            return new String[]{"Sin promociones vigentes", "Precio regular", "NINGUNA"};
        }
        for (PromocionSugerida p : obtenerPromocionesVigentes()) {
            for (String afectado : p.getCodigosArray()) {
                if (codigoQr.equalsIgnoreCase(afectado.trim())) {
                    return new String[]{p.getTitulo(), p.getDetalle(), p.getTipo()};
                }
            }
        }
        return new String[]{"Sin promociones vigentes", "Precio regular", "NINGUNA"};
    }

    private static String[] convertirProductoAFilaQR(Producto p) {
        int stock = 0;
        try {
            stock = Integer.parseInt(p.getStockActual().trim());
        } catch (Exception ignored) {}
        String disponibilidad = (stock > 0 && !"0".equals(p.getEstado())) ? "DISPONIBLE" : "TEMPORALMENTE AGOTADO";
        String[] promo = promocionPorCodigo(p.getCodigoQr());

        return new String[]{
                nuloAVacio(p.getCodigoQr()),
                nuloAVacio(p.getCodigoBarras()),
                nuloAVacio(p.getNombre()),
                nuloAVacio(p.getCategoria()),
                nuloAVacio(p.getContenidoNeto()),
                nuloAVacio(p.getDescripcion()),
                nuloAVacio(p.getPrecioVenta()),
                disponibilidad,
                promo[0],
                promo[1],
                promo[2]
        };
    }

    public static List<String[]> obtenerCatalogoCompleto() {
        List<String[]> lista = new ArrayList<>();

        // 1. Intentar consultar BD si está activa (cierre garantizado con try-with-resources)
        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            if (conexion.getConexion() != null) {
                BaseDatos bd = new BaseDatos(conexion.getConexion());
                lista = bd.consultar("VistaConsultaClienteQR", "*", "");
            }
        }

        // 2. Si no hay BD activa, usar la instantánea thread-safe sincronizada con el POS
        if (lista == null || lista.isEmpty()) {
            List<String[]> snap = catalogoSnapshot;
            if (!snap.isEmpty()) {
                return new ArrayList<>(snap);
            }
        }

        return (lista != null) ? lista : new ArrayList<>();
    }

    public static String[] buscarProductoPorCodigo(String codigo) {
        if (codigo == null || codigo.trim().isEmpty()) return null;
        String raw = codigo.trim();
        String limpio = raw;
        if (raw.contains("codigo=")) {
            int idx = raw.indexOf("codigo=");
            limpio = raw.substring(idx + 7);
            int amp = limpio.indexOf('&');
            if (amp != -1) limpio = limpio.substring(0, amp);
            try {
                limpio = URLDecoder.decode(limpio, StandardCharsets.UTF_8).trim();
            } catch (Exception ignored) {}
        }

        // 1. Priorizar instantánea viva en memoria (refleja precios/promos/tienda activa al instante)
        for (String[] p : catalogoSnapshot) {
            if (limpio.equalsIgnoreCase(p[0]) || limpio.equalsIgnoreCase(p[1])
                    || raw.equalsIgnoreCase(p[0]) || raw.equalsIgnoreCase(p[1])
                    || (p[0] != null && !p[0].isEmpty() && raw.contains(p[0]))) {
                return p;
            }
        }

        // 2. Respaldo en consulta parametrizada segura a BD si no hubo snapshot en memoria
        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            if (conexion.getConexion() != null) {
                BaseDatos bd = new BaseDatos(conexion.getConexion());
                ArrayList<String[]> datos = bd.consultar(
                        "VistaConsultaClienteQR",
                        "*",
                        "codigo_qr = ? OR codigo_barras = ? OR codigo_qr = ? OR codigo_barras = ?",
                        limpio, limpio, raw, raw
                );
                if (datos != null && !datos.isEmpty()) {
                    return datos.get(0);
                }
            }
        }
        return null;
    }

    public static String obtenerNombreImagen(String codigoQr) {
        if (codigoQr == null) return "pepsi_1l.jpg";
        String q = codigoQr.trim().toUpperCase();

        // Coincidencia exacta por identificador QR
        if ("PROD_PEPSI1L".equals(q)) return "pepsi_1l.jpg";
        if ("PROD_PEPSI600".equals(q)) return "pepsi_600ml.jpg";
        if ("PROD_PEPSI15L".equals(q)) return "pepsi_15l.jpg";
        if ("PROD_PEPSI25L".equals(q)) return "pepsi_25l.jpg";
        if ("PROD_PEPSI3L".equals(q)) return "pepsi_3l.jpg";
        if ("PROD_PEPSI_BLACK".equals(q)) return "pepsi_black.jpg";
        if ("PROD_COCA600".equals(q)) return "coca_600ml.jpg";
        if ("PROD_COCA15L".equals(q)) return "coca_15l.jpg";
        if ("PROD_COCA25L".equals(q)) return "coca_25l.jpg";
        if ("PROD_SPRITE600".equals(q)) return "sprite_600ml.jpg";
        if ("PROD_FANTA600".equals(q)) return "fanta_600ml.jpg";
        if ("PROD_MANZANITA600".equals(q)) return "manzanita_600ml.jpg";
        if ("PROD_MIRINDA600".equals(q)) return "mirinda_600ml.jpg";
        if ("PROD_AGUA_EPURA".equals(q)) return "agua_epura.jpg";
        if ("PROD_BONAFONT".equals(q)) return "agua_bonafont.jpg";
        if ("PROD_SABRITAS_SAL".equals(q)) return "sabritas_sal.jpg";
        if ("PROD_SABRITAS_LIMON".equals(q)) return "sabritas_limon.jpg";
        if ("PROD_DORITOS_NACHO".equals(q)) return "doritos_nacho.jpg";
        if ("PROD_DORITOS_DINAMITA".equals(q)) return "doritos_dinamita.jpg";
        if ("PROD_RUFFLES_QUESO".equals(q)) return "ruffles_queso.jpg";
        if ("PROD_CHEETOS_TORCIDITOS".equals(q)) return "cheetos_torciditos.jpg";
        if ("PROD_CHEETOS_FLAMIN".equals(q)) return "cheetos_flamin.jpg";
        if ("PROD_FRITOS_LIMON".equals(q)) return "fritos_limon.jpg";
        if ("PROD_TOSTITOS_VERDE".equals(q)) return "tostitos_verde.jpg";
        if ("PROD_CACAHUATES_KARATE".equals(q)) return "cacahuates_karate.jpg";
        if ("PROD_CHOKIS".equals(q)) return "chokis.jpg";
        if ("PROD_EMPERADOR_CHOC".equals(q)) return "emperador_choc.jpg";
        if ("PROD_MARIAS_GAMESA".equals(q)) return "marias_gamesa.jpg";
        if ("PROD_OREO".equals(q)) return "oreo.jpg";
        if ("PROD_PRINCIPE".equals(q)) return "principe_marinela.jpg";
        if ("PROD_GANSITO".equals(q)) return "gansito.jpg";
        if ("PROD_PINGUINOS".equals(q)) return "pinguinos.jpg";
        if ("PROD_DONAS_BIMBO".equals(q)) return "donas_bimbo.jpg";
        if ("PROD_LECHE_LALA_ENT".equals(q)) return "leche_lala_entera.jpg";
        if ("PROD_LECHE_LALA_DES".equals(q)) return "leche_lala_deslac.jpg";
        if ("PROD_LECHE_NUTRI".equals(q)) return "leche_nutri.jpg";
        if ("PROD_DANONE_FRESA".equals(q)) return "danone_fresa.jpg";
        if ("PROD_QUESO_PANELA".equals(q)) return "queso_panela.jpg";
        if ("PROD_ATUN_DOLORES".equals(q)) return "atun_dolores_agua.jpg";
        if ("PROD_ATUN_DOL_ACEITE".equals(q)) return "atun_dolores_aceite.jpg";
        if ("PROD_FRIJOLES_COSTENA".equals(q)) return "frijoles_costena.jpg";
        if ("PROD_MAYONESA_MCCORMICK".equals(q)) return "mayonesa_mccormick.jpg";
        if ("PROD_MARUCHAN_POLLO".equals(q)) return "maruchan_pollo.jpg";
        if ("PROD_MARUCHAN_CAMARON".equals(q)) return "maruchan_camaron.jpg";
        if ("PROD_CAFE_NESCAFE".equals(q)) return "cafe_nescafe.jpg";
        if ("PROD_ACEITE_NUTRIOLI".equals(q)) return "aceite_nutrioli.jpg";
        if ("PROD_JABON_ROSA".equals(q)) return "jabon_rosa_venus.jpg";
        if ("PROD_JABON_ZOTE".equals(q)) return "jabon_zote.jpg";
        if ("PROD_CLORALEX".equals(q)) return "cloralex.jpg";
        if ("PROD_COLGATE".equals(q)) return "colgate_triple.jpg";

        // Coincidencias por palabra clave y presentación de la vida real
        if (q.contains("PEPSI")) {
            if (q.contains("1L") || q.contains("1_L") || q.contains("1LITRO")) return "pepsi_1l.jpg";
            if (q.contains("15") || q.contains("1_5")) return "pepsi_15l.jpg";
            if (q.contains("25") || q.contains("2_5")) return "pepsi_25l.jpg";
            if (q.contains("3L") || q.contains("3_")) return "pepsi_3l.jpg";
            if (q.contains("BLACK")) return "pepsi_black.jpg";
            if (q.contains("600")) return "pepsi_600ml.jpg";
            return "pepsi_1l.jpg";
        }
        if (q.contains("COCA")) {
            if (q.contains("15") || q.contains("1_5")) return "coca_15l.jpg";
            if (q.contains("25") || q.contains("2_5")) return "coca_25l.jpg";
            return "coca_600ml.jpg";
        }
        if (q.contains("SPRITE")) return "sprite_600ml.jpg";
        if (q.contains("FANTA")) return "fanta_600ml.jpg";
        if (q.contains("MANZANITA")) return "manzanita_600ml.jpg";
        if (q.contains("MIRINDA")) return "mirinda_600ml.jpg";
        if (q.contains("EPURA")) return "agua_epura.jpg";
        if (q.contains("BONAFONT")) return "agua_bonafont.jpg";
        if (q.contains("SABRITAS")) return q.contains("LIMON") ? "sabritas_limon.jpg" : "sabritas_sal.jpg";
        if (q.contains("DORITOS")) return q.contains("DINAMITA") ? "doritos_dinamita.jpg" : "doritos_nacho.jpg";
        if (q.contains("RUFFLES")) return "ruffles_queso.jpg";
        if (q.contains("CHEETOS")) return q.contains("FLAMIN") ? "cheetos_flamin.jpg" : "cheetos_torciditos.jpg";
        if (q.contains("FRITOS")) return "fritos_limon.jpg";
        if (q.contains("TOSTITOS")) return "tostitos_verde.jpg";
        if (q.contains("KARATE") || q.contains("CACAHUATE")) return "cacahuates_karate.jpg";
        if (q.contains("CHOKIS")) return "chokis.jpg";
        if (q.contains("EMPERADOR")) return "emperador_choc.jpg";
        if (q.contains("MARIAS")) return "marias_gamesa.jpg";
        if (q.contains("OREO")) return "oreo.jpg";
        if (q.contains("PRINCIPE")) return "principe_marinela.jpg";
        if (q.contains("GANSITO")) return "gansito.jpg";
        if (q.contains("PINGUINO")) return "pinguinos.jpg";
        if (q.contains("DONAS")) return "donas_bimbo.jpg";
        if (q.contains("LALA")) return q.contains("DES") ? "leche_lala_deslac.jpg" : "leche_lala_entera.jpg";
        if (q.contains("NUTRI")) return "leche_nutri.jpg";
        if (q.contains("DANONE")) return "danone_fresa.jpg";
        if (q.contains("QUESO") || q.contains("PANELA")) return "queso_panela.jpg";
        if (q.contains("ATUN") || q.contains("DOLORES")) return q.contains("ACEITE") ? "atun_dolores_aceite.jpg" : "atun_dolores_agua.jpg";
        if (q.contains("FRIJOL") || q.contains("COSTENA")) return "frijoles_costena.jpg";
        if (q.contains("MAYONESA")) return "mayonesa_mccormick.jpg";
        if (q.contains("MARUCHAN")) return q.contains("CAMARON") ? "maruchan_camaron.jpg" : "maruchan_pollo.jpg";
        if (q.contains("NESCAFE") || q.contains("CAFE")) return "cafe_nescafe.jpg";
        if (q.contains("NUTRIOLI") || q.contains("ACEITE")) return "aceite_nutrioli.jpg";
        if (q.contains("ROSA") || q.contains("VENUS")) return "jabon_rosa_venus.jpg";
        if (q.contains("ZOTE")) return "jabon_zote.jpg";
        if (q.contains("CLORALEX")) return "cloralex.jpg";
        if (q.contains("COLGATE")) return "colgate_triple.jpg";
        return "pepsi_1l.jpg";
    }

    private static String nuloAVacio(String s) {
        return (s == null) ? "" : s;
    }

    public static String escaparHtml(String texto) {
        if (texto == null) return "";
        return texto
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }


    static class LiveApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
            exchange.getResponseHeaders().set("Cache-Control", "no-cache, no-store, must-revalidate");

            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            String query = exchange.getRequestURI().getRawQuery();
            String codigo = null;
            if (query != null) {
                for (String par : query.split("&")) {
                    if (par.startsWith("codigo=")) {
                        codigo = URLDecoder.decode(par.substring(7), StandardCharsets.UTF_8).trim();
                        break;
                    }
                }
            }

            StringBuilder json = new StringBuilder();
            if (codigo != null && !codigo.isEmpty()) {
                String[] prod = buscarProductoPorCodigo(codigo);
                if (prod != null) {
                    int stock = 0;
                    try { stock = Integer.parseInt(prod[7].equals("DISPONIBLE") ? "10" : "0"); } catch (Exception ignored) {}
                    // Buscar stock exacto en catalogoMemoria si está vinculado
                    if (catalogoMemoria != null) {
                        for (Producto p : catalogoMemoria.obtenerTodos()) {
                            if (codigo.equalsIgnoreCase(p.getCodigoQr()) || codigo.equalsIgnoreCase(p.getCodigoBarras())) {
                                try { stock = Integer.parseInt(p.getStockActual()); } catch (Exception ignored) {}
                                break;
                            }
                        }
                    }
                    boolean disp = "DISPONIBLE".equalsIgnoreCase(prod[7]) && stock > 0;
                    json.append("{")
                        .append("\"version\":").append(versionCatalogo).append(",")
                        .append("\"encontrado\":true,")
                        .append("\"codigo\":\"").append(escaparJson(prod[0])).append("\",")
                        .append("\"nombre\":\"").append(escaparJson(prod[2])).append("\",")
                        .append("\"precio\":\"").append(escaparJson(prod[6])).append("\",")
                        .append("\"stock\":").append(stock).append(",")
                        .append("\"disponible\":").append(disp).append(",")
                        .append("\"promo\":\"").append(escaparJson(prod[8])).append("\",")
                        .append("\"promoDetalle\":\"").append(escaparJson(prod[9])).append("\",")
                        .append("\"promoTipo\":\"").append(escaparJson(prod[10])).append("\"")
                        .append("}");
                } else {
                    json.append("{\"version\":").append(versionCatalogo).append(",\"encontrado\":false}");
                }
            } else {
                json.append("{\"version\":").append(versionCatalogo).append(",\"total\":")
                    .append(catalogoSnapshot.size()).append(",\"promos\":")
                    .append(promocionesIA.size()).append("}");
            }

            byte[] resp = json.toString().getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, resp.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(resp);
            }
        }
    }

    static class ProductoHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String query = exchange.getRequestURI().getRawQuery();
            String codigo = "";
            String tiendaNombre = "Tiendita de la Esquina";
            String tiendaSlug = "tiendita";
            if (query != null) {
                for (String par : query.split("&")) {
                    if (par.startsWith("codigo=")) {
                        codigo = URLDecoder.decode(par.substring(7), StandardCharsets.UTF_8);
                    } else if (par.startsWith("tienda=")) {
                        tiendaSlug = URLDecoder.decode(par.substring(7), StandardCharsets.UTF_8).trim();
                        tiendaNombre = "Tienda " + tiendaSlug.replace("-", " ").replace("_", " ");
                        if (!tiendaNombre.isEmpty()) {
                            String[] words = tiendaNombre.split(" ");
                            StringBuilder sb = new StringBuilder();
                            for (String w : words) {
                                if (!w.isEmpty()) {
                                    sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1).toLowerCase()).append(" ");
                                }
                            }
                            tiendaNombre = sb.toString().trim();
                        }
                    }
                }
            }

            String[] prod = buscarProductoPorCodigo(codigo);

            StringBuilder html = new StringBuilder();
            html.append("<!DOCTYPE html><html lang='es'><head><meta charset='UTF-8'>");
            html.append("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
            html.append("<title>Ficha de Producto - Tiendita de la Esquina</title>");
            html.append("<style>");
            html.append("* { box-sizing: border-box; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; margin: 0; padding: 0; }");
            html.append("body { background: #eef2f7; color: #0f172a; padding: 18px 14px; display: flex; justify-content: center; min-height: 100vh; }");
            html.append(".card { background: #ffffff; max-width: 440px; width: 100%; border-radius: 20px; overflow: hidden; box-shadow: 0 14px 34px rgba(15,23,42,0.10); border: 1px solid #e2e8f0; align-self: flex-start; }");
            html.append(".store-header { background: linear-gradient(135deg, #0b1120 0%, #0f172a 65%, #111c33 100%); color: white; text-align: center; padding: 20px 20px 18px; border-bottom: 3px solid #10b981; }");
            html.append(".store-header h2 { font-size: 20px; font-weight: 800; letter-spacing: -0.2px; }");
            html.append(".store-header p { font-size: 12.5px; color: #a7f3d0; margin-top: 3px; }");
            html.append(".card-body { padding: 22px; }");
            html.append(".badges { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 10px; }");
            html.append(".badge { display: inline-flex; align-items: center; padding: 4px 11px; border-radius: 999px; font-size: 12px; font-weight: 700; }");
            html.append(".badge-cat { background: #eff6ff; color: #1d4ed8; border: 1px solid #bfdbfe; }");
            html.append(".badge-disp { background: #dcfce7; color: #166534; border: 1px solid #86efac; }");
            html.append(".badge-agot { background: #fee2e2; color: #b91c1c; border: 1px solid #fca5a5; }");
            html.append(".prod-title { font-size: 24px; font-weight: 800; color: #0f172a; line-height: 1.2; margin: 4px 0 6px; }");
            html.append(".prod-desc { font-size: 14px; color: #475569; line-height: 1.45; margin-bottom: 18px; }");
            html.append(".price-box { background: linear-gradient(180deg, #f0fdf4, #dcfce7); border-radius: 14px; padding: 18px; text-align: center; margin: 16px 0; border: 1.5px solid #86efac; }");
            html.append(".price-label { font-size: 11px; text-transform: uppercase; letter-spacing: 1px; color: #166534; font-weight: 800; }");
            html.append(".price-val { font-size: 40px; font-weight: 900; color: #15803d; margin-top: 2px; line-height: 1.1; }");
            html.append(".price-cur { font-size: 15px; font-weight: 700; color: #166534; }");
            html.append(".promo-box { background: linear-gradient(135deg, #fff7ed, #ffedd5); border: 1.5px solid #f97316; border-radius: 14px; padding: 16px; margin-top: 16px; }");
            html.append(".promo-badge { background: #ea580c; color: white; font-size: 11px; font-weight: 800; padding: 4px 10px; border-radius: 999px; text-transform: uppercase; display: inline-block; letter-spacing: 0.4px; }");
            html.append(".promo-title { font-size: 17px; font-weight: 800; color: #9a3412; margin-top: 8px; }");
            html.append(".promo-desc { font-size: 13.5px; color: #7c2d12; margin-top: 4px; line-height: 1.45; }");
            html.append(".btn-volver { display: block; text-align: center; margin-top: 22px; background: #0f172a; color: white; padding: 13px; border-radius: 12px; text-decoration: none; font-weight: 700; font-size: 15px; transition: background 0.15s; }");
            html.append(".btn-volver:hover { background: #1e293b; }");
            html.append("</style></head><body>");

            html.append("<div class='card'>");
            html.append("<div class='store-header'>");
            html.append("<h2>" + escaparHtml(tiendaNombre) + "</h2>");
            html.append("<p>Verificador Oficial de Precios y Ofertas</p>");
            html.append("</div><div class='card-body'>");

            if (prod != null) {
                String nombre = escaparHtml(prod[2]);
                String categoria = escaparHtml(prod[3]);
                String contenido = (prod[4] != null && !prod[4].isEmpty()) ? " • " + escaparHtml(prod[4]) : "";
                String desc = escaparHtml(prod[5]);
                String precio = escaparHtml(prod[6]);
                String disp = nuloAVacio(prod[7]);
                String promoTitulo = escaparHtml(prod[8]);
                String promoDetalle = escaparHtml(prod[9]);
                String promoTipo = escaparHtml(prod[10]);

                String imgUrl = "/img/" + obtenerNombreImagen(prod[0]);
                html.append("<div style='text-align:center; background: #f8fafc; border-radius: 16px; padding: 14px; margin-bottom: 16px; border: 1px solid #e2e8f0;'>");
                html.append("<img src='").append(imgUrl).append("' alt='").append(nombre).append("' style='max-height: 170px; max-width: 100%; object-fit: contain;'>");
                html.append("</div>");

                html.append("<div class='badges'><span class='badge badge-cat'>").append(categoria).append("</span>");
                if ("DISPONIBLE".equalsIgnoreCase(disp)) {
                    html.append("<span id='dispBadge' class='badge badge-disp'>● Disponible en tienda</span>");
                } else {
                    html.append("<span id='dispBadge' class='badge badge-agot'>● Temporalmente agotado</span>");
                }
                html.append("</div>");

                html.append("<h1 class='prod-title'>").append(nombre).append("</h1>");
                html.append("<p class='prod-desc'>").append(desc).append(contenido).append("</p>");

                html.append("<div class='price-box'>");
                html.append("<div class='price-label'>Precio Vigente (En Vivo ⚡)</div>");
                html.append("<div id='priceVal' class='price-val'>$").append(precio).append(" <span class='price-cur'>MXN</span></div>");
                html.append("</div>");

                boolean tienePromo = !"NINGUNA".equalsIgnoreCase(prod[10]) && !"Sin promociones vigentes".equalsIgnoreCase(prod[8]);
                html.append("<div id='promoBoxLive' class='promo-box' style='").append(tienePromo ? "" : "display:none;").append("'>");
                html.append("<span id='promoBadgeLive' class='promo-badge'>OFERTA • ").append(promoTipo).append("</span>");
                html.append("<div id='promoTitleLive' class='promo-title'>").append(promoTitulo).append("</div>");
                html.append("<div id='promoDescLive' class='promo-desc'>").append(promoDetalle).append("</div>");
                html.append("</div>");
            } else {
                html.append("<div style='text-align:center; padding: 20px 0;'>");
                html.append("<h3 style='color: #dc2626; font-size: 19px;'>Producto no encontrado</h3>");
                html.append("<p style='color: #475569; margin-top: 8px;'>El código escaneado (<b>")
                    .append(escaparHtml(codigo))
                    .append("</b>) no está dado de alta en la tienda.</p>");
                html.append("</div>");
            }

            html.append("<a href='/?tienda=" + URLEncoder.encode(tiendaSlug, StandardCharsets.UTF_8) + "' class='btn-volver'>← Ver Catálogo y Promociones</a>");

            // Script de actualizacion en tiempo real en la pantalla del telefono
            if (prod != null) {
                html.append("<script>")
                    .append("const codProd = '").append(escaparHtml(prod[0])).append("';\n")
                    .append("let curPrice = '").append(escaparHtml(prod[6])).append("';\n")
                    .append("setInterval(async () => {\n")
                    .append("  try {\n")
                    .append("    const r = await fetch('/api/live?codigo=' + encodeURIComponent(codProd) + '&t=' + Date.now());\n")
                    .append("    if (r.ok) {\n")
                    .append("      const d = await r.json();\n")
                    .append("      if (d && d.precio && d.precio !== curPrice) {\n")
                    .append("        curPrice = d.precio;\n")
                    .append("        const pEl = document.getElementById('priceVal');\n")
                    .append("        if (pEl) {\n")
                    .append("          pEl.innerHTML = '$' + d.precio + ' <span class=\\'price-cur\\'>MXN</span>';\n")
                    .append("          pEl.style.transition = 'all 0.35s cubic-bezier(0.34, 1.56, 0.64, 1)';\n")
                    .append("          pEl.style.transform = 'scale(1.22)';\n")
                    .append("          pEl.style.color = '#16a34a';\n")
                    .append("          setTimeout(() => { pEl.style.transform = 'scale(1)'; pEl.style.color = '#15803d'; }, 650);\n")
                    .append("        }\n")
                    .append("      }\n")
                    .append("      const pb = document.getElementById('promoBoxLive');\n")
                    .append("      if (pb && d && d.promoTipo !== undefined) {\n")
                    .append("        if (d.promoTipo && d.promoTipo !== 'NINGUNA' && d.promo !== 'Sin promociones vigentes') {\n")
                    .append("          pb.style.display = 'block';\n")
                    .append("          document.getElementById('promoBadgeLive').textContent = 'OFERTA • ' + d.promoTipo;\n")
                    .append("          document.getElementById('promoTitleLive').textContent = d.promo || '';\n")
                    .append("          document.getElementById('promoDescLive').textContent = d.promoDetalle || '';\n")
                    .append("        } else {\n")
                    .append("          pb.style.display = 'none';\n")
                    .append("        }\n")
                    .append("      }\n")
                    .append("      if (d && d.disponible !== undefined) {\n")
                    .append("        const bEl = document.getElementById('dispBadge');\n")
                    .append("        if (bEl) {\n")
                    .append("          if (d.disponible) {\n")
                    .append("            bEl.className = 'badge badge-disp';\n")
                    .append("            bEl.textContent = '● Disponible (' + (d.stock !== undefined ? d.stock : '') + ' en tienda)';\n")
                    .append("          } else {\n")
                    .append("            bEl.className = 'badge badge-agot';\n")
                    .append("            bEl.textContent = '● Temporalmente agotado';\n")
                    .append("          }\n")
                    .append("        }\n")
                    .append("      }\n")
                    .append("    }\n")
                    .append("  } catch(e) {}\n")
                    .append("}, 500);\n")
                    .append("</script>");
            }
            html.append("</div></div></body></html>");

            byte[] respuesta = html.toString().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, respuesta.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(respuesta);
            }
        }
    }

    public static File resolverDirectorioWebPublico() {
        return resolverDirectorioWeb();
    }

    private static File resolverDirectorioWeb() {
        File[] candidatos = new File[] {
                new File("web"),
                new File(System.getProperty("user.dir"), "web"),
                new File(System.getProperty("user.dir"), "../web"),
                new File("C:\\Users\\Usuario\\.gemini\\antigravity\\scratch\\TienditaPOS\\web")
        };
        for (File f : candidatos) {
            if (f.exists() && f.isDirectory() && new File(f, "index.html").exists()) {
                return f;
            }
        }
        return null;
    }

    private static String escaparJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "")
                .replace("\n", " ");
    }

    private static volatile long versionJsonCache = -1L;
    private static volatile String jsonCatalogoCache = null;

    public static String generarJsonCatalogoVivo() {
        ListCrud<Producto> ref = catalogoMemoria;
        if (ref == null || ref.cantidad() == 0) {
            File webDir = resolverDirectorioWeb();
            if (webDir != null) {
                File jsonFile = new File(webDir, "productos.json");
                if (jsonFile.exists()) {
                    try {
                        return Files.readString(jsonFile.toPath(), StandardCharsets.UTF_8);
                    } catch (IOException ignored) {}
                }
            }
            return "{\"tiendas\":{\"tiendita\":{\"nombre\":\"Tiendita de la Esquina\",\"productos\":[],\"promociones\":[]}}}";
        }

        long verActual = versionCatalogo;
        String cacheActual = jsonCatalogoCache;
        if (cacheActual != null && versionJsonCache == verActual) {
            return cacheActual;
        }

        List<CuentaTienda> cuentas = ServicioCuentasBD.listarCuentasActivas();
        CuentaTienda activa = getCuentaActiva();
        boolean activaEnLista = false;
        for (CuentaTienda c : cuentas) {
            if (c.getIdCuenta() == activa.getIdCuenta() || c.getSlugTienda().equalsIgnoreCase(activa.getSlugTienda())) {
                activaEnLista = true;
                break;
            }
        }
        if (!activaEnLista) {
            cuentas.add(activa);
        }

        StringBuilder sb = new StringBuilder();
        sb.append("{\n  \"version\": ").append(versionCatalogo).append(",\n  \"cuentas\": [\n");
        for (int idx = 0; idx < cuentas.size(); idx++) {
            CuentaTienda c = cuentas.get(idx);
            sb.append("    {\n")
              .append("      \"id\": ").append(c.getIdCuenta()).append(",\n")
              .append("      \"nombreTienda\": \"").append(escaparJson(c.getNombreTienda())).append("\",\n")
              .append("      \"slug\": \"").append(escaparJson(c.getSlugTienda())).append("\",\n")
              .append("      \"slogan\": \"").append(escaparJson(c.getSlogan())).append("\",\n")
              .append("      \"rol\": \"").append(escaparJson(c.getRol())).append("\"\n")
              .append("    }").append(idx < cuentas.size() - 1 ? "," : "").append("\n");
        }
        sb.append("  ],\n  \"tiendas\": {\n");

        for (int idx = 0; idx < cuentas.size(); idx++) {
            CuentaTienda cta = cuentas.get(idx);
            boolean esActiva = (cta.getIdCuenta() == activa.getIdCuenta())
                    || cta.getSlugTienda().equalsIgnoreCase(activa.getSlugTienda());
            List<Producto> prodsTienda = esActiva
                    ? ref.obtenerTodos()
                    : ServicioCuentasBD.consultarProductosDeCuentaSnapshot(cta.getIdCuenta());
            List<PromocionSugerida> promosTienda = esActiva
                    ? obtenerPromocionesVigentes()
                    : ServicioCuentasBD.cargarPromocionesPorCuenta(cta.getIdCuenta());

            escribirTiendaJson(sb, cta, prodsTienda, promosTienda);
            sb.append(idx < cuentas.size() - 1 ? ",\n" : "\n");
        }
        sb.append("  }\n}\n");
        String res = sb.toString();
        jsonCatalogoCache = res;
        versionJsonCache = verActual;
        return res;
    }

    private static void escribirTiendaJson(StringBuilder sb, CuentaTienda cta, List<Producto> prods, List<PromocionSugerida> promos) {
        String slug = (cta.getSlugTienda() != null && !cta.getSlugTienda().isEmpty()) ? cta.getSlugTienda() : "tiendita";
        String nomTienda = (cta.getNombreTienda() != null && !cta.getNombreTienda().isEmpty()) ? cta.getNombreTienda() : "Tiendita de la Esquina";
        String slogan = (cta.getSlogan() != null && !cta.getSlogan().isEmpty()) ? cta.getSlogan() : "Portal Oficial de Verificación de Precios y Promociones";
        String color = (cta.getColorTema() != null && !cta.getColorTema().isEmpty()) ? cta.getColorTema() : "#10b981";

        java.time.LocalDate hoy = java.time.LocalDate.now();
        List<PromocionSugerida> promosVigentes = new ArrayList<>();
        if (promos != null) {
            for (PromocionSugerida pr : promos) {
                if (pr != null && !pr.estaVencida(hoy)) {
                    promosVigentes.add(pr);
                }
            }
        }

        sb.append("    \"").append(escaparJson(slug)).append("\": {\n");
        sb.append("      \"idCuenta\": ").append(cta.getIdCuenta()).append(",\n");
        sb.append("      \"nombre\": \"").append(escaparJson(nomTienda)).append("\",\n");
        sb.append("      \"slogan\": \"").append(escaparJson(slogan)).append("\",\n");
        sb.append("      \"direccion\": \"Tu tiendita de confianza\",\n");
        sb.append("      \"color\": \"").append(escaparJson(color)).append("\",\n");
        sb.append("      \"productos\": [\n");

        for (int i = 0; i < prods.size(); i++) {
            Producto p = prods.get(i);
            double pV = 0.0;
            try { pV = Double.parseDouble(p.getPrecioVenta()); } catch (Exception ignored) {}
            int st = 0;
            try { st = Integer.parseInt(p.getStockActual()); } catch (Exception ignored) {}
            boolean disp = st > 0 && !"0".equals(p.getEstado());
            String imgName = (p.getImagen() != null && !p.getImagen().trim().isEmpty())
                    ? p.getImagen().trim()
                    : obtenerNombreImagen(p.getCodigoQr());

            String promoTipoProd = null;
            for (PromocionSugerida pr : promosVigentes) {
                for (String cod : pr.getCodigosArray()) {
                    if (cod.equalsIgnoreCase(p.getCodigoQr()) || cod.equalsIgnoreCase(p.getCodigoBarras())) {
                        promoTipoProd = pr.getTipo();
                        break;
                    }
                }
                if (promoTipoProd != null) break;
            }
            String promoJson = (promoTipoProd != null) ? "\"" + escaparJson(promoTipoProd) + "\"" : "null";

            sb.append("        {\n");
            sb.append("          \"codigoQr\": \"").append(escaparJson(p.getCodigoQr())).append("\",\n");
            sb.append("          \"codigoBarras\": \"").append(escaparJson(p.getCodigoBarras())).append("\",\n");
            sb.append("          \"nombre\": \"").append(escaparJson(p.getNombre())).append("\",\n");
            sb.append("          \"categoria\": \"").append(escaparJson(p.getCategoria()).toUpperCase()).append("\",\n");
            sb.append("          \"contenido\": \"").append(escaparJson(p.getContenidoNeto())).append("\",\n");
            sb.append("          \"precio\": ").append(String.format(Locale.US, "%.2f", pV)).append(",\n");
            sb.append("          \"stock\": ").append(st).append(",\n");
            sb.append("          \"disponible\": ").append(disp).append(",\n");
            sb.append("          \"promo\": ").append(promoJson).append(",\n");
            sb.append("          \"imagen\": \"img/").append(escaparJson(imgName)).append("\"\n");
            sb.append("        }").append(i < prods.size() - 1 ? "," : "").append("\n");
        }
        sb.append("      ],\n      \"promociones\": [\n");
        for (int j = 0; j < promosVigentes.size(); j++) {
            PromocionSugerida pr = promosVigentes.get(j);
            String badge = "badge-combo";
            if ("2X1".equalsIgnoreCase(pr.getTipo()) || "3X2".equalsIgnoreCase(pr.getTipo())) badge = "badge-2x1";
            else if ("DESCUENTO".equalsIgnoreCase(pr.getTipo()) || "PRECIO ESPECIAL".equalsIgnoreCase(pr.getTipo())) badge = "badge-desc";

            String[] codigos = pr.getCodigosArray();
            StringBuilder arrCod = new StringBuilder("[");
            for (int k = 0; k < codigos.length; k++) {
                arrCod.append("\"").append(escaparJson(codigos[k])).append("\"");
                if (k < codigos.length - 1) arrCod.append(", ");
            }
            arrCod.append("]");

            sb.append("        {\n");
            sb.append("          \"tipo\": \"").append(escaparJson(pr.getTipo())).append("\",\n");
            sb.append("          \"titulo\": \"").append(escaparJson(pr.getTitulo())).append("\",\n");
            sb.append("          \"detalle\": \"").append(escaparJson(pr.getDetalle())).append("\",\n");
            sb.append("          \"precioCombo\": \"").append(escaparJson(pr.getPrecioCombo())).append("\",\n");
            sb.append("          \"ahorro\": \"").append(escaparJson(pr.getJustificacion())).append("\",\n");
            sb.append("          \"justificacion\": \"").append(escaparJson(pr.getJustificacion())).append("\",\n");
            sb.append("          \"fechaInicio\": \"").append(escaparJson(pr.getFechaInicio())).append("\",\n");
            sb.append("          \"fechaFin\": \"").append(escaparJson(pr.getFechaFin())).append("\",\n");
            sb.append("          \"vigencia\": \"").append(escaparJson(pr.getVigenciaTexto())).append("\",\n");
            sb.append("          \"productosAfectados\": ").append(arrCod).append(",\n");
            sb.append("          \"badgeClass\": \"").append(badge).append("\"\n");
            sb.append("        }").append(j < promosVigentes.size() - 1 ? "," : "").append("\n");
        }
        sb.append("      ]\n    }");
    }

    static class AuthHandler implements HttpHandler {
        private static String leerJsonCampo(String json, String campo) {
            java.util.regex.Matcher m = java.util.regex.Pattern
                    .compile("\"" + java.util.regex.Pattern.quote(campo) + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"")
                    .matcher(json);
            if (!m.find()) return "";
            return m.group(1).replace("\\\"", "\"").replace("\\\\", "\\").trim();
        }

        private static String cuentaAJson(CuentaTienda c) {
            return "{"
                    + "\"id\":" + c.getIdCuenta() + ","
                    + "\"usuario\":\"" + escaparJson(c.getUsuario()) + "\","
                    + "\"correo\":\"" + escaparJson(c.getCorreo()) + "\","
                    + "\"nombreTienda\":\"" + escaparJson(c.getNombreTienda()) + "\","
                    + "\"slug\":\"" + escaparJson(c.getSlugTienda()) + "\","
                    + "\"slogan\":\"" + escaparJson(c.getSlogan()) + "\","
                    + "\"rol\":\"" + escaparJson(c.getRol()) + "\""
                    + "}";
        }

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "POST, GET, OPTIONS");
            exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");

            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            String path = exchange.getRequestURI().getPath();
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            int status = 200;
            String respJson;

            try {
                if (path.endsWith("/login")) {
                    String usuario = leerJsonCampo(body, "usuario");
                    String password = leerJsonCampo(body, "password");
                    CuentaTienda cta = ServicioCuentasBD.autenticar(usuario, password);
                    if (cta != null) {
                        respJson = "{\"ok\":true,\"cuenta\":" + cuentaAJson(cta) + "}";
                    } else {
                        status = 401;
                        respJson = "{\"ok\":false,\"error\":\"Usuario o contraseña incorrectos en SQL Server.\"}";
                    }
                } else if (path.endsWith("/register")) {
                    String usuario = leerJsonCampo(body, "usuario");
                    String correo = leerJsonCampo(body, "correo");
                    String password = leerJsonCampo(body, "password");
                    String nombreTienda = leerJsonCampo(body, "nombreTienda");
                    String slogan = leerJsonCampo(body, "slogan");

                    CuentaTienda nueva = ServicioCuentasBD.registrarCuenta(usuario, correo, password, nombreTienda, slogan);
                    versionCatalogo = System.currentTimeMillis();
                    File webDir = resolverDirectorioWeb();
                    String jsonVivo = generarJsonCatalogoVivo();
                    if (webDir != null) {
                        Files.writeString(new File(webDir, "productos.json").toPath(), jsonVivo, StandardCharsets.UTF_8);
                    }
                    List<Producto> prodsNueva = ServicioCuentasBD.consultarProductosDeCuentaSnapshot(nueva.getIdCuenta());
                    int qrsGen = application.Librerias.GeneradorQR.generarLoteQRParaCuenta(nueva, prodsNueva, esperarYobtenerUrlBase(3500));
                    respJson = "{\"ok\":true,\"qrsGenerados\":" + qrsGen + ",\"cuenta\":" + cuentaAJson(nueva) + "}";
                } else {
                    status = 404;
                    respJson = "{\"ok\":false,\"error\":\"Ruta no encontrada\"}";
                }
            } catch (IllegalArgumentException iae) {
                status = 400;
                respJson = "{\"ok\":false,\"error\":\"" + escaparJson(iae.getMessage()) + "\"}";
            } catch (Exception ex) {
                status = 500;
                respJson = "{\"ok\":false,\"error\":\"" + escaparJson(ex.getMessage()) + "\"}";
            }

            byte[] out = respJson.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, out.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(out);
            }
        }
    }

    static class ProductosJsonHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            byte[] resp = generarJsonCatalogoVivo().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().set("Cache-Control", "no-cache, no-store, must-revalidate");
            exchange.sendResponseHeaders(200, resp.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(resp);
            }
        }
    }

    static class WebPortalHandler implements HttpHandler {
        private final CatalogoHandler fallbackHandler = new CatalogoHandler();

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            File webDir = resolverDirectorioWeb();
            String path = exchange.getRequestURI().getPath();
            if (webDir == null) {
                fallbackHandler.handle(exchange);
                return;
            }

            if (path == null || path.equals("/") || path.isEmpty()) {
                path = "/index.html";
            }
            String rel = path.startsWith("/") ? path.substring(1) : path;
            if (rel.contains("..")) {
                exchange.sendResponseHeaders(403, -1);
                return;
            }

            File target = new File(webDir, rel);
            if ((!target.exists() || target.isDirectory()) && rel.startsWith("img/")) {
                String nomImg = rel.substring(4);
                File altProd = new File("src/application/recursos/productos", nomImg);
                if (altProd.exists() && altProd.isFile()) {
                    target = altProd;
                } else if ("logo_tiendita.png".equalsIgnoreCase(nomImg)) {
                    File altLogo = new File("src/application/recursos/logo_tiendita.png");
                    if (altLogo.exists() && altLogo.isFile()) target = altLogo;
                }
            }
            if (!target.exists() || target.isDirectory()) {
                if ("index.html".equals(rel)) {
                    fallbackHandler.handle(exchange);
                    return;
                }
                exchange.sendResponseHeaders(404, -1);
                return;
            }

            String low = rel.toLowerCase();
            String mime = "application/octet-stream";
            if (low.endsWith(".html")) mime = "text/html; charset=UTF-8";
            else if (low.endsWith(".js")) mime = "application/javascript; charset=UTF-8";
            else if (low.endsWith(".css")) mime = "text/css; charset=UTF-8";
            else if (low.endsWith(".json")) mime = "application/json; charset=UTF-8";
            else if (low.endsWith(".svg")) mime = "image/svg+xml";
            else if (low.endsWith(".png")) mime = "image/png";
            else if (low.endsWith(".jpg") || low.endsWith(".jpeg")) mime = "image/jpeg";

            byte[] data = Files.readAllBytes(target.toPath());
            exchange.getResponseHeaders().set("Content-Type", mime);
            exchange.getResponseHeaders().set("Cache-Control", "no-cache, no-store, must-revalidate");
            exchange.sendResponseHeaders(200, data.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(data);
            }
        }
    }

    static class CatalogoHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String query = exchange.getRequestURI().getRawQuery();
            String tiendaNombre = "Tiendita de la Esquina";
            String tiendaSlug = "tiendita";
            if (query != null) {
                for (String par : query.split("&")) {
                    if (par.startsWith("tienda=")) {
                        tiendaSlug = URLDecoder.decode(par.substring(7), StandardCharsets.UTF_8).trim();
                        tiendaNombre = "Tienda " + tiendaSlug.replace("-", " ").replace("_", " ");
                        // Capitalize
                        if (!tiendaNombre.isEmpty()) {
                            String[] words = tiendaNombre.split(" ");
                            StringBuilder sb = new StringBuilder();
                            for (String w : words) {
                                if (!w.isEmpty()) {
                                    sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1).toLowerCase()).append(" ");
                                }
                            }
                            tiendaNombre = sb.toString().trim();
                        }
                        break;
                    }
                }
            }

            List<String[]> datos = obtenerCatalogoCompleto();
            List<PromocionSugerida> promos = obtenerPromocionesVigentes();

            StringBuilder html = new StringBuilder();
            html.append("<!DOCTYPE html><html lang='es'><head><meta charset='UTF-8'>");
            html.append("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
            html.append("<title>").append(escaparHtml(tiendaNombre)).append(" - Portal de Clientes</title>");
            html.append("<style>");
            html.append("* { box-sizing: border-box; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; margin: 0; padding: 0; }");
            html.append("body { background: #f1f5f9; color: #0f172a; padding: 14px; min-height: 100vh; }");
            html.append(".container { max-width: 560px; margin: 0 auto; }");
            html.append(".header { background: linear-gradient(135deg, #0b1120 0%, #0f172a 65%, #111c33 100%); color: white; border-radius: 20px; padding: 22px 20px; text-align: center; margin-bottom: 14px; box-shadow: 0 10px 25px rgba(15,23,42,0.12); border-bottom: 3.5px solid #10b981; }");
            html.append(".header h1 { font-size: 22px; font-weight: 900; letter-spacing: -0.3px; }");
            html.append(".header p { color: #a7f3d0; font-size: 13px; margin-top: 4px; font-weight: 500; }");
            html.append(".tab-bar { display: flex; background: #e2e8f0; padding: 4px; border-radius: 14px; margin-bottom: 14px; gap: 4px; }");
            html.append(".tab-btn { flex: 1; padding: 11px 8px; border: none; background: transparent; font-size: 13.5px; font-weight: 700; color: #475569; border-radius: 11px; cursor: pointer; transition: all 0.15s ease; }");
            html.append(".tab-btn.active { background: #ffffff; color: #0f172a; box-shadow: 0 3px 8px rgba(15,23,42,0.08); }");
            html.append(".search-box { width: 100%; padding: 12px 16px; border: 1.5px solid #cbd5e1; border-radius: 12px; font-size: 14px; outline: none; margin-bottom: 12px; background: #ffffff; box-shadow: 0 2px 5px rgba(0,0,0,0.03); }");
            html.append(".search-box:focus { border-color: #10b981; }");
            html.append(".card-item { background: #ffffff; border-radius: 14px; padding: 14px 16px; margin-bottom: 10px; border: 1px solid #e2e8f0; box-shadow: 0 3px 8px rgba(15,23,42,0.03); display: flex; justify-content: space-between; align-items: center; gap: 12px; text-decoration: none; color: inherit; transition: transform 0.12s, border-color 0.12s; }");
            html.append(".card-item:hover { transform: translateY(-2px); border-color: #10b981; }");
            html.append(".item-name { font-weight: 800; font-size: 15.5px; color: #0f172a; line-height: 1.3; }");
            html.append(".item-sub { font-size: 12px; color: #64748b; margin-top: 3px; }");
            html.append(".item-price { font-size: 19px; font-weight: 900; color: #15803d; text-align: right; white-space: nowrap; }");
            html.append(".promo-tag { background: #ea580c; color: white; font-size: 10px; padding: 2px 7px; border-radius: 999px; font-weight: 800; margin-left: 6px; vertical-align: middle; }");
            html.append(".badge-disp { display: inline-block; background: #dcfce7; color: #166534; font-size: 10.5px; font-weight: 700; padding: 2px 7px; border-radius: 999px; margin-top: 4px; }");
            html.append(".promo-card { background: #ffffff; border-radius: 16px; padding: 18px; margin-bottom: 14px; border: 1.5px solid #fed7aa; box-shadow: 0 4px 14px rgba(234,88,12,0.08); }");
            html.append(".promo-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }");
            html.append(".promo-badge-combo { background: #10b981; color: white; font-size: 11px; font-weight: 800; padding: 4px 10px; border-radius: 999px; }");
            html.append(".promo-badge-2x1 { background: #ef4444; color: white; font-size: 11px; font-weight: 800; padding: 4px 10px; border-radius: 999px; }");
            html.append(".promo-badge-desc { background: #8b5cf6; color: white; font-size: 11px; font-weight: 800; padding: 4px 10px; border-radius: 999px; }");
            html.append(".promo-title { font-size: 17px; font-weight: 800; color: #9a3412; }");
            html.append(".promo-desc { font-size: 13.5px; color: #475569; margin: 6px 0 10px; line-height: 1.4; }");
            html.append(".promo-price-row { display: flex; justify-content: space-between; align-items: baseline; background: #fff7ed; padding: 10px 14px; border-radius: 10px; }");
            html.append(".promo-price-lbl { font-size: 12px; font-weight: 700; color: #9a3412; text-transform: uppercase; }");
            html.append(".promo-price-val { font-size: 21px; font-weight: 900; color: #c2410c; }");
            html.append(".promo-ia-tag { font-size: 11.5px; color: #64748b; font-style: italic; margin-top: 8px; }");
            html.append(".hidden { display: none !important; }");
            html.append(".footer { text-align: center; color: #94a3b8; font-size: 11.5px; margin-top: 24px; padding-bottom: 12px; }");
            html.append("</style></head><body>");

            html.append("<div class='container'>");
            html.append("<div class='header'>");
            html.append("<h1>").append(escaparHtml(tiendaNombre)).append("</h1>");
            html.append("<p>Precios Oficiales y Promociones del Mes</p>");
            html.append("</div>");

            // Segmented Tabs
            html.append("<div class='tab-bar'>");
            html.append("<button id='btnTabProd' class='tab-btn active' onclick='mostrarTab(1)'>📦 Catálogo de Productos</button>");
            html.append("<button id='btnTabProm' class='tab-btn' onclick='mostrarTab(2)'>🏷️ Promociones del Mes (").append(promos.size()).append(")</button>");
            html.append("</div>");

            // TAB 1: PRODUCTOS
            html.append("<div id='seccionProductos'>");
            html.append("<input type='text' id='txtBuscador' class='search-box' placeholder='🔍 Buscar por producto o categoría...' oninput='filtrarProductos()'>");

            for (String[] d : datos) {
                String codigoUrl = URLEncoder.encode(nuloAVacio(d[0]), StandardCharsets.UTF_8);
                String nombre = escaparHtml(d[2]);
                String cat = escaparHtml(d[3]);
                String contenido = escaparHtml(d[4]);
                String precio = escaparHtml(d[6]);
                String disp = nuloAVacio(d[7]);
                String promoTipo = escaparHtml(d[10]);

                html.append("<a class='card-item item-producto' data-busqueda='")
                    .append(nombre.toLowerCase()).append(" ").append(cat.toLowerCase())
                    .append("' href='/producto?codigo=").append(codigoUrl)
                    .append("&tienda=").append(URLEncoder.encode(tiendaSlug, StandardCharsets.UTF_8)).append("'>");

                html.append("<div>");
                html.append("<div class='item-name'>").append(nombre);
                if (!"NINGUNA".equalsIgnoreCase(d[10])) {
                    html.append("<span class='promo-tag'>").append(promoTipo).append("</span>");
                }
                html.append("</div>");
                html.append("<div class='item-sub'>").append(cat);
                if (!contenido.isEmpty()) {
                    html.append(" • ").append(contenido);
                }
                html.append("</div>");
                if ("DISPONIBLE".equalsIgnoreCase(disp)) {
                    html.append("<span class='badge-disp'>● En existencia</span>");
                }
                html.append("</div>");
                html.append("<div class='item-price'>$").append(precio).append("</div>");
                html.append("</a>");
            }
            html.append("</div>"); // Fin seccionProductos

            // TAB 2: PROMOCIONES
            html.append("<div id='seccionPromociones' class='hidden'>");
            for (PromocionSugerida pr : promos) {
                String badgeClass = "promo-badge-combo";
                if ("2X1".equalsIgnoreCase(pr.getTipo())) badgeClass = "promo-badge-2x1";
                else if ("DESCUENTO".equalsIgnoreCase(pr.getTipo())) badgeClass = "promo-badge-desc";

                html.append("<div class='promo-card'>");
                html.append("<div class='promo-header'>");
                html.append("<span class='").append(badgeClass).append("'>").append(escaparHtml(pr.getTipo())).append("</span>");
                html.append("</div>");
                html.append("<h2 class='promo-title'>").append(escaparHtml(pr.getTitulo())).append("</h2>");
                html.append("<p class='promo-desc'>").append(escaparHtml(pr.getDetalle())).append("</p>");
                html.append("<div class='promo-price-row'>");
                html.append("<span class='promo-price-lbl'>Precio Promoción</span>");
                String precVal = pr.getPrecioCombo();
                if (precVal != null && !precVal.trim().isEmpty() && !"0".equals(precVal.trim()) && !"0.00".equals(precVal.trim())) {
                    html.append("<span class='promo-price-val'>$").append(escaparHtml(precVal)).append(" MXN</span>");
                } else {
                    html.append("<span class='promo-price-val'>Directo en Caja</span>");
                }
                html.append("</div>");
                if (pr.getJustificacion() != null && !pr.getJustificacion().isEmpty()) {
                    html.append("<div class='promo-ia-tag'>💡 ").append(escaparHtml(pr.getJustificacion())).append("</div>");
                }
                html.append("</div>");
            }
            html.append("</div>"); // Fin seccionPromociones

            html.append("<div class='footer'>Sistema de Tienda • Portal Oficial de Precios y Promociones</div>");
            html.append("</div>");

            // JavaScript para pestañas y buscador en tiempo real
            html.append("<script>");
            html.append("function mostrarTab(tab) {");
            html.append("  var sp = document.getElementById('seccionProductos');");
            html.append("  var sm = document.getElementById('seccionPromociones');");
            html.append("  var bp = document.getElementById('btnTabProd');");
            html.append("  var bm = document.getElementById('btnTabProm');");
            html.append("  if (tab === 1) {");
            html.append("    sp.classList.remove('hidden'); sm.classList.add('hidden');");
            html.append("    bp.classList.add('active'); bm.classList.remove('active');");
            html.append("  } else {");
            html.append("    sp.classList.add('hidden'); sm.classList.remove('hidden');");
            html.append("    bp.classList.remove('active'); bm.classList.add('active');");
            html.append("  }");
            html.append("}");
            html.append("let localVer = " + versionCatalogo + ";\n");
            html.append("setInterval(async () => { try { const r = await fetch('/api/live?t=' + Date.now()); if (r.ok) { const d = await r.json(); if (d && d.version && d.version > localVer) window.location.reload(); } } catch(e){} }, 1000);\n");
            html.append("function filtrarProductos() {");
            html.append("  var q = document.getElementById('txtBuscador').value.toLowerCase().trim();");
            html.append("  var items = document.querySelectorAll('.item-producto');");
            html.append("  items.forEach(function(el) {");
            html.append("    var txt = el.getAttribute('data-busqueda') || '';");
            html.append("    el.style.display = (txt.indexOf(q) !== -1) ? 'flex' : 'none';");
            html.append("  });");
            html.append("}");
            html.append("</script>");

            html.append("</body></html>");

            byte[] respuesta = html.toString().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, respuesta.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(respuesta);
            }
        }
    }
}
