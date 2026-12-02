package application.modelo;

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
    private String estado;

    public CuentaTienda(int idCuenta, String usuario, String correo, String passwordHash,
                        String nombreTienda, String slugTienda, String slogan,
                        String colorTema, String estado) {
        this.idCuenta = idCuenta;
        this.usuario = usuario;
        this.correo = correo;
        this.passwordHash = passwordHash;
        this.nombreTienda = nombreTienda;
        this.slugTienda = slugTienda;
        this.slogan = slogan;
        this.colorTema = colorTema;
        this.estado = estado;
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
}
