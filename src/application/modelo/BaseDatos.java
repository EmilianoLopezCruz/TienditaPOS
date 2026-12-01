package application.modelo;

import java.sql.*;
import java.util.ArrayList;

public class BaseDatos {
    private Connection conexion;

    public BaseDatos(Connection conexion) {
        this.conexion = conexion;
    }

    public ArrayList<String[]> consultar(String tabla, String campos, String condicion) {
        return consultar(tabla, campos, condicion, new Object[0]);
    }

    public ArrayList<String[]> consultar(String tabla, String campos, String condicion, Object... parametros) {
        ArrayList<String[]> resultados = new ArrayList<>();
        if (conexion == null) {
            System.err.println("❌ No hay conexión activa para consultar la tabla: " + tabla);
            return resultados;
        }

        String sql = (campos == null || campos.equals("*"))
                ? "SELECT * FROM " + tabla
                : "SELECT " + campos + " FROM " + tabla;
        if (condicion != null && !condicion.trim().isEmpty()) {
            sql += " WHERE " + condicion;
        }

        try (PreparedStatement stmt = conexion.prepareStatement(sql)) {
            if (parametros != null) {
                for (int i = 0; i < parametros.length; i++) {
                    stmt.setObject(i + 1, parametros[i]);
                }
            }
            try (ResultSet rs = stmt.executeQuery()) {
                ResultSetMetaData rsmd = rs.getMetaData();
                int numColumnas = rsmd.getColumnCount();

                while (rs.next()) {
                    String[] fila = new String[numColumnas];
                    for (int i = 1; i <= numColumnas; i++) {
                        fila[i - 1] = rs.getString(i);
                    }
                    resultados.add(fila);
                }
            }
        } catch (SQLException e) {
            System.err.println("❌ Error al consultar registros en " + tabla + ": " + e.getMessage());
        }
        return resultados;
    }

    public boolean ejecutar(String sql) {
        return ejecutar(sql, new Object[0]);
    }

    public boolean ejecutar(String sql, Object... parametros) {
        if (conexion == null) {
            System.err.println("❌ No hay conexión activa para ejecutar SQL.");
            return false;
        }

        try (PreparedStatement stmt = conexion.prepareStatement(sql)) {
            if (parametros != null) {
                for (int i = 0; i < parametros.length; i++) {
                    stmt.setObject(i + 1, parametros[i]);
                }
            }
            stmt.executeUpdate();
            return true;
        } catch (SQLException e) {
            System.err.println("❌ Error al ejecutar instrucción SQL: " + e.getMessage());
            return false;
        }
    }

    public int insertarYObtenerId(String sql, Object... parametros) {
        if (conexion == null) {
            System.err.println("❌ No hay conexión activa para insertar registro.");
            return -1;
        }

        try (PreparedStatement stmt = conexion.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (parametros != null) {
                for (int i = 0; i < parametros.length; i++) {
                    stmt.setObject(i + 1, parametros[i]);
                }
            }
            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        } catch (SQLException e) {
            System.err.println("❌ Error al insertar y obtener ID: " + e.getMessage());
        }
        return -1;
    }
}
