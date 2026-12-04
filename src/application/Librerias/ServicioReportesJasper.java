package application.Librerias;

import application.reportes.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperPrintManager;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;

/**
 * Servicio centralizado para los 13 reportes obligatorios de JasperReports.
 */
public class ServicioReportesJasper {

    public static ObservableList<ReporteBase> obtenerCatalogoReportes() {
        return FXCollections.observableArrayList(
                // Inventario (4)
                new ReporteInventario("INV-01", "Inventario General", "inv_general.jrxml", false, false, true),
                new ReporteInventario("INV-02", "Inventario por Categoría", "inv_por_categoria.jrxml", true, false, false),
                new ReporteInventario("INV-03", "Inventario por Subcategoría", "inv_por_subcategoria.jrxml", true, true, false),
                new ReporteInventario("INV-04", "Productos con Bajo Stock", "inv_bajo_stock.jrxml", false, false, false),
                // Ventas (4)
                new ReporteVentas("VEN-01", "Ventas Diarias", "ventas_diarias.jrxml", true, false, 0),
                new ReporteVentas("VEN-02", "Ventas por Periodo", "ventas_por_periodo.jrxml", true, false, 0),
                new ReporteVentas("VEN-03", "Ventas por Categoría", "ventas_por_categoria.jrxml", true, true, 0),
                new ReporteVentas("VEN-04", "Productos Más Vendidos", "ventas_mas_vendidos.jrxml", true, false, 25),
                // Devoluciones (2)
                new ReporteDevoluciones("DEV-01", "Devoluciones por Periodo", "devoluciones_periodo.jrxml"),
                new ReporteDevoluciones("DEV-02", "Productos Devueltos", "devoluciones_productos.jrxml"),
                // Resumen Ejecutivo (3)
                new ReporteResumenEjecutivo("RES-01", "Ingresos por Periodo", "resumen_ingresos_periodo.jrxml", true),
                new ReporteResumenEjecutivo("RES-02", "Comparativo Mensual", "resumen_comparativo_mensual.jrxml", false),
                new ReporteResumenEjecutivo("RES-03", "Estadísticas Generales", "resumen_estadisticas.jrxml", false)
        );
    }

    public static Image convertirBufferedImageAFx(BufferedImage bi) {
        if (bi == null) return null;
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(bi, "png", baos);
            return new Image(new ByteArrayInputStream(baos.toByteArray()));
        } catch (Exception e) {
            return null;
        }
    }

    public static void abrirVisorNativo(JasperPrint print, String titulo) {
        if (print == null || print.getPages() == null || print.getPages().isEmpty()) return;
        javafx.application.Platform.runLater(() -> {
            Stage stage = new Stage();
            stage.setTitle("Vista Previa JasperReports — " + titulo);
            int total = print.getPages().size();
            final int[] idx = {0};

            ImageView iv = new ImageView();
            iv.setPreserveRatio(true);
            iv.setFitWidth(760);

            Label lblPag = new Label("Página 1 / " + total);
            lblPag.setStyle("-fx-font-weight: bold;");
            Button btnAnt = new Button("< Anterior");
            Button btnSig = new Button("Siguiente >");
            Button btnPdf = new Button("Guardar PDF");
            btnAnt.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
            btnSig.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);
            btnPdf.setMinWidth(javafx.scene.layout.Region.USE_PREF_SIZE);

            Runnable refrescar = () -> {
                try {
                    java.awt.Image img = JasperPrintManager.printPageToImage(print, idx[0], 1.5f);
                    BufferedImage bi = (img instanceof BufferedImage) ? (BufferedImage) img : null;
                    if (bi == null && img != null) {
                        bi = new BufferedImage(img.getWidth(null), img.getHeight(null), BufferedImage.TYPE_INT_RGB);
                        bi.getGraphics().drawImage(img, 0, 0, null);
                    }
                    iv.setImage(convertirBufferedImageAFx(bi));
                    lblPag.setText("Página " + (idx[0] + 1) + " / " + total);
                } catch (Exception ignored) {}
            };

            btnAnt.setOnAction(e -> { if (idx[0] > 0) { idx[0]--; refrescar.run(); } });
            btnSig.setOnAction(e -> { if (idx[0] < total - 1) { idx[0]++; refrescar.run(); } });
            btnPdf.setOnAction(e -> {
                try {
                    File out = new File(System.getProperty("user.home"),
                            "Desktop/Reportes_Sistema_de_Tienda/" + titulo.replaceAll("[^A-Za-z0-9]", "_") + ".pdf");
                    if (!out.getParentFile().exists()) out.getParentFile().mkdirs();
                    JasperExportManager.exportReportToPdfFile(print, out.getAbsolutePath());
                } catch (Exception ignored) {}
            });

            HBox top = new HBox(10, btnAnt, lblPag, btnSig, btnPdf);
            top.setAlignment(Pos.CENTER);
            top.setPadding(new Insets(10));
            top.setStyle("-fx-background-color: #f1f5f9;");

            ScrollPane sp = new ScrollPane(iv);
            sp.setFitToWidth(true);
            BorderPane root = new BorderPane(sp, top, null, null, null);
            refrescar.run();
            stage.setScene(new Scene(root, 840, 680));
            stage.show();
        });
    }

    public static File obtenerArchivoSalidaPdf(ReporteBase rep) {
        File dir = new File(System.getProperty("user.home"), "Desktop/Reportes_Sistema_de_Tienda");
        if (!dir.exists()) dir.mkdirs();
        String nombreLimpio = rep.getCodigo() + "_" + rep.getTitulo().replaceAll("[^A-Za-z0-9]", "_") + ".pdf";
        return new File(dir, nombreLimpio);
    }

    /**
     * Exporta los 13 reportes oficiales a Desktop/Reportes_Sistema_de_Tienda.
     */
    public static int exportarTodosLosReportes(java.sql.Connection con, java.time.LocalDate ini, java.time.LocalDate fin, String nombreTienda) {
        if (con == null) return 0;
        int ok = 0;
        for (ReporteBase rep : obtenerCatalogoReportes()) {
            rep.setFiltros(ini, fin, 0, "Todas", 0, "Todas");
            if (nombreTienda != null && !nombreTienda.isEmpty()) {
                rep.setNombreEmpresa(nombreTienda);
            }
            if (rep.exportarPDF(con, obtenerArchivoSalidaPdf(rep))) {
                ok++;
            }
        }
        return ok;
    }
}
