use std::collections::HashMap;
use std::path::Path;

use tiberius::{AuthMethod, Client, Config, EncryptionLevel, Row};
use tokio::net::TcpStream;
use tokio_util::compat::{Compat, TokioAsyncWriteCompatExt};

use super::{
    normalizar_slug, sha256_hex, Categoria, CorteCaja, CuentaTienda, DetalleCarrito,
    DevolucionResumen, MovimientoAuditoria, ParFrecuente, Producto, PromocionSugerida,
    ResumenEjecutivoMes, Subcategoria, VentaDetalleLinea, VentaResumen,
};

type SqlClient = Client<Compat<TcpStream>>;

fn col_str(row: &Row, idx: usize) -> String {
    if let Ok(Some(s)) = row.try_get::<&str, _>(idx) {
        return s.to_string();
    }
    if let Ok(Some(i)) = row.try_get::<i32, _>(idx) {
        return i.to_string();
    }
    if let Ok(Some(f)) = row.try_get::<f64, _>(idx) {
        return format!("{:.2}", f);
    }
    if let Ok(Some(b)) = row.try_get::<bool, _>(idx) {
        return if b { "1" } else { "0" }.to_string();
    }
    String::new()
}

fn col_i32(row: &Row, idx: usize) -> i32 {
    if let Ok(Some(i)) = row.try_get::<i32, _>(idx) {
        return i;
    }
    if let Ok(Some(s)) = row.try_get::<&str, _>(idx) {
        return s.trim().parse::<i32>().unwrap_or(0);
    }
    0
}

fn col_f64(row: &Row, idx: usize) -> f64 {
    if let Ok(Some(f)) = row.try_get::<f64, _>(idx) {
        return f;
    }
    if let Ok(Some(i)) = row.try_get::<i32, _>(idx) {
        return i as f64;
    }
    if let Ok(Some(s)) = row.try_get::<&str, _>(idx) {
        return s.trim().parse::<f64>().unwrap_or(0.0);
    }
    0.0
}

fn col_bool(row: &Row, idx: usize) -> bool {
    if let Ok(Some(b)) = row.try_get::<bool, _>(idx) {
        return b;
    }
    if let Ok(Some(i)) = row.try_get::<i32, _>(idx) {
        return i != 0;
    }
    if let Ok(Some(s)) = row.try_get::<&str, _>(idx) {
        return s == "1" || s.eq_ignore_ascii_case("true");
    }
    true
}

pub async fn conectar_sql() -> Result<SqlClient, String> {
    let host = std::env::var("TIENDITA_DB_SERVER").unwrap_or_else(|_| "localhost".to_string());
    let db = std::env::var("TIENDITA_DB_NAME").unwrap_or_else(|_| "TienditaPOS".to_string());
    let user = std::env::var("TIENDITA_DB_USER").unwrap_or_else(|_| "sa".to_string());
    let pass = std::env::var("TIENDITA_DB_PASSWORD").unwrap_or_else(|_| "123456".to_string());

    let mut cfg = Config::new();
    cfg.host(&host);
    cfg.port(1433);
    cfg.database(&db);
    cfg.authentication(AuthMethod::sql_server(user, pass));
    cfg.trust_cert();
    cfg.encryption(EncryptionLevel::NotSupported);

    let tcp = tokio::time::timeout(
        std::time::Duration::from_millis(1800),
        TcpStream::connect(cfg.get_addr()),
    )
    .await
    .map_err(|_| "Tiempo de espera agotado conectando a SQL Server".to_string())?
    .map_err(|e| format!("Error TCP SQL Server: {}", e))?;

    tcp.set_nodelay(true).ok();
    Client::connect(cfg, tcp.compat_write())
        .await
        .map_err(|e| format!("Error handshake SQL Server: {}", e))
}

pub async fn verificar_conexion() -> bool {
    conectar_sql().await.is_ok()
}

pub async fn cargar_categorias() -> Result<Vec<Categoria>, String> {
    let mut cn = conectar_sql().await?;
    let rows = cn
        .query(
            "SELECT id_categoria, nombre, ISNULL(descripcion, ''), estado FROM Categorias ORDER BY id_categoria",
            &[],
        )
        .await
        .map_err(|e| e.to_string())?
        .into_first_result()
        .await
        .map_err(|e| e.to_string())?;

    Ok(rows
        .iter()
        .map(|r| Categoria {
            id_categoria: col_i32(r, 0),
            nombre: col_str(r, 1),
            descripcion: col_str(r, 2),
            estado: col_bool(r, 3),
        })
        .collect())
}

pub async fn cargar_subcategorias() -> Result<Vec<Subcategoria>, String> {
    let mut cn = conectar_sql().await?;
    let rows = cn
        .query(
            "SELECT id_subcategoria, id_categoria, categoria, subcategoria, ISNULL(descripcion, ''), estado FROM VistaSubcategorias ORDER BY id_subcategoria",
            &[],
        )
        .await
        .map_err(|e| e.to_string())?
        .into_first_result()
        .await
        .map_err(|e| e.to_string())?;

    Ok(rows
        .iter()
        .map(|r| Subcategoria {
            id_subcategoria: col_i32(r, 0),
            id_categoria: col_i32(r, 1),
            categoria: col_str(r, 2),
            nombre: col_str(r, 3),
            descripcion: col_str(r, 4),
            estado: col_bool(r, 5),
        })
        .collect())
}

