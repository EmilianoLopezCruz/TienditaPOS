package application.Librerias;

import application.modelo.ServidorQR;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Publica de forma asíncrona el portal web (web/ + productos.json actualizado)
 * hacia ship.page por HTTPS estándar (puerto 443) cada vez que cambian precios,
 * existencias o promociones.
 */
public class PublicadorNube {

    private static final ScheduledExecutorService EXECUTOR = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "Tienda-PublicadorNube");
        t.setDaemon(true);
        return t;
    });

    private static final AtomicInteger SECUENCIA = new AtomicInteger(0);
    private static ScheduledFuture<?> tareaPendiente = null;

    private static final String[] ARCHIVOS_ESTATICOS = {
            "index.html",
            "producto.html",
            "styles.css",
            "app.js",
            "img_bundle.json",
            "img/placeholder.svg",
            "img/logo_tiendita.png"
    };

    public static synchronized void publicarAsync(File webDir, String jsonCatalogo, Consumer<String> alCompletar) {
        if (webDir == null || !webDir.exists()) return;
        final int token = SECUENCIA.incrementAndGet();
        if (tareaPendiente != null) {
            tareaPendiente.cancel(false);
        }
        tareaPendiente = EXECUTOR.schedule(() -> ejecutarPublicacion(webDir, jsonCatalogo, token, alCompletar), 450, TimeUnit.MILLISECONDS);
    }

    /**
     * Intenta sincronizar rápido en la nube con timeout corto para detectar si hay Wi-Fi/internet.
     * Si no hay internet, marca el modo local sin lanzar errores.
     */
    public static boolean intentarPublicacionRapida(File webDir, String jsonCatalogo) {
        SECUENCIA.incrementAndGet();
        if (tareaPendiente != null) {
            tareaPendiente.cancel(false);
        }
        if (webDir == null || !webDir.exists()) {
            ServidorQR.marcarNubeDisponible(false);
            return false;
        }
        return ejecutarPublicacionInterna(webDir, jsonCatalogo, null, 2500, 4500);
    }

    private static void ejecutarPublicacion(File webDir, String jsonCatalogo, int token, Consumer<String> alCompletar) {
        if (token != SECUENCIA.get()) return;
        ejecutarPublicacionInterna(webDir, jsonCatalogo, alCompletar, 8000, 20000);
    }

    private static boolean ejecutarPublicacionInterna(File webDir, String jsonCatalogo, Consumer<String> alCompletar, int connectMs, int readMs) {
        HttpURLConnection conn = null;
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream(1024 * 1024);
            try (ZipOutputStream zos = new ZipOutputStream(baos)) {
                for (String rel : ARCHIVOS_ESTATICOS) {
                    File f = new File(webDir, rel.replace("/", File.separator));
                    if (f.exists() && f.isFile()) {
                        zos.putNextEntry(new ZipEntry(rel));
                        zos.write(Files.readAllBytes(f.toPath()));
                        zos.closeEntry();
                    }
                }
                zos.putNextEntry(new ZipEntry("productos.json"));
                zos.write(jsonCatalogo.getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();
            }

            byte[] zipBytes = baos.toByteArray();

            conn = (HttpURLConnection) URI.create("https://ship.page/deploy").toURL().openConnection();
            conn.setRequestMethod("POST");
            conn.setDoOutput(true);
            conn.setConnectTimeout(connectMs);
            conn.setReadTimeout(readMs);
            conn.setRequestProperty("Content-Type", "application/zip");
            conn.setFixedLengthStreamingMode(zipBytes.length);

            try (OutputStream os = conn.getOutputStream()) {
                os.write(zipBytes);
            }

            int status = conn.getResponseCode();
            InputStream is = (status >= 200 && status < 300) ? conn.getInputStream() : conn.getErrorStream();
            String resp = (is != null) ? new String(is.readAllBytes(), StandardCharsets.UTF_8) : "";

            if (status >= 200 && status < 300) {
                Matcher m = Pattern.compile("\"url\"\\s*:\\s*\"([^\"]+)\"").matcher(resp);
                if (m.find()) {
                    String nuevaUrl = m.group(1).replaceAll("/+$", "");
                    ServidorQR.marcarNubeDisponible(true);
                    ServidorQR.actualizarUrlPublicaNube(nuevaUrl);
                    try {
                        File urlTxt = new File(webDir.getParentFile(), "deployed_url.txt");
                        Files.writeString(urlTxt.toPath(), nuevaUrl, StandardCharsets.UTF_8);
                    } catch (Exception ignored) {}
                    if (alCompletar != null) {
                        alCompletar.accept(nuevaUrl);
                    }
                    System.out.println("☁️ Portal web actualizado EN LÍNEA: " + nuevaUrl);
                    return true;
                }
            } else {
                ServidorQR.marcarNubeDisponible(false);
                System.err.println("⚠️ Portal en modo local (nube HTTP " + status + ")");
            }
        } catch (Exception e) {
            ServidorQR.marcarNubeDisponible(false);
            System.out.println("ℹ️ Sin Wi-Fi/internet activo; operando en modo 100% local (" + e.getClass().getSimpleName() + ").");
        } finally {
            if (conn != null) conn.disconnect();
        }
        return false;
    }
}
