#![allow(dead_code)]

//! Capa de persistencia directa con Microsoft SQL Server (`TienditaPOS`) desde Rust.
//! Lee todas las tablas/vistas en un solo lote JSON (UTF-8) y persiste ventas, devoluciones,
//! movimientos de inventario, productos, categorías, subcategorías, promociones y cortes de caja.
//! Incluye respaldo automático desde `../web/productos.json` si SQL Server está apagado.

use crate::core::{
    Categoria, CorteCaja, DevolucionRegistro, MovimientoInventario, PartidaVendida, Producto,
    Promocion, Subcategoria, TicketVenta, TipoPromocion,
};
use serde::Deserialize;
use std::collections::HashMap;
use std::fs;
use std::path::{Path, PathBuf};
use std::process::Command;

#[cfg(windows)]
use std::os::windows::process::CommandExt;

#[cfg(windows)]
const CREATE_NO_WINDOW: u32 = 0x08000000;

pub struct DatosSistema {
    pub categorias: Vec<Categoria>,
    pub subcategorias: Vec<Subcategoria>,
    pub productos: Vec<Producto>,
    pub promociones: Vec<Promocion>,
    pub cortes: Vec<CorteCaja>,
    pub tickets: Vec<TicketVenta>,
    pub devoluciones: Vec<DevolucionRegistro>,
    pub movimientos: Vec<MovimientoInventario>,
    pub conectado_sql: bool,
    pub mensaje_origen: String,
}

pub fn sql_esc(s: &str) -> String {
    s.replace('\'', "''")
}

use std::sync::atomic::{AtomicU64, Ordering};

static SQL_SEQ: AtomicU64 = AtomicU64::new(0);

fn ejecutar_sqlcmd(sql: &str, json_output: bool) -> Result<String, String> {
    let seq = SQL_SEQ.fetch_add(1, Ordering::Relaxed);
    let pid = std::process::id();
    let tmp_dir = std::env::temp_dir();
    let in_path = tmp_dir.join(format!("tienditapos_sql_in_{}_{}.sql", pid, seq));
    let out_path = tmp_dir.join(format!("tienditapos_sql_out_{}_{}.txt", pid, seq));

    // Escribir SQL en UTF-8 (sin BOM) y leer salida en UTF-8 (-f 65001) para preservar acentos y ñ con CREATE_NO_WINDOW
    fs::write(&in_path, sql.as_bytes()).map_err(|e| format!("No se pudo preparar consulta SQL: {}", e))?;

    let mut cmd = Command::new("sqlcmd");
    cmd.args([
        "-S", "localhost,1433",
        "-U", "sa",
        "-P", "123456",
        "-C",
        "-d", "TienditaPOS",
        "-f", "65001",
        "-l", "2",
        "-b",
    ]);
    if json_output {
        cmd.args(["-y", "0"]);
    } else {
        cmd.args(["-h", "-1", "-W"]);
    }
    cmd.arg("-i").arg(&in_path);
    cmd.arg("-o").arg(&out_path);

    #[cfg(windows)]
    cmd.creation_flags(CREATE_NO_WINDOW);

    let out = cmd.output();
    let _ = fs::remove_file(&in_path);

    let out = match out {
        Ok(o) => o,
        Err(e) => {
            let _ = fs::remove_file(&out_path);
            return Err(format!("sqlcmd no disponible: {}", e));
        }
    };

    let file_out = fs::read_to_string(&out_path).unwrap_or_default();
    let _ = fs::remove_file(&out_path);
    let clean = file_out.trim_start_matches('\u{feff}').trim().to_string();

    if !out.status.success() {
        let err = String::from_utf8_lossy(&out.stderr).trim().to_string();
        return Err(if !err.is_empty() {
            err
        } else if !clean.is_empty() {
            clean
        } else {
            String::from_utf8_lossy(&out.stdout).trim().to_string()
        });
    }
    Ok(clean)
}

