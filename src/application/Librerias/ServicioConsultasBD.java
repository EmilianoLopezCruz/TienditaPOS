package application.Librerias;

import application.modelo.*;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.util.ArrayList;
import java.util.List;

/**
 * Capa auxiliar de consultas directas a SQL Server utilizando exclusivamente
 * Conexion_SQLServer y BaseDatos (clases oficiales del curso).
 */
public class ServicioConsultasBD {

    public static void recargarProductosDesdeBD(ListCrud<Producto> listaproducto,
                                                String idCategoriaFiltro,
                                                String idSubcategoriaFiltro,
                                                String estadoFiltro,
                                                boolean soloBajoStock,
                                                String textoBusqueda) {
        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            Connection conn = conexion.getConexion();
            if (conn == null) {
                return; // Si no hay conexión SQL aún, mantiene respaldo en memoria
            }
            BaseDatos bd = new BaseDatos(conn);
            StringBuilder cond = new StringBuilder("1=1");
            List<Object> params = new ArrayList<>();

            if (idCategoriaFiltro != null && !idCategoriaFiltro.equals("0")) {
                cond.append(" AND id_categoria = ?");
                params.add(Integer.parseInt(idCategoriaFiltro));
            }
            if (idSubcategoriaFiltro != null && !idSubcategoriaFiltro.equals("0")) {
                cond.append(" AND id_subcategoria = ?");
                params.add(Integer.parseInt(idSubcategoriaFiltro));
            }
            if ("ACTIVOS".equalsIgnoreCase(estadoFiltro)) {
                cond.append(" AND estado = 1");
            } else if ("INACTIVOS".equalsIgnoreCase(estadoFiltro)) {
                cond.append(" AND estado = 0");
            }
            if (soloBajoStock) {
                cond.append(" AND stock_actual <= stock_minimo");
            }
            if (textoBusqueda != null && !textoBusqueda.trim().isEmpty()) {
                String like = "%" + textoBusqueda.trim() + "%";
                cond.append(" AND (nombre_producto LIKE ? OR codigo_barras LIKE ? OR codigo_qr LIKE ? OR categoria LIKE ? OR subcategoria LIKE ?)");
                params.add(like);
                params.add(like);
                params.add(like);
                params.add(like);
                params.add(like);
            }

            ArrayList<String[]> rows = bd.consultar("VistaProductosPOS", "*", cond.toString(), params.toArray());
            listaproducto.obtenerTodos().clear();
            for (String[] d : rows) {
                Producto nodo = new Producto(
                        d[0], d[1], d[2], d[3], d[4], d[5],
                        d[6], d[7], d[8], d[9], d[10], d[11],
                        d.length > 14 ? d[14] : "1",
                        d.length > 15 ? d[15] : "1",
                        d.length > 12 ? d[12] : "General",
                        d.length > 13 ? d[13] : ""
                );
                listaproducto.obtenerTodos().add(nodo);
            }
        } catch (Exception e) {
            System.err.println("⚠️ Consulta directa productos BD: " + e.getMessage());
        }
    }

    public static void recargarCategoriasDesdeBD(ListCrud<Categoria> listacategoria) {
        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            if (conexion.getConexion() == null) return;
            BaseDatos bd = new BaseDatos(conexion.getConexion());
            ArrayList<String[]> rows = bd.consultar("Categorias", "id_categoria, nombre, descripcion, estado", "");
            listacategoria.obtenerTodos().clear();
            for (String[] d : rows) {
                listacategoria.agregar(new Categoria(d[0], d[1], d[2], d.length > 3 ? d[3] : "1"));
            }
        } catch (Exception e) {
            System.err.println("⚠️ Consulta categorías BD: " + e.getMessage());
        }
    }

    public static void recargarSubcategoriasDesdeBD(ListCrud<Subcategoria> listasubcategoria) {
        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            if (conexion.getConexion() == null) return;
            BaseDatos bd = new BaseDatos(conexion.getConexion());
            ArrayList<String[]> rows = bd.consultar("VistaSubcategorias", "*", "");
            listasubcategoria.obtenerTodos().clear();
            for (String[] d : rows) {
                listasubcategoria.agregar(new Subcategoria(d[0], d[1], d[2], d[3], d[4], d.length > 5 ? d[5] : "1"));
            }
        } catch (Exception e) {
            System.err.println("⚠️ Consulta subcategorías BD: " + e.getMessage());
        }
    }

    public static ArrayList<Venta> consultarVentasDesdeBD(String folioFiltro) {
        ArrayList<Venta> lista = new ArrayList<>();
        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            if (conexion.getConexion() == null) return lista;
            BaseDatos bd = new BaseDatos(conexion.getConexion());
            ArrayList<String[]> rows;
            if (folioFiltro != null && !folioFiltro.trim().isEmpty()) {
                rows = bd.consultar("VistaResumenVentas", "*", "CAST(folio AS VARCHAR(20)) = ? ORDER BY folio DESC", folioFiltro.trim());
            } else {
                rows = bd.consultar("VistaResumenVentas", "*", "1=1 ORDER BY folio DESC");
            }
            for (String[] d : rows) {
                lista.add(new Venta(d[0], d[1], d[2], d[3], d[4], d[5], d[6], d[7], d[8], d[9], d[10], d[11]));
            }
        } catch (Exception e) {
            System.err.println("⚠️ Consulta ventas BD: " + e.getMessage());
        }
        return lista;
    }

    public static ArrayList<DetalleVenta> consultarDetalleVentaDesdeBD(String folio) {
        ArrayList<DetalleVenta> lista = new ArrayList<>();
        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            if (conexion.getConexion() == null) return lista;
            BaseDatos bd = new BaseDatos(conexion.getConexion());
            ArrayList<String[]> rows = bd.consultar("VistaVentasDetalladas", "*", "folio = ?", Integer.parseInt(folio));
            for (String[] d : rows) {
                int cant = Integer.parseInt(d[8]);
                int dev = Integer.parseInt(d[9]);
                int disp = Math.max(0, cant - dev);
                double pUnit = Double.parseDouble(d[10]);
                DetalleVenta dv = new DetalleVenta(d[3], d[4], d[5], disp, pUnit);
                dv.setSubtotal(disp * pUnit);
                lista.add(dv);
            }
        } catch (Exception e) {
            System.err.println("⚠️ Consulta detalle venta BD: " + e.getMessage());
        }
        return lista;
    }

    public static ArrayList<Devolucion> consultarDevolucionesDesdeBD() {
        ArrayList<Devolucion> lista = new ArrayList<>();
        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            if (conexion.getConexion() == null) return lista;
            BaseDatos bd = new BaseDatos(conexion.getConexion());
            ArrayList<String[]> rows = bd.consultar("VistaDevolucionesDetalladas", "*", "1=1 ORDER BY id_devolucion DESC");
            for (String[] d : rows) {
                lista.add(new Devolucion(d[0], d[1], d[2], d[3], d[12], d[5], d[8], d[10]));
            }
        } catch (Exception e) {
            System.err.println("⚠️ Consulta devoluciones BD: " + e.getMessage());
        }
        return lista;
    }

    public static File resolverArchivoImagen(String nombreImagen) {
        if (nombreImagen == null || nombreImagen.trim().isEmpty()) return null;
        String clean = nombreImagen.trim();
        File f1 = new File("src/application/recursos/productos", clean);
        if (f1.exists()) return f1;
        File f2 = new File("web/img", clean);
        if (f2.exists()) return f2;
        File f3 = new File(clean);
        if (f3.exists()) return f3;
        return null;
    }

    public static String copiarImagenSeleccionada(File origen, String codigoQr) {
        if (origen == null || !origen.exists()) return "";
        try {
            String ext = ".png";
            String name = origen.getName().toLowerCase();
            if (name.endsWith(".jpg") || name.endsWith(".jpeg")) ext = ".jpg";
            String nuevoNombre = (codigoQr != null && !codigoQr.isEmpty() ? codigoQr.toLowerCase() : "prod_" + System.currentTimeMillis()) + ext;

            File dirRes = new File("src/application/recursos/productos");
            if (!dirRes.exists()) dirRes.mkdirs();
            Files.copy(origen.toPath(), new File(dirRes, nuevoNombre).toPath(), StandardCopyOption.REPLACE_EXISTING);

            File dirWeb = new File("web/img");
            if (dirWeb.exists()) {
                Files.copy(origen.toPath(), new File(dirWeb, nuevoNombre).toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            return nuevoNombre;
        } catch (Exception e) {
            System.err.println("❌ Error al copiar imagen de producto: " + e.getMessage());
            return "";
        }
    }
}
