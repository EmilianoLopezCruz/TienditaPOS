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
            html.append("<title>Ficha de Producto - Tiendita</title>");
            html.append("<style>");
            html.append("* { box-sizing: border-box; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif; margin: 0; padding: 0; }");
            html.append("body { background: #f0f2f5; color: #1c1e21; padding: 16px; display: flex; justify-content: center; }");
            html.append(".card { background: white; max-width: 440px; width: 100%; border-radius: 20px; padding: 24px; box-shadow: 0 10px 30px rgba(0,0,0,0.08); }");
            html.append(".store-header { text-align: center; margin-bottom: 20px; border-bottom: 2px dashed #e4e6eb; padding-bottom: 14px; }");
            html.append(".store-header h2 { color: #1e3a8a; font-size: 22px; }");
            html.append(".store-header p { font-size: 13px; color: #65676b; }");
            html.append(".badge { display: inline-block; padding: 4px 10px; border-radius: 12px; font-size: 12px; font-weight: bold; }");
            html.append(".badge-cat { background: #e0e7ff; color: #3730a3; margin-bottom: 8px; }");
            html.append(".badge-disp { background: #dcfce7; color: #15803d; }");
            html.append(".badge-agot { background: #fee2e2; color: #b91c1c; }");
            html.append(".prod-title { font-size: 24px; font-weight: 800; color: #0f172a; margin: 6px 0; }");
            html.append(".prod-desc { font-size: 14px; color: #64748b; line-height: 1.4; margin-bottom: 16px; }");
            html.append(".price-box { background: #f8fafc; border-radius: 14px; padding: 16px; text-align: center; margin: 16px 0; border: 2px solid #e2e8f0; }");
            html.append(".price-label { font-size: 12px; text-transform: uppercase; letter-spacing: 1px; color: #64748b; font-weight: 600; }");
            html.append(".price-val { font-size: 36px; font-weight: 800; color: #16a34a; margin-top: 4px; }");
            html.append(".promo-box { background: linear-gradient(135deg, #fff7ed, #ffedd5); border: 2px solid #ea580c; border-radius: 14px; padding: 16px; margin-top: 18px; box-shadow: 0 4px 12px rgba(234,88,12,0.1); }");
            html.append(".promo-badge { background: #ea580c; color: white; font-size: 11px; font-weight: 800; padding: 4px 10px; border-radius: 8px; text-transform: uppercase; display: inline-block; }");
            html.append(".promo-title { font-size: 17px; font-weight: bold; color: #9a3412; margin-top: 8px; }");
            html.append(".promo-desc { font-size: 13px; color: #7c2d12; margin-top: 4px; line-height: 1.4; }");
            html.append(".btn-volver { display: block; text-align: center; margin-top: 24px; background: #1e3a8a; color: white; padding: 12px; border-radius: 12px; text-decoration: none; font-weight: 700; font-size: 15px; }");
            html.append("</style></head><body>");

            html.append("<div class='card'>");
            html.append("<div class='store-header'>");
            html.append("<h2>🏪 Tiendita de la Esquina</h2>");
            html.append("<p>Verificador de Precios y Ofertas al Instante</p>");
            html.append("</div>");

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

                html.append("<span class='badge badge-cat'>").append(categoria).append("</span>");
                if ("DISPONIBLE".equalsIgnoreCase(disp)) {
                    html.append(" <span class='badge badge-disp'>● Disponible en tienda</span>");
                } else {
                    html.append(" <span class='badge badge-agot'>● Temporalmente agotado</span>");
                }

                html.append("<h1 class='prod-title'>").append(nombre).append("</h1>");
                html.append("<p class='prod-desc'>").append(desc).append(contenido).append("</p>");

                html.append("<div class='price-box'>");
                html.append("<div class='price-label'>Precio de Venta</div>");
                html.append("<div class='price-val'>$").append(precio).append(" <span style='font-size:16px; color:#64748b;'>MXN</span></div>");
                html.append("</div>");

                if (!"NINGUNA".equalsIgnoreCase(prod[10]) && !"Sin promociones vigentes".equalsIgnoreCase(prod[8])) {
                    html.append("<div class='promo-box'>");
                    html.append("<span class='promo-badge'>🔥 ").append(promoTipo).append("</span>");
                    html.append("<div class='promo-title'>").append(promoTitulo).append("</div>");
                    html.append("<div class='promo-desc'>").append(promoDetalle).append("</div>");
                    html.append("</div>");
                }
            } else {
                html.append("<div style='text-align:center; padding: 20px 0;'>");
                html.append("<h3 style='color: #dc2626;'>Producto no encontrado</h3>");
                html.append("<p style='color: #64748b; margin-top: 8px;'>El código escaneado (<b>")
                    .append(escaparHtml(codigo))
                    .append("</b>) no está dado de alta.</p>");
                html.append("</div>");
            }

            html.append("<a href='/' class='btn-volver'>← Ver Catálogo Completo</a>");
            html.append("</div></body></html>");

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
            html.append("body { background: #f0f2f5; padding: 16px; }");
            html.append(".container { max-width: 520px; margin: 0 auto; }");
            html.append(".header { background: white; border-radius: 18px; padding: 22px; text-align: center; margin-bottom: 16px; box-shadow: 0 4px 12px rgba(0,0,0,0.05); }");
            html.append(".header h1 { color: #1e3a8a; font-size: 22px; font-weight: 800; }");
            html.append(".header p { color: #64748b; font-size: 13px; margin-top: 4px; }");
            html.append(".card-item { background: white; border-radius: 14px; padding: 16px; margin-bottom: 12px; box-shadow: 0 2px 8px rgba(0,0,0,0.04); display: flex; justify-content: space-between; align-items: center; text-decoration: none; color: inherit; transition: transform 0.1s; }");
            html.append(".card-item:hover { transform: translateY(-2px); }");
            html.append(".item-name { font-weight: bold; font-size: 16px; color: #0f172a; }");
            html.append(".item-sub { font-size: 12px; color: #64748b; margin-top: 2px; }");
            html.append(".item-price { font-size: 20px; font-weight: 800; color: #16a34a; text-align: right; }");
            html.append(".promo-tag { background: #ea580c; color: white; font-size: 10px; padding: 2px 6px; border-radius: 6px; font-weight: 800; margin-left: 6px; }");
            html.append("</style></head><body>");

            html.append("<div class='container'>");
            html.append("<div class='header'>");
            html.append("<h1>🏪 Tiendita de la Esquina</h1>");
            html.append("<p>Precios oficiales y promociones vigentes</p>");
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
