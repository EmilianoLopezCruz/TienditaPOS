package application.modelo;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;

public class PromocionSugerida {
    private static final DateTimeFormatter FMT_MX = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private String tipo;
    private String titulo;
    private String detalle;
    private String precioCombo;
    private String justificacion;
    private String productosAfectados;
    private String fechaInicio;
    private String fechaFin;

    public PromocionSugerida(String tipo, String titulo, String detalle, String precioCombo,
                             String justificacion, String productosAfectados) {
        this(tipo, titulo, detalle, precioCombo, justificacion, productosAfectados,
                LocalDate.now().toString(), finDeMesActual(LocalDate.now()).toString());
    }

    public PromocionSugerida(String tipo, String titulo, String detalle, String precioCombo,
                             String justificacion, String productosAfectados,
                             String fechaInicio, String fechaFin) {
        LocalDate hoy = LocalDate.now();
        this.tipo = tipo;
        this.titulo = titulo;
        this.detalle = detalle;
        this.precioCombo = precioCombo;
        this.justificacion = justificacion;
        this.productosAfectados = productosAfectados;
        LocalDate ini = parseFechaSegura(fechaInicio);
        LocalDate fin = parseFechaSegura(fechaFin);
        this.fechaInicio = (ini != null) ? ini.toString() : hoy.toString();
        this.fechaFin = (fin != null) ? fin.toString() : finDeMesActual(hoy).toString();
    }

    public static LocalDate finDeMesActual(LocalDate base) {
        LocalDate ref = (base != null) ? base : LocalDate.now();
        return ref.withDayOfMonth(ref.lengthOfMonth());
    }

    public static LocalDate parseFechaSegura(String txt) {
        if (txt == null || txt.trim().isEmpty()) return null;
        String clean = txt.trim();
        if (clean.length() >= 10) {
            clean = clean.substring(0, 10);
        }
        try {
            return LocalDate.parse(clean);
        } catch (Exception ignored) {
            return null;
        }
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

    public String getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(String fechaInicio) {
        LocalDate f = parseFechaSegura(fechaInicio);
        this.fechaInicio = (f != null) ? f.toString() : LocalDate.now().toString();
    }

    public String getFechaFin() { return fechaFin; }
    public void setFechaFin(String fechaFin) {
        LocalDate f = parseFechaSegura(fechaFin);
        this.fechaFin = (f != null) ? f.toString() : finDeMesActual(LocalDate.now()).toString();
    }

    public String getVigenciaTexto() {
        LocalDate fin = parseFechaSegura(fechaFin);
        if (fin == null) return "Fin de mes";
        return (estaVencida(LocalDate.now()) ? "Vencida " : "Hasta ") + fin.format(FMT_MX);
    }

    public boolean estaVencida(LocalDate hoy) {
        LocalDate ref = (hoy != null) ? hoy : LocalDate.now();
        LocalDate fin = parseFechaSegura(fechaFin);
        return fin != null && ref.isAfter(fin);
    }

    public boolean estaVigenteEn(LocalDate fecha) {
        LocalDate ref = (fecha != null) ? fecha : LocalDate.now();
        LocalDate ini = parseFechaSegura(fechaInicio);
        LocalDate fin = parseFechaSegura(fechaFin);
        if (ini != null && ref.isBefore(ini)) return false;
        return fin == null || !ref.isAfter(fin);
    }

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

    public String getFirmaCanonica() {
        String t = (tipo == null) ? "" : tipo.trim().toUpperCase(Locale.ROOT).replace("_", " ");
        String[] cods = getCodigosArray();
        if (cods.length > 0) {
            String[] norm = new String[cods.length];
            for (int i = 0; i < cods.length; i++) {
                norm[i] = cods[i].trim().toUpperCase(Locale.ROOT);
            }
            Arrays.sort(norm);
            return t + "::" + String.join(",", norm);
        }
        String tit = (titulo == null) ? "" : titulo.trim().toUpperCase(Locale.ROOT);
        return t + "::TITLE::" + tit;
    }

    public boolean mismaFirma(PromocionSugerida otra) {
        if (otra == null) return false;
        if (this.getFirmaCanonica().equals(otra.getFirmaCanonica())) return true;
        String t1 = (titulo == null) ? "" : titulo.trim().toLowerCase(Locale.ROOT);
        String t2 = (otra.titulo == null) ? "" : otra.titulo.trim().toLowerCase(Locale.ROOT);
        return !t1.isEmpty() && t1.equals(t2);
    }

    public String getProductoBase() {
        String[] arr = getCodigosArray();
        return (arr.length > 0) ? arr[0] : "";
    }

    public String getProductoSecundario() {
        String[] arr = getCodigosArray();
        return (arr.length > 1) ? arr[1] : "";
    }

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
        return Objects.hash(getFirmaCanonica());
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        PromocionSugerida other = (PromocionSugerida) obj;
        return Objects.equals(getFirmaCanonica(), other.getFirmaCanonica());
    }
}
