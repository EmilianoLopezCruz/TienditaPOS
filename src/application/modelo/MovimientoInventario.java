package application.modelo;

import java.util.Objects;

public class MovimientoInventario {
    private String idMovimiento;
    private String fechaHora;
    private String codigoBarras;
    private String producto;
    private String tipoMovimiento;
    private String cantidad;
    private String stockAnterior;
    private String stockNuevo;
    private String costoPerdida;
    private String motivo;

    public MovimientoInventario(String idMovimiento, String fechaHora, String codigoBarras, String producto,
                                String tipoMovimiento, String cantidad, String stockAnterior, String stockNuevo,
                                String costoPerdida, String motivo) {
        this.idMovimiento = idMovimiento;
        this.fechaHora = fechaHora;
        this.codigoBarras = codigoBarras;
        this.producto = producto;
        this.tipoMovimiento = tipoMovimiento;
        this.cantidad = cantidad;
        this.stockAnterior = stockAnterior;
        this.stockNuevo = stockNuevo;
        this.costoPerdida = costoPerdida;
        this.motivo = motivo;
    }

    public String getIdMovimiento() { return idMovimiento; }
    public void setIdMovimiento(String idMovimiento) { this.idMovimiento = idMovimiento; }

    public String getFechaHora() { return fechaHora; }
    public void setFechaHora(String fechaHora) { this.fechaHora = fechaHora; }

    public String getCodigoBarras() { return codigoBarras; }
    public void setCodigoBarras(String codigoBarras) { this.codigoBarras = codigoBarras; }

    public String getProducto() { return producto; }
    public void setProducto(String producto) { this.producto = producto; }

    public String getTipoMovimiento() { return tipoMovimiento; }
    public void setTipoMovimiento(String tipoMovimiento) { this.tipoMovimiento = tipoMovimiento; }

    public String getCantidad() { return cantidad; }
    public void setCantidad(String cantidad) { this.cantidad = cantidad; }

    public String getStockAnterior() { return stockAnterior; }
    public void setStockAnterior(String stockAnterior) { this.stockAnterior = stockAnterior; }

    public String getStockNuevo() { return stockNuevo; }
    public void setStockNuevo(String stockNuevo) { this.stockNuevo = stockNuevo; }

    public String getCostoPerdida() { return costoPerdida; }
    public void setCostoPerdida(String costoPerdida) { this.costoPerdida = costoPerdida; }

    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }

    @Override
    public int hashCode() {
        return Objects.hash(idMovimiento);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        MovimientoInventario other = (MovimientoInventario) obj;
        return Objects.equals(idMovimiento, other.idMovimiento);
    }
}
