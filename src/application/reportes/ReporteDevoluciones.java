package application.reportes;

import java.util.Map;

public class ReporteDevoluciones extends ReporteBase {

    public ReporteDevoluciones(String codigo, String titulo, String archivoJrxml) {
        super(codigo, titulo, "Devoluciones", archivoJrxml, true, false, false);
    }

    @Override
    protected void agregarParametrosEspecificos(Map<String, Object> params) {
        params.put("P_MODULO", "GESTIÓN DE DEVOLUCIONES");
    }
}