pub async fn cargar_productos_cuenta(id_cuenta: i32) -> Result<Vec<Producto>, String> {
    let mut cn = conectar_sql().await?;
    let sql = "SELECT id_producto, codigo_barras, codigo_qr, nombre, ISNULL(contenido_neto, ''), categoria, ISNULL(subcategoria, 'General'), CAST(precio_compra AS FLOAT), CAST(precio_venta AS FLOAT), stock_actual, stock_minimo, estado, ISNULL(descripcion, ''), id_categoria, ISNULL(id_subcategoria, 0), ISNULL(imagen, '') FROM VistaTiendaCatalogoCuenta WHERE id_cuenta = @P1 ORDER BY id_producto";
    let rows = cn
        .query(sql, &[&id_cuenta])
        .await
        .map_err(|e| e.to_string())?
        .into_first_result()
        .await
        .map_err(|e| e.to_string())?;

    if !rows.is_empty() {
        return Ok(rows.iter().map(row_a_producto).collect());
    }

    let sql_base = "SELECT id_producto, codigo_barras, codigo_qr, nombre_producto, ISNULL(contenido_neto, ''), categoria, ISNULL(subcategoria, 'General'), CAST(precio_compra AS FLOAT), CAST(precio_venta AS FLOAT), stock_actual, stock_minimo, estado, ISNULL(descripcion, ''), id_categoria, ISNULL(id_subcategoria, 0), ISNULL(imagen, '') FROM VistaProductosPOS ORDER BY id_producto";
    let base_rows = cn
        .query(sql_base, &[])
        .await
        .map_err(|e| e.to_string())?
        .into_first_result()
        .await
        .map_err(|e| e.to_string())?;
    Ok(base_rows.iter().map(row_a_producto).collect())
}

fn row_a_producto(r: &Row) -> Producto {
    Producto {
        id_producto: col_i32(r, 0),
        codigo_barras: col_str(r, 1),
        codigo_qr: col_str(r, 2),
        nombre: col_str(r, 3),
        contenido_neto: col_str(r, 4),
        categoria: col_str(r, 5),
        subcategoria: col_str(r, 6),
        precio_compra: col_f64(r, 7),
        precio_venta: col_f64(r, 8),
        stock_actual: col_i32(r, 9),
        stock_minimo: col_i32(r, 10),
        estado: col_bool(r, 11),
        descripcion: col_str(r, 12),
        id_categoria: col_i32(r, 13),
        id_subcategoria: col_i32(r, 14),
        imagen: col_str(r, 15),
    }
}

pub async fn listar_cuentas_activas() -> Result<Vec<CuentaTienda>, String> {
    let mut cn = conectar_sql().await?;
    let rows = cn
        .query(
            "SELECT id_cuenta, usuario, ISNULL(correo, ''), nombre_tienda, slug_tienda, ISNULL(slogan, ''), ISNULL(color_tema, '#10b981'), rol, estado FROM Cuentas_Tienda WHERE estado = 1 ORDER BY id_cuenta",
            &[],
        )
        .await
        .map_err(|e| e.to_string())?
        .into_first_result()
        .await
        .map_err(|e| e.to_string())?;

    Ok(rows
        .iter()
        .map(|r| CuentaTienda {
            id_cuenta: col_i32(r, 0),
            usuario: col_str(r, 1),
            correo: col_str(r, 2),
            nombre_tienda: col_str(r, 3),
            slug_tienda: col_str(r, 4),
            slogan: col_str(r, 5),
            color_tema: col_str(r, 6),
            rol: col_str(r, 7),
            estado: col_bool(r, 8),
        })
        .collect())
}

pub async fn autenticar_cuenta(usuario_o_correo: &str, password: &str) -> Result<Option<CuentaTienda>, String> {
    let u = usuario_o_correo.trim();
    if u.is_empty() || password.is_empty() {
        return Ok(None);
    }
    let hash = sha256_hex(password);
    let mut cn = conectar_sql().await?;
    let rows = cn
        .query(
            "SELECT TOP 1 id_cuenta, usuario, ISNULL(correo, ''), nombre_tienda, slug_tienda, ISNULL(slogan, ''), ISNULL(color_tema, '#10b981'), rol, estado FROM Cuentas_Tienda WHERE (LOWER(usuario) = LOWER(@P1) OR LOWER(ISNULL(correo, '')) = LOWER(@P1)) AND password_hash = @P2 AND estado = 1",
            &[&u, &hash],
        )
        .await
        .map_err(|e| e.to_string())?
        .into_first_result()
        .await
        .map_err(|e| e.to_string())?;

    Ok(rows.first().map(|r| CuentaTienda {
        id_cuenta: col_i32(r, 0),
        usuario: col_str(r, 1),
        correo: col_str(r, 2),
        nombre_tienda: col_str(r, 3),
        slug_tienda: col_str(r, 4),
        slogan: col_str(r, 5),
        color_tema: col_str(r, 6),
        rol: col_str(r, 7),
        estado: col_bool(r, 8),
    }))
}

