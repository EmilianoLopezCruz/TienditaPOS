package application.reportes;

import net.sf.jasperreports.engine.*;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * Clase abstracta base para la representación POO de reportes JasperReports.
 * Implementa el contrato ExportablePDF y encapsula compilación .jrxml, parámetros,
 * conexión JDBC directa a SQL Server, vista previa y exportación PDF.
 */
public abstract class ReporteBase implements ExportablePDF {

    protected String codigo;
    protected String titulo;
    protected String categoriaReporte;
    protected String archivoJrxml;
    protected boolean requiereFechas;
    protected boolean requiereCategoria;
    protected boolean requiereSubcategoria;

    protected LocalDate fechaInicio = LocalDate.now().minusMonths(3);
    protected LocalDate fechaFin = LocalDate.now();
    protected Integer idCategoria = 0;
    protected String nombreCategoria = "Todas";
    protected Integer idSubcategoria = 0;
    protected String nombreSubcategoria = "Todas";
    protected String nombreEmpresa = "TIENDITA DE LA ESQUINA — PUNTO DE VENTA";

    public ReporteBase(String codigo, String titulo, String categoriaReporte, String archivoJrxml,
                       boolean requiereFechas, boolean requiereCategoria, boolean requiereSubcategoria) {
        this.codigo = codigo;
        this.titulo = titulo;
        this.categoriaReporte = categoriaReporte;
        this.archivoJrxml = archivoJrxml;
        this.requiereFechas = requiereFechas;
        this.requiereCategoria = requiereCategoria;
        this.requiereSubcategoria = requiereSubcategoria;
    }

    @Override
    public String getTitulo() { return titulo; }
    public String getCodigo() { return codigo; }
    public String getCategoriaReporte() { return categoriaReporte; }
    public String getArchivoJrxml() { return archivoJrxml; }
    public boolean isRequiereFechas() { return requiereFechas; }
    public boolean isRequiereCategoria() { return requiereCategoria; }
    public boolean isRequiereSubcategoria() { return requiereSubcategoria; }

    public void setFiltros(LocalDate fechaInicio, LocalDate fechaFin,
                           Integer idCategoria, String nombreCategoria,
                           Integer idSubcategoria, String nombreSubcategoria) {
        this.fechaInicio = (fechaInicio != null) ? fechaInicio : LocalDate.now().minusMonths(3);
        this.fechaFin = (fechaFin != null) ? fechaFin : LocalDate.now();
        this.idCategoria = (idCategoria != null) ? idCategoria : 0;
        this.nombreCategoria = (nombreCategoria != null && !nombreCategoria.isEmpty()) ? nombreCategoria : "Todas";
        this.idSubcategoria = (idSubcategoria != null) ? idSubcategoria : 0;
        this.nombreSubcategoria = (nombreSubcategoria != null && !nombreSubcategoria.isEmpty()) ? nombreSubcategoria : "Todas";
    }

    public void setNombreEmpresa(String nombreEmpresa) {
        if (nombreEmpresa != null && !nombreEmpresa.trim().isEmpty()) {
            this.nombreEmpresa = nombreEmpresa.trim().toUpperCase() + " — PUNTO DE VENTA";
        }
    }

    /**
     * Construye el mapa estándar de parámetros para el .jrxml y delega
     * los parámetros específicos a la subclase concreta.
     */
    public Map<String, Object> construirParametros() {
        Map<String, Object> params = new HashMap<>();
        params.put("P_TITULO", titulo);
        params.put("P_EMPRESA", nombreEmpresa);
        params.put("P_FECHA_INICIO", java.sql.Date.valueOf(fechaInicio));
        params.put("P_FECHA_FIN", java.sql.Date.valueOf(fechaFin));
        params.put("P_ID_CATEGORIA", idCategoria);
        params.put("P_ID_SUBCATEGORIA", idSubcategoria);
        params.put("P_FILTRO_DESC", construirDescripcionFiltro());
        params.put("P_LOGO_PATH", resolverRutaLogo());
        agregarParametrosEspecificos(params);
        return params;
    }

    protected abstract void agregarParametrosEspecificos(Map<String, Object> params);

    protected String construirDescripcionFiltro() {
        StringBuilder sb = new StringBuilder();
        if (requiereFechas) {
            sb.append("Periodo: ").append(fechaInicio).append(" al ").append(fechaFin);
        }
        if (requiereCategoria) {
            if (sb.length() > 0) sb.append("  |  ");
            sb.append("Categoría: ").append(nombreCategoria);
        }
        if (requiereSubcategoria) {
            if (sb.length() > 0) sb.append("  |  ");
            sb.append("Subcategoría: ").append(nombreSubcategoria);
        }
        return sb.length() == 0 ? "Consulta general del sistema" : sb.toString();
    }

    private String resolverRutaLogo() {
        File f1 = new File("src/application/recursos/logo_tiendita.png");
        if (f1.exists()) return f1.getAbsolutePath();
        File f2 = new File("bin/application/recursos/logo_tiendita.png");
        if (f2.exists()) return f2.getAbsolutePath();
        return "";
    }

    protected InputStream abrirJrxml() throws Exception {
        String rutaRecurso = "/application/reportes/" + archivoJrxml;
        InputStream is = ReporteBase.class.getResourceAsStream(rutaRecurso);
        if (is != null) return is;
        File local = new File("src/application/reportes/" + archivoJrxml);
        if (local.exists()) return new java.io.FileInputStream(local);
        throw new IllegalStateException("No se encontró la plantilla JRXML: " + archivoJrxml);
    }

    public JasperPrint generarJasperPrint(Connection conexionBD) throws Exception {
        if (conexionBD == null) {
            throw new IllegalStateException(
                    "Se requiere conexión JDBC activa a SQL Server para generar el reporte '" + titulo + "'.");
        }
        try (InputStream is = abrirJrxml()) {
            JasperReport jasperReport = JasperCompileManager.compileReport(is);
            Map<String, Object> params = construirParametros();
            return JasperFillManager.fillReport(jasperReport, params, conexionBD);
        }
    }

    public BufferedImage renderizarPaginaPreview(JasperPrint print, int pageIndex, float zoom) throws Exception {
        java.awt.Image img = JasperPrintManager.printPageToImage(print, pageIndex, zoom);
        if (img instanceof BufferedImage) {
            return (BufferedImage) img;
        }
        BufferedImage bi = new BufferedImage(img.getWidth(null), img.getHeight(null), BufferedImage.TYPE_INT_RGB);
        bi.getGraphics().drawImage(img, 0, 0, null);
        return bi;
    }

    @Override
    public boolean exportarPDF(Connection conexionBD, File archivoDestino) {
        try {
            JasperPrint print = generarJasperPrint(conexionBD);
            JasperExportManager.exportReportToPdfFile(print, archivoDestino.getAbsolutePath());
            return true;
        } catch (Exception e) {
            System.err.println("❌ Error exportando reporte JasperReports (" + titulo + "): " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public String toString() {
        return "[" + categoriaReporte + "] " + titulo;
    }
}
