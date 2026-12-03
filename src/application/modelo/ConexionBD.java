package application.modelo;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public abstract class ConexionBD implements AutoCloseable {
    private Connection conexion;
    private String url;
    private String usuario;
    private String password;
    private static boolean servicioDesconectado = false;

    public ConexionBD(String servidor, String baseDatos, String usuario, String password) {
        this.usuario = usuario;
        this.password = password;
        this.url = this.construirURL(servidor, baseDatos);
        conectar();
    }

    protected String getUsuario() {
        return usuario;
    }

    protected abstract String construirURL(String servidor, String baseDatos);

    private boolean puertoDisponible(String host, int port, int timeoutMs) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private String extraerHost() {
        try {
            if (url != null && url.startsWith("jdbc:sqlserver://")) {
                String resto = url.substring("jdbc:sqlserver://".length());
                int semi = resto.indexOf(';');
                String hostPort = (semi >= 0) ? resto.substring(0, semi) : resto;
                int colon = hostPort.indexOf(':');
                String host = (colon >= 0) ? hostPort.substring(0, colon) : hostPort;
                int slash = host.indexOf('\\');
                if (slash >= 0) host = host.substring(0, slash);
                return host.trim().isEmpty() ? "localhost" : host.trim();
            }
        } catch (Exception ignored) {}
        return "localhost";
    }

    private void conectar() {
        if (servicioDesconectado) {
            return;
        }

        if (url != null && url.startsWith("jdbc:sqlserver://")) {
            String host = extraerHost();
            if (!puertoDisponible(host, 1433, 250)) {
                servicioDesconectado = true;
                System.out.println("ℹ️ SQL Server en " + host + ":1433 no acepta TCP/IP (ejecute activar_sql_tcpip.bat como Admin). Modo Local activo.");
                return;
            }
        }

        try {
            DriverManager.setLoginTimeout(2);
            if (usuario == null || usuario.trim().isEmpty()) {
                conexion = DriverManager.getConnection(url);
            } else {
                conexion = DriverManager.getConnection(url, usuario, password);
            }
            System.out.println("✅ Conexión establecida correctamente con " + url);
        } catch (SQLException e) {
            // Reintentar con autenticación integrada de Windows si el login SQL falló
            if (url != null && url.startsWith("jdbc:sqlserver://") && usuario != null && !usuario.trim().isEmpty()) {
                try {
                    String winUrl = url + (url.endsWith(";") ? "" : ";") + "integratedSecurity=true;";
                    conexion = DriverManager.getConnection(winUrl);
                    System.out.println("✅ Conexión establecida con Autenticación Windows a SQL Server.");
                    return;
                } catch (SQLException ignored) {}
            }
            servicioDesconectado = true;
            System.out.println("ℹ️ Modo Local activo (BD SQL Server no enlazada: " + e.getMessage() + ")");
        }
    }

    public static void reintentarConexion() {
        servicioDesconectado = false;
    }

    public static boolean isServicioDesconectado() {
        return servicioDesconectado;
    }

    public Connection getConexion() {
        return conexion;
    }

    public void cerrarConexion() {
        try {
            if (conexion != null && !conexion.isClosed()) {
                conexion.close();
            }
        } catch (SQLException e) {
            System.err.println("❌ Error al cerrar la conexión: " + e.getMessage());
        }
    }

    @Override
    public void close() {
        cerrarConexion();
    }
}
