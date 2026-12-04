package application.Librerias;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Administra un túnel HTTPS seguro en tiempo real hacia el servidor web QR de la tienda
 * mediante Cloudflare Quick Tunnel (cloudflared firmado oficialmente), permitiendo
 * que cualquier cliente consulte precios y promociones actualizados al instante desde
 * datos móviles (4G/5G) o cualquier red externa sin depender de Wi-Fi local.
 */
public class TunelEnLinea {

    private static final Pattern PATRON_TRYCLOUDFLARE = Pattern.compile("https://[a-zA-Z0-9-]+\\.trycloudflare\\.com");

    static {
        try {
            java.security.Security.setProperty("networkaddress.cache.negative.ttl", "0");
        } catch (Exception ignored) {}
    }

    private static volatile Process procesoTunel = null;
    private static volatile String urlActiva = "";
    private static volatile CountDownLatch latchUrl = new CountDownLatch(1);
    private static volatile boolean shutdownRegistrado = false;

    public static synchronized void iniciarAsync(int puertoLocal, Consumer<String> alObtenerUrl) {
        if (procesoTunel != null && procesoTunel.isAlive() && !urlActiva.isEmpty()) {
            if (alObtenerUrl != null) alObtenerUrl.accept(urlActiva);
            return;
        }
        detener();
        latchUrl = new CountDownLatch(1);
        urlActiva = "";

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
        if (exe == null) {
            System.out.println("ℹ️ cloudflared no disponible; intentando conexión estándar.");
            latchUrl.countDown();
            return;
        }

        try {
            ProcessBuilder pb = new ProcessBuilder(
                    exe.getAbsolutePath(),
                    "tunnel",
                    "--no-autoupdate",
                    "--url",
                    "http://127.0.0.1:" + puertoLocal
            );
            pb.redirectErrorStream(true);
            Process p = pb.start();
            procesoTunel = p;

            try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String linea;
                while ((linea = br.readLine()) != null) {
                    if (urlActiva.isEmpty()) {
                        Matcher m = PATRON_TRYCLOUDFLARE.matcher(linea);
                        if (m.find()) {
                            String urlDetectada = m.group().trim();
                            // Evitar consultar DNS del SO antes de que propague Cloudflare (previene caché NXDOMAIN de Windows)
                            esperarPropagacionDns(urlDetectada, 12000);
                            urlActiva = urlDetectada;
                            latchUrl.countDown();
                            System.out.println("🌐 Enlace EN LÍNEA en tiempo real activo: " + urlActiva);
                            if (alObtenerUrl != null) {
                                alObtenerUrl.accept(urlActiva);
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("⚠️ No se pudo iniciar túnel en línea: " + e.getMessage());
        } finally {
            latchUrl.countDown();
        }
    }

    private static void esperarPropagacionDns(String url, long maxEsperaMs) {
        try {
            String host = URI.create(url).getHost();
            if (host == null || host.isEmpty()) return;
            Thread.sleep(2200);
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
                        Thread.sleep(450);
                        try {
                            InetAddress.getByName(host);
                            return;
                        } catch (Exception ignored) {
                            Thread.sleep(600);
                        }
                    } else {
                        Thread.sleep(600);
                    }
                } catch (Exception ignored) {
                    Thread.sleep(600);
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
