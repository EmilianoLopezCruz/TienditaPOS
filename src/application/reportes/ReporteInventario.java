package application.reportes;

import java.util.Map;

public class ReporteInventario extends ReporteBase {
    private boolean incluirInactivos;

    public ReporteInventario(String codigo, String titulo, String archivoJrxml,
                             boolean requiereCategoria, boolean requiereSubcategoria, boolean incluirInactivos) {
        super(codigo, titulo, "Inventario", archivoJrxml, false, requiereCategoria, requiereSubcategoria);
        this.incluirInactivos = incluirInactivos;
    }

    @Override
    protected void agregarParametrosEspecificos(Map<String, Object> params) {
        params.put("P_INCLUIR_INACTIVOS", incluirInactivos ? 1 : 0);
    }
}