pub async fn registrar_cuenta(
    usuario: &str,
    correo: &str,
    password: &str,
    nombre_tienda: &str,
    slogan: &str,
) -> Result<CuentaTienda, String> {
    let u = usuario.trim();
    let t = nombre_tienda.trim();
    if u.len() < 3 {
        return Err("El usuario debe tener al menos 3 caracteres.".to_string());
    }
    if password.len() < 4 {
        return Err("La contraseña debe tener al menos 4 caracteres.".to_string());
    }
    if t.len() < 3 {
        return Err("Ingresa el nombre de tu tienda.".to_string());
    }

    let mut slug = normalizar_slug(t);
    if slug.is_empty() {
        slug = normalizar_slug(u);
    }
    if slug.is_empty() {
        slug = format!("tienda-{}", chrono::Local::now().timestamp() % 10000);
    }

    let hash = sha256_hex(password);
    let slg_txt = if slogan.trim().is_empty() {
        "Precios y Promociones en Tiempo Real"
    } else {
        slogan.trim()
    };

    let mut cn = conectar_sql().await?;
    let chk = cn
        .query("SELECT TOP 1 id_cuenta FROM Cuentas_Tienda WHERE LOWER(usuario) = LOWER(@P1)", &[&u])
        .await
        .map_err(|e| e.to_string())?
        .into_first_result()
        .await
        .map_err(|e| e.to_string())?;
    if !chk.is_empty() {
        return Err(format!("El usuario '{}' ya existe.", u));
    }

    let slug_chk = cn
        .query("SELECT TOP 1 id_cuenta FROM Cuentas_Tienda WHERE slug_tienda = @P1", &[&slug])
        .await
        .map_err(|e| e.to_string())?
        .into_first_result()
        .await
        .map_err(|e| e.to_string())?;
    if !slug_chk.is_empty() {
        slug = format!("{}-{}", slug, chrono::Local::now().timestamp() % 1000);
    }

    let row = cn
        .query(
            "INSERT INTO Cuentas_Tienda (usuario, correo, password_hash, nombre_tienda, slug_tienda, slogan, color_tema, rol, estado) OUTPUT INSERTED.id_cuenta VALUES (@P1, @P2, @P3, @P4, @P5, @P6, '#10b981', 'DUENO', 1)",
            &[&u, &correo.trim(), &hash, &t, &slug, &slg_txt],
        )
        .await
        .map_err(|e| e.to_string())?
        .into_first_result()
        .await
        .map_err(|e| e.to_string())?;

    let id_nueva = row.first().map(|r| col_i32(r, 0)).unwrap_or(0);
    if id_nueva > 0 {
        cn.execute(
            "INSERT INTO Tienda_Catalogo (id_cuenta, id_producto, precio_venta, stock_actual, activo) SELECT @P1, id_producto, 0.00, 0, estado FROM Productos",
            &[&id_nueva],
        )
        .await
        .ok();
    }

    Ok(CuentaTienda {
        id_cuenta: id_nueva,
        usuario: u.to_string(),
        correo: correo.trim().to_string(),
        nombre_tienda: t.to_string(),
        slug_tienda: slug,
        slogan: slg_txt.to_string(),
        color_tema: "#10b981".to_string(),
        rol: "DUENO".to_string(),
        estado: true,
    })
}

pub async fn cargar_promociones_cuenta(id_cuenta: i32) -> Result<Vec<PromocionSugerida>, String> {
    let mut cn = conectar_sql().await?;
    let rows = cn
        .query(
            "SELECT id_promocion, id_cuenta, tipo, titulo, descripcion, ISNULL(productos_qr, ''), ISNULL(precio_combo_str, '0.00'), ISNULL(fecha_inicio_iso, ''), ISNULL(fecha_fin_iso, ''), estado FROM VistaPromocionesCuenta WHERE id_cuenta = @P1 ORDER BY id_promocion",
            &[&id_cuenta],
        )
        .await
        .map_err(|e| e.to_string())?
        .into_first_result()
        .await
        .map_err(|e| e.to_string())?;

    Ok(rows
        .iter()
        .map(|r| PromocionSugerida {
            id_promocion: col_i32(r, 0),
            id_cuenta: col_i32(r, 1),
            tipo: col_str(r, 2),
            titulo: col_str(r, 3),
            descripcion: col_str(r, 4),
            productos_qr: col_str(r, 5),
            precio_combo: col_str(r, 6),
            fecha_inicio: col_str(r, 7),
            fecha_fin: col_str(r, 8),
            activa: col_bool(r, 9),
        })
        .collect())
}

pub async fn cargar_estadisticas_ia() -> Result<(HashMap<String, i32>, Vec<ParFrecuente>), String> {
    let mut cn = conectar_sql().await?;
    let mut ventas = HashMap::new();
    if let Ok(stream) = cn.query("SELECT codigo_qr, total_vendido FROM VistaVentasProductosIA", &[]).await {
        if let Ok(rows) = stream.into_first_result().await {
            for r in rows {
                ventas.insert(col_str(&r, 0), col_i32(&r, 1));
            }
        }
    }
    let mut pares = Vec::new();
    if let Ok(stream) = cn.query("SELECT qr1, qr2, veces FROM VistaParesFrecuentesIA", &[]).await {
        if let Ok(rows) = stream.into_first_result().await {
            for r in rows {
                pares.push(ParFrecuente {
                    qr1: col_str(&r, 0),
                    qr2: col_str(&r, 1),
                    veces: col_i32(&r, 2),
                });
            }
        }
    }
    Ok((ventas, pares))
}

