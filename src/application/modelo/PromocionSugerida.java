package application.modelo;

import java.util.Objects;

public class PromocionSugerida {
    private String tipo;
    private String titulo;
    private String detalle;
    private String precioCombo;
    private String justificacion;
    private String productosAfectados;

    public PromocionSugerida(String tipo, String titulo, String detalle, String precioCombo, 
                             String justificacion, String productosAfectados) {
        this.tipo = tipo;
        this.titulo = titulo;
        this.detalle = detalle;
        this.precioCombo = precioCombo;
        this.justificacion = justificacion;
        this.productosAfectados = productosAfectados;
    }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getDetalle() { return detalle; }
    public void setDetalle(String detalle) { this.detalle = detalle; }

    public String getPrecioCombo() { return precioCombo; }
    public void setPrecioCombo(String precioCombo) { this.precioCombo = precioCombo; }

    public String getJustificacion() { return justificacion; }
    public void setJustificacion(String justificacion) { this.justificacion = justificacion; }

    public String getProductosAfectados() { return productosAfectados; }
    public void setProductosAfectados(String productosAfectados) { this.productosAfectados = productosAfectados; }

    /**
     * Retorna la lista de códigos o QR de los productos afectados separados por coma.
     */
    public String[] getCodigosArray() {
        if (productosAfectados == null || productosAfectados.trim().isEmpty()) {
            return new String[0];
        }
        String[] partes = productosAfectados.split(",");
        for (int i = 0; i < partes.length; i++) {
            partes[i] = partes[i].trim();
        }
        return partes;
    }

    public String getProductoBase() {
        String[] arr = getCodigosArray();
        return (arr.length > 0) ? arr[0] : "";
    }

    public String getProductoSecundario() {
        String[] arr = getCodigosArray();
        return (arr.length > 1) ? arr[1] : "";
    }

    /**
     * Extrae el valor numérico del precio especial o combo (ej. "$29.00 MXN" -> 29.0).
     */
    public double getPrecioNumerico() {
        if (precioCombo == null) return 0.0;
        String limpio = precioCombo.replaceAll("[^0-9.]", "").trim();
        if (limpio.isEmpty()) return 0.0;
        try {
            return Double.parseDouble(limpio);
        } catch (Exception ignored) {
            return 0.0;
        }
    }

    @Override
    public String toString() {
        return this.tipo + ": " + this.titulo;
    }

    @Override
    public int hashCode() {
        return Objects.hash(titulo, tipo);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        PromocionSugerida other = (PromocionSugerida) obj;
        return Objects.equals(titulo, other.titulo) && Objects.equals(tipo, other.tipo);
    }
}
