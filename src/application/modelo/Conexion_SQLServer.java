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
                asegurarVistasNavarroBD(test.getConexion());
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
            try (Conexion_SQLServer testPost = conectarDefault()) {
                if (testPost.getConexion() != null) {
                    asegurarVistasNavarroBD(testPost.getConexion());
                }
            } catch (Exception ignored) {}
        } catch (Exception e) {
            System.err.println("⚠️ Auto-inicialización BD: " + e.getMessage());
        }
    }

    private static void asegurarVistasNavarroBD(java.sql.Connection cn) {
        if (cn == null) return;
        asegurarVista(cn, "VistaPromocionesCuenta",
                "CREATE VIEW VistaPromocionesCuenta AS "
                + "SELECT pr.id_promocion, pr.id_cuenta, pr.tipo, pr.titulo, pr.descripcion, "
                + "ISNULL(CAST(pr.precio_combo AS VARCHAR(20)), '0.00') AS precio_combo_str, "
                + "ISNULL(STRING_AGG(p.codigo_qr, ','), '') AS productos_qr, "
                + "CONVERT(VARCHAR(10), pr.fecha_inicio, 23) AS fecha_inicio_iso, "
                + "CONVERT(VARCHAR(10), pr.fecha_fin, 23) AS fecha_fin_iso, "
                + "pr.fecha_inicio, pr.fecha_fin, pr.estado "
                + "FROM Promociones pr "
                + "LEFT JOIN Promociones_Productos pp ON pr.id_promocion = pp.id_promocion "
                + "LEFT JOIN Productos p ON pp.id_producto = p.id_producto "
                + "GROUP BY pr.id_promocion, pr.id_cuenta, pr.tipo, pr.titulo, pr.descripcion, "
                + "pr.precio_combo, pr.fecha_inicio, pr.fecha_fin, pr.estado");

        asegurarVista(cn, "VistaTiendaCatalogoCuenta",
                "CREATE VIEW VistaTiendaCatalogoCuenta AS "
                + "SELECT tc.id_cuenta, p.id_producto, p.codigo_barras, p.codigo_qr, p.nombre, p.contenido_neto, "
                + "c.nombre AS categoria, p.precio_compra, tc.precio_venta, tc.stock_actual, p.stock_minimo, "
                + "tc.activo AS estado, p.descripcion, ISNULL(s.nombre, 'General') AS subcategoria, "
                + "ISNULL(p.imagen, '') AS imagen, p.id_categoria, ISNULL(p.id_subcategoria, 0) AS id_subcategoria "
                + "FROM Tienda_Catalogo tc "
                + "INNER JOIN Productos p ON tc.id_producto = p.id_producto "
                + "INNER JOIN Categorias c ON p.id_categoria = c.id_categoria "
                + "LEFT JOIN Subcategorias s ON p.id_subcategoria = s.id_subcategoria");

        asegurarVista(cn, "VistaVentasProductosIA",
                "CREATE VIEW VistaVentasProductosIA AS "
                + "SELECT p.codigo_qr, SUM(dv.cantidad - dv.cantidad_devuelta) AS total_vendido "
                + "FROM Detalle_Ventas dv "
                + "INNER JOIN Ventas v ON dv.folio_venta = v.folio "
                + "INNER JOIN Productos p ON dv.id_producto = p.id_producto "
                + "WHERE v.estado <> 'DEVUELTA_TOTAL' AND v.fecha_hora >= DATEADD(DAY, -60, GETDATE()) "
                + "GROUP BY p.codigo_qr");

        asegurarVista(cn, "VistaParesFrecuentesIA",
                "CREATE VIEW VistaParesFrecuentesIA AS "
                + "SELECT TOP 20 p1.codigo_qr AS qr1, p2.codigo_qr AS qr2, COUNT(*) AS veces "
                + "FROM Detalle_Ventas d1 "
                + "INNER JOIN Detalle_Ventas d2 ON d1.folio_venta = d2.folio_venta AND d1.id_producto < d2.id_producto "
                + "INNER JOIN Ventas v ON d1.folio_venta = v.folio "
                + "INNER JOIN Productos p1 ON d1.id_producto = p1.id_producto "
                + "INNER JOIN Productos p2 ON d2.id_producto = p2.id_producto "
                + "WHERE v.estado <> 'DEVUELTA_TOTAL' AND p1.estado = 1 AND p2.estado = 1 "
                + "GROUP BY p1.codigo_qr, p2.codigo_qr ORDER BY veces DESC");
    }

    private static void asegurarVista(java.sql.Connection cn, String nombreVista, String ddlCreateView) {
        try (java.sql.Statement st = cn.createStatement()) {
            String sql = "IF OBJECT_ID('dbo." + nombreVista + "', 'V') IS NULL EXEC('" + ddlCreateView.replace("'", "''") + "')";
            st.execute(sql);
        } catch (Exception ignored) {}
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