pub async fn sincronizar_promociones_bd(id_cuenta: i32, promos: &[PromocionSugerida]) -> Result<(), String> {
    let mut cn = conectar_sql().await?;
    cn.execute(
        "DELETE pp FROM Promociones_Productos pp INNER JOIN Promociones pr ON pp.id_promocion = pr.id_promocion WHERE pr.id_cuenta = @P1",
        &[&id_cuenta],
    )
    .await
    .map_err(|e| e.to_string())?;
    cn.execute("DELETE FROM Promociones WHERE id_cuenta = @P1", &[&id_cuenta])
        .await
        .map_err(|e| e.to_string())?;

    for pr in promos {
        let tipo_db = match pr.tipo.trim().to_uppercase().as_str() {
            "2X1" | "3X2" | "COMBO" | "DESCUENTO" => pr.tipo.trim().to_uppercase(),
            _ => "DESCUENTO".to_string(),
        };
        let precio_combo: f64 = pr.precio_combo.trim().parse().unwrap_or(0.0);
        let estado_bit: i32 = if pr.activa { 1 } else { 0 };
        let res = cn
            .query(
                "INSERT INTO Promociones (id_cuenta, titulo, descripcion, tipo, precio_combo, fecha_inicio, fecha_fin, estado) OUTPUT INSERTED.id_promocion VALUES (@P1, @P2, @P3, @P4, @P5, CAST(@P6 AS DATE), CAST(@P7 AS DATE), @P8)",
                &[
                    &id_cuenta,
                    &pr.titulo,
                    &pr.descripcion,
                    &tipo_db,
                    &precio_combo,
                    &pr.fecha_inicio,
                    &pr.fecha_fin,
                    &estado_bit,
                ],
            )
            .await
            .map_err(|e| e.to_string())?
            .into_first_result()
            .await
            .map_err(|e| e.to_string())?;

        if let Some(id_prom) = res.first().map(|r| col_i32(r, 0)) {
            for qr in pr.codigos_lista() {
                cn.execute(
                    "INSERT INTO Promociones_Productos (id_promocion, id_producto) SELECT @P1, id_producto FROM Productos WHERE codigo_qr = @P2",
                    &[&id_prom, &qr],
                )
                .await
                .ok();
            }
        }
    }
    Ok(())
}

pub async fn actualizar_precio_stock(
    id_cuenta: i32,
    id_producto: i32,
    precio: f64,
    stock: i32,
) -> Result<(), String> {
    let mut cn = conectar_sql().await?;
    cn.execute(
        "UPDATE Tienda_Catalogo SET precio_venta = @P1, stock_actual = @P2 WHERE id_cuenta = @P3 AND id_producto = @P4",
        &[&precio, &stock, &id_cuenta, &id_producto],
    )
    .await
    .map_err(|e| e.to_string())?;

    if id_cuenta == 1 {
        cn.execute(
            "UPDATE Productos SET precio_venta = @P1, stock_actual = @P2 WHERE id_producto = @P3",
            &[&precio, &stock, &id_producto],
        )
        .await
        .map_err(|e| e.to_string())?;
    }
    Ok(())
}

pub async fn guardar_o_actualizar_producto(id_cuenta: i32, prod: &Producto) -> Result<i32, String> {
    let mut cn = conectar_sql().await?;
    let id_sub: Option<i32> = if prod.id_subcategoria > 0 {
        Some(prod.id_subcategoria)
    } else {
        None
    };
    let est_bit: i32 = if prod.estado { 1 } else { 0 };

    if prod.id_producto > 0 {
        cn.execute(
            "UPDATE Productos SET codigo_barras = @P1, codigo_qr = @P2, nombre = @P3, contenido_neto = @P4, descripcion = @P5, precio_compra = @P6, precio_venta = @P7, stock_actual = @P8, stock_minimo = @P9, estado = @P10, id_categoria = @P11, id_subcategoria = @P12 WHERE id_producto = @P13",
            &[
                &prod.codigo_barras,
                &prod.codigo_qr,
                &prod.nombre,
                &prod.contenido_neto,
                &prod.descripcion,
                &prod.precio_compra,
                &prod.precio_venta,
                &prod.stock_actual,
                &prod.stock_minimo,
                &est_bit,
                &prod.id_categoria,
                &id_sub,
                &prod.id_producto,
            ],
        )
        .await
        .map_err(|e| e.to_string())?;

        cn.execute(
            "UPDATE Tienda_Catalogo SET precio_venta = @P1, stock_actual = @P2, activo = @P3 WHERE id_cuenta = @P4 AND id_producto = @P5",
            &[&prod.precio_venta, &prod.stock_actual, &est_bit, &id_cuenta, &prod.id_producto],
        )
        .await
        .ok();
        return Ok(prod.id_producto);
    }

    let row = cn
        .query(
            "INSERT INTO Productos (codigo_barras, codigo_qr, nombre, contenido_neto, descripcion, precio_compra, precio_venta, stock_actual, stock_minimo, estado, id_categoria, id_subcategoria) OUTPUT INSERTED.id_producto VALUES (@P1, @P2, @P3, @P4, @P5, @P6, @P7, @P8, @P9, @P10, @P11, @P12)",
            &[
                &prod.codigo_barras,
                &prod.codigo_qr,
                &prod.nombre,
                &prod.contenido_neto,
                &prod.descripcion,
                &prod.precio_compra,
                &prod.precio_venta,
                &prod.stock_actual,
                &prod.stock_minimo,
                &est_bit,
                &prod.id_categoria,
                &id_sub,
            ],
        )
        .await
        .map_err(|e| e.to_string())?
        .into_first_result()
        .await
        .map_err(|e| e.to_string())?;

    let nuevo_id = row.first().map(|r| col_i32(r, 0)).unwrap_or(0);
    if nuevo_id > 0 {
        cn.execute(
            "INSERT INTO Tienda_Catalogo (id_cuenta, id_producto, precio_venta, stock_actual, activo) SELECT id_cuenta, @P1, CASE WHEN id_cuenta = @P2 THEN @P3 ELSE 0.00 END, CASE WHEN id_cuenta = @P2 THEN @P4 ELSE 0 END, @P5 FROM Cuentas_Tienda",
            &[&nuevo_id, &id_cuenta, &prod.precio_venta, &prod.stock_actual, &est_bit],
        )
        .await
        .ok();
    }
    Ok(nuevo_id)
}

