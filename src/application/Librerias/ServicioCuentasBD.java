package application.Librerias;

import application.modelo.BaseDatos;
import application.modelo.Conexion_SQLServer;
import application.modelo.CuentaTienda;
import application.modelo.Producto;
import application.modelo.PromocionSugerida;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Acceso directo por JDBC a SQL Server para Cuentas_Tienda, Tienda_Catalogo
 * y Promociones vinculadas por tienda.
 */
public class ServicioCuentasBD {

    public static String sha256Hex(String texto) {
        if (texto == null) texto = "";
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(texto.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            return texto;
        }
    }

    public static String generarSlug(String nombreTienda) {
        if (nombreTienda == null || nombreTienda.trim().isEmpty()) return "mi-tiendita";
        String norm = Normalizer.normalize(nombreTienda.trim().toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        String sinAcentos = norm.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
        String slug = sinAcentos.replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        return slug.isEmpty() ? "tienda-" + System.currentTimeMillis() : slug;
    }

    public static CuentaTienda cuentaPorDefecto() {
        return new CuentaTienda(
                1,
                "tiendita",
                "dueno@tiendita.mx",
                sha256Hex("123456"),
                "Tiendita de la Esquina",
                "tiendita",
                "Verificador Oficial de Precios, Promociones y Lista Virtual",
                "#10b981",
                "1"
        );
    }

    public static List<CuentaTienda> listarCuentasActivas() {
        List<CuentaTienda> lista = new ArrayList<>();
        try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
            if (con.getConexion() != null) {
                BaseDatos bd = new BaseDatos(con.getConexion());
                ArrayList<String[]> rows = bd.consultar(
                        "Cuentas_Tienda",
                        "id_cuenta, usuario, ISNULL(correo,''), password_hash, nombre_tienda, slug_tienda, ISNULL(slogan,''), ISNULL(color_tema,'#10b981'), ISNULL(rol,'DUENO'), estado",
                        "estado = 1 ORDER BY id_cuenta"
                );
                for (String[] r : rows) {
                    lista.add(mapearCuenta(r));
                }
            }
        } catch (Exception ignored) {}
        if (lista.isEmpty()) {
            lista.add(cuentaPorDefecto());
        }
        return lista;
    }

