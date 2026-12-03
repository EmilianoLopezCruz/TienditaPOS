package application.modelo;

public class Conexion_SQLServer extends ConexionBD {

    // Configuración centralizada (cambia aquí si usas .\SQLEXPRESS u otro usuario)
    public static final String SERVIDOR_DEFAULT = "localhost";
    public static final String BASE_DATOS_DEFAULT = "TienditaPOS";
    public static final String USUARIO_DEFAULT = "sa";
    public static final String PASSWORD_DEFAULT = "123456";

    public Conexion_SQLServer(String servidor, String baseDatos, String usuario, String password) {
        super(servidor, baseDatos, usuario, password);
    }

    public static Conexion_SQLServer conectarDefault() {
        String srv = System.getProperty("tiendita.db.server", SERVIDOR_DEFAULT);
        String db = System.getProperty("tiendita.db.name", BASE_DATOS_DEFAULT);
        String usr = System.getProperty("tiendita.db.user", USUARIO_DEFAULT);
        String pwd = System.getProperty("tiendita.db.password", PASSWORD_DEFAULT);
        Conexion_SQLServer con = new Conexion_SQLServer(srv, db, usr, pwd);
        if (con.getConexion() == null && usr != null && !usr.trim().isEmpty()) {
            // Respaldo automático a Autenticación de Windows (integratedSecurity=true)
            Conexion_SQLServer winAuth = new Conexion_SQLServer(srv, db, "", "");
            if (winAuth.getConexion() != null) {
                return winAuth;
            }
        }
        return con;
    }

    @Override
    protected String construirURL(String servidor, String baseDatos) {
        if (servidor == null || servidor.trim().isEmpty()) {
            servidor = SERVIDOR_DEFAULT;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("jdbc:sqlserver://").append(servidor.trim())
          .append(";databaseName=").append(baseDatos)
          .append(";trustServerCertificate=true;encrypt=false;loginTimeout=1;connectTimeout=1000;");
        if (getUsuario() == null || getUsuario().trim().isEmpty()) {
            sb.append("integratedSecurity=true;");
        }
        return sb.toString();
    }
}
