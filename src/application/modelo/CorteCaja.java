package application.modelo;

import java.util.Objects;

public class CorteCaja {
    private String idCorte;
    private String fechaApertura;
    private String fechaCierre;
    private String saldoInicial;
    private String totalVentasSistema;
    private String dineroRealCaja;
    private String diferencia;
    private String estado;
    private String totalTickets;

    public CorteCaja(String idCorte, String fechaApertura, String fechaCierre, String saldoInicial,
                     String totalVentasSistema, String dineroRealCaja, String diferencia, String estado, String totalTickets) {
        this.idCorte = idCorte;
        this.fechaApertura = fechaApertura;
        this.fechaCierre = fechaCierre;
        this.saldoInicial = saldoInicial;
        this.totalVentasSistema = totalVentasSistema;
        this.dineroRealCaja = dineroRealCaja;
        this.diferencia = diferencia;
        this.estado = estado;
        this.totalTickets = totalTickets;
    }

    public String getIdCorte() { return idCorte; }
    public void setIdCorte(String idCorte) { this.idCorte = idCorte; }

    public String getFechaApertura() { return fechaApertura; }
    public void setFechaApertura(String fechaApertura) { this.fechaApertura = fechaApertura; }

    public String getFechaCierre() { return fechaCierre; }
    public void setFechaCierre(String fechaCierre) { this.fechaCierre = fechaCierre; }

    public String getSaldoInicial() { return saldoInicial; }
    public void setSaldoInicial(String saldoInicial) { this.saldoInicial = saldoInicial; }

    public String getTotalVentasSistema() { return totalVentasSistema; }
    public void setTotalVentasSistema(String totalVentasSistema) { this.totalVentasSistema = totalVentasSistema; }

    public String getDineroRealCaja() { return dineroRealCaja; }
    public void setDineroRealCaja(String dineroRealCaja) { this.dineroRealCaja = dineroRealCaja; }

    public String getDiferencia() { return diferencia; }
    public void setDiferencia(String diferencia) { this.diferencia = diferencia; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getTotalTickets() { return totalTickets; }
    public void setTotalTickets(String totalTickets) { this.totalTickets = totalTickets; }

    @Override
    public int hashCode() {
        return Objects.hash(idCorte);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        CorteCaja other = (CorteCaja) obj;
        return Objects.equals(idCorte, other.idCorte);
    }
}
