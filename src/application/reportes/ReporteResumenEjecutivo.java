package application.reportes;

import java.util.Map;

public class ReporteResumenEjecutivo extends ReporteBase {

    public ReporteResumenEjecutivo(String codigo, String titulo, String archivoJrxml, boolean requiereFechas) {
        super(codigo, titulo, "Resumen Ejecutivo", archivoJrxml, requiereFechas, false, false);
    }

    @Override
    protected void agregarParametrosEspecificos(Map<String, Object> params) {
        params.put("P_NIVEL_GERENCIAL", "DIRECCIÓN GENERAL");
    }
}