pub async fn insertar_categoria(nombre: &str, desc: &str) -> Result<(), String> {
    let mut cn = conectar_sql().await?;
    cn.execute(
        "INSERT INTO Categorias (nombre, descripcion, estado) VALUES (@P1, @P2, 1)",
        &[&nombre.trim(), &desc.trim()],
    )
    .await
    .map_err(|e| e.to_string())?;
    Ok(())
}

pub async fn insertar_subcategoria(id_cat: i32, nombre: &str, desc: &str) -> Result<(), String> {
    let mut cn = conectar_sql().await?;
    cn.execute(
        "INSERT INTO Subcategorias (id_categoria, nombre, descripcion, estado) VALUES (@P1, @P2, @P3, 1)",
        &[&id_cat, &nombre.trim(), &desc.trim()],
    )
    .await
    .map_err(|e| e.to_string())?;
    Ok(())
}

pub async fn registrar_venta(
    id_cuenta: i32,
    id_corte: i32,
    items: &[DetalleCarrito],
    subtotal: f64,
    iva: f64,
    descuento: f64,
    total: f64,
    monto_pagado: f64,
    cambio: f64,
    metodo_pago: &str,
) -> Result<i32, String> {
    let mut cn = conectar_sql().await?;
    let row = cn
        .query(
            "INSERT INTO Ventas (subtotal, iva, descuento, total, monto_pagado, cambio, metodo_pago, estado, id_corte) OUTPUT INSERTED.folio VALUES (@P1, @P2, @P3, @P4, @P5, @P6, @P7, 'COMPLETADA', @P8)",
            &[&subtotal, &iva, &descuento, &total, &monto_pagado, &cambio, &metodo_pago, &id_corte],
        )
        .await
        .map_err(|e| e.to_string())?
        .into_first_result()
        .await
        .map_err(|e| e.to_string())?;

    let folio = row.first().map(|r| col_i32(r, 0)).unwrap_or(0);
    for it in items {
        let sub_linea = it.subtotal();
        cn.execute(
            "INSERT INTO Detalle_Ventas (folio_venta, id_producto, cantidad, cantidad_devuelta, precio_unitario, subtotal) VALUES (@P1, @P2, @P3, 0, @P4, @P5)",
            &[&folio, &it.id_producto, &it.cantidad, &it.precio_unitario, &sub_linea],
        )
        .await
        .map_err(|e| e.to_string())?;

        cn.execute(
            "UPDATE Tienda_Catalogo SET stock_actual = CASE WHEN stock_actual >= @P1 THEN stock_actual - @P1 ELSE 0 END WHERE id_cuenta = @P2 AND id_producto = @P3",
            &[&it.cantidad, &id_cuenta, &it.id_producto],
        )
        .await
        .ok();
        if id_cuenta == 1 {
            cn.execute(
                "UPDATE Productos SET stock_actual = CASE WHEN stock_actual >= @P1 THEN stock_actual - @P1 ELSE 0 END WHERE id_producto = @P2",
                &[&it.cantidad, &it.id_producto],
            )
            .await
            .ok();
        }
        let mot = format!("Venta Ticket #{}", folio);
        cn.execute(
            "INSERT INTO Movimientos_Inventario (id_producto, tipo_movimiento, cantidad, stock_anterior, stock_nuevo, motivo, folio_venta) SELECT id_producto, 'SALIDA_VENTA', @P1, stock_actual + @P1, stock_actual, @P2, @P3 FROM Productos WHERE id_producto = @P4",
            &[&it.cantidad, &mot, &folio, &it.id_producto],
        )
        .await
        .ok();
    }

    cn.execute(
        "UPDATE Cortes_Caja SET total_ventas_sistema = total_ventas_sistema + @P1 WHERE id_corte = @P2",
        &[&total, &id_corte],
    )
    .await
    .ok();

    Ok(folio)
}

