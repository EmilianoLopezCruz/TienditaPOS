package application.Librerias;

import application.modelo.ServidorQR;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Administra un túnel HTTPS seguro en tiempo real hacia el servidor web QR de la tienda
 * mediante Cloudflare Quick Tunnel (cloudflared firmado oficialmente), permitiendo
 * que cualquier cliente consulte precios y promociones actualizados al instante desde
 * datos móviles (4G/5G) o cualquier red externa sin depender de Wi-Fi local.
 */
public class TunelEnLinea {

    private static final Pattern PATRON_TRYCLOUDFLARE = Pattern.compile(
            "https://(?!api\\.)[a-zA-Z0-9]+(?:-[a-zA-Z0-9]+)+\\.trycloudflare\\.com");

    static {
        try {
            java.security.Security.setProperty("networkaddress.cache.negative.ttl", "0");
        } catch (Exception ignored) {}
    }

    private static volatile Process procesoTunel = null;
    private static volatile String urlActiva = "";
    private static volatile String canalRelayActivo = "";
    private static volatile boolean modoRelay = false;
    private static volatile CountDownLatch latchUrl = new CountDownLatch(1);
    private static volatile boolean shutdownRegistrado = false;

    private static final ExecutorService RELAY_EXEC = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Tunel-Relay-EnVivo");
        t.setDaemon(true);
        return t;
    });

    private static final String[] ARCHIVOS_WEB_BASE = {
            "index.html", "producto.html", "styles.css", "app.js",
            "img_bundle.json", "img/placeholder.svg", "img/logo_tiendita.png"
    };

    public static synchronized void iniciarAsync(int puertoLocal, Consumer<String> alObtenerUrl) {
        if ((procesoTunel != null && procesoTunel.isAlive() || modoRelay) && !urlActiva.isEmpty()) {
            if (alObtenerUrl != null) alObtenerUrl.accept(urlActiva);
            return;
        }
        detener();
        latchUrl = new CountDownLatch(1);
        urlActiva = "";
        canalRelayActivo = "";
        modoRelay = false;

        if (!shutdownRegistrado) {
            shutdownRegistrado = true;
            Runtime.getRuntime().addShutdownHook(new Thread(TunelEnLinea::detener, "Shutdown-Tunel-HTTPS"));
        }

        Thread hilo = new Thread(() -> ejecutarTunel(puertoLocal, alObtenerUrl), "Tunel-HTTPS-EnLinea");
        hilo.setDaemon(true);
        hilo.start();
    }

    private static void ejecutarTunel(int puertoLocal, Consumer<String> alObtenerUrl) {
        File exe = resolverOInstalarCloudflared();
        if (exe != null) {
            try {
                ProcessBuilder pb = new ProcessBuilder(
                        exe.getAbsolutePath(),
                        "tunnel",
                        "--no-autoupdate",
                        "--protocol",
                        "http2",
                        "--url",
                        "http://127.0.0.1:" + puertoLocal
                );
                pb.redirectErrorStream(true);
                Process p = pb.start();
                procesoTunel = p;

                try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                    String linea;
                    String candidata = "";
                    long tsCand = 0L;
                    while ((linea = br.readLine()) != null) {
                        if (urlActiva.isEmpty()) {
                            String low = linea.toLowerCase();
                            if (low.contains("429") || low.contains("tunnelstore") || low.contains("failed to request quick tunnel")) {
                                break;
                            }
                            if (candidata.isEmpty() && !linea.contains(" ERR ") && !low.contains("error")) {
                                Matcher m = PATRON_TRYCLOUDFLARE.matcher(linea);
                                if (m.find()) {
                                    candidata = m.group().trim();
                                    tsCand = System.currentTimeMillis();
                                }
                            } else if (!candidata.isEmpty() && low.contains("registered tunnel connection")) {
                                esperarPropagacionDns(candidata, 10000);
                                urlActiva = candidata;
                                latchUrl.countDown();
                                System.out.println("🌐 Enlace EN LÍNEA en tiempo real activo: " + urlActiva);
                                if (alObtenerUrl != null) {
                                    alObtenerUrl.accept(urlActiva);
                                }
                            } else if (tsCand > 0 && System.currentTimeMillis() - tsCand > 12000) {
                                break;
                            }
                        }
                    }
                }
                if (urlActiva.isEmpty()) {
                    try { p.destroyForcibly(); } catch (Exception ignored) {}
                }
            } catch (Exception e) {
                System.err.println("⚠️ Túnel Cloudflare no disponible: " + e.getMessage());
            }
        }

        // Si Cloudflare devolvió 429 (común en redes universitarias/CGNAT) o falló, activar portal + canal en tiempo real ntfy.sh
        if (urlActiva.isEmpty()) {
            iniciarModoRelayRespaldo(alObtenerUrl);
        }
        latchUrl.countDown();
    }

    private static void iniciarModoRelayRespaldo(Consumer<String> alObtenerUrl) {
        try {
            File webDir = ServidorQR.resolverDirectorioWebPublico();
            if (webDir == null || !webDir.exists()) return;

            String canal = "tienditapos_" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
            canalRelayActivo = canal;

            String jsonVivo = ServidorQR.generarJsonCatalogoVivo();
            String liveConfigJson = "{\"canal\":\"" + canal + "\"}";

            ByteArrayOutputStream baos = new ByteArrayOutputStream(1024 * 1024);
            try (ZipOutputStream zos = new ZipOutputStream(baos)) {
                for (String rel : ARCHIVOS_WEB_BASE) {
                    File f = new File(webDir, rel.replace("/", File.separator));
                    if (f.exists() && f.isFile()) {
                        zos.putNextEntry(new ZipEntry(rel));
                        zos.write(Files.readAllBytes(f.toPath()));
                        zos.closeEntry();
                    }
                }
                zos.putNextEntry(new ZipEntry("live_config.json"));
                zos.write(liveConfigJson.getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();

                zos.putNextEntry(new ZipEntry("productos.json"));
                zos.write(jsonVivo.getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();
            }

            byte[] zipBytes = baos.toByteArray();
            HttpURLConnection conn = (HttpURLConnection) URI.create("https://ship.page/deploy").toURL().openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(15000);
            conn.setRequestProperty("Content-Type", "application/zip");
            conn.setFixedLengthStreamingMode(zipBytes.length);
            try (OutputStream os = conn.getOutputStream()) {
                os.write(zipBytes);
            }

            int status = conn.getResponseCode();
            if (status >= 200 && status < 300) {
                String resp = new String(conn.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                Matcher m = Pattern.compile("\"url\"\\s*:\\s*\"([^\"]+)\"").matcher(resp);
                if (m.find()) {
                    urlActiva = m.group(1).replaceAll("/+$", "");
                    modoRelay = true;
                    latchUrl.countDown();
                    System.out.println("🌐 Enlace EN LÍNEA (Portal Público + Canal Tiempo Real " + canal + "): " + urlActiva);
                    if (alObtenerUrl != null) {
                        alObtenerUrl.accept(urlActiva);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("⚠️ No se pudo iniciar enlace de respaldo en línea: " + e.getMessage());
        }
    }

    public static boolean esModoRelayActivo() {
        return modoRelay && canalRelayActivo != null && !canalRelayActivo.isEmpty();
    }

    public static String getCanalRelayActivo() {
        return canalRelayActivo;
    }

    public static void publicarDeltaRelayAsync(String jsonDelta) {
        final String canal = canalRelayActivo;
        if (!modoRelay || canal == null || canal.isEmpty() || jsonDelta == null || jsonDelta.isEmpty()) {
            return;
        }
        RELAY_EXEC.submit(() -> {
            try {
                byte[] bytes = jsonDelta.getBytes(StandardCharsets.UTF_8);
                HttpURLConnection conn = (HttpURLConnection) URI.create("https://ntfy.sh/" + canal).toURL().openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setConnectTimeout(4000);
                conn.setReadTimeout(6000);
                conn.setRequestProperty("Content-Type", "text/plain; charset=UTF-8");
                conn.setFixedLengthStreamingMode(bytes.length);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(bytes);
                }
                conn.getResponseCode();
            } catch (Exception ignored) {}
        });
    }

    private static void esperarPropagacionDns(String url, long maxEsperaMs) {
        try {
            String host = URI.create(url).getHost();
            if (host == null || host.isEmpty()) return;
            Thread.sleep(1100);
            long limite = System.currentTimeMillis() + maxEsperaMs;
            while (System.currentTimeMillis() < limite) {
                try {
                    // Consultar 1.1.1.1 primero sin contaminar caché DNS negativa de Windows
                    Process p = new ProcessBuilder("nslookup", host, "1.1.1.1")
                            .redirectErrorStream(true).start();
                    String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                    p.waitFor(2, TimeUnit.SECONDS);
                    int posHost = out.indexOf(host);
                    if (posHost >= 0 && out.indexOf("Address", posHost) > posHost && !out.contains("NXDOMAIN")) {
                        Thread.sleep(350);
                        try {
                            InetAddress.getByName(host);
                            return;
                        } catch (Exception ignored) {
                            Thread.sleep(400);
                        }
                    } else {
                        Thread.sleep(400);
                    }
                } catch (Exception ignored) {
                    Thread.sleep(400);
                }
            }
        } catch (Exception ignored) {}
    }

    public static String esperarUrl(long timeoutMs) {
        if (!urlActiva.isEmpty()) return urlActiva;
        try {
            latchUrl.await(Math.max(100, timeoutMs), TimeUnit.MILLISECONDS);
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
        }
        return urlActiva;
    }

    public static String getUrlActiva() {
        return urlActiva;
    }

    public static synchronized void detener() {
        Process p = procesoTunel;
        procesoTunel = null;
        urlActiva = "";
        canalRelayActivo = "";
        modoRelay = false;
        if (p != null) {
            try {
                p.descendants().forEach(ProcessHandle::destroyForcibly);
                p.destroyForcibly();
            } catch (Exception ignored) {}
        }
    }

    private static File resolverOInstalarCloudflared() {
        String localApp = System.getenv("LOCALAPPDATA");
        String progFiles = System.getenv("ProgramFiles");
        String progFiles86 = System.getenv("ProgramFiles(x86)");
        String userHome = System.getProperty("user.home");

        File[] candidatos = new File[] {
                new File("tools/cloudflared.exe"),
                localApp != null ? new File(localApp, "Programs\\cloudflared\\cloudflared.exe") : null,
                progFiles != null ? new File(progFiles, "cloudflared\\cloudflared.exe") : null,
                progFiles86 != null ? new File(progFiles86, "cloudflared\\cloudflared.exe") : null,
                userHome != null ? new File(userHome, "AppData\\Local\\Programs\\cloudflared\\cloudflared.exe") : null
        };
        for (File f : candidatos) {
            if (f != null && f.exists() && f.isFile() && f.length() > 1_000_000) {
                return f;
            }
        }

        // Verificar si está en PATH del sistema
        try {
            Process chk = new ProcessBuilder("where", "cloudflared").redirectErrorStream(true).start();
            String salida = new String(chk.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            if (chk.waitFor() == 0 && !salida.isEmpty()) {
                File fPath = new File(salida.lines().findFirst().orElse("").trim());
                if (fPath.exists() && fPath.isFile()) return fPath;
            }
        } catch (Exception ignored) {}

        // Descargar ejecutable oficial firmado de Cloudflare si falta en otro equipo
        if (localApp != null) {
            File destino = new File(localApp, "Programs\\cloudflared\\cloudflared.exe");
            try {
                destino.getParentFile().mkdirs();
                try (InputStream in = URI.create("https://github.com/cloudflare/cloudflared/releases/latest/download/cloudflared-windows-amd64.exe")
                        .toURL().openStream()) {
                    Files.copy(in, destino.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
                if (destino.exists() && destino.length() > 1_000_000) {
                    return destino;
                }
            } catch (Exception ignored) {}
        }
        return null;
    }
}
