package application.reportes;

import java.util.Map;

public class ReporteVentas extends ReporteBase {
    private int limiteTop;

    public ReporteVentas(String codigo, String titulo, String archivoJrxml,
                         boolean requiereFechas, boolean requiereCategoria, int limiteTop) {
        super(codigo, titulo, "Ventas", archivoJrxml, requiereFechas, requiereCategoria, false);
        this.limiteTop = limiteTop;
    }

    @Override
    protected void agregarParametrosEspecificos(Map<String, Object> params) {
        params.put("P_TOP", limiteTop);
    }
}
