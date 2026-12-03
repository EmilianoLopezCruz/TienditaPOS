package application.modelo;

import java.util.Objects;

/**
 * Representación POO de la tabla relacional Tienda_Catalogo (precios y existencias por tienda).
 */
public class TiendaCatalogo {
    private int idCuenta;
    private int idProducto;
    private double precioVenta;
    private int stockActual;
    private boolean activo;

    public TiendaCatalogo(int idCuenta, int idProducto, double precioVenta, int stockActual, boolean activo) {
        this.idCuenta = idCuenta;
        this.idProducto = idProducto;
        this.precioVenta = precioVenta;
        this.stockActual = stockActual;
        this.activo = activo;
    }

    public int getIdCuenta() { return idCuenta; }
    public void setIdCuenta(int idCuenta) { this.idCuenta = idCuenta; }

    public int getIdProducto() { return idProducto; }
    public void setIdProducto(int idProducto) { this.idProducto = idProducto; }

    public double getPrecioVenta() { return precioVenta; }
    public void setPrecioVenta(double precioVenta) { this.precioVenta = precioVenta; }

    public int getStockActual() { return stockActual; }
    public void setStockActual(int stockActual) { this.stockActual = stockActual; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    @Override
    public int hashCode() {
        return Objects.hash(idCuenta, idProducto);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        TiendaCatalogo other = (TiendaCatalogo) obj;
        return idCuenta == other.idCuenta && idProducto == other.idProducto;
    }
}
