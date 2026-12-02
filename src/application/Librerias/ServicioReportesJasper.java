package application.Librerias;

import application.reportes.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.image.Image;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.view.JasperViewer;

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
        if (print == null) return;
        javax.swing.SwingUtilities.invokeLater(() -> {
            JasperViewer viewer = new JasperViewer(print, false);
            viewer.setTitle("Vista Previa JasperReports — " + titulo);
            viewer.setVisible(true);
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
