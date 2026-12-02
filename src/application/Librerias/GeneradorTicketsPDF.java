package application.Librerias;

import application.modelo.DetalleVenta;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import java.awt.Desktop;
import java.io.File;
import java.io.FileOutputStream;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import java.util.Locale;

/**
 * Generador profesional de Tickets de Venta y Comprobantes de Devolución en PDF.
 */
public class GeneradorTicketsPDF {

    private static final DecimalFormat DF = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
    private static final Font F_TITULO = new Font(Font.COURIER, 11, Font.BOLD, Color.BLACK);
    private static final Font F_SUB = new Font(Font.COURIER, 8, Font.NORMAL, Color.DARK_GRAY);
    private static final Font F_BODY = new Font(Font.COURIER, 8.5f, Font.NORMAL, Color.BLACK);
    private static final Font F_BOLD = new Font(Font.COURIER, 8.5f, Font.BOLD, Color.BLACK);
    private static final Font F_TOTAL = new Font(Font.COURIER, 10.5f, Font.BOLD, new Color(15, 23, 42));

    public static File generarTicketVenta(int folio, String fechaHora, String metodoPago,
                                          List<DetalleVenta> items, double subtotalBase,
                                          double iva, double descuento, double totalFinal,
                                          double pagado, double cambio, boolean abrirAutomatico) {
        try {
            File outDir = new File(System.getProperty("user.home"), "Desktop/Tickets_Sistema_de_Tienda");
            if (!outDir.exists()) outDir.mkdirs();
            File pdfFile = new File(outDir, "Ticket_Venta_" + folio + ".pdf");

            // Formato rollo térmico 80mm (226 pt de ancho)
            Rectangle pageSize = new Rectangle(226f, 520f);
            Document doc = new Document(pageSize, 12f, 12f, 14f, 14f);
            PdfWriter.getInstance(doc, new FileOutputStream(pdfFile));
            doc.open();

            Paragraph pTienda = new Paragraph("TIENDITA DE LA ESQUINA\n", F_TITULO);
            pTienda.setAlignment(Element.ALIGN_CENTER);
            doc.add(pTienda);

            Paragraph pMeta = new Paragraph(
                    "Ticket de Venta Folio #" + folio + "\n"
                    + "Fecha: " + fechaHora + "\n"
                    + "Método: " + metodoPago + "\n"
                    + "-----------------------------------\n",
                    F_SUB
            );
            pMeta.setAlignment(Element.ALIGN_CENTER);
            doc.add(pMeta);

            PdfPTable tabla = new PdfPTable(3);
            tabla.setWidthPercentage(100);
            tabla.setWidths(new float[]{1.1f, 3.2f, 1.7f});

            agregarCelda(tabla, "CANT", F_BOLD, Element.ALIGN_LEFT);
            agregarCelda(tabla, "ARTÍCULO", F_BOLD, Element.ALIGN_LEFT);
            agregarCelda(tabla, "IMPORTE", F_BOLD, Element.ALIGN_RIGHT);

            for (DetalleVenta d : items) {
                agregarCelda(tabla, String.valueOf(d.getCantidad()), F_BODY, Element.ALIGN_LEFT);
                agregarCelda(tabla, d.getNombre(), F_BODY, Element.ALIGN_LEFT);
                agregarCelda(tabla, "$" + DF.format(d.getSubtotal()), F_BODY, Element.ALIGN_RIGHT);
            }
            doc.add(tabla);

            Paragraph pSep = new Paragraph("-----------------------------------\n", F_SUB);
            pSep.setAlignment(Element.ALIGN_CENTER);
            doc.add(pSep);

            PdfPTable totales = new PdfPTable(2);
            totales.setWidthPercentage(100);
            totales.setWidths(new float[]{2.5f, 1.5f});

            agregarFilaTotal(totales, "Subtotal (sin IVA):", "$" + DF.format(subtotalBase), F_BODY);
            agregarFilaTotal(totales, "IVA (16%):", "$" + DF.format(iva), F_BODY);
            if (descuento > 0.001) {
                agregarFilaTotal(totales, "Descuento Promos:", "-$" + DF.format(descuento), F_BOLD);
            }
            agregarFilaTotal(totales, "TOTAL A PAGAR:", "$" + DF.format(totalFinal), F_TOTAL);
            agregarFilaTotal(totales, "Recibido:", "$" + DF.format(pagado), F_BODY);
            agregarFilaTotal(totales, "Cambio:", "$" + DF.format(cambio), F_BOLD);
            doc.add(totales);

            Paragraph pPie = new Paragraph(
                    "\n-----------------------------------\n¡Gracias por su compra!\nSistema de Tienda • FIT-UAT\n",
                    F_SUB
            );
            pPie.setAlignment(Element.ALIGN_CENTER);
            doc.add(pPie);

            doc.close();
            if (abrirAutomatico && Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(pdfFile);
            }
            return pdfFile;
        } catch (Exception e) {
            System.err.println("❌ Error al generar ticket PDF: " + e.getMessage());
            return null;
        }
    }