pub async fn cargar_ventas() -> Result<Vec<VentaResumen>, String> {
    let mut cn = conectar_sql().await?;
    let rows = cn
        .query(
            "SELECT folio, CONVERT(VARCHAR(19), fecha_hora, 120), CAST(subtotal AS FLOAT), CAST(iva AS FLOAT), CAST(descuento AS FLOAT), CAST(total AS FLOAT), CAST(monto_pagado AS FLOAT), CAST(cambio AS FLOAT), metodo_pago, estado, id_corte, total_piezas FROM VistaResumenVentas ORDER BY folio DESC",
            &[],
        )
        .await
        .map_err(|e| e.to_string())?
        .into_first_result()
        .await
        .map_err(|e| e.to_string())?;

    Ok(rows
        .iter()
        .map(|r| VentaResumen {
            folio: col_i32(r, 0),
            fecha_hora: col_str(r, 1),
            subtotal: col_f64(r, 2),
            iva: col_f64(r, 3),
            descuento: col_f64(r, 4),
            total: col_f64(r, 5),
            monto_pagado: col_f64(r, 6),
            cambio: col_f64(r, 7),
            metodo_pago: col_str(r, 8),
            estado: col_str(r, 9),
            id_corte: col_i32(r, 10),
            total_piezas: col_i32(r, 11),
        })
        .collect())
}

pub async fn cargar_detalle_venta(folio: i32) -> Result<Vec<VentaDetalleLinea>, String> {
    let mut cn = conectar_sql().await?;
    let rows = cn
        .query(
            "SELECT id_producto, codigo_barras, producto, cantidad, cantidad_devuelta, CAST(precio_unitario AS FLOAT) FROM VistaVentasDetalladas WHERE folio = @P1",
            &[&folio],
        )
        .await
        .map_err(|e| e.to_string())?
        .into_first_result()
        .await
        .map_err(|e| e.to_string())?;

    Ok(rows
        .iter()
        .map(|r| VentaDetalleLinea {
            id_producto: col_i32(r, 0),
            codigo_barras: col_str(r, 1),
            producto: col_str(r, 2),
            cantidad: col_i32(r, 3),
            cantidad_devuelta: col_i32(r, 4),
            precio_unitario: col_f64(r, 5),
        })
        .collect())
}

pub async fn cargar_devoluciones() -> Result<Vec<DevolucionResumen>, String> {
    let mut cn = conectar_sql().await?;
    let rows = cn
        .query(
            "SELECT id_devolucion, folio_venta, CONVERT(VARCHAR(19), fecha_hora, 120), tipo_devolucion, CAST(monto_reembolsado AS FLOAT), motivo, producto, cantidad FROM VistaDevolucionesDetalladas ORDER BY id_devolucion DESC",
            &[],
        )
        .await
        .map_err(|e| e.to_string())?
        .into_first_result()
        .await
        .map_err(|e| e.to_string())?;

    Ok(rows
        .iter()
        .map(|r| DevolucionResumen {
            id_devolucion: col_i32(r, 0),
            folio_venta: col_i32(r, 1),
            fecha_hora: col_str(r, 2),
            tipo_devolucion: col_str(r, 3),
            monto_reembolsado: col_f64(r, 4),
            motivo: col_str(r, 5),
            producto: col_str(r, 6),
            cantidad: col_i32(r, 7),
        })
        .collect())
}

pub async fn registrar_devolucion_total(id_cuenta: i32, folio: i32, motivo: &str) -> Result<f64, String> {
    let detalles = cargar_detalle_venta(folio).await?;
    if detalles.is_empty() {
        return Err("No se encontraron líneas para ese ticket.".to_string());
    }
    let mut reembolso = 0.0;
    for d in &detalles {
        let pend = (d.cantidad - d.cantidad_devuelta).max(0);
        reembolso += (pend as f64) * d.precio_unitario;
    }
    if reembolso <= 0.0 {
        return Err("Este ticket ya fue devuelto por completo.".to_string());
    }

    let mut cn = conectar_sql().await?;
    let row = cn
        .query(
            "INSERT INTO Devoluciones (folio_venta, tipo_devolucion, monto_reembolsado, motivo) OUTPUT INSERTED.id_devolucion VALUES (@P1, 'TOTAL', @P2, @P3)",
            &[&folio, &reembolso, &motivo.trim()],
        )
        .await
        .map_err(|e| e.to_string())?
        .into_first_result()
        .await
        .map_err(|e| e.to_string())?;
    let id_dev = row.first().map(|r| col_i32(r, 0)).unwrap_or(0);

    for d in detalles {
        let pend = (d.cantidad - d.cantidad_devuelta).max(0);
        if pend <= 0 {
            continue;
        }
        let sub = (pend as f64) * d.precio_unitario;
        cn.execute(
            "INSERT INTO Detalle_Devoluciones (id_devolucion, id_producto, cantidad, precio_unitario, subtotal_reembolsado) VALUES (@P1, @P2, @P3, @P4, @P5)",
            &[&id_dev, &d.id_producto, &pend, &d.precio_unitario, &sub],
        )
        .await
        .ok();
        cn.execute(
            "UPDATE Detalle_Ventas SET cantidad_devuelta = cantidad WHERE folio_venta = @P1 AND id_producto = @P2",
            &[&folio, &d.id_producto],
        )
        .await
        .ok();
        cn.execute(
            "UPDATE Tienda_Catalogo SET stock_actual = stock_actual + @P1 WHERE id_cuenta = @P2 AND id_producto = @P3",
            &[&pend, &id_cuenta, &d.id_producto],
        )
        .await
        .ok();
        if id_cuenta == 1 {
            cn.execute(
                "UPDATE Productos SET stock_actual = stock_actual + @P1 WHERE id_producto = @P2",
                &[&pend, &d.id_producto],
            )
            .await
            .ok();
        }
    }
    cn.execute(
        "UPDATE Ventas SET estado = 'DEVUELTA_TOTAL' WHERE folio = @P1",
        &[&folio],
    )
    .await
    .ok();
    Ok(reembolso)
}

