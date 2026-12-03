package application.Librerias;

import application.modelo.CuentaTienda;
import application.modelo.Producto;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;

import java.io.File;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GeneradorQR {

    public static WritableImage generarCodigoQR(String contenido, int ancho, int alto) {
        if (contenido == null || contenido.trim().isEmpty()) {
            return null;
        }

        try {
            QRCodeWriter qrCodeWriter = new QRCodeWriter();
            Map<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
            hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
            hints.put(EncodeHintType.MARGIN, 1);

            BitMatrix bitMatrix = qrCodeWriter.encode(contenido, BarcodeFormat.QR_CODE, ancho, alto, hints);
            int matrixWidth = bitMatrix.getWidth();
            int matrixHeight = bitMatrix.getHeight();

            WritableImage image = new WritableImage(matrixWidth, matrixHeight);
            PixelWriter writer = image.getPixelWriter();

            for (int y = 0; y < matrixHeight; y++) {
                for (int x = 0; x < matrixWidth; x++) {
                    writer.setColor(x, y, bitMatrix.get(x, y) ? Color.BLACK : Color.WHITE);
                }
            }
            return image;
        } catch (Exception e) {
            System.err.println("❌ Error al generar imagen QR: " + e.getMessage());
            return null;
        }
    }

    /**
     * Genera los códigos QR PNG de todos los productos ligados a la página de la cuenta
     * del vendedor (?tienda=<slug>&codigo=<qr>) en Desktop/QR_Sistema_de_Tienda/<slug>/.
     */
    public static int generarLoteQRParaCuenta(CuentaTienda cuenta, List<Producto> productos, String baseUrl) {
        if (cuenta == null || productos == null || productos.isEmpty()) return 0;
        String base = (baseUrl != null && !baseUrl.trim().isEmpty()) ? baseUrl.trim().replaceAll("/+$", "") : "http://localhost:8080";
        String slug = (cuenta.getSlugTienda() != null && !cuenta.getSlugTienda().isEmpty()) ? cuenta.getSlugTienda() : "tiendita";
        String slugEnc = URLEncoder.encode(slug, StandardCharsets.UTF_8);

        File outDir = new File(System.getProperty("user.home"), "Desktop/QR_Sistema_de_Tienda/" + slug);
        if (!outDir.exists()) outDir.mkdirs();

        QRCodeWriter writer = new QRCodeWriter();
        Map<EncodeHintType, Object> hints = new HashMap<>();
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.MARGIN, 1);

        int generados = 0;
        StringBuilder indice = new StringBuilder();
        indice.append("TIENDA: ").append(cuenta.getNombreTienda()).append("\n");
        indice.append("ENLACE PRINCIPAL: ").append(base).append("/?tienda=").append(slugEnc).append("\n");
        indice.append("------------------------------------------------------------\n");

        for (Producto p : productos) {
            if (p == null) continue;
            String codQr = (p.getCodigoQr() != null && !p.getCodigoQr().trim().isEmpty())
                    ? p.getCodigoQr().trim()
                    : p.getCodigoBarras();
            if (codQr == null || codQr.isEmpty()) continue;

            String urlProducto = base + "/?tienda=" + slugEnc + "&codigo=" + URLEncoder.encode(codQr, StandardCharsets.UTF_8);
            String fileName = codQr.replaceAll("[^A-Za-z0-9._-]", "_") + ".png";
            File pngOut = new File(outDir, fileName);
            try {
                BitMatrix matrix = writer.encode(urlProducto, BarcodeFormat.QR_CODE, 220, 220, hints);
                MatrixToImageWriter.writeToPath(matrix, "PNG", pngOut.toPath());
                generados++;
                indice.append(p.getNombre()).append(" -> ").append(urlProducto).append("\n");
            } catch (Exception ignored) {}
        }

        try {
            Files.writeString(new File(outDir, "ENLACES_QR_TIENDA.txt").toPath(), indice.toString(), StandardCharsets.UTF_8);
        } catch (Exception ignored) {}
        return generados;
    }
}