pub fn ejecutar_sql(sql: &str) -> Result<(), String> {
    let query = format!("SET NOCOUNT ON; {}", sql);
    ejecutar_sqlcmd(&query, false).map(|_| ())
}

pub fn insertar_y_obtener_id(sql_insert: &str) -> Result<u32, String> {
    let query = format!("SET NOCOUNT ON; {}; SELECT CAST(SCOPE_IDENTITY() AS INT);", sql_insert);
    let out = ejecutar_sqlcmd(&query, false)?;
    for line in out.lines().rev() {
        if let Ok(id) = line.trim().parse::<u32>() {
            return Ok(id);
        }
    }
    Err(format!("No se pudo obtener SCOPE_IDENTITY(): {}", out))
}

// --- Estructuras de deserialización JSON desde SQL Server ---

#[derive(Deserialize)]
struct SnapshotSql {
    #[serde(default)]
    categorias: Vec<CatSql>,
    #[serde(default)]
    subcategorias: Vec<SubSql>,
    #[serde(default)]
    productos: Vec<ProdSql>,
    #[serde(default)]
    promociones: Vec<PromoSql>,
    #[serde(default)]
    cortes: Vec<CorteSql>,
    #[serde(default)]
    ventas: Vec<VentaSql>,
    #[serde(default)]
    detalles_venta: Vec<DetVentaSql>,
    #[serde(default)]
    devoluciones: Vec<DevSql>,
    #[serde(default)]
    movimientos: Vec<MovSql>,
}

#[derive(Deserialize)]
struct CatSql {
    id_categoria: u32,
    nombre: String,
    #[serde(default)]
    descripcion: String,
    #[serde(default = "uno_i32")]
    estado: i32,
}

#[derive(Deserialize)]
struct SubSql {
    id_subcategoria: u32,
    id_categoria: u32,
    categoria: String,
    subcategoria: String,
    #[serde(default)]
    descripcion: String,
    #[serde(default = "uno_i32")]
    estado: i32,
}

#[derive(Deserialize)]
struct ProdSql {
    id_producto: u32,
    codigo_barras: String,
    codigo_qr: String,
    nombre_producto: String,
    #[serde(default)]
    descripcion: String,
    #[serde(default)]
    contenido_neto: String,
    id_categoria: u32,
    categoria: String,
    #[serde(default)]
    id_subcategoria: u32,
    #[serde(default)]
    subcategoria: String,
    precio_compra: f64,
    precio_venta: f64,
    stock_actual: i32,
    stock_minimo: i32,
    #[serde(default = "uno_i32")]
    estado: i32,
    #[serde(default)]
    imagen: String,
}

#[derive(Deserialize)]
struct PromoSql {
    id_promocion: u32,
    tipo: String,
    titulo: String,
    #[serde(default)]
    descripcion: String,
    #[serde(default)]
    precio_combo: f64,
    #[serde(default)]
    descuento_porcentaje: f64,
    #[serde(default)]
    codigos: String,
    #[serde(default = "uno_i32")]
    estado: i32,
}

#[derive(Deserialize)]
struct CorteSql {
    id_corte: u32,
    #[serde(default)]
    fecha_apertura: String,
    #[serde(default)]
    fecha_cierre: String,
    #[serde(default)]
    saldo_inicial: f64,
    #[serde(default)]
    total_ventas_sistema: f64,
    #[serde(default)]
    dinero_real_caja: f64,
    #[serde(default)]
    diferencia: f64,
    #[serde(default)]
    estado: String,
    #[serde(default)]
    observaciones: String,
    #[serde(default)]
    total_tickets_cobrados: u32,
}