    public static CuentaTienda autenticar(String usuarioOCorreo, String passwordPlano) {
        if (usuarioOCorreo == null || usuarioOCorreo.trim().isEmpty() || passwordPlano == null) {
            return null;
        }
        String u = usuarioOCorreo.trim();
        String hash = sha256Hex(passwordPlano);
        try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
            if (con.getConexion() != null) {
                BaseDatos bd = new BaseDatos(con.getConexion());
                ArrayList<String[]> rows = bd.consultar(
                        "Cuentas_Tienda",
                        "id_cuenta, usuario, ISNULL(correo,''), password_hash, nombre_tienda, slug_tienda, ISNULL(slogan,''), ISNULL(color_tema,'#10b981'), ISNULL(rol,'DUENO'), estado",
                        "estado = 1 AND (LOWER(usuario) = LOWER(?) OR LOWER(correo) = LOWER(?)) AND password_hash = ?",
                        u, u, hash
                );
                if (!rows.isEmpty()) {
                    return mapearCuenta(rows.get(0));
                }
            }
        } catch (Exception ex) {
            System.err.println("⚠️ Error autenticando cuenta en BD: " + ex.getMessage());
        }
        return null;
    }

    public static CuentaTienda registrarCuenta(String usuario, String correo, String passwordPlano,
                                               String nombreTienda, String slogan) throws IllegalArgumentException {
        String u = (usuario != null) ? usuario.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]", "") : "";
        String c = (correo != null) ? correo.trim() : "";
        String nomT = (nombreTienda != null) ? nombreTienda.trim() : "";
        String pass = (passwordPlano != null) ? passwordPlano : "";
        String slo = (slogan != null && !slogan.trim().isEmpty())
                ? slogan.trim()
                : "Precios Vigentes, Promociones y Lista Virtual";

        if (u.length() < 3) throw new IllegalArgumentException("El usuario debe tener al menos 3 caracteres.");
        if (pass.length() < 4) throw new IllegalArgumentException("La contraseña debe tener al menos 4 caracteres.");
        if (nomT.length() < 2) throw new IllegalArgumentException("Ingrese el nombre de su tienda.");

        String slugBase = generarSlug(nomT);
        String hash = sha256Hex(pass);

        try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
            if (con.getConexion() == null) {
                throw new IllegalArgumentException("No hay conexión con SQL Server para registrar el usuario.");
            }
            BaseDatos bd = new BaseDatos(con.getConexion());

            ArrayList<String[]> dupUser = bd.consultar(
                    "Cuentas_Tienda", "id_cuenta",
                    "LOWER(usuario) = LOWER(?) OR (? <> '' AND LOWER(correo) = LOWER(?))",
                    u, c, c
            );
            if (!dupUser.isEmpty()) {
                throw new IllegalArgumentException("El nombre de usuario o correo ya está registrado.");
            }

            String slugFinal = slugBase;
            ArrayList<String[]> dupSlug = bd.consultar("Cuentas_Tienda", "id_cuenta", "slug_tienda = ?", slugFinal);
            if (!dupSlug.isEmpty()) {
                slugFinal = slugBase + "-" + (System.currentTimeMillis() % 10000);
            }

            int idNuevo = bd.insertarYObtenerId(
                    "INSERT INTO Cuentas_Tienda (usuario, correo, password_hash, nombre_tienda, slug_tienda, slogan, color_tema, rol, estado) VALUES (?, ?, ?, ?, ?, ?, ?, 'DUENO', 1)",
                    u, c, hash, nomT, slugFinal, slo, "#10b981"
            );
            if (idNuevo <= 0) {
                throw new IllegalArgumentException("No se pudo crear la cuenta en la base de datos.");
            }

            // Inicializar el catálogo de la nueva tienda en ceros (stock_actual = 0)
            bd.ejecutar(
                    "INSERT INTO Tienda_Catalogo (id_cuenta, id_producto, precio_venta, stock_actual, activo) "
                    + "SELECT ?, id_producto, precio_venta, 0, estado FROM Productos",
                    idNuevo
            );

            return new CuentaTienda(idNuevo, u, c, hash, nomT, slugFinal, slo, "#10b981", "DUENO", "1");
        } catch (IllegalArgumentException iae) {
            throw iae;
        } catch (Exception ex) {
            throw new IllegalArgumentException("Error registrando cuenta en SQL Server: " + ex.getMessage());
        }
    }

    public static int desactivarPromocionesVencidasBD(int idCuenta, LocalDate hoyRef) {
        LocalDate hoy = (hoyRef != null) ? hoyRef : LocalDate.now();
        try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
            if (con.getConexion() != null) {
                BaseDatos bd = new BaseDatos(con.getConexion());
                ArrayList<String[]> cnt = bd.consultar(
                        "Promociones", "COUNT(*)",
                        "id_cuenta = ? AND estado = 1 AND fecha_fin < ?",
                        idCuenta, hoy.toString()
                );
                int n = (!cnt.isEmpty()) ? Integer.parseInt(cnt.get(0)[0]) : 0;
                if (n > 0) {
                    bd.ejecutar(
                            "UPDATE Promociones SET estado = 0 WHERE id_cuenta = ? AND estado = 1 AND fecha_fin < ?",
                            idCuenta, hoy.toString()
                    );
                }
                return n;
            }
        } catch (Exception ex) {
            System.err.println("⚠️ Error desactivando promociones vencidas en cuenta " + idCuenta + ": " + ex.getMessage());
        }
        return 0;
    }

    public static List<PromocionSugerida> cargarPromocionesPorCuenta(int idCuenta) {
        List<PromocionSugerida> lista = new ArrayList<>();
        LocalDate hoy = LocalDate.now();
        try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
            if (con.getConexion() != null) {
                BaseDatos bd = new BaseDatos(con.getConexion());
                // Expirar automáticamente en BD cualquier promoción cuya fecha_fin ya venció
                bd.ejecutar(
                        "UPDATE Promociones SET estado = 0 WHERE id_cuenta = ? AND estado = 1 AND fecha_fin < ?",
                        idCuenta, hoy.toString()
                );
                ArrayList<String[]> rows = bd.consultar(
                        "Promociones pr LEFT JOIN Promociones_Productos pp ON pr.id_promocion = pp.id_promocion "
                        + "LEFT JOIN Productos p ON pp.id_producto = p.id_producto",
                        "pr.id_promocion, pr.tipo, pr.titulo, pr.descripcion, "
                        + "ISNULL(CAST(pr.precio_combo AS VARCHAR(20)), '0.00'), "
                        + "ISNULL(STRING_AGG(p.codigo_qr, ','), ''), "
                        + "CONVERT(VARCHAR(10), pr.fecha_inicio, 23), "
                        + "CONVERT(VARCHAR(10), pr.fecha_fin, 23)",
                        "pr.id_cuenta = ? AND pr.estado = 1 AND pr.fecha_fin >= ? "
                        + "GROUP BY pr.id_promocion, pr.tipo, pr.titulo, pr.descripcion, pr.precio_combo, pr.fecha_inicio, pr.fecha_fin "
                        + "ORDER BY pr.id_promocion",
                        idCuenta, hoy.toString()
                );
                for (String[] r : rows) {
                    String tipo = "PRECIO_ESPECIAL".equalsIgnoreCase(r[1]) ? "PRECIO ESPECIAL" : r[1];
                    String fIni = (r.length > 6 && r[6] != null) ? r[6] : hoy.toString();
                    String fFin = (r.length > 7 && r[7] != null) ? r[7] : PromocionSugerida.finDeMesActual(hoy).toString();
                    lista.add(new PromocionSugerida(tipo, r[2], r[3], r[4], "Vigente en tienda", r[5], fIni, fFin));
                }
            }
        } catch (Exception ex) {
            System.err.println("⚠️ Error leyendo promociones de cuenta " + idCuenta + ": " + ex.getMessage());
        }
        return lista;
    }

    public static void sincronizarPromocionesCuentaBD(int idCuenta, List<PromocionSugerida> promos) {
        if (promos == null) return;
        LocalDate hoy = LocalDate.now();
        try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
            if (con.getConexion() == null) return;
            BaseDatos bd = new BaseDatos(con.getConexion());
            // Preservar histórico vencido (estado = 0) y reemplazar solo las promociones activas actuales
            bd.ejecutar("UPDATE Promociones SET estado = 0 WHERE id_cuenta = ? AND estado = 1 AND fecha_fin < ?", idCuenta, hoy.toString());
            bd.ejecutar("DELETE FROM Promociones WHERE id_cuenta = ? AND estado = 1", idCuenta);

            for (PromocionSugerida pr : promos) {
                if (pr == null || pr.estaVencida(hoy)) continue;
                String tipoSql = normalizarTipoPromoSQL(pr.getTipo());
                double precioNum = pr.getPrecioNumerico();
                Double pct = ("DESCUENTO".equals(tipoSql) && precioNum <= 100 && pr.getTitulo().contains("%"))
                        ? precioNum : null;
                LocalDate ini = PromocionSugerida.parseFechaSegura(pr.getFechaInicio());
                LocalDate fin = PromocionSugerida.parseFechaSegura(pr.getFechaFin());
                if (ini == null) ini = hoy;
                if (fin == null || fin.isBefore(ini)) fin = PromocionSugerida.finDeMesActual(ini);

                int idPromo = bd.insertarYObtenerId(
                        "INSERT INTO Promociones (id_cuenta, titulo, descripcion, tipo, descuento_porcentaje, precio_combo, fecha_inicio, fecha_fin, estado) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1)",
                        idCuenta,
                        recortar(pr.getTitulo(), 120),
                        recortar(pr.getDetalle(), 255),
                        tipoSql,
                        pct,
                        precioNum,
                        ini.toString(),
                        fin.toString()
                );
                if (idPromo > 0) {
                    for (String cod : pr.getCodigosArray()) {
                        ArrayList<String[]> prodRow = bd.consultar(
                                "Productos", "id_producto",
                                "codigo_qr = ? OR codigo_barras = ?", cod, cod
                        );
                        if (!prodRow.isEmpty()) {
                            int idProd = Integer.parseInt(prodRow.get(0)[0]);
                            bd.ejecutar(
                                    "IF NOT EXISTS (SELECT 1 FROM Promociones_Productos WHERE id_promocion = ? AND id_producto = ?) "
                                    + "INSERT INTO Promociones_Productos (id_promocion, id_producto) VALUES (?, ?)",
                                    idPromo, idProd, idPromo, idProd
                            );
                        }
                    }
                }
            }
        } catch (Exception ex) {
            System.err.println("⚠️ Error sincronizando promociones en SQL Server: " + ex.getMessage());
        }
    }

    public static void cargarProductosParaCuenta(int idCuenta, ListCrud<Producto> destino) {
        if (destino == null) return;
        try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
            if (con.getConexion() == null) return;
            BaseDatos bd = new BaseDatos(con.getConexion());
            ArrayList<String[]> rows;
            if (idCuenta <= 1) {
                rows = bd.consultar("VistaProductosPOS", "*", "1=1 ORDER BY id_producto");
            } else {
                rows = bd.consultar(
                        "Tienda_Catalogo tc "
                        + "INNER JOIN Productos p ON tc.id_producto = p.id_producto "
                        + "INNER JOIN Categorias c ON p.id_categoria = c.id_categoria "
                        + "LEFT JOIN Subcategorias s ON p.id_subcategoria = s.id_subcategoria",
                        "p.id_producto, p.codigo_barras, p.codigo_qr, p.nombre, p.contenido_neto, "
                        + "c.nombre, p.precio_compra, tc.precio_venta, tc.stock_actual, p.stock_minimo, "
                        + "tc.activo, p.descripcion, ISNULL(s.nombre, 'General'), ISNULL(p.imagen, ''), "
                        + "p.id_categoria, ISNULL(p.id_subcategoria, 0)",
                        "tc.id_cuenta = ? ORDER BY p.id_producto",
                        idCuenta
                );
            }
            if (!rows.isEmpty()) {
                destino.obtenerTodos().clear();
                for (String[] f : rows) {
                    destino.agregar(new Producto(
                            f[0], f[1], f[2], f[3], f[4], f[5],
                            f[6], f[7], f[8], f[9], f[10], f[11],
                            f[14], f[15], f[12], f[13]
                    ));
                }
            }
        } catch (Exception ex) {
            System.err.println("⚠️ Error cargando catálogo de cuenta " + idCuenta + ": " + ex.getMessage());
        }
    }

    public static List<Producto> consultarProductosDeCuentaSnapshot(int idCuenta) {
        List<Producto> lista = new ArrayList<>();
        ListCrud<Producto> tmp = new ListCrud<>();
        cargarProductosParaCuenta(idCuenta, tmp);
        lista.addAll(tmp.obtenerTodos());
        return lista;
    }

    public static void actualizarPrecioStockCuenta(int idCuenta, Producto p, double precioCompra, double precioVenta, int stock) {
        if (p == null) return;
        try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
            if (con.getConexion() == null) return;
            BaseDatos bd = new BaseDatos(con.getConexion());
            if (idCuenta <= 1) {
                bd.ejecutar(
                        "UPDATE Productos SET precio_venta = ?, stock_actual = ?, precio_compra = ? WHERE codigo_barras = ? OR codigo_qr = ?",
                        precioVenta, stock, precioCompra, p.getCodigoBarras(), p.getCodigoQr()
                );
            }
            int idProd = 0;
            try { idProd = Integer.parseInt(p.getIdProducto()); } catch (Exception ignored) {}
            if (idProd > 0) {
                bd.ejecutar(
                        "IF EXISTS (SELECT 1 FROM Tienda_Catalogo WHERE id_cuenta = ? AND id_producto = ?) "
                        + "UPDATE Tienda_Catalogo SET precio_venta = ?, stock_actual = ? WHERE id_cuenta = ? AND id_producto = ? "
                        + "ELSE INSERT INTO Tienda_Catalogo (id_cuenta, id_producto, precio_venta, stock_actual, activo) VALUES (?, ?, ?, ?, 1)",
                        idCuenta, idProd, precioVenta, stock, idCuenta, idProd, idCuenta, idProd, precioVenta, stock
                );
            }
        } catch (Exception ex) {
            System.err.println("⚠️ Error actualizando Tienda_Catalogo: " + ex.getMessage());
        }
    }

    private static CuentaTienda mapearCuenta(String[] r) {
        return new CuentaTienda(
                Integer.parseInt(r[0]),
                r[1], r[2], r[3], r[4], r[5], r[6], r[7], r[8], r[9]
        );
    }

    private static String normalizarTipoPromoSQL(String tipo) {
        if (tipo == null) return "COMBO";
        String u = tipo.trim().toUpperCase(Locale.ROOT);
        if (u.contains("LIQUID")) return "LIQUIDACION";
        if (u.equals("PRECIO ESPECIAL") || u.equals("PRECIO_ESPECIAL")) return "PRECIO ESPECIAL";
        if (u.equals("2X1") || u.equals("3X2") || u.equals("DESCUENTO") || u.equals("COMBO")) return u;
        return "COMBO";
    }

    private static String recortar(String s, int max) {
        if (s == null) return "";
        return (s.length() <= max) ? s : s.substring(0, max);
    }
}
