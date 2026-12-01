package application.modelo;

import java.util.Objects;

public class Venta {
    private String folio, fechaHora, subtotal, iva, descuento, total, montoPagado, cambio, metodoPago, estado, idCorte, totalPiezas;

    public Venta(String folio, String fechaHora, String subtotal, String iva, String descuento,
                 String total, String montoPagado, String cambio, String metodoPago,
                 String estado, String idCorte, String totalPiezas) {
        this.folio = folio;
        this.fechaHora = fechaHora;
        this.subtotal = subtotal;
        this.iva = iva;
        this.descuento = descuento;
        this.total = total;
        this.montoPagado = montoPagado;
        this.cambio = cambio;
        this.metodoPago = metodoPago;
        this.estado = estado;
        this.idCorte = idCorte;
        this.totalPiezas = totalPiezas;
    }

    public String getFolio() { return folio; }
    public void setFolio(String folio) { this.folio = folio; }

    public String getFechaHora() { return fechaHora; }
    public void setFechaHora(String fechaHora) { this.fechaHora = fechaHora; }

    public String getSubtotal() { return subtotal; }
    public void setSubtotal(String subtotal) { this.subtotal = subtotal; }

    public String getIva() { return iva; }
    public void setIva(String iva) { this.iva = iva; }

    public String getDescuento() { return descuento; }
    public void setDescuento(String descuento) { this.descuento = descuento; }

    public String getTotal() { return total; }
    public void setTotal(String total) { this.total = total; }

    public String getMontoPagado() { return montoPagado; }
    public void setMontoPagado(String montoPagado) { this.montoPagado = montoPagado; }

    public String getCambio() { return cambio; }
    public void setCambio(String cambio) { this.cambio = cambio; }

    public String getMetodoPago() { return metodoPago; }
    public void setMetodoPago(String metodoPago) { this.metodoPago = metodoPago; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getIdCorte() { return idCorte; }
    public void setIdCorte(String idCorte) { this.idCorte = idCorte; }

    public String getTotalPiezas() { return totalPiezas; }
    public void setTotalPiezas(String totalPiezas) { this.totalPiezas = totalPiezas; }

    @Override
    public String toString() {
        return "Ticket #" + folio + " ($" + total + " - " + estado + ")";
    }

    @Override
    public int hashCode() { return Objects.hash(folio); }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Venta other = (Venta) obj;
        return Objects.equals(folio, other.folio);
    }
}