#[derive(Deserialize)]
struct VentaSql {
    folio: u32,
    #[serde(default)]
    fecha_hora: String,
    #[serde(default)]
    subtotal: f64,
    #[serde(default)]
    iva: f64,
    #[serde(default)]
    descuento: f64,
    #[serde(default)]
    total: f64,
    #[serde(default)]
    monto_pagado: f64,
    #[serde(default)]
    cambio: f64,
    #[serde(default)]
    metodo_pago: String,
    #[serde(default)]
    estado: String,
    #[serde(default)]
    id_corte: u32,
}

#[derive(Deserialize)]
struct DetVentaSql {
    folio: u32,
    id_producto: u32,
    codigo_barras: String,
    producto: String,
    categoria: String,
    #[serde(default)]
    id_categoria: u32,
    cantidad: i32,
    #[serde(default)]
    cantidad_devuelta: i32,
    precio_unitario: f64,
    subtotal: f64,
}

#[derive(Deserialize)]
struct DevSql {
    id_devolucion: u32,
    folio_venta: u32,
    #[serde(default)]
    fecha_hora: String,
    tipo_devolucion: String,
    producto: String,
    categoria: String,
    cantidad: i32,
    precio_unitario: f64,
    subtotal_reembolsado: f64,
    #[serde(default)]
    motivo: String,
}

#[derive(Deserialize)]
struct MovSql {
    id_movimiento: u32,
    #[serde(default)]
    fecha_hora: String,
    codigo_barras: String,
    producto: String,
    tipo_movimiento: String,
    cantidad: i32,
    stock_anterior: i32,
    stock_nuevo: i32,
    #[serde(default)]
    costo_perdida_estimada: f64,
    #[serde(default)]
    motivo: String,
}

fn uno_i32() -> i32 {
    1
}

