package application.modelo;

import application.Librerias.ListCrud;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.concurrent.Executors;

public class ServidorQR {
    private static HttpServer servidor;
    private static int puerto = 8080;
    private static String ipLocal = "localhost";
    private static volatile ListCrud<Producto> catalogoMemoria;
    private static volatile List<String[]> catalogoSnapshot = Collections.emptyList();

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
        List<String[]> nuevoSnapshot = new ArrayList<>();
        for (Producto p : ref.obtenerTodos()) {
            nuevoSnapshot.add(convertirProductoAFilaQR(p));
        }
        catalogoSnapshot = Collections.unmodifiableList(nuevoSnapshot);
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
            servidor.createContext("/", new CatalogoHandler());

            servidor.setExecutor(Executors.newCachedThreadPool(r -> {
                Thread t = new Thread(r);
                t.setDaemon(true);
                return t;
            }));

            servidor.start();
            System.out.println("🚀 Servidor Web QR iniciado en: " + obtenerUrlBase());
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
        if (servidor != null) {
            servidor.stop(0);
            servidor = null;
            System.out.println("🛑 Servidor Web QR detenido.");
        }
    }

    public static String getIpLocal() {
        return ipLocal;
    }

    public static int getPuerto() {
        return puerto;
    }

    public static String obtenerUrlBase() {
        return "http://" + ipLocal + ":" + puerto + "/";
    }

    public static String obtenerUrlProducto(String codigoQr) {
        String cod = (codigoQr == null) ? "" : URLEncoder.encode(codigoQr.trim(), StandardCharsets.UTF_8);
        return "http://" + ipLocal + ":" + puerto + "/producto?codigo=" + cod;
    }

    private static String[] promocionPorCodigo(String codigoQr) {
        if ("PROD_COCA600".equalsIgnoreCase(codigoQr)) {
            return new String[]{
                    "¡Combo Botana + Refresco!",
                    "Por solo $10 pesos más llévate unas Sabritas Original 45g al comprar tu Coca Cola",
                    "COMBO"
            };
        } else if ("PROD_SABRITAS_SAL".equalsIgnoreCase(codigoQr)) {
            return new String[]{
                    "¡Combo Botana + Refresco!",
                    "Llévalas en combo con Coca Cola 600ml por solo $29.00 pesos en total",
                    "COMBO"
            };
        } else if ("PROD_DORITOS_NACHO".equalsIgnoreCase(codigoQr)) {
            return new String[]{
                    "¡2x1 en Doritos Nacho!",
                    "Lleva 2 paquetes de Doritos Nacho 58g por el precio de 1",
                    "2X1"
            };
        } else if ("PROD_ATUN_DOLORES".equalsIgnoreCase(codigoQr)) {
            return new String[]{
                    "15% de Descuento en Despensa",
                    "15% de descuento directo en caja",
                    "DESCUENTO"
            };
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
        codigo = codigo.trim();

        // 1. Consulta parametrizada segura a BD si está activa (cierre garantizado)
        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            if (conexion.getConexion() != null) {
                BaseDatos bd = new BaseDatos(conexion.getConexion());
                ArrayList<String[]> datos = bd.consultar(
                        "VistaConsultaClienteQR",
                        "*",
                        "codigo_qr = ? OR codigo_barras = ?",
                        codigo, codigo
                );
                if (datos != null && !datos.isEmpty()) {
                    return datos.get(0);
                }
            }
        }

        // 2. Buscar en el catálogo sincronizado en memoria
        for (String[] p : catalogoSnapshot) {
            if (codigo.equalsIgnoreCase(p[0]) || codigo.equalsIgnoreCase(p[1])) {
                return p;
            }
        }
        return null;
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

    static class ProductoHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String query = exchange.getRequestURI().getRawQuery();
            String codigo = "";
            if (query != null) {
                for (String par : query.split("&")) {
                    if (par.startsWith("codigo=")) {
                        codigo = URLDecoder.decode(par.substring(7), StandardCharsets.UTF_8);
                        break;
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
            html.append(".store-header { background: linear-gradient(135deg, #0f172a 0%, #172554 55%, #1e3a8a 100%); color: white; text-align: center; padding: 20px 20px 18px; border-bottom: 3px solid #2563eb; }");
            html.append(".store-header h2 { font-size: 20px; font-weight: 800; letter-spacing: -0.2px; }");
            html.append(".store-header p { font-size: 12.5px; color: #bae6fd; margin-top: 3px; }");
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
            html.append(".btn-volver { display: block; text-align: center; margin-top: 22px; background: #1d4ed8; color: white; padding: 13px; border-radius: 12px; text-decoration: none; font-weight: 700; font-size: 15px; transition: background 0.15s; }");
            html.append(".btn-volver:hover { background: #1e40af; }");
            html.append("</style></head><body>");

            html.append("<div class='card'>");
            html.append("<div class='store-header'>");
            html.append("<h2>Tiendita de la Esquina</h2>");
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

                html.append("<div class='badges'><span class='badge badge-cat'>").append(categoria).append("</span>");
                if ("DISPONIBLE".equalsIgnoreCase(disp)) {
                    html.append("<span class='badge badge-disp'>● Disponible en tienda</span>");
                } else {
                    html.append("<span class='badge badge-agot'>● Temporalmente agotado</span>");
                }
                html.append("</div>");

                html.append("<h1 class='prod-title'>").append(nombre).append("</h1>");
                html.append("<p class='prod-desc'>").append(desc).append(contenido).append("</p>");

                html.append("<div class='price-box'>");
                html.append("<div class='price-label'>Precio Vigente</div>");
                html.append("<div class='price-val'>$").append(precio).append(" <span class='price-cur'>MXN</span></div>");
                html.append("</div>");

                if (!"NINGUNA".equalsIgnoreCase(prod[10]) && !"Sin promociones vigentes".equalsIgnoreCase(prod[8])) {
                    html.append("<div class='promo-box'>");
                    html.append("<span class='promo-badge'>OFERTA • ").append(promoTipo).append("</span>");
                    html.append("<div class='promo-title'>").append(promoTitulo).append("</div>");
                    html.append("<div class='promo-desc'>").append(promoDetalle).append("</div>");
                    html.append("</div>");
                }
            } else {
                html.append("<div style='text-align:center; padding: 20px 0;'>");
                html.append("<h3 style='color: #dc2626; font-size: 19px;'>Producto no encontrado</h3>");
                html.append("<p style='color: #475569; margin-top: 8px;'>El código escaneado (<b>")
                    .append(escaparHtml(codigo))
                    .append("</b>) no está dado de alta en la tienda.</p>");
                html.append("</div>");
            }

            html.append("<a href='/' class='btn-volver'>← Ver Catálogo Completo</a>");
            html.append("</div></div></body></html>");

            byte[] respuesta = html.toString().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, respuesta.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(respuesta);
            }
        }
    }

    static class CatalogoHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            List<String[]> datos = obtenerCatalogoCompleto();

            StringBuilder html = new StringBuilder();
            html.append("<!DOCTYPE html><html lang='es'><head><meta charset='UTF-8'>");
            html.append("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
            html.append("<title>Catálogo - Tiendita de la Esquina</title>");
            html.append("<style>");
            html.append("* { box-sizing: border-box; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; margin: 0; padding: 0; }");
            html.append("body { background: #eef2f7; color: #0f172a; padding: 18px 14px; }");
            html.append(".container { max-width: 540px; margin: 0 auto; }");
            html.append(".header { background: linear-gradient(135deg, #0f172a 0%, #172554 55%, #1e3a8a 100%); color: white; border-radius: 18px; padding: 22px 20px; text-align: center; margin-bottom: 16px; box-shadow: 0 10px 26px rgba(15,23,42,0.12); border-bottom: 3px solid #2563eb; }");
            html.append(".header h1 { font-size: 21px; font-weight: 800; }");
            html.append(".header p { color: #bae6fd; font-size: 13px; margin-top: 4px; }");
            html.append(".card-item { background: #ffffff; border-radius: 14px; padding: 15px 17px; margin-bottom: 11px; border: 1px solid #e2e8f0; box-shadow: 0 3px 10px rgba(15,23,42,0.04); display: flex; justify-content: space-between; align-items: center; gap: 12px; text-decoration: none; color: inherit; transition: transform 0.12s, border-color 0.12s; }");
            html.append(".card-item:hover { transform: translateY(-2px); border-color: #60a5fa; }");
            html.append(".item-name { font-weight: 800; font-size: 15.5px; color: #0f172a; line-height: 1.3; }");
            html.append(".item-sub { font-size: 12.5px; color: #64748b; margin-top: 3px; }");
            html.append(".item-price { font-size: 20px; font-weight: 900; color: #15803d; text-align: right; white-space: nowrap; }");
            html.append(".promo-tag { background: #ea580c; color: white; font-size: 10px; padding: 2px 7px; border-radius: 999px; font-weight: 800; margin-left: 7px; vertical-align: middle; }");
            html.append("</style></head><body>");

            html.append("<div class='container'>");
            html.append("<div class='header'>");
            html.append("<h1>Tiendita de la Esquina</h1>");
            html.append("<p>Precios oficiales vigentes y promociones en tienda</p>");
            html.append("</div>");

            for (String[] d : datos) {
                String codigoUrl = URLEncoder.encode(nuloAVacio(d[0]), StandardCharsets.UTF_8);
                String nombre = escaparHtml(d[2]);
                String cat = escaparHtml(d[3]);
                String contenido = escaparHtml(d[4]);
                String precio = escaparHtml(d[6]);
                String promoTipo = escaparHtml(d[10]);

                html.append("<a class='card-item' href='/producto?codigo=").append(codigoUrl).append("'>");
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
                html.append("</div>");
                html.append("<div class='item-price'>$").append(precio).append("</div>");
                html.append("</a>");
            }

            html.append("</div></body></html>");

            byte[] respuesta = html.toString().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, respuesta.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(respuesta);
            }
        }
    }
}