    public static File generarComprobanteDevolucion(int idDevolucion, int folioVenta, String fechaHora,
                                                    String tipo, String motivo,
                                                    List<String[]> itemsDevueltos, double totalReembolsado) {
        try {
            File outDir = new File(System.getProperty("user.home"), "Desktop/Tickets_Sistema_de_Tienda");
            if (!outDir.exists()) outDir.mkdirs();
            File pdfFile = new File(outDir, "Comprobante_Devolucion_" + idDevolucion + ".pdf");

            Document doc = new Document(PageSize.LETTER, 36, 36, 36, 36);
            PdfWriter.getInstance(doc, new FileOutputStream(pdfFile));
            doc.open();

            Font fH = new Font(Font.HELVETICA, 16, Font.BOLD, new Color(15, 23, 42));
            Font fS = new Font(Font.HELVETICA, 10, Font.NORMAL, new Color(71, 85, 105));
            Font fB = new Font(Font.HELVETICA, 10, Font.BOLD, Color.BLACK);

            Paragraph h = new Paragraph("COMPROBANTE OFICIAL DE DEVOLUCIÓN\nTIENDITA DE LA ESQUINA", fH);
            h.setAlignment(Element.ALIGN_CENTER);
            h.setSpacingAfter(12);
            doc.add(h);

            doc.add(new Paragraph("ID Devolución: #" + idDevolucion + "    |    Folio Venta Original: #" + folioVenta, fB));
            doc.add(new Paragraph("Fecha y Hora: " + fechaHora + "    |    Tipo: DEVOLUCIÓN " + tipo, fS));
            Paragraph mot = new Paragraph("Motivo: " + motivo, fS);
            mot.setSpacingAfter(14);
            doc.add(mot);

            PdfPTable tabla = new PdfPTable(4);
            tabla.setWidthPercentage(100);
            tabla.setWidths(new float[]{3.5f, 1.0f, 1.3f, 1.5f});
            agregarCeldaEncabezado(tabla, "Producto");
            agregarCeldaEncabezado(tabla, "Cant.");
            agregarCeldaEncabezado(tabla, "P. Unit.");
            agregarCeldaEncabezado(tabla, "Reembolso");

            for (String[] row : itemsDevueltos) {
                agregarCeldaTabla(tabla, row[0], Element.ALIGN_LEFT);
                agregarCeldaTabla(tabla, row[1], Element.ALIGN_CENTER);
                agregarCeldaTabla(tabla, "$" + row[2], Element.ALIGN_RIGHT);
                agregarCeldaTabla(tabla, "$" + row[3], Element.ALIGN_RIGHT);
            }
            doc.add(tabla);

            Paragraph pTot = new Paragraph("\nTOTAL REEMBOLSADO AL CLIENTE: $" + DF.format(totalReembolsado) + " MXN", fH);
            pTot.setAlignment(Element.ALIGN_RIGHT);
            pTot.setSpacingBefore(12);
            doc.add(pTot);

            Paragraph pInfo = new Paragraph("\nNota: Las existencias fueron reintegradas automáticamente al inventario.", fS);
            doc.add(pInfo);

            doc.close();
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(pdfFile);
            }
            return pdfFile;
        } catch (Exception e) {
            System.err.println("❌ Error al generar comprobante de devolución: " + e.getMessage());
            return null;
        }
    }

    private static void agregarCelda(PdfPTable t, String txt, Font f, int align) {
        PdfPCell c = new PdfPCell(new Phrase(txt, f));
        c.setBorder(Rectangle.NO_BORDER);
        c.setHorizontalAlignment(align);
        c.setPadding(2f);
        t.addCell(c);
    }

    private static void agregarFilaTotal(PdfPTable t, String lbl, String val, Font f) {
        agregarCelda(t, lbl, f, Element.ALIGN_LEFT);
        agregarCelda(t, val, f, Element.ALIGN_RIGHT);
    }

    private static void agregarCeldaEncabezado(PdfPTable t, String txt) {
        PdfPCell c = new PdfPCell(new Phrase(txt, new Font(Font.HELVETICA, 10, Font.BOLD, Color.WHITE)));
        c.setBackgroundColor(new Color(15, 23, 42));
        c.setPadding(6f);
        t.addCell(c);
    }

    private static void agregarCeldaTabla(PdfPTable t, String txt, int align) {
        PdfPCell c = new PdfPCell(new Phrase(txt, new Font(Font.HELVETICA, 9.5f, Font.NORMAL, Color.BLACK)));
        c.setHorizontalAlignment(align);
        c.setPadding(5f);
        t.addCell(c);
    }
}