pub fn cargar_datos_sistema() -> DatosSistema {
    let sql = "SET NOCOUNT ON; SELECT \
        (SELECT id_categoria, nombre, ISNULL(descripcion,'') AS descripcion, CAST(estado AS INT) AS estado FROM Categorias ORDER BY id_categoria FOR JSON PATH) AS categorias, \
        (SELECT id_subcategoria, id_categoria, categoria, subcategoria, ISNULL(descripcion,'') AS descripcion, CAST(estado AS INT) AS estado FROM VistaSubcategorias ORDER BY id_subcategoria FOR JSON PATH) AS subcategorias, \
        (SELECT id_producto, codigo_barras, codigo_qr, nombre_producto, ISNULL(descripcion,'') AS descripcion, ISNULL(contenido_neto,'') AS contenido_neto, id_categoria, categoria, id_subcategoria, subcategoria, CAST(precio_compra AS FLOAT) AS precio_compra, CAST(precio_venta AS FLOAT) AS precio_venta, stock_actual, stock_minimo, CAST(estado AS INT) AS estado, ISNULL(imagen,'') AS imagen FROM VistaProductosPOS ORDER BY id_producto FOR JSON PATH) AS productos, \
        (SELECT pr.id_promocion, pr.tipo, pr.titulo, ISNULL(pr.descripcion,'') AS descripcion, CAST(ISNULL(pr.precio_combo,0) AS FLOAT) AS precio_combo, CAST(ISNULL(pr.descuento_porcentaje,0) AS FLOAT) AS descuento_porcentaje, CAST(pr.estado AS INT) AS estado, ISNULL(STRING_AGG(p.codigo_qr, ','), '') AS codigos FROM Promociones pr LEFT JOIN Promociones_Productos pp ON pr.id_promocion = pp.id_promocion LEFT JOIN Productos p ON pp.id_producto = p.id_producto WHERE pr.id_cuenta = 1 GROUP BY pr.id_promocion, pr.tipo, pr.titulo, pr.descripcion, pr.precio_combo, pr.descuento_porcentaje, pr.estado ORDER BY pr.id_promocion FOR JSON PATH) AS promociones, \
        (SELECT id_corte, CONVERT(VARCHAR(19), fecha_apertura, 120) AS fecha_apertura, ISNULL(CONVERT(VARCHAR(19), fecha_cierre, 120), 'En curso') AS fecha_cierre, CAST(saldo_inicial AS FLOAT) AS saldo_inicial, CAST(total_ventas_sistema AS FLOAT) AS total_ventas_sistema, CAST(dinero_real_caja AS FLOAT) AS dinero_real_caja, CAST(diferencia AS FLOAT) AS diferencia, estado, ISNULL(observaciones,'') AS observaciones, total_tickets_cobrados FROM VistaResumenCortes ORDER BY id_corte DESC FOR JSON PATH) AS cortes, \
        (SELECT folio, CONVERT(VARCHAR(19), fecha_hora, 120) AS fecha_hora, CAST(subtotal AS FLOAT) AS subtotal, CAST(iva AS FLOAT) AS iva, CAST(descuento AS FLOAT) AS descuento, CAST(total AS FLOAT) AS total, CAST(monto_pagado AS FLOAT) AS monto_pagado, CAST(cambio AS FLOAT) AS cambio, metodo_pago, estado, id_corte FROM Ventas ORDER BY folio DESC FOR JSON PATH) AS ventas, \
        (SELECT folio, id_producto, codigo_barras, producto, categoria, id_categoria, cantidad, cantidad_devuelta, CAST(precio_unitario AS FLOAT) AS precio_unitario, CAST(subtotal AS FLOAT) AS subtotal FROM VistaVentasDetalladas ORDER BY folio DESC FOR JSON PATH) AS detalles_venta, \
        (SELECT id_devolucion, folio_venta, CONVERT(VARCHAR(19), fecha_hora, 120) AS fecha_hora, tipo_devolucion, producto, categoria, cantidad, CAST(precio_unitario AS FLOAT) AS precio_unitario, CAST(subtotal_reembolsado AS FLOAT) AS subtotal_reembolsado, ISNULL(motivo,'') AS motivo FROM VistaDevolucionesDetalladas ORDER BY id_devolucion DESC FOR JSON PATH) AS devoluciones, \
        (SELECT id_movimiento, CONVERT(VARCHAR(19), fecha_hora, 120) AS fecha_hora, codigo_barras, producto, tipo_movimiento, cantidad, stock_anterior, stock_nuevo, CAST(costo_perdida_estimada AS FLOAT) AS costo_perdida_estimada, ISNULL(motivo,'') AS motivo FROM VistaAuditoriaInventario ORDER BY id_movimiento DESC FOR JSON PATH) AS movimientos \
        FOR JSON PATH, WITHOUT_ARRAY_WRAPPER;";

    if let Ok(raw) = ejecutar_sqlcmd(sql, true) {
        let json_limpio: String = raw.lines().collect();
        if let Ok(snap) = serde_json::from_str::<SnapshotSql>(&json_limpio) {
            if !snap.productos.is_empty() {
                let categorias: Vec<Categoria> = snap
                    .categorias
                    .into_iter()
                    .map(|c| Categoria {
                        id: c.id_categoria,
                        nombre: c.nombre,
                        descripcion: c.descripcion,
                        activa: c.estado != 0,
                    })
                    .collect();

                let subcategorias: Vec<Subcategoria> = snap
                    .subcategorias
                    .into_iter()
                    .map(|s| Subcategoria {
                        id: s.id_subcategoria,
                        id_categoria: s.id_categoria,
                        nombre_categoria: s.categoria,
                        nombre: s.subcategoria,
                        descripcion: s.descripcion,
                        activa: s.estado != 0,
                    })
                    .collect();

                let productos: Vec<Producto> = snap
                    .productos
                    .into_iter()
                    .map(|p| Producto {
                        id: p.id_producto,
                        codigo_barras: p.codigo_barras,
                        codigo_qr: p.codigo_qr,
                        nombre: p.nombre_producto,
                        descripcion: p.descripcion,
                        contenido_neto: p.contenido_neto,
                        id_categoria: p.id_categoria,
                        categoria: p.categoria,
                        id_subcategoria: p.id_subcategoria,
                        subcategoria: p.subcategoria,
                        precio_compra: p.precio_compra,
                        precio_venta: p.precio_venta,
                        stock_actual: p.stock_actual,
                        stock_minimo: p.stock_minimo,
                        activo: p.estado != 0,
                        imagen: p.imagen,
                    })
                    .collect();

                let promociones: Vec<Promocion> = snap
                    .promociones
                    .into_iter()
                    .map(|pr| {
                        let codigos: Vec<String> = pr
                            .codigos
                            .split(',')
                            .map(|s| s.trim().to_string())
                            .filter(|s| !s.is_empty())
                            .collect();
                        let val_ref = if pr.tipo.eq_ignore_ascii_case("DESCUENTO") && pr.descuento_porcentaje > 0.0 {
                            pr.descuento_porcentaje
                        } else {
                            pr.precio_combo
                        };
                        Promocion {
                            id: pr.id_promocion,
                            tipo: TipoPromocion::desde_texto(&pr.tipo, val_ref),
                            titulo: pr.titulo,
                            detalle: pr.descripcion,
                            precio_combo: pr.precio_combo,
                            justificacion: String::from("Vigente en SQL Server"),
                            codigos_afectados: codigos,
                            activa: pr.estado != 0,
                        }
                    })
                    .collect();

                let cortes: Vec<CorteCaja> = snap
                    .cortes
                    .into_iter()
                    .map(|c| CorteCaja {
                        id: c.id_corte,
                        fecha_apertura: c.fecha_apertura,
                        fecha_cierre: c.fecha_cierre,
                        saldo_inicial: c.saldo_inicial,
                        total_ventas_sistema: c.total_ventas_sistema,
                        dinero_real_caja: c.dinero_real_caja,
                        diferencia: c.diferencia,
                        estado: c.estado,
                        observaciones: c.observaciones,
                        total_tickets: c.total_tickets_cobrados,
                    })
                    .collect();

                let mut det_map: HashMap<u32, Vec<PartidaVendida>> = HashMap::new();
                for d in snap.detalles_venta {
                    det_map.entry(d.folio).or_default().push(PartidaVendida {
                        id_producto: d.id_producto,
                        codigo_barras: d.codigo_barras,
                        nombre: d.producto,
                        categoria: d.categoria,
                        id_categoria: d.id_categoria,
                        cantidad: d.cantidad,
                        cantidad_devuelta: d.cantidad_devuelta,
                        precio_unitario: d.precio_unitario,
                        subtotal: d.subtotal,
                    });
                }

                let tickets: Vec<TicketVenta> = snap
                    .ventas
                    .into_iter()
                    .map(|v| {
                        let partidas = det_map.remove(&v.folio).unwrap_or_default();
                        TicketVenta {
                            folio: v.folio,
                            fecha_hora: v.fecha_hora,
                            metodo_pago: v.metodo_pago,
                            estado: v.estado,
                            id_corte: v.id_corte,
                            subtotal_sin_iva: v.subtotal,
                            iva_16: v.iva,
                            descuento_total: v.descuento,
                            total: v.total,
                            monto_pagado: v.monto_pagado,
                            cambio: v.cambio,
                            partidas,
                        }
                    })
                    .collect();

                let devoluciones: Vec<DevolucionRegistro> = snap
                    .devoluciones
                    .into_iter()
                    .map(|d| DevolucionRegistro {
                        id: d.id_devolucion,
                        folio_venta: d.folio_venta,
                        fecha_hora: d.fecha_hora,
                        tipo: d.tipo_devolucion,
                        producto: d.producto,
                        categoria: d.categoria,
                        cantidad: d.cantidad,
                        precio_unitario: d.precio_unitario,
                        monto_reembolsado: d.subtotal_reembolsado,
                        motivo: d.motivo,
                    })
                    .collect();

                let movimientos: Vec<MovimientoInventario> = snap
                    .movimientos
                    .into_iter()
                    .map(|m| MovimientoInventario {
                        id: m.id_movimiento,
                        fecha_hora: m.fecha_hora,
                        codigo_barras: m.codigo_barras,
                        producto: m.producto,
                        tipo: m.tipo_movimiento,
                        cantidad: m.cantidad,
                        stock_anterior: m.stock_anterior,
                        stock_nuevo: m.stock_nuevo,
                        perdida_estimada: m.costo_perdida_estimada,
                        motivo: m.motivo,
                    })
                    .collect();

                let msg = format!(
                    "Conectado a SQL Server (TienditaPOS): {} categorías, {} subcategorías, {} productos, {} ventas.",
                    categorias.len(),
                    subcategorias.len(),
                    productos.len(),
                    tickets.len()
                );
                return DatosSistema {
                    categorias,
                    subcategorias,
                    productos,
                    promociones,
                    cortes,
                    tickets,
                    devoluciones,
                    movimientos,
                    conectado_sql: true,
                    mensaje_origen: msg,
                };
            }
        }
    }

    cargar_respaldo_local()
}

