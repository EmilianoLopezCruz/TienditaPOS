package application.modelo;

import java.util.Objects;

/**
 * Representa una cuenta de propietario y su tienda asociada en la tabla Cuentas_Tienda.
 */
public class CuentaTienda {

    private int idCuenta;
    private String usuario;
    private String correo;
    private String passwordHash;
    private String nombreTienda;
    private String slugTienda;
    private String slogan;
    private String colorTema;
    private String rol;
    private String estado;

    public CuentaTienda(int idCuenta, String usuario, String correo, String passwordHash,
                        String nombreTienda, String slugTienda, String slogan,
                        String colorTema, String estado) {
        this(idCuenta, usuario, correo, passwordHash, nombreTienda, slugTienda, slogan, colorTema, "DUENO", estado);
    }

    public CuentaTienda(int idCuenta, String usuario, String correo, String passwordHash,
                        String nombreTienda, String slugTienda, String slogan,
                        String colorTema, String rol, String estado) {
        this.idCuenta = idCuenta;
        this.usuario = usuario;
        this.correo = correo;
        this.passwordHash = passwordHash;
        this.nombreTienda = nombreTienda;
        this.slugTienda = slugTienda;
        this.slogan = slogan;
        this.colorTema = colorTema;
        this.rol = (rol != null && !rol.trim().isEmpty()) ? rol.trim().toUpperCase() : "DUENO";
        this.estado = estado;
    }

    public String getRol() {
        return rol;
    }

    public void setRol(String rol) {
        this.rol = rol;
    }

    public boolean esAdmin() {
        return "ADMIN".equalsIgnoreCase(rol);
    }

    public int getIdCuenta() {
        return idCuenta;
    }

    public void setIdCuenta(int idCuenta) {
        this.idCuenta = idCuenta;
    }

    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getNombreTienda() {
        return nombreTienda;
    }

    public void setNombreTienda(String nombreTienda) {
        this.nombreTienda = nombreTienda;
    }

    public String getSlugTienda() {
        return slugTienda;
    }

    public void setSlugTienda(String slugTienda) {
        this.slugTienda = slugTienda;
    }

    public String getSlogan() {
        return slogan;
    }

    public void setSlogan(String slogan) {
        this.slogan = slogan;
    }

    public String getColorTema() {
        return colorTema;
    }

    public void setColorTema(String colorTema) {
        this.colorTema = colorTema;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    @Override
    public String toString() {
        return nombreTienda + " (@" + usuario + ")";
    }

    @Override
    public int hashCode() {
        return Objects.hash(idCuenta, usuario);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        CuentaTienda other = (CuentaTienda) obj;
        return idCuenta == other.idCuenta && Objects.equals(usuario, other.usuario);
    }
}
