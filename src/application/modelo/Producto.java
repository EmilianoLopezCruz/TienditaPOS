package application.modelo;

import java.util.Objects;

public class Producto {
    private String idProducto;
    private String codigoBarras;
    private String codigoQr;
    private String nombre;
    private String contenidoNeto;
    private String categoria;
    private String subcategoria;
    private String idCategoria;
    private String idSubcategoria;
    private String precioCompra;
    private String precioVenta;
    private String stockActual;
    private String stockMinimo;
    private String estado;
    private String descripcion;
    private String imagen;

    public Producto(String idProducto, String codigoBarras, String codigoQr, String nombre,
                    String contenidoNeto, String categoria, String precioCompra, String precioVenta,
                    String stockActual, String stockMinimo, String estado, String descripcion) {
        this(idProducto, codigoBarras, codigoQr, nombre, contenidoNeto, categoria,
                precioCompra, precioVenta, stockActual, stockMinimo, estado, descripcion,
                "1", "1", "General", "");
    }

    public Producto(String idProducto, String codigoBarras, String codigoQr, String nombre,
                    String contenidoNeto, String categoria, String precioCompra, String precioVenta,
                    String stockActual, String stockMinimo, String estado, String descripcion,
                    String idCategoria, String idSubcategoria, String subcategoria, String imagen) {
        this.idProducto = idProducto;
        this.codigoBarras = codigoBarras;
        this.codigoQr = codigoQr;
        this.nombre = nombre;
        this.contenidoNeto = contenidoNeto;
        this.categoria = categoria;
        this.precioCompra = precioCompra;
        this.precioVenta = precioVenta;
        this.stockActual = stockActual;
        this.stockMinimo = stockMinimo;
        this.estado = (estado == null || estado.isEmpty()) ? "1" : estado;
        this.descripcion = descripcion;
        this.idCategoria = idCategoria;
        this.idSubcategoria = idSubcategoria;
        this.subcategoria = (subcategoria == null || subcategoria.isEmpty()) ? "General" : subcategoria;
        this.imagen = (imagen == null) ? "" : imagen;
    }

    public Producto(String codigoBarras, String nombre, String precioVenta, String stockActual) {
        this.codigoBarras = codigoBarras;
        this.nombre = nombre;
        this.precioVenta = precioVenta;
        this.stockActual = stockActual;
        this.estado = "1";
        this.subcategoria = "General";
        this.imagen = "";
    }

    public String getIdProducto() { return idProducto; }
    public void setIdProducto(String idProducto) { this.idProducto = idProducto; }

    public String getCodigoBarras() { return codigoBarras; }
    public void setCodigoBarras(String codigoBarras) { this.codigoBarras = codigoBarras; }

    public String getCodigoQr() { return codigoQr; }
    public void setCodigoQr(String codigoQr) { this.codigoQr = codigoQr; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getContenidoNeto() { return contenidoNeto; }
    public void setContenidoNeto(String contenidoNeto) { this.contenidoNeto = contenidoNeto; }

    public String getCategoria() { return categoria; }
    public void setCategoria(String categoria) { this.categoria = categoria; }

    public String getSubcategoria() { return subcategoria; }
    public void setSubcategoria(String subcategoria) { this.subcategoria = subcategoria; }

    public String getIdCategoria() { return idCategoria; }
    public void setIdCategoria(String idCategoria) { this.idCategoria = idCategoria; }

    public String getIdSubcategoria() { return idSubcategoria; }
    public void setIdSubcategoria(String idSubcategoria) { this.idSubcategoria = idSubcategoria; }

    public String getPrecioCompra() { return precioCompra; }
    public void setPrecioCompra(String precioCompra) { this.precioCompra = precioCompra; }

    public String getPrecioVenta() { return precioVenta; }
    public void setPrecioVenta(String precioVenta) { this.precioVenta = precioVenta; }

    public String getStockActual() { return stockActual; }
    public void setStockActual(String stockActual) { this.stockActual = stockActual; }

    public String getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(String stockMinimo) { this.stockMinimo = stockMinimo; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getEstadoTexto() { return "0".equals(estado) ? "Inactivo" : "Activo"; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public String getImagen() { return imagen; }
    public void setImagen(String imagen) { this.imagen = imagen; }

    @Override
    public String toString() {
        return this.nombre + " ($" + this.precioVenta + ")";
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigoBarras);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Producto other = (Producto) obj;
        return Objects.equals(codigoBarras, other.codigoBarras);
    }
}