// =========================================================================
// RESOLUCIÓN DE IMÁGENES REALES DE LOS 400 PRODUCTOS Y LOGOTIPO
// =========================================================================

pub fn resolver_ruta_imagen(nombre_imagen: &str) -> Option<PathBuf> {
    let clean = nombre_imagen.trim();
    if clean.is_empty() {
        return None;
    }
    let just_name = Path::new(clean)
        .file_name()
        .and_then(|n| n.to_str())
        .unwrap_or(clean);

    let candidatos = [
        PathBuf::from("../src/application/recursos/productos").join(just_name),
        PathBuf::from("src/application/recursos/productos").join(just_name),
        PathBuf::from("../web/img").join(just_name),
        PathBuf::from("web/img").join(just_name),
        PathBuf::from(r"C:\Users\willy\eclipse-workspace\TienditaPOS\src\application\recursos\productos").join(just_name),
        PathBuf::from(clean),
    ];
    candidatos.into_iter().find(|p| p.exists())
}

pub fn resolver_ruta_logo() -> Option<PathBuf> {
    let candidatos = [
        PathBuf::from("../src/application/recursos/logo_tiendita.png"),
        PathBuf::from("src/application/recursos/logo_tiendita.png"),
        PathBuf::from(r"C:\Users\willy\eclipse-workspace\TienditaPOS\src\application\recursos\logo_tiendita.png"),
    ];
    candidatos.into_iter().find(|p| p.exists())
}

