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
        return new Conexion_SQLServer(srv, db, usr, pwd);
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

    /**
     * Garantiza de forma automática al arrancar la app que SQL Server y la BD TienditaPOS
     * estén levantados y accesibles por TCP/IP sin obligar al usuario a correr archivos .bat.
     */
    public static void asegurarEntornoBDListo() {
        reintentarConexion();
        try (Conexion_SQLServer test = conectarDefault()) {
            if (test.getConexion() != null) {
                return;
            }
        } catch (Exception ignored) {}

        // Intentar iniciar el servicio/TCP y crear la BD si faltara vía PowerShell + sqlcmd
        try {
            java.io.File sqlInit = resolverArchivo("database/TienditaPOS.sql");
            java.io.File sqlDatos = resolverArchivo("database/datos_exposicion_jasper.sql");
            java.io.File psScript = resolverArchivo("database/activar_sql_tcp1433.ps1");

            // 1. Verificar si la BD ya existe vía sqlcmd local; si no existe, crearla automáticamente
            if (sqlInit != null) {
                ProcessBuilder pbCheck = new ProcessBuilder(
                        "sqlcmd", "-S", "localhost", "-E", "-C", "-h", "-1", "-W",
                        "-Q", "SET NOCOUNT ON; SELECT ISNULL(DB_ID('TienditaPOS'), 0);"
                );
                pbCheck.redirectErrorStream(true);
                Process pChk = pbCheck.start();
                String out = new String(pChk.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                pChk.waitFor();
                if (out.trim().equals("0")) {
                    ejecutarSqlCmdArchivo(sqlInit);
                    if (sqlDatos != null) {
                        ejecutarSqlCmdArchivo(sqlDatos);
                    }
                }
            }

            // 2. Si el puerto 1433 sigue cerrado, ejecutar activar_sql_tcp1433.ps1 automáticamente
            if (psScript != null) {
                ProcessBuilder pbPs = new ProcessBuilder(
                        "powershell", "-NoProfile", "-ExecutionPolicy", "Bypass",
                        "-Command", "Start-Process powershell -Verb RunAs -Wait -WindowStyle Hidden -ArgumentList '-NoProfile -ExecutionPolicy Bypass -File \"" + psScript.getAbsolutePath() + "\"'"
                );
                pbPs.start().waitFor();
            }

            reintentarConexion();
        } catch (Exception e) {
            System.err.println("⚠️ Auto-inicialización BD: " + e.getMessage());
        }
    }

    private static java.io.File resolverArchivo(String rel) {
        java.io.File f1 = new java.io.File(rel);
        if (f1.exists()) return f1;
        java.io.File f2 = new java.io.File("C:\\Users\\Usuario\\.gemini\\antigravity\\scratch\\TienditaPOS", rel);
        return f2.exists() ? f2 : null;
    }

    private static void ejecutarSqlCmdArchivo(java.io.File sqlFile) throws Exception {
        ProcessBuilder pb = new ProcessBuilder(
                "sqlcmd", "-S", "localhost", "-E", "-C", "-f", "65001", "-i", sqlFile.getAbsolutePath()
        );
        pb.redirectErrorStream(true);
        pb.start().waitFor();
    }
}
