package application.modelo;

import java.util.Objects;

public class Devolucion {
    private String idDevolucion, folioVenta, fechaHora, tipoDevolucion, montoReembolsado, motivo, producto, cantidad;

    public Devolucion(String idDevolucion, String folioVenta, String fechaHora, String tipoDevolucion,
                      String montoReembolsado, String motivo, String producto, String cantidad) {
        this.idDevolucion = idDevolucion;
        this.folioVenta = folioVenta;
        this.fechaHora = fechaHora;
        this.tipoDevolucion = tipoDevolucion;
        this.montoReembolsado = montoReembolsado;
        this.motivo = motivo;
        this.producto = producto;
        this.cantidad = cantidad;
    }

    public String getIdDevolucion() { return idDevolucion; }
    public void setIdDevolucion(String idDevolucion) { this.idDevolucion = idDevolucion; }

    public String getFolioVenta() { return folioVenta; }
    public void setFolioVenta(String folioVenta) { this.folioVenta = folioVenta; }

    public String getFechaHora() { return fechaHora; }
    public void setFechaHora(String fechaHora) { this.fechaHora = fechaHora; }

    public String getTipoDevolucion() { return tipoDevolucion; }
    public void setTipoDevolucion(String tipoDevolucion) { this.tipoDevolucion = tipoDevolucion; }

    public String getMontoReembolsado() { return montoReembolsado; }
    public void setMontoReembolsado(String montoReembolsado) { this.montoReembolsado = montoReembolsado; }

    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }

    public String getProducto() { return producto; }
    public void setProducto(String producto) { this.producto = producto; }

    public String getCantidad() { return cantidad; }
    public void setCantidad(String cantidad) { this.cantidad = cantidad; }

    @Override
    public int hashCode() { return Objects.hash(idDevolucion, producto); }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Devolucion other = (Devolucion) obj;
        return Objects.equals(idDevolucion, other.idDevolucion) && Objects.equals(producto, other.producto);
    }
}