pub fn copiar_imagen_producto(origen: &Path, codigo_qr: &str) -> Result<String, String> {
    let ext = origen
        .extension()
        .and_then(|e| e.to_str())
        .map(|s| s.to_lowercase())
        .unwrap_or_else(|| "png".into());
    let ext_ok = if ext == "jpg" || ext == "jpeg" { "jpg" } else { "png" };
    let base = if codigo_qr.trim().is_empty() {
        format!("prod_{}", chrono::Local::now().timestamp())
    } else {
        codigo_qr.trim().to_lowercase()
    };
    let nuevo_nombre = format!("{}.{}", base, ext_ok);

    let dir_res = Path::new("../src/application/recursos/productos");
    if dir_res.exists() {
        fs::copy(origen, dir_res.join(&nuevo_nombre))
            .map_err(|e| format!("Error copiando imagen a recursos: {}", e))?;
    }
    let dir_web = Path::new("../web/img");
    if dir_web.exists() {
        let _ = fs::copy(origen, dir_web.join(&nuevo_nombre));
    }
    Ok(nuevo_nombre)
}

// =========================================================================
// RESPALDO LOCAL SI SQL SERVER NO ESTÁ CONECTADO
// =========================================================================

#[derive(Deserialize)]
struct ProductosJsonRoot {
    tiendas: HashMap<String, TiendaJson>,
}
#[derive(Deserialize)]
struct TiendaJson {
    productos: Vec<ProductoJson>,
}
#[derive(Deserialize)]
struct ProductoJson {
    #[serde(rename = "codigoQr")]
    codigo_qr: String,
    #[serde(rename = "codigoBarras")]
    codigo_barras: String,
    nombre: String,
    categoria: String,
    #[serde(default)]
    contenido: String,
    precio: f64,
    stock: i32,
    #[serde(default)]
    imagen: String,
}

