package application.Librerias;

import application.modelo.Producto;
import application.modelo.ServidorQR;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.*;

import java.awt.Color;
import java.awt.Desktop;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileOutputStream;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;

public class ImpresorEtiquetasPDF {

    private static final DecimalFormat DF = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));

    private static final Font FONT_TIENDA = new Font(Font.HELVETICA, 7, Font.BOLD, new Color(15, 23, 42));
    private static final Font FONT_NOMBRE = new Font(Font.HELVETICA, 9.5f, Font.BOLD, new Color(15, 23, 42));
    private static final Font FONT_CONTENIDO = new Font(Font.HELVETICA, 8, Font.NORMAL, new Color(100, 116, 139));
    private static final Font FONT_PRECIO = new Font(Font.HELVETICA, 16, Font.BOLD, new Color(21, 128, 61));
    private static final Font FONT_CODIGO = new Font(Font.COURIER, 7, Font.BOLD, new Color(71, 85, 105));

    private static String construirUrlQR(String rutaBaseUrl, String codigoQr) {
        String base = (rutaBaseUrl != null && !rutaBaseUrl.trim().isEmpty())
                ? rutaBaseUrl.trim() : ServidorQR.obtenerUrlBase();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        String cod = (codigoQr != null) ? java.net.URLEncoder.encode(codigoQr.trim(), java.nio.charset.StandardCharsets.UTF_8) : "";
        String slug = java.net.URLEncoder.encode(ServidorQR.obtenerSlugActivo(), java.nio.charset.StandardCharsets.UTF_8);
        return base + "/?tienda=" + slug + "&codigo=" + cod;
    }

    private static String nombreTiendaMayusculas() {
        return ServidorQR.getCuentaActiva().getNombreTienda().toUpperCase(Locale.ROOT);
    }

    /**
     * Genera un archivo PDF tamaño Carta con cuadrícula de etiquetas (cenefas) listas para recortar.
     */
    public static File generarPlanillaCarta(List<Producto> productos, String rutaBaseUrl) {
        try {
            File tempPdf = new File(System.getProperty("user.home") + "/Desktop", "Etiquetas_Cenefas_Tiendita.pdf");
            Document document = new Document(PageSize.LETTER, 20, 20, 25, 25);
            PdfWriter.getInstance(document, new FileOutputStream(tempPdf));
            document.open();

            Paragraph titulo = new Paragraph(nombreTiendaMayusculas() + " — CENEFAS Y ETIQUETAS DE PRECIO CON QR", 
                    new Font(Font.HELVETICA, 12, Font.BOLD, new Color(30, 58, 138)));
            titulo.setAlignment(Element.ALIGN_CENTER);
            titulo.setSpacingAfter(15);
            document.add(titulo);

            PdfPTable table = new PdfPTable(3);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{1f, 1f, 1f});

            for (Producto p : productos) {
                PdfPCell cell = crearCeldaCenefa(p, rutaBaseUrl);
                table.addCell(cell);
            }

            int resto = productos.size() % 3;
            if (resto != 0) {
                for (int i = 0; i < (3 - resto); i++) {
                    PdfPCell emptyCell = new PdfPCell();
                    emptyCell.setBorder(Rectangle.NO_BORDER);
                    table.addCell(emptyCell);
                }
            }

            document.add(table);
            document.close();

            abrirArchivo(tempPdf);
            return tempPdf;
        } catch (Exception e) {
            System.err.println("❌ Error al generar planilla PDF: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Genera un PDF de cenefa individual para un solo producto.
     */
    public static File generarCenefaIndividual(Producto producto, String rutaBaseUrl) {
        try {
            File tempPdf = new File(System.getProperty("user.home") + "/Desktop", 
                    "Etiqueta_" + producto.getCodigoQr() + ".pdf");
            Document document = new Document(PageSize.LETTER, 30, 30, 30, 30);
            PdfWriter.getInstance(document, new FileOutputStream(tempPdf));
            document.open();

            Paragraph titulo = new Paragraph("ETIQUETA DE PRECIO INDIVIDUAL CON QR", 
                    new Font(Font.HELVETICA, 11, Font.BOLD, new Color(30, 58, 138)));
            titulo.setAlignment(Element.ALIGN_CENTER);
            titulo.setSpacingAfter(15);
            document.add(titulo);

            PdfPTable table = new PdfPTable(1);
            table.setWidthPercentage(50);
            table.setHorizontalAlignment(Element.ALIGN_CENTER);
            table.addCell(crearCeldaCenefa(producto, rutaBaseUrl));

            document.add(table);
            document.close();

            abrirArchivo(tempPdf);
            return tempPdf;
        } catch (Exception e) {
            System.err.println("❌ Error al generar etiqueta individual: " + e.getMessage());
            return null;
        }
    }

    /**
     * Genera formato de ticket térmico continuo (80mm) con nombre, precio y QR.
     */
    public static File generarTicketTermico(List<Producto> productos, String rutaBaseUrl) {
        try {
            File tempPdf = new File(System.getProperty("user.home") + "/Desktop", "Tickets_Termicos_Precios_QR.pdf");
            float anchoTicket = 216f;
            float altoPorProducto = 190f;
            float altoTotal = Math.max(altoPorProducto * productos.size(), 200f);

            Rectangle tamanoRollo = new Rectangle(anchoTicket, altoTotal);
            Document document = new Document(tamanoRollo, 10, 10, 10, 10);
            PdfWriter.getInstance(document, new FileOutputStream(tempPdf));
            document.open();

            for (Producto p : productos) {
                Paragraph pTienda = new Paragraph("🏪 " + nombreTiendaMayusculas(), new Font(Font.HELVETICA, 9, Font.BOLD));
                pTienda.setAlignment(Element.ALIGN_CENTER);
                document.add(pTienda);

                Paragraph pNombre = new Paragraph(p.getNombre(), new Font(Font.HELVETICA, 11, Font.BOLD));
                pNombre.setAlignment(Element.ALIGN_CENTER);
                document.add(pNombre);

                String cont = (p.getContenidoNeto() != null && !p.getContenidoNeto().isEmpty()) ? p.getContenidoNeto() : "";
                if (!cont.isEmpty()) {
                    Paragraph pCont = new Paragraph(cont, new Font(Font.HELVETICA, 8, Font.NORMAL));
                    pCont.setAlignment(Element.ALIGN_CENTER);
                    document.add(pCont);
                }

                double precioVal = 0.0;
                try { precioVal = Double.parseDouble(p.getPrecioVenta()); } catch (Exception ignored) {}
                Paragraph pPrecio = new Paragraph("$" + DF.format(precioVal), 
                        new Font(Font.HELVETICA, 20, Font.BOLD, new Color(21, 128, 61)));
                pPrecio.setAlignment(Element.ALIGN_CENTER);
                document.add(pPrecio);

                String urlQR = construirUrlQR(rutaBaseUrl, p.getCodigoQr());
                BufferedImage bi = generarImagenQR(urlQR, 110, 110);
                if (bi != null) {
                    Image pdfImg = Image.getInstance(bi, null);
                    pdfImg.setAlignment(Element.ALIGN_CENTER);
                    pdfImg.scaleToFit(95, 95);
                    document.add(pdfImg);
                }

                Paragraph pCodigo = new Paragraph(p.getCodigoBarras(), new Font(Font.COURIER, 8, Font.BOLD));
                pCodigo.setAlignment(Element.ALIGN_CENTER);
                document.add(pCodigo);

                Paragraph pCorte = new Paragraph("- - - - - - - - - - - - - - - - - - - - - - - -", 
                        new Font(Font.COURIER, 8, Font.NORMAL, Color.GRAY));
                pCorte.setAlignment(Element.ALIGN_CENTER);
                pCorte.setSpacingAfter(14);
                document.add(pCorte);
            }

            document.close();
            abrirArchivo(tempPdf);
            return tempPdf;
        } catch (Exception e) {
            System.err.println("❌ Error al generar ticket térmico: " + e.getMessage());
            return null;
        }
    }

    /**
     * Genera ticket termico individual (80mm) para un solo producto seleccionado con su nombre, precio grande y QR.
     */
    public static File generarTicketTermicoIndividual(Producto producto, String rutaBaseUrl) {
        if (producto == null) return null;
        try {
            String safeId = (producto.getCodigoQr() != null && !producto.getCodigoQr().isEmpty())
                    ? producto.getCodigoQr()
                    : producto.getCodigoBarras();
            safeId = safeId.replaceAll("[^A-Za-z0-9_\\-]", "_");
            File tempPdf = new File(System.getProperty("user.home") + "/Desktop", "Ticket_Termico_" + safeId + ".pdf");
            float anchoTicket = 216f;
            float altoTotal = 210f;

            Rectangle tamanoTicket = new Rectangle(anchoTicket, altoTotal);
            Document document = new Document(tamanoTicket, 10, 10, 8, 8);
            PdfWriter.getInstance(document, new FileOutputStream(tempPdf));
            document.open();

            Paragraph pTienda = new Paragraph("🏪 " + nombreTiendaMayusculas(), new Font(Font.HELVETICA, 9, Font.BOLD));
            pTienda.setAlignment(Element.ALIGN_CENTER);
            document.add(pTienda);

            Paragraph pSub = new Paragraph("PRECIO OFICIAL Y CÓDIGO QR", new Font(Font.HELVETICA, 7, Font.NORMAL, Color.DARK_GRAY));
            pSub.setAlignment(Element.ALIGN_CENTER);
            pSub.setSpacingAfter(4);
            document.add(pSub);

            Paragraph pNombre = new Paragraph(producto.getNombre(), new Font(Font.HELVETICA, 11, Font.BOLD));
            pNombre.setAlignment(Element.ALIGN_CENTER);
            document.add(pNombre);

            String cont = (producto.getContenidoNeto() != null && !producto.getContenidoNeto().isEmpty()) ? producto.getContenidoNeto() : "";
            if (!cont.isEmpty()) {
                Paragraph pCont = new Paragraph(cont, new Font(Font.HELVETICA, 8, Font.NORMAL));
                pCont.setAlignment(Element.ALIGN_CENTER);
                document.add(pCont);
            }

            double precioVal = 0.0;
            try { precioVal = Double.parseDouble(producto.getPrecioVenta()); } catch (Exception ignored) {}
            Paragraph pPrecio = new Paragraph("$" + DF.format(precioVal),
                    new Font(Font.HELVETICA, 22, Font.BOLD, new Color(21, 128, 61)));
            pPrecio.setAlignment(Element.ALIGN_CENTER);
            document.add(pPrecio);

            String urlQR = construirUrlQR(rutaBaseUrl, producto.getCodigoQr());
            BufferedImage bi = generarImagenQR(urlQR, 110, 110);
            if (bi != null) {
                Image pdfImg = Image.getInstance(bi, null);
                pdfImg.setAlignment(Element.ALIGN_CENTER);
                pdfImg.scaleToFit(95, 95);
                document.add(pdfImg);
            }

            Paragraph pCodigo = new Paragraph(producto.getCodigoBarras() + " • " + producto.getCodigoQr(), new Font(Font.COURIER, 7.5f, Font.BOLD));
            pCodigo.setAlignment(Element.ALIGN_CENTER);
            document.add(pCodigo);

            Paragraph pCorte = new Paragraph("- - - - - - - - - - - - - - - - - - - - - - - -",
                    new Font(Font.COURIER, 8, Font.NORMAL, Color.GRAY));
            pCorte.setAlignment(Element.ALIGN_CENTER);
            document.add(pCorte);

            document.close();
            abrirArchivo(tempPdf);
            return tempPdf;
        } catch (Exception e) {
            System.err.println("❌ Error al generar ticket termico individual: " + e.getMessage());
            return null;
        }
    }


    private static PdfPCell crearCeldaCenefa(Producto p, String rutaBaseUrl) {
        PdfPCell cell = new PdfPCell();
        cell.setPadding(8);
        cell.setBorderColor(new Color(203, 213, 225));
        cell.setBorderWidth(1f);
        cell.setBackgroundColor(Color.WHITE);

        try {
            PdfPTable innerTable = new PdfPTable(2);
            innerTable.setWidthPercentage(100);
            innerTable.setWidths(new float[]{1.5f, 1f});

            PdfPCell cTexto = new PdfPCell();
            cTexto.setBorder(Rectangle.NO_BORDER);

            cTexto.addElement(new Paragraph(nombreTiendaMayusculas(), FONT_TIENDA));
            cTexto.addElement(new Paragraph(p.getNombre(), FONT_NOMBRE));

            String cont = (p.getContenidoNeto() != null && !p.getContenidoNeto().isEmpty()) ? "Cont. " + p.getContenidoNeto() : "";
            cTexto.addElement(new Paragraph(cont, FONT_CONTENIDO));

            double precioVal = 0.0;
            try { precioVal = Double.parseDouble(p.getPrecioVenta()); } catch (Exception ignored) {}
            Paragraph precio = new Paragraph("$" + DF.format(precioVal), FONT_PRECIO);
            cTexto.addElement(precio);

            cTexto.addElement(new Paragraph("Cód: " + p.getCodigoBarras(), FONT_CODIGO));

            PdfPCell cQR = new PdfPCell();
            cQR.setBorder(Rectangle.NO_BORDER);
            cQR.setHorizontalAlignment(Element.ALIGN_CENTER);
            cQR.setVerticalAlignment(Element.ALIGN_MIDDLE);

            String urlQR = construirUrlQR(rutaBaseUrl, p.getCodigoQr());
            BufferedImage bi = generarImagenQR(urlQR, 120, 120);
            if (bi != null) {
                Image pdfImg = Image.getInstance(bi, null);
                pdfImg.setAlignment(Element.ALIGN_CENTER);
                pdfImg.scaleToFit(68, 68);
                cQR.addElement(pdfImg);
            }

            Paragraph escanea = new Paragraph("Escanea precio", new Font(Font.HELVETICA, 6, Font.BOLD, new Color(37, 99, 235)));
            escanea.setAlignment(Element.ALIGN_CENTER);
            cQR.addElement(escanea);

            innerTable.addCell(cTexto);
            innerTable.addCell(cQR);

            cell.addElement(innerTable);
        } catch (Exception ex) {
            cell.addElement(new Paragraph(p.getNombre() + " - $" + p.getPrecioVenta()));
        }

        return cell;
    }

    private static BufferedImage generarImagenQR(String texto, int ancho, int alto) {
        try {
            QRCodeWriter qrCodeWriter = new QRCodeWriter();
            BitMatrix bitMatrix = qrCodeWriter.encode(texto, BarcodeFormat.QR_CODE, ancho, alto);
            return MatrixToImageWriter.toBufferedImage(bitMatrix);
        } catch (Exception e) {
            System.err.println("Error generando imagen QR para PDF: " + e.getMessage());
            return null;
        }
    }

    private static void abrirArchivo(File archivo) {
        try {
            if (Desktop.isDesktopSupported() && archivo != null && archivo.exists()) {
                Desktop.getDesktop().open(archivo);
            }
        } catch (Exception e) {
            System.err.println("⚠️ No se pudo abrir el archivo automáticamente: " + e.getMessage());
        }
    }
}