pub async fn cargar_auditoria() -> Result<Vec<MovimientoAuditoria>, String> {
    let mut cn = conectar_sql().await?;
    let rows = cn
        .query(
            "SELECT id_movimiento, CONVERT(VARCHAR(19), fecha_hora, 120), codigo_barras, producto, tipo_movimiento, cantidad, stock_anterior, stock_nuevo, CAST(costo_perdida_estimada AS FLOAT), ISNULL(motivo, '') FROM VistaAuditoriaInventario ORDER BY id_movimiento DESC",
            &[],
        )
        .await
        .map_err(|e| e.to_string())?
        .into_first_result()
        .await
        .map_err(|e| e.to_string())?;

    Ok(rows
        .iter()
        .map(|r| MovimientoAuditoria {
            id_movimiento: col_i32(r, 0),
            fecha_hora: col_str(r, 1),
            codigo_barras: col_str(r, 2),
            producto: col_str(r, 3),
            tipo_movimiento: col_str(r, 4),
            cantidad: col_i32(r, 5),
            stock_anterior: col_i32(r, 6),
            stock_nuevo: col_i32(r, 7),
            costo_perdida_estimada: col_f64(r, 8),
            motivo: col_str(r, 9),
        })
        .collect())
}

pub async fn registrar_ajuste_inventario(
    id_cuenta: i32,
    id_producto: i32,
    tipo: &str,
    cantidad: i32,
    stock_actual: i32,
    motivo: &str,
) -> Result<i32, String> {
    let nuevo_stock = match tipo {
        "ENTRADA" => stock_actual + cantidad,
        _ => (stock_actual - cantidad).max(0),
    };
    let mut cn = conectar_sql().await?;
    cn.execute(
        "UPDATE Tienda_Catalogo SET stock_actual = @P1 WHERE id_cuenta = @P2 AND id_producto = @P3",
        &[&nuevo_stock, &id_cuenta, &id_producto],
    )
    .await
    .map_err(|e| e.to_string())?;
    if id_cuenta == 1 {
        cn.execute(
            "UPDATE Productos SET stock_actual = @P1 WHERE id_producto = @P2",
            &[&nuevo_stock, &id_producto],
        )
        .await
        .ok();
    }
    cn.execute(
        "INSERT INTO Movimientos_Inventario (id_producto, tipo_movimiento, cantidad, stock_anterior, stock_nuevo, motivo) VALUES (@P1, @P2, @P3, @P4, @P5, @P6)",
        &[&id_producto, &tipo, &cantidad, &stock_actual, &nuevo_stock, &motivo.trim()],
    )
    .await
    .map_err(|e| e.to_string())?;
    Ok(nuevo_stock)
}

pub async fn cargar_cortes() -> Result<Vec<CorteCaja>, String> {
    let mut cn = conectar_sql().await?;
    let rows = cn
        .query(
            "SELECT id_corte, CONVERT(VARCHAR(19), fecha_apertura, 120), ISNULL(CONVERT(VARCHAR(19), fecha_cierre, 120), '-'), CAST(saldo_inicial AS FLOAT), CAST(total_ventas_sistema AS FLOAT), CAST(dinero_real_caja AS FLOAT), CAST(diferencia AS FLOAT), estado, ISNULL(observaciones, ''), total_tickets_cobrados FROM VistaResumenCortes ORDER BY id_corte DESC",
            &[],
        )
        .await
        .map_err(|e| e.to_string())?
        .into_first_result()
        .await
        .map_err(|e| e.to_string())?;

    Ok(rows
        .iter()
        .map(|r| CorteCaja {
            id_corte: col_i32(r, 0),
            fecha_apertura: col_str(r, 1),
            fecha_cierre: col_str(r, 2),
            saldo_inicial: col_f64(r, 3),
            total_ventas_sistema: col_f64(r, 4),
            dinero_real_caja: col_f64(r, 5),
            diferencia: col_f64(r, 6),
            estado: col_str(r, 7),
            observaciones: col_str(r, 8),
            total_tickets: col_i32(r, 9),
        })
        .collect())
}

pub async fn abrir_corte(saldo_inicial: f64) -> Result<(), String> {
    let mut cn = conectar_sql().await?;
    cn.execute(
        "INSERT INTO Cortes_Caja (saldo_inicial, total_ventas_sistema, estado, observaciones) VALUES (@P1, 0.00, 'ABIERTO', 'Turno abierto desde Rust POS')",
        &[&saldo_inicial],
    )
    .await
    .map_err(|e| e.to_string())?;
    Ok(())
}