fn cargar_respaldo_local() -> DatosSistema {
    let mut productos = Vec::new();
    let mut categorias = Vec::new();
    let mut subcategorias = Vec::new();
    let mut cat_ids: HashMap<String, u32> = HashMap::new();

    for ruta in ["../web/productos.json", "web/productos.json"] {
        if let Ok(txt) = fs::read_to_string(ruta) {
            if let Ok(root) = serde_json::from_str::<ProductosJsonRoot>(&txt) {
                if let Some(t) = root.tiendas.get("tiendita").or_else(|| root.tiendas.values().next()) {
                    for (idx, p) in t.productos.iter().enumerate() {
                        let next_cat_id = (cat_ids.len() + 1) as u32;
                        let id_cat = *cat_ids.entry(p.categoria.clone()).or_insert_with(|| {
                            categorias.push(Categoria {
                                id: next_cat_id,
                                nombre: p.categoria.clone(),
                                descripcion: String::from("Categoría de catálogo local"),
                                activa: true,
                            });
                            subcategorias.push(Subcategoria {
                                id: next_cat_id,
                                id_categoria: next_cat_id,
                                nombre_categoria: p.categoria.clone(),
                                nombre: String::from("General"),
                                descripcion: String::from("Subcategoría general"),
                                activa: true,
                            });
                            next_cat_id
                        });
                        let img = Path::new(&p.imagen)
                            .file_name()
                            .and_then(|n| n.to_str())
                            .unwrap_or("")
                            .to_string();
                        productos.push(Producto {
                            id: (idx + 1) as u32,
                            codigo_barras: p.codigo_barras.clone(),
                            codigo_qr: p.codigo_qr.clone(),
                            nombre: p.nombre.clone(),
                            descripcion: p.nombre.clone(),
                            contenido_neto: p.contenido.clone(),
                            id_categoria: id_cat,
                            categoria: p.categoria.clone(),
                            id_subcategoria: id_cat,
                            subcategoria: String::from("General"),
                            precio_compra: ((p.precio * 0.72) * 100.0).round() / 100.0,
                            precio_venta: p.precio,
                            stock_actual: p.stock,
                            stock_minimo: 5,
                            activo: true,
                            imagen: img,
                        });
                    }
                    break;
                }
            }
        }
    }

    let ahora = chrono::Local::now().format("%Y-%m-%d %H:%M:%S").to_string();
    let cortes = vec![CorteCaja {
        id: 1,
        fecha_apertura: ahora,
        fecha_cierre: String::from("En curso"),
        saldo_inicial: 350.0,
        total_ventas_sistema: 0.0,
        dinero_real_caja: 0.0,
        diferencia: 0.0,
        estado: String::from("ABIERTO"),
        observaciones: String::from("Turno local"),
        total_tickets: 0,
    }];

    DatosSistema {
        categorias,
        subcategorias,
        productos,
        promociones: Vec::new(),
        cortes,
        tickets: Vec::new(),
        devoluciones: Vec::new(),
        movimientos: Vec::new(),
        conectado_sql: false,
        mensaje_origen: String::from("Modo Local activo (SQL Server no respondió; cargado respaldo JSON)"),
    }
}