pub async fn cerrar_corte(id_corte: i32, dinero_real: f64, esperado: f64, obs: &str) -> Result<(), String> {
    let dif = dinero_real - esperado;
    let mut cn = conectar_sql().await?;
    cn.execute(
        "UPDATE Cortes_Caja SET fecha_cierre = GETDATE(), dinero_real_caja = @P1, diferencia = @P2, estado = 'CERRADO', observaciones = @P3 WHERE id_corte = @P4",
        &[&dinero_real, &dif, &obs.trim(), &id_corte],
    )
    .await
    .map_err(|e| e.to_string())?;
    Ok(())
}

pub async fn cargar_resumen_ejecutivo() -> Result<Vec<ResumenEjecutivoMes>, String> {
    let mut cn = conectar_sql().await?;
    let rows = cn
        .query(
            "SELECT periodo_mensual, num_tickets, CAST(total_subtotal AS FLOAT), CAST(total_iva AS FLOAT), CAST(total_descuentos AS FLOAT), CAST(total_ingresos AS FLOAT) FROM VistaResumenEjecutivo ORDER BY anio DESC, mes DESC",
            &[],
        )
        .await
        .map_err(|e| e.to_string())?
        .into_first_result()
        .await
        .map_err(|e| e.to_string())?;

    Ok(rows
        .iter()
        .map(|r| ResumenEjecutivoMes {
            periodo: col_str(r, 0),
            num_tickets: col_i32(r, 1),
            total_subtotal: col_f64(r, 2),
            total_iva: col_f64(r, 3),
            total_descuentos: col_f64(r, 4),
            total_ingresos: col_f64(r, 5),
        })
        .collect())
}

pub fn cargar_fallback_desde_json(ruta_web: &Path) -> (Vec<Producto>, Vec<Categoria>, Vec<PromocionSugerida>) {
    let mut prods = Vec::new();
    let mut cats = Vec::new();
    let mut promos = Vec::new();
    let p_json = ruta_web.join("productos.json");
    let Ok(raw) = std::fs::read_to_string(p_json) else {
        return (prods, cats, promos);
    };
    let Ok(val) = serde_json::from_str::<serde_json::Value>(&raw) else {
        return (prods, cats, promos);
    };
    let Some(tienda) = val.get("tiendas").and_then(|t| t.get("tiendita")) else {
        return (prods, cats, promos);
    };
    if let Some(arr) = tienda.get("productos").and_then(|v| v.as_array()) {
        let mut seen_cats = HashMap::new();
        for (i, item) in arr.iter().enumerate() {
            let cat_nom = item["categoria"].as_str().unwrap_or("General").to_string();
            let id_cat = *seen_cats.entry(cat_nom.clone()).or_insert_with(|| {
                let id = (cats.len() + 1) as i32;
                cats.push(Categoria {
                    id_categoria: id,
                    nombre: cat_nom.clone(),
                    descripcion: "Categoría local".to_string(),
                    estado: true,
                });
                id
            });
            prods.push(Producto {
                id_producto: (i + 1) as i32,
                codigo_barras: item["barras"].as_str().unwrap_or("").to_string(),
                codigo_qr: item["codigo"].as_str().unwrap_or("").to_string(),
                nombre: item["nombre"].as_str().unwrap_or("").to_string(),
                contenido_neto: item["contenido"].as_str().unwrap_or("").to_string(),
                categoria: cat_nom,
                subcategoria: item["subcategoria"].as_str().unwrap_or("General").to_string(),
                precio_compra: item["precio"].as_str().and_then(|s| s.parse::<f64>().ok()).unwrap_or(0.0) * 0.78,
                precio_venta: item["precio"].as_str().and_then(|s| s.parse::<f64>().ok()).unwrap_or(0.0),
                stock_actual: item["stock"].as_i64().unwrap_or(0) as i32,
                stock_minimo: 5,
                estado: item["disponible"].as_bool().unwrap_or(true),
                descripcion: item["descripcion"].as_str().unwrap_or("").to_string(),
                id_categoria: id_cat,
                id_subcategoria: 0,
                imagen: item["imagen"].as_str().unwrap_or("").to_string(),
            });
        }
    }
    if let Some(arr) = tienda.get("promociones").and_then(|v| v.as_array()) {
        for (i, item) in arr.iter().enumerate() {
            promos.push(PromocionSugerida {
                id_promocion: (i + 1) as i32,
                id_cuenta: 1,
                tipo: item["tipo"].as_str().unwrap_or("DESCUENTO").to_string(),
                titulo: item["titulo"].as_str().unwrap_or("").to_string(),
                descripcion: item["descripcion"].as_str().unwrap_or("").to_string(),
                productos_qr: item["productos"].as_str().unwrap_or("").to_string(),
                precio_combo: item["precioCombo"].as_str().unwrap_or("0.00").to_string(),
                fecha_inicio: item["inicio"].as_str().unwrap_or("").to_string(),
                fecha_fin: item["fin"].as_str().unwrap_or("").to_string(),
                activa: true,
            });
        }
    }
    (prods, cats, promos)
}
