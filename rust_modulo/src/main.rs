mod core;
mod db;
mod reports;

use core::{
    analizar_reabastecimiento, analizar_y_generar_promociones, calcular_venta_con_promos,
    Categoria, CorteCaja, DevolucionRegistro, MovimientoInventario, PartidaCarrito, PartidaVendida,
    Producto, Promocion, Subcategoria, TicketVenta, TipoPromocion,
};
use db::{
    cargar_datos_sistema, copiar_imagen_producto, ejecutar_sql, insertar_y_obtener_id,
    resolver_ruta_imagen, resolver_ruta_logo, sql_esc,
};
use eframe::egui;
use qrcode::QrCode;
use reports::{
    exportar_comprobante_devolucion_html, exportar_reporte_html_imprimible,
    exportar_ticket_venta_html, generar_reporte, ReporteGenerado, CATALOGO_REPORTES,
};
use std::collections::HashMap;

#[derive(PartialEq, Clone, Copy)]
enum VistaActiva {
    PuntoVenta,
    CatalogoQR,
    NuevoProducto,
    CategoriasSubcat,
    Devoluciones,
    Reportes,
    PromocionesIA,
    CortesCaja,
    MermasAjustes,
}

struct TienditaRustApp {
    vista: VistaActiva,
    conectado_sql: bool,

    // Datos sincronizados con SQL Server
    categorias: Vec<Categoria>,
    subcategorias: Vec<Subcategoria>,
    productos: Vec<Producto>,
    promociones: Vec<Promocion>,
    cortes: Vec<CorteCaja>,
    tickets: Vec<TicketVenta>,
    devoluciones: Vec<DevolucionRegistro>,
    movimientos: Vec<MovimientoInventario>,

    // Caches de texturas (Imágenes reales de los 400 productos + QR + Logo)
    cache_imagenes: HashMap<String, Option<egui::TextureHandle>>,
    cache_qr: HashMap<String, egui::TextureHandle>,
    textura_logo: Option<egui::TextureHandle>,
    logo_intentado: bool,

    // 1. Punto de Venta
    busqueda_pos: String,
    cant_pos_str: String,
    carrito: Vec<PartidaCarrito>,
    metodo_pago: String,
    descuento_manual_str: String,
    monto_recibido_str: String,

    // 2. Catálogo e Impresión QR
    busqueda_cat: String,
    filtro_cat_id: u32,
    filtro_sub_id: u32,
    filtro_estado: String,
    solo_bajo_stock: bool,
    prod_sel_id: Option<u32>,
    edicion_rapida_precio: String,
    edicion_rapida_stock: String,

    // 3. Registrar / Modificar Producto
    form_prod_id: Option<u32>,
    form_codigo_barras: String,
    form_codigo_qr: String,
    form_nombre: String,
    form_contenido: String,
    form_cat_id: u32,
    form_sub_id: u32,
    form_pcompra: String,
    form_pventa: String,
    form_stock_act: String,
    form_stock_min: String,
    form_imagen: String,

    // 4. Categorías y Subcategorías
    cat_sel_id: Option<u32>,
    form_cat_nom: String,
    form_cat_desc: String,
    sub_sel_id: Option<u32>,
    form_sub_padre_id: u32,
    form_sub_nom: String,
    form_sub_desc: String,

    // 5. Devoluciones
    buscar_folio_dev: String,
    folio_sel_dev: Option<u32>,
    cant_dev_parcial: String,
    motivo_dev: String,

    // 6. Reportes (13 Reportes)
    rep_sel_codigo: String,
    rep_fecha_ini: String,
    rep_fecha_fin: String,
    rep_cat_id: u32,
    rep_sub_id: u32,
    reporte_actual: Option<ReporteGenerado>,

    // 7. Promociones e IA
    promo_tipo: String,
    promo_titulo: String,
    promo_detalle: String,
    promo_prod1_qr: String,
    promo_prod2_qr: String,
    promo_valor_str: String,

    // 8. Cortes de Caja
    dinero_real_corte_str: String,
    obs_corte: String,

    // 9. Mermas y Ajustes
    inv_prod_id: u32,
    inv_tipo_mov: String,
    inv_cant_str: String,
    inv_motivo: String,

    // Barra de estado
    mensaje_estado: String,
    mensaje_es_error: bool,

    // Modo opcional de captura automática para documentación (--capturar-docs <dir>)
    captura_dir: Option<String>,
    captura_paso: u8,
    captura_frames: u8,
}

impl TienditaRustApp {
    fn new() -> Self {
        let datos = cargar_datos_sistema();
        let prod_sel_id = datos.productos.first().map(|p| p.id);
        let (ed_p, ed_s) = datos
            .productos
            .first()
            .map(|p| (format!("{:.2}", p.precio_venta), p.stock_actual.to_string()))
            .unwrap_or_else(|| (String::from("0.00"), String::from("0")));
        let form_cat_id = datos.categorias.first().map(|c| c.id).unwrap_or(1);
        let form_sub_id = datos
            .subcategorias
            .iter()
            .find(|s| s.id_categoria == form_cat_id)
            .map(|s| s.id)
            .unwrap_or(1);
        let folio_sel_dev = datos.tickets.first().map(|t| t.folio);
        let inv_prod_id = datos.productos.first().map(|p| p.id).unwrap_or(1);
        let promo_prod1_qr = datos.productos.first().map(|p| p.codigo_qr.clone()).unwrap_or_default();
        let promo_prod2_qr = datos.productos.get(1).map(|p| p.codigo_qr.clone()).unwrap_or_default();

        let hoy = chrono::Local::now().format("%Y-%m-%d").to_string();
        let hace_2m = (chrono::Local::now() - chrono::Duration::days(60))
            .format("%Y-%m-%d")
            .to_string();

        let mut app = Self {
            vista: VistaActiva::PuntoVenta,
            conectado_sql: datos.conectado_sql,
            categorias: datos.categorias,
            subcategorias: datos.subcategorias,
            productos: datos.productos,
            promociones: datos.promociones,
            cortes: datos.cortes,
            tickets: datos.tickets,
            devoluciones: datos.devoluciones,
            movimientos: datos.movimientos,
            cache_imagenes: HashMap::new(),
            cache_qr: HashMap::new(),
            textura_logo: None,
            logo_intentado: false,
            busqueda_pos: String::new(),
            cant_pos_str: String::from("1"),
            carrito: Vec::new(),
            metodo_pago: String::from("EFECTIVO"),
            descuento_manual_str: String::from("0"),
            monto_recibido_str: String::new(),
            busqueda_cat: String::new(),
            filtro_cat_id: 0,
            filtro_sub_id: 0,
            filtro_estado: String::from("ACTIVOS"),
            solo_bajo_stock: false,
            prod_sel_id,
            edicion_rapida_precio: ed_p,
            edicion_rapida_stock: ed_s,
            form_prod_id: None,
            form_codigo_barras: String::new(),
            form_codigo_qr: String::new(),
            form_nombre: String::new(),
            form_contenido: String::new(),
            form_cat_id,
            form_sub_id,
            form_pcompra: String::new(),
            form_pventa: String::new(),
            form_stock_act: String::from("10"),
            form_stock_min: String::from("5"),
            form_imagen: String::new(),
            cat_sel_id: None,
            form_cat_nom: String::new(),
            form_cat_desc: String::new(),
            sub_sel_id: None,
            form_sub_padre_id: form_cat_id,
            form_sub_nom: String::new(),
            form_sub_desc: String::new(),
            buscar_folio_dev: String::new(),
            folio_sel_dev,
            cant_dev_parcial: String::from("1"),
            motivo_dev: String::from("Cambio solicitado por cliente"),
            rep_sel_codigo: String::from("INV-01"),
            rep_fecha_ini: hace_2m,
            rep_fecha_fin: hoy,
            rep_cat_id: 0,
            rep_sub_id: 0,
            reporte_actual: None,
            promo_tipo: String::from("COMBO"),
            promo_titulo: String::new(),
            promo_detalle: String::new(),
            promo_prod1_qr,
            promo_prod2_qr,
            promo_valor_str: String::from("29.00"),
            dinero_real_corte_str: String::new(),
            obs_corte: String::new(),
            inv_prod_id,
            inv_tipo_mov: String::from("ENTRADA"),
            inv_cant_str: String::from("10"),
            inv_motivo: String::new(),
            mensaje_estado: datos.mensaje_origen,
            mensaje_es_error: false,
            captura_dir: None,
            captura_paso: 0,
            captura_frames: 0,
        };
        app.actualizar_vista_previa_reporte();
        app
    }

    fn set_ok(&mut self, msg: impl Into<String>) {
        self.mensaje_estado = msg.into();
        self.mensaje_es_error = false;
    }

    fn set_err(&mut self, msg: impl Into<String>) {
        self.mensaje_estado = msg.into();
        self.mensaje_es_error = true;
    }

    fn ahora_str() -> String {
        chrono::Local::now().format("%Y-%m-%d %H:%M:%S").to_string()
    }

    fn recargar_desde_sql(&mut self) {
        let datos = cargar_datos_sistema();
        self.conectado_sql = datos.conectado_sql;
        self.categorias = datos.categorias;
        self.subcategorias = datos.subcategorias;
        self.productos = datos.productos;
        self.promociones = datos.promociones;
        self.cortes = datos.cortes;
        self.tickets = datos.tickets;
        self.devoluciones = datos.devoluciones;
        self.movimientos = datos.movimientos;
        self.set_ok(datos.mensaje_origen);
        self.actualizar_vista_previa_reporte();
    }

    // =========================================================================
    // CARGA Y CACHE DE TEXTURAS REALES (IMÁGENES DE PRODUCTOS, LOGO Y QR)
    // =========================================================================

    fn cargar_textura_desde_archivo(
        ctx: &egui::Context,
        clave: &str,
        ruta: &std::path::Path,
        max_dim: u32,
    ) -> Option<egui::TextureHandle> {
        let img = image::open(ruta).ok()?;
        let resized = if img.width() > max_dim || img.height() > max_dim {
            img.thumbnail(max_dim, max_dim)
        } else {
            img
        };
        let rgba = resized.to_rgba8();
        let size = [rgba.width() as usize, rgba.height() as usize];
        let color_img = egui::ColorImage::from_rgba_unmultiplied(size, rgba.as_raw());
        Some(ctx.load_texture(clave, color_img, egui::TextureOptions::LINEAR))
    }

    fn asegurar_logo(&mut self, ctx: &egui::Context) -> Option<egui::TextureHandle> {
        if !self.logo_intentado {
            self.logo_intentado = true;
            if let Some(ruta) = resolver_ruta_logo() {
                self.textura_logo = Self::cargar_textura_desde_archivo(ctx, "logo_tiendita", &ruta, 200);
            }
        }
        self.textura_logo.clone()
    }

    fn obtener_imagen_producto(
        &mut self,
        ctx: &egui::Context,
        nombre_imagen: &str,
    ) -> Option<egui::TextureHandle> {
        let key = nombre_imagen.trim();
        if key.is_empty() {
            return None;
        }
        if !self.cache_imagenes.contains_key(key) {
            let tex = resolver_ruta_imagen(key)
                .and_then(|ruta| Self::cargar_textura_desde_archivo(ctx, &format!("prod_img_{}", key), &ruta, 320));
            self.cache_imagenes.insert(key.to_string(), tex);
        }
        self.cache_imagenes.get(key).cloned().flatten()
    }

    fn obtener_qr_producto(
        &mut self,
        ctx: &egui::Context,
        codigo_qr: &str,
    ) -> Option<egui::TextureHandle> {
        let key = codigo_qr.trim();
        if key.is_empty() {
            return None;
        }
        if !self.cache_qr.contains_key(key) {
            let contenido = format!("http://localhost:8080/producto?id={}", key);
            if let Ok(code) = QrCode::new(contenido.as_bytes()) {
                let w_mod = code.width();
                let quiet = 3usize;
                let scale = 6usize;
                let total = (w_mod + quiet * 2) * scale;
                let mut pixels = vec![egui::Color32::WHITE; total * total];
                let dark = egui::Color32::from_rgb(15, 23, 42);
                for y in 0..w_mod {
                    for x in 0..w_mod {
                        if code[(x, y)] == qrcode::Color::Dark {
                            let px0 = (x + quiet) * scale;
                            let py0 = (y + quiet) * scale;
                            for dy in 0..scale {
                                for dx in 0..scale {
                                    pixels[(py0 + dy) * total + (px0 + dx)] = dark;
                                }
                            }
                        }
                    }
                }
                let color_img = egui::ColorImage {
                    size: [total, total],
                    pixels,
                };
                let handle = ctx.load_texture(
                    format!("qr_{}", key),
                    color_img,
                    egui::TextureOptions::NEAREST,
                );
                self.cache_qr.insert(key.to_string(), handle);
            }
        }
        self.cache_qr.get(key).cloned()
    }

    fn corte_activo(&self) -> Option<&CorteCaja> {
        self.cortes
            .iter()
            .find(|c| c.estado.eq_ignore_ascii_case("ABIERTO"))
            .or_else(|| self.cortes.first())
    }

    fn id_corte_activo(&self) -> u32 {
        self.corte_activo().map(|c| c.id).unwrap_or(1)
    }

    // =========================================================================
    // OPERACIONES DE NEGOCIO (SINCRONIZADAS CON SQL SERVER)
    // =========================================================================

    fn agregar_al_carrito(&mut self, prod_id: u32, cantidad: i32) {
        if cantidad <= 0 {
            self.set_err("La cantidad debe ser mayor a 0.");
            return;
        }
        let Some(prod) = self.productos.iter().find(|p| p.id == prod_id).cloned() else {
            return;
        };
        if !prod.activo {
            self.set_err(format!("'{}' está dado de baja lógica.", prod.nombre));
            return;
        }
        if let Some(item) = self.carrito.iter_mut().find(|c| c.producto.id == prod_id) {
            if item.cantidad + cantidad > prod.stock_actual {
                self.set_err(format!(
                    "Stock insuficiente para '{}' (disponibles: {}).",
                    prod.nombre, prod.stock_actual
                ));
                return;
            }
            item.cantidad += cantidad;
            item.subtotal = (item.cantidad as f64) * item.producto.precio_venta;
        } else {
            if cantidad > prod.stock_actual {
                self.set_err(format!(
                    "Stock insuficiente para '{}' (disponibles: {}).",
                    prod.nombre, prod.stock_actual
                ));
                return;
            }
            let pv = prod.precio_venta;
            self.carrito.push(PartidaCarrito {
                producto: prod,
                cantidad,
                subtotal: (cantidad as f64) * pv,
            });
        }
        self.set_ok("Producto agregado al carrito.");
    }

    fn parse_descuento_manual(&self) -> f64 {
        self.descuento_manual_str
            .trim()
            .replace('%', "")
            .parse::<f64>()
            .unwrap_or(0.0)
            .clamp(0.0, 100.0)
    }

    fn finalizar_cobro(&mut self) {
        if self.carrito.is_empty() {
            self.set_err("El carrito está vacío.");
            return;
        }
        for item in &mut self.carrito {
            if let Some(p) = self.productos.iter().find(|pr| pr.id == item.producto.id) {
                item.producto = p.clone();
            }
        }
        let desc_pct = self.parse_descuento_manual();
        let mut copia = self.carrito.clone();
        let preview = match calcular_venta_con_promos(&mut copia, &self.promociones, desc_pct, f64::MAX) {
            Ok(r) => r,
            Err(e) => {
                self.set_err(e);
                return;
            }
        };

        let monto_pagado = if self.monto_recibido_str.trim().is_empty() || self.metodo_pago == "TRANSFERENCIA" {
            preview.total_final
        } else {
            match self.monto_recibido_str.trim().parse::<f64>() {
                Ok(v) if v >= 0.0 => v,
                _ => {
                    self.set_err("Ingrese un monto recibido válido.");
                    return;
                }
            }
        };

        let mut carrito_final = self.carrito.clone();
        let resumen = match calcular_venta_con_promos(&mut carrito_final, &self.promociones, desc_pct, monto_pagado) {
            Ok(r) => r,
            Err(e) => {
                self.set_err(e);
                return;
            }
        };

        let id_corte = self.id_corte_activo();
        let mut folio = self.tickets.iter().map(|t| t.folio).max().unwrap_or(0) + 1;

        if self.conectado_sql {
            let sql_venta = format!(
                "INSERT INTO Ventas (subtotal, iva, descuento, total, monto_pagado, cambio, metodo_pago, estado, id_corte) \
                 VALUES ({:.2}, {:.2}, {:.2}, {:.2}, {:.2}, {:.2}, N'{}', N'COMPLETADA', {})",
                resumen.subtotal_sin_iva,
                resumen.iva_16,
                resumen.descuento_total,
                resumen.total_final,
                monto_pagado,
                resumen.cambio,
                sql_esc(&self.metodo_pago),
                id_corte
            );
            match insertar_y_obtener_id(&sql_venta) {
                Ok(id_bd) => {
                    folio = id_bd;
                    let mut lote = String::new();
                    for item in &carrito_final {
                        let stock_ant = item.producto.stock_actual;
                        let stock_nvo = (stock_ant - item.cantidad).max(0);
                        lote.push_str(&format!(
                            "INSERT INTO Detalle_Ventas (folio_venta, id_producto, cantidad, cantidad_devuelta, precio_unitario, subtotal) \
                             VALUES ({}, {}, {}, 0, {:.2}, {:.2}); \
                             UPDATE Productos SET stock_actual = {} WHERE id_producto = {}; \
                             INSERT INTO Movimientos_Inventario (id_producto, tipo_movimiento, cantidad, stock_anterior, stock_nuevo, motivo, folio_venta) \
                             VALUES ({}, N'SALIDA_VENTA', {}, {}, {}, N'Venta Ticket #{}', {}); ",
                            folio, item.producto.id, item.cantidad, item.producto.precio_venta, item.subtotal,
                            stock_nvo, item.producto.id,
                            item.producto.id, item.cantidad, stock_ant, stock_nvo, folio, folio
                        ));
                    }
                    lote.push_str(&format!(
                        "UPDATE Cortes_Caja SET total_ventas_sistema = (SELECT ISNULL(SUM(total), 0) FROM Ventas WHERE id_corte = {}) WHERE id_corte = {};",
                        id_corte, id_corte
                    ));
                    if let Err(e) = ejecutar_sql(&lote) {
                        self.set_err(format!("Advertencia SQL detalle venta: {}", e));
                    }
                }
                Err(e) => {
                    self.set_err(format!("No se pudo guardar en SQL Server (guardado local): {}", e));
                }
            }
        }

        let ahora = Self::ahora_str();
        let mut partidas_vendidas = Vec::new();
        for item in &carrito_final {
            if let Some(prod) = self.productos.iter_mut().find(|p| p.id == item.producto.id) {
                let stock_ant = prod.stock_actual;
                prod.stock_actual = (stock_ant - item.cantidad).max(0);
                let next_mov = self.movimientos.iter().map(|m| m.id).max().unwrap_or(0) + 1;
                self.movimientos.insert(
                    0,
                    MovimientoInventario {
                        id: next_mov,
                        fecha_hora: ahora.clone(),
                        codigo_barras: prod.codigo_barras.clone(),
                        producto: prod.nombre.clone(),
                        tipo: String::from("SALIDA_VENTA"),
                        cantidad: item.cantidad,
                        stock_anterior: stock_ant,
                        stock_nuevo: prod.stock_actual,
                        perdida_estimada: 0.0,
                        motivo: format!("Venta Ticket #{}", folio),
                    },
                );
            }
            partidas_vendidas.push(PartidaVendida {
                id_producto: item.producto.id,
                codigo_barras: item.producto.codigo_barras.clone(),
                nombre: item.producto.nombre.clone(),
                categoria: item.producto.categoria.clone(),
                id_categoria: item.producto.id_categoria,
                cantidad: item.cantidad,
                cantidad_devuelta: 0,
                precio_unitario: item.producto.precio_venta,
                subtotal: item.subtotal,
            });
        }

        let ticket_nuevo = TicketVenta {
            folio,
            fecha_hora: ahora,
            metodo_pago: self.metodo_pago.clone(),
            estado: String::from("COMPLETADA"),
            id_corte,
            subtotal_sin_iva: resumen.subtotal_sin_iva,
            iva_16: resumen.iva_16,
            descuento_total: resumen.descuento_total,
            total: resumen.total_final,
            monto_pagado,
            cambio: resumen.cambio,
            partidas: partidas_vendidas,
        };
        let _ = exportar_ticket_venta_html(&ticket_nuevo);
        self.tickets.insert(0, ticket_nuevo);

        if let Some(corte) = self.cortes.iter_mut().find(|c| c.id == id_corte) {
            corte.total_ventas_sistema += resumen.total_final;
            corte.total_tickets += 1;
        }

        self.folio_sel_dev = Some(folio);
        self.carrito.clear();
        self.monto_recibido_str.clear();
        self.descuento_manual_str = String::from("0");
        self.set_ok(format!(
            "Ticket #{} cobrado y guardado en SQL Server — Total: ${:.2} | IVA: ${:.2} | Cambio: ${:.2}",
            folio, resumen.total_final, resumen.iva_16, resumen.cambio
        ));
    }

    fn guardar_edicion_rapida_catalogo(&mut self) {
        let Some(id) = self.prod_sel_id else { return };
        let Ok(precio_nvo) = self.edicion_rapida_precio.trim().parse::<f64>() else {
            self.set_err("Precio de venta inválido.");
            return;
        };
        let Ok(stock_nvo) = self.edicion_rapida_stock.trim().parse::<i32>() else {
            self.set_err("Stock inválido.");
            return;
        };
        if precio_nvo < 0.0 || stock_nvo < 0 {
            self.set_err("Precio y stock deben ser >= 0.");
            return;
        }
        if self.conectado_sql {
            let _ = ejecutar_sql(&format!(
                "UPDATE Productos SET precio_venta = {:.2}, stock_actual = {} WHERE id_producto = {}; \
                 UPDATE Tienda_Catalogo SET precio_venta = {:.2}, stock_actual = {} WHERE id_cuenta = 1 AND id_producto = {};",
                precio_nvo, stock_nvo, id, precio_nvo, stock_nvo, id
            ));
        }
        if let Some(p) = self.productos.iter_mut().find(|pr| pr.id == id) {
            p.precio_venta = precio_nvo;
            p.stock_actual = stock_nvo;
            let nom = p.nombre.clone();
            self.set_ok(format!("'{}' actualizado: ${:.2} | Stock: {}", nom, precio_nvo, stock_nvo));
        }
    }

    fn cambiar_imagen_producto(&mut self, prod_id: u32) {
        if let Some(archivo) = rfd::FileDialog::new()
            .add_filter("Imágenes (PNG, JPG)", &["png", "jpg", "jpeg"])
            .pick_file()
        {
            let qr = self
                .productos
                .iter()
                .find(|p| p.id == prod_id)
                .map(|p| p.codigo_qr.clone())
                .unwrap_or_default();
            match copiar_imagen_producto(&archivo, &qr) {
                Ok(nuevo_nombre) => {
                    if self.conectado_sql {
                        let _ = ejecutar_sql(&format!(
                            "UPDATE Productos SET imagen = N'{}' WHERE id_producto = {};",
                            sql_esc(&nuevo_nombre),
                            prod_id
                        ));
                    }
                    self.cache_imagenes.remove(&nuevo_nombre);
                    if let Some(p) = self.productos.iter_mut().find(|pr| pr.id == prod_id) {
                        p.imagen = nuevo_nombre.clone();
                    }
                    self.set_ok(format!("Imagen actualizada y guardada: {}", nuevo_nombre));
                }
                Err(e) => self.set_err(e),
            }
        }
    }

    fn alternar_baja_producto(&mut self, prod_id: u32) {
        let Some(p) = self.productos.iter_mut().find(|pr| pr.id == prod_id) else { return };
        p.activo = !p.activo;
        let est_bit = if p.activo { 1 } else { 0 };
        let nom = p.nombre.clone();
        let act = p.activo;
        if self.conectado_sql {
            let _ = ejecutar_sql(&format!("UPDATE Productos SET estado = {} WHERE id_producto = {};", est_bit, prod_id));
        }
        self.set_ok(format!("'{}' ahora está {}.", nom, if act { "ACTIVO" } else { "INACTIVO (baja lógica)" }));
    }

    fn guardar_o_actualizar_producto_form(&mut self) {
        let cb = self.form_codigo_barras.trim().to_string();
        let nom = self.form_nombre.trim().to_string();
        if cb.is_empty() || nom.is_empty() {
            self.set_err("Código de barras y nombre son obligatorios.");
            return;
        }
        let p_compra = self.form_pcompra.trim().parse::<f64>().unwrap_or(0.0);
        let Ok(p_venta) = self.form_pventa.trim().parse::<f64>() else {
            self.set_err("Ingrese un precio de venta válido.");
            return;
        };
        let stock_act = self.form_stock_act.trim().parse::<i32>().unwrap_or(0).max(0);
        let stock_min = self.form_stock_min.trim().parse::<i32>().unwrap_or(5).max(0);
        let qr = if self.form_codigo_qr.trim().is_empty() {
            format!("PROD_{}", cb)
        } else {
            self.form_codigo_qr.trim().to_string()
        };
        let cat_nom = self
            .categorias
            .iter()
            .find(|c| c.id == self.form_cat_id)
            .map(|c| c.nombre.clone())
            .unwrap_or_else(|| "General".into());
        let sub_nom = self
            .subcategorias
            .iter()
            .find(|s| s.id == self.form_sub_id)
            .map(|s| s.nombre.clone())
            .unwrap_or_else(|| "General".into());

        if let Some(id_edit) = self.form_prod_id {
            if self.conectado_sql {
                let _ = ejecutar_sql(&format!(
                    "UPDATE Productos SET codigo_barras=N'{}', codigo_qr=N'{}', nombre=N'{}', contenido_neto=N'{}', \
                     precio_compra={:.2}, precio_venta={:.2}, stock_actual={}, stock_minimo={}, id_categoria={}, id_subcategoria={}, imagen=N'{}' \
                     WHERE id_producto={};",
                    sql_esc(&cb), sql_esc(&qr), sql_esc(&nom), sql_esc(&self.form_contenido),
                    p_compra, p_venta, stock_act, stock_min, self.form_cat_id, self.form_sub_id,
                    sql_esc(&self.form_imagen), id_edit
                ));
            }
            if let Some(p) = self.productos.iter_mut().find(|pr| pr.id == id_edit) {
                p.codigo_barras = cb;
                p.codigo_qr = qr;
                p.nombre = nom.clone();
                p.contenido_neto = self.form_contenido.clone();
                p.id_categoria = self.form_cat_id;
                p.categoria = cat_nom;
                p.id_subcategoria = self.form_sub_id;
                p.subcategoria = sub_nom;
                p.precio_compra = p_compra;
                p.precio_venta = p_venta;
                p.stock_actual = stock_act;
                p.stock_minimo = stock_min;
                p.imagen = self.form_imagen.clone();
            }
            self.set_ok(format!("Producto '{}' modificado con éxito.", nom));
        } else {
            let mut nuevo_id = self.productos.iter().map(|p| p.id).max().unwrap_or(0) + 1;
            if self.conectado_sql {
                let sql = format!(
                    "INSERT INTO Productos (codigo_barras, codigo_qr, nombre, descripcion, contenido_neto, precio_compra, precio_venta, stock_actual, stock_minimo, estado, imagen, id_categoria, id_subcategoria) \
                     VALUES (N'{}', N'{}', N'{}', N'{}', N'{}', {:.2}, {:.2}, {}, {}, 1, N'{}', {}, {})",
                    sql_esc(&cb), sql_esc(&qr), sql_esc(&nom), sql_esc(&nom), sql_esc(&self.form_contenido),
                    p_compra, p_venta, stock_act, stock_min, sql_esc(&self.form_imagen), self.form_cat_id, self.form_sub_id
                );
                match insertar_y_obtener_id(&sql) {
                    Ok(id_bd) => nuevo_id = id_bd,
                    Err(e) => {
                        self.set_err(format!("Error SQL al registrar producto (posible código duplicado): {}", e));
                        return;
                    }
                }
            }
            self.productos.push(Producto {
                id: nuevo_id,
                codigo_barras: cb,
                codigo_qr: qr,
                nombre: nom.clone(),
                descripcion: nom.clone(),
                contenido_neto: self.form_contenido.clone(),
                id_categoria: self.form_cat_id,
                categoria: cat_nom,
                id_subcategoria: self.form_sub_id,
                subcategoria: sub_nom,
                precio_compra: p_compra,
                precio_venta: p_venta,
                stock_actual: stock_act,
                stock_minimo: stock_min,
                activo: true,
                imagen: self.form_imagen.clone(),
            });
            self.limpiar_form_producto();
            self.set_ok(format!("Producto '{}' registrado con ID #{} en SQL Server.", nom, nuevo_id));
        }
    }

    fn limpiar_form_producto(&mut self) {
        self.form_prod_id = None;
        self.form_codigo_barras.clear();
        self.form_codigo_qr.clear();
        self.form_nombre.clear();
        self.form_contenido.clear();
        self.form_pcompra.clear();
        self.form_pventa.clear();
        self.form_stock_act = String::from("10");
        self.form_stock_min = String::from("5");
        self.form_imagen.clear();
    }

    fn actualizar_vista_previa_reporte(&mut self) {
        let promos_act = self.promociones.iter().filter(|p| p.activa).count();
        self.reporte_actual = Some(generar_reporte(
            &self.rep_sel_codigo,
            &self.rep_fecha_ini,
            &self.rep_fecha_fin,
            self.rep_cat_id,
            self.rep_sub_id,
            &self.productos,
            &self.categorias,
            &self.subcategorias,
            &self.tickets,
            &self.devoluciones,
            promos_act,
        ));
    }

    fn aplicar_movimiento_inventario(&mut self) {
        let Ok(valor) = self.inv_cant_str.trim().parse::<i32>() else {
            self.set_err("Ingrese un número entero válido.");
            return;
        };
        let es_entrada = self.inv_tipo_mov == "ENTRADA";
        let es_ajuste = self.inv_tipo_mov == "AJUSTE_INVENTARIO";
        if (!es_ajuste && valor <= 0) || (es_ajuste && valor < 0) {
            self.set_err(if es_ajuste { "El stock físico debe ser >= 0." } else { "La cantidad debe ser > 0." });
            return;
        }
        let Some(prod) = self.productos.iter_mut().find(|p| p.id == self.inv_prod_id) else {
            return;
        };
        let stock_ant = prod.stock_actual;
        let (stock_nvo, cant_mov) = if es_entrada {
            (stock_ant + valor, valor)
        } else if es_ajuste {
            if valor == stock_ant {
                self.set_err("El stock físico ya es igual al actual.");
                return;
            }
            (valor, (valor - stock_ant).abs())
        } else {
            if valor > stock_ant {
                self.set_err(format!("Stock insuficiente (actual: {}).", stock_ant));
                return;
            }
            (stock_ant - valor, valor)
        };

        let motivo = if self.inv_motivo.trim().is_empty() {
            if es_ajuste {
                if stock_nvo > stock_ant { "Ajuste positivo por conteo físico".into() } else { "Ajuste negativo por conteo físico".into() }
            } else {
                "Movimiento registrado desde Rust POS".into()
            }
        } else {
            self.inv_motivo.trim().to_string()
        };

        let perdida = if stock_nvo < stock_ant {
            ((cant_mov as f64) * prod.precio_compra * 100.0).round() / 100.0
        } else {
            0.0
        };
        let prod_id = prod.id;
        let cb = prod.codigo_barras.clone();
        let nom = prod.nombre.clone();
        prod.stock_actual = stock_nvo;

        if self.conectado_sql {
            let _ = ejecutar_sql(&format!(
                "UPDATE Productos SET stock_actual = {} WHERE id_producto = {}; \
                 INSERT INTO Movimientos_Inventario (id_producto, tipo_movimiento, cantidad, stock_anterior, stock_nuevo, motivo) \
                 VALUES ({}, N'{}', {}, {}, {}, N'{}');",
                stock_nvo, prod_id, prod_id, sql_esc(&self.inv_tipo_mov), cant_mov, stock_ant, stock_nvo, sql_esc(&motivo)
            ));
        }

        let next_id = self.movimientos.iter().map(|m| m.id).max().unwrap_or(0) + 1;
        self.movimientos.insert(
            0,
            MovimientoInventario {
                id: next_id,
                fecha_hora: Self::ahora_str(),
                codigo_barras: cb,
                producto: nom.clone(),
                tipo: self.inv_tipo_mov.clone(),
                cantidad: cant_mov,
                stock_anterior: stock_ant,
                stock_nuevo: stock_nvo,
                perdida_estimada: perdida,
                motivo,
            },
        );
        self.inv_motivo.clear();
        self.set_ok(format!("Movimiento aplicado a '{}': {} -> {} pzas.", nom, stock_ant, stock_nvo));
    }

    fn procesar_devolucion(&mut self, folio: u32, id_prod: u32, cant_dev: i32, es_total: bool) {
        if cant_dev <= 0 {
            return;
        }
        let Some(ticket) = self.tickets.iter_mut().find(|t| t.folio == folio) else { return };
        let Some(partida) = ticket.partidas.iter_mut().find(|p| p.id_producto == id_prod) else { return };
        let disp = (partida.cantidad - partida.cantidad_devuelta).max(0);
        let a_devolver = cant_dev.min(disp);
        if a_devolver <= 0 {
            self.set_err("No hay piezas disponibles por devolver.");
            return;
        }
        partida.cantidad_devuelta += a_devolver;
        let p_unit = partida.precio_unitario;
        let reembolso = ((a_devolver as f64) * p_unit * 100.0).round() / 100.0;
        let prod_nom = partida.nombre.clone();
        let prod_cat = partida.categoria.clone();

        let restantes: i32 = ticket.partidas.iter().map(|p| (p.cantidad - p.cantidad_devuelta).max(0)).sum();
        let nuevo_estado = if es_total || restantes <= 0 {
            "DEVUELTA_TOTAL"
        } else {
            "DEVUELTA_PARCIAL"
        };
        let tipo_dev = if es_total || restantes <= 0 { "TOTAL" } else { "PARCIAL" };
        ticket.estado = nuevo_estado.to_string();

        let motivo = if self.motivo_dev.trim().is_empty() {
            "Devolución en mostrador".into()
        } else {
            self.motivo_dev.trim().to_string()
        };

        let mut stock_ant = 0;
        let mut stock_nvo = a_devolver;
        let mut cb = String::new();
        if let Some(pr) = self.productos.iter_mut().find(|p| p.id == id_prod) {
            stock_ant = pr.stock_actual;
            pr.stock_actual += a_devolver;
            stock_nvo = pr.stock_actual;
            cb = pr.codigo_barras.clone();
        }

        let mut id_dev = self.devoluciones.iter().map(|d| d.id).max().unwrap_or(0) + 1;
        if self.conectado_sql {
            let sql_dev = format!(
                "INSERT INTO Devoluciones (folio_venta, tipo_devolucion, monto_reembolsado, motivo) VALUES ({}, N'{}', {:.2}, N'{}')",
                folio, tipo_dev, reembolso, sql_esc(&motivo)
            );
            if let Ok(id_bd) = insertar_y_obtener_id(&sql_dev) {
                id_dev = id_bd;
                let _ = ejecutar_sql(&format!(
                    "INSERT INTO Detalle_Devoluciones (id_devolucion, id_producto, cantidad, precio_unitario, subtotal_reembolsado) VALUES ({}, {}, {}, {:.2}, {:.2}); \
                     UPDATE Detalle_Ventas SET cantidad_devuelta = cantidad_devuelta + {} WHERE folio_venta = {} AND id_producto = {}; \
                     UPDATE Productos SET stock_actual = stock_actual + {} WHERE id_producto = {}; \
                     INSERT INTO Movimientos_Inventario (id_producto, tipo_movimiento, cantidad, stock_anterior, stock_nuevo, motivo, folio_venta) VALUES ({}, N'DEVOLUCION', {}, {}, {}, N'Devolución {} #{}: {}', {}); \
                     UPDATE Ventas SET estado = N'{}' WHERE folio = {};",
                    id_dev, id_prod, a_devolver, p_unit, reembolso,
                    a_devolver, folio, id_prod,
                    a_devolver, id_prod,
                    id_prod, a_devolver, stock_ant, stock_nvo, tipo_dev, id_dev, sql_esc(&motivo), folio,
                    nuevo_estado, folio
                ));
            }
        }

        let ahora = Self::ahora_str();
        let next_mov = self.movimientos.iter().map(|m| m.id).max().unwrap_or(0) + 1;
        self.movimientos.insert(
            0,
            MovimientoInventario {
                id: next_mov,
                fecha_hora: ahora.clone(),
                codigo_barras: cb,
                producto: prod_nom.clone(),
                tipo: String::from("DEVOLUCION"),
                cantidad: a_devolver,
                stock_anterior: stock_ant,
                stock_nuevo: stock_nvo,
                perdida_estimada: 0.0,
                motivo: format!("Devolución {} Ticket #{}", tipo_dev, folio),
            },
        );

        let reg = DevolucionRegistro {
            id: id_dev,
            folio_venta: folio,
            fecha_hora: ahora,
            tipo: tipo_dev.into(),
            producto: prod_nom.clone(),
            categoria: prod_cat,
            cantidad: a_devolver,
            precio_unitario: p_unit,
            monto_reembolsado: reembolso,
            motivo,
        };
        let _ = exportar_comprobante_devolucion_html(&reg);
        self.devoluciones.insert(0, reg);
        self.set_ok(format!(
            "Devolución #{} registrada ({} x '{}', reembolso ${:.2}). Comprobante abierto.",
            id_dev, a_devolver, prod_nom, reembolso
        ));
    }

    fn cerrar_turno_corte(&mut self) {
        let Ok(dinero_real) = self.dinero_real_corte_str.trim().parse::<f64>() else {
            self.set_err("Ingrese el dinero real contado en caja.");
            return;
        };
        let id_corte = self.id_corte_activo();
        let saldo_ini = self.corte_activo().map(|c| c.saldo_inicial).unwrap_or(350.0);
        let ventas_ef: f64 = self
            .tickets
            .iter()
            .filter(|t| t.id_corte == id_corte && t.metodo_pago.eq_ignore_ascii_case("EFECTIVO"))
            .map(|t| t.total)
            .sum();
        let esperado = saldo_ini + ventas_ef;
        let diff = ((dinero_real - esperado) * 100.0).round() / 100.0;
        let etiqueta = if diff.abs() < 0.005 {
            "CUADRADO"
        } else if diff < 0.0 {
            "FALTANTE"
        } else {
            "SOBRANTE"
        };
        let obs = if self.obs_corte.trim().is_empty() {
            format!("Cierre realizado: {}", etiqueta)
        } else {
            format!("{} ({})", self.obs_corte.trim(), etiqueta)
        };

        let mut nuevo_id = self.cortes.iter().map(|c| c.id).max().unwrap_or(0) + 1;
        if self.conectado_sql {
            let _ = ejecutar_sql(&format!(
                "UPDATE Cortes_Caja SET fecha_cierre = GETDATE(), dinero_real_caja = {:.2}, diferencia = {:.2}, estado = N'CERRADO', observaciones = N'{}' WHERE id_corte = {};",
                dinero_real, diff, sql_esc(&obs), id_corte
            ));
            if let Ok(id_bd) = insertar_y_obtener_id(
                "INSERT INTO Cortes_Caja (saldo_inicial, total_ventas_sistema, estado, observaciones) VALUES (350.00, 0.00, N'ABIERTO', N'Nuevo turno desde Rust POS')"
            ) {
                nuevo_id = id_bd;
            }
        }

        let ahora = Self::ahora_str();
        if let Some(c) = self.cortes.iter_mut().find(|c| c.id == id_corte) {
            c.fecha_cierre = ahora.clone();
            c.dinero_real_caja = dinero_real;
            c.diferencia = diff;
            c.estado = String::from("CERRADO");
            c.observaciones = obs;
        }
        self.cortes.insert(
            0,
            CorteCaja {
                id: nuevo_id,
                fecha_apertura: ahora,
                fecha_cierre: String::from("En curso"),
                saldo_inicial: 350.0,
                total_ventas_sistema: 0.0,
                dinero_real_caja: 0.0,
                diferencia: 0.0,
                estado: String::from("ABIERTO"),
                observaciones: String::from("Nuevo turno"),
                total_tickets: 0,
            },
        );
        self.dinero_real_corte_str.clear();
        self.obs_corte.clear();
        self.set_ok(format!(
            "Corte #{} cerrado ({}, diferencia ${:.2}). Nuevo turno #{} abierto en SQL Server.",
            id_corte, etiqueta, diff, nuevo_id
        ));
    }
}

impl eframe::App for TienditaRustApp {
    fn update(&mut self, ctx: &egui::Context, _frame: &mut eframe::Frame) {
        let mut visuals = egui::Visuals::light();
        visuals.panel_fill = egui::Color32::from_rgb(248, 250, 252);
        visuals.window_rounding = egui::Rounding::same(10.0);
        ctx.set_visuals(visuals);

        let logo = self.asegurar_logo(ctx);
        let alertas_bajo = self
            .productos
            .iter()
            .filter(|p| p.activo && p.stock_actual <= p.stock_minimo)
            .count();

        // =====================================================================
        // BARRA LATERAL OSCURA — 9 MÓDULOS 1:1 CON JAVAFX
        // =====================================================================
        egui::SidePanel::left("sidebar_rust_1a1")
            .exact_width(230.0)
            .frame(
                egui::Frame::none()
                    .fill(egui::Color32::from_rgb(15, 23, 42))
                    .inner_margin(egui::Margin::same(12.0)),
            )
            .show(ctx, |ui| {
                ui.horizontal(|ui| {
                    if let Some(tex) = &logo {
                        ui.add(egui::Image::new(tex).max_size(egui::vec2(38.0, 38.0)).rounding(8.0));
                    }
                    ui.vertical(|ui| {
                        ui.label(
                            egui::RichText::new("TienditaPOS")
                                .color(egui::Color32::WHITE)
                                .size(19.0)
                                .strong(),
                        );
                        ui.label(
                            egui::RichText::new("Conversión 1:1 Rust")
                                .color(egui::Color32::from_rgb(52, 211, 153))
                                .size(11.0)
                                .strong(),
                        );
                    });
                });
                ui.add_space(12.0);

                let nav_items = [
                    (VistaActiva::PuntoVenta, "1. Punto de Venta"),
                    (VistaActiva::CatalogoQR, "2. Catálogo e Impresión QR"),
                    (VistaActiva::NuevoProducto, "3. Registrar Producto"),
                    (VistaActiva::CategoriasSubcat, "4. Categorías y Subcat."),
                    (VistaActiva::Devoluciones, "5. Devoluciones"),
                    (VistaActiva::Reportes, "6. Reportes (13)"),
                    (VistaActiva::PromocionesIA, "7. Promociones e IA"),
                    (VistaActiva::CortesCaja, "8. Cortes de Caja"),
                    (VistaActiva::MermasAjustes, "9. Mermas y Ajustes"),
                ];

                for (vista_opt, titulo) in nav_items {
                    let activa = self.vista == vista_opt;
                    let fill = if activa {
                        egui::Color32::from_rgb(16, 185, 129)
                    } else {
                        egui::Color32::from_rgb(30, 41, 59)
                    };
                    let btn = egui::Button::new(
                        egui::RichText::new(titulo)
                            .color(egui::Color32::WHITE)
                            .size(12.8)
                            .strong(),
                    )
                    .fill(fill)
                    .min_size(egui::vec2(ui.available_width(), 34.0))
                    .rounding(7.0);
                    if ui.add(btn).clicked() {
                        self.vista = vista_opt;
                        if vista_opt == VistaActiva::Reportes {
                            self.actualizar_vista_previa_reporte();
                        }
                    }
                    ui.add_space(4.0);
                }

                ui.with_layout(egui::Layout::bottom_up(egui::Align::LEFT), |ui| {
                    if ui
                        .add(
                            egui::Button::new(
                                egui::RichText::new("Sincronizar SQL Server")
                                    .color(egui::Color32::WHITE)
                                    .size(11.5)
                                    .strong(),
                            )
                            .fill(egui::Color32::from_rgb(37, 99, 235))
                            .min_size(egui::vec2(ui.available_width(), 30.0))
                            .rounding(6.0),
                        )
                        .clicked()
                    {
                        self.recargar_desde_sql();
                    }
                    ui.add_space(6.0);
                    egui::Frame::none()
                        .fill(egui::Color32::from_rgb(30, 41, 59))
                        .rounding(8.0)
                        .inner_margin(egui::Margin::same(9.0))
                        .show(ui, |ui| {
                            ui.label(
                                egui::RichText::new(if self.conectado_sql {
                                    "● SQL Server BD (En vivo)"
                                } else {
                                    "● Modo Local (JSON)"
                                })
                                .color(if self.conectado_sql {
                                    egui::Color32::from_rgb(52, 211, 153)
                                } else {
                                    egui::Color32::from_rgb(251, 191, 36)
                                })
                                .size(11.5)
                                .strong(),
                            );
                            ui.label(
                                egui::RichText::new(format!(
                                    "{} prod. | {} cat. | {} subcat.",
                                    self.productos.len(),
                                    self.categorias.len(),
                                    self.subcategorias.len()
                                ))
                                .color(egui::Color32::from_rgb(203, 213, 225))
                                .size(10.8),
                            );
                            ui.label(
                                egui::RichText::new(format!("Alertas bajo stock: {}", alertas_bajo))
                                    .color(if alertas_bajo > 0 {
                                        egui::Color32::from_rgb(251, 191, 36)
                                    } else {
                                        egui::Color32::from_rgb(52, 211, 153)
                                    })
                                    .size(11.0)
                                    .strong(),
                            );
                        });
                });
            });

        // =====================================================================
        // BARRA SUPERIOR CONTEXTUAL
        // =====================================================================
        egui::TopBottomPanel::top("topbar_rust_1a1")
            .frame(
                egui::Frame::none()
                    .fill(egui::Color32::WHITE)
                    .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
                    .inner_margin(egui::Margin::symmetric(18.0, 10.0)),
            )
            .show(ctx, |ui| {
                ui.horizontal(|ui| {
                    let (titulo, subtitulo) = match self.vista {
                        VistaActiva::PuntoVenta => ("Punto de Venta", "Cobro rápido con imágenes, promociones automáticas, descuento %, IVA 16% y Ticket"),
                        VistaActiva::CatalogoQR => ("Catálogo e Impresión QR", "400 productos con imágenes reales, códigos QR escaneables, filtros y baja lógica"),
                        VistaActiva::NuevoProducto => ("Registrar / Modificar Producto", "Alta completa con categoría, subcategoría, precios, stock y selector de imagen"),
                        VistaActiva::CategoriasSubcat => ("Categorías y Subcategorías", "Administración directa en SQL Server (20 categorías / 40 subcategorías)"),
                        VistaActiva::Devoluciones => ("Gestión de Devoluciones", "Devolución parcial o total, reintegro automático a stock y comprobante"),
                        VistaActiva::Reportes => ("Reportes Oficiales (13 Reportes)", "Inventario, Ventas, Devoluciones y Resumen Ejecutivo con logotipo y exportación"),
                        VistaActiva::PromocionesIA => ("Promociones e Inteligencia Artificial", "Promos manuales + MotorPromocionesIA + Reabastecimiento sugerido"),
                        VistaActiva::CortesCaja => ("Cortes de Caja", "Arqueo en vivo separando efectivo físico y transferencias"),
                        VistaActiva::MermasAjustes => ("Mermas y Ajustes de Inventario", "Entradas, salidas, ajuste físico bidireccional y bitácora auditable"),
                    };
                    ui.vertical(|ui| {
                        ui.label(egui::RichText::new(titulo).size(17.5).strong().color(egui::Color32::from_rgb(15, 23, 42)));
                        ui.label(egui::RichText::new(subtitulo).size(11.2).color(egui::Color32::from_rgb(100, 116, 139)));
                    });
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        egui::Frame::none()
                            .fill(egui::Color32::from_rgb(220, 252, 231))
                            .rounding(99.0)
                            .inner_margin(egui::Margin::symmetric(12.0, 5.0))
                            .show(ui, |ui| {
                                ui.label(
                                    egui::RichText::new(format!("● Turno #{} Abierto", self.id_corte_activo()))
                                        .color(egui::Color32::from_rgb(21, 128, 61))
                                        .strong()
                                        .size(12.0),
                                );
                            });
                    });
                });
            });

        // =====================================================================
        // BARRA DE ESTADO INFERIOR
        // =====================================================================
        egui::TopBottomPanel::bottom("statusbar_rust_1a1")
            .frame(
                egui::Frame::none()
                    .fill(if self.mensaje_es_error {
                        egui::Color32::from_rgb(254, 226, 226)
                    } else {
                        egui::Color32::from_rgb(241, 245, 249)
                    })
                    .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
                    .inner_margin(egui::Margin::symmetric(16.0, 6.0)),
            )
            .show(ctx, |ui| {
                ui.label(
                    egui::RichText::new(&self.mensaje_estado)
                        .color(if self.mensaje_es_error {
                            egui::Color32::from_rgb(185, 28, 28)
                        } else {
                            egui::Color32::from_rgb(30, 41, 59)
                        })
                        .size(11.8)
                        .strong(),
                );
            });

        // =====================================================================
        // CONTENIDO PRINCIPAL
        // =====================================================================
        egui::CentralPanel::default().show(ctx, |ui| match self.vista {
            VistaActiva::PuntoVenta => self.ui_punto_venta(ctx, ui),
            VistaActiva::CatalogoQR => self.ui_catalogo_qr(ctx, ui),
            VistaActiva::NuevoProducto => self.ui_nuevo_producto(ctx, ui),
            VistaActiva::CategoriasSubcat => self.ui_categorias_subcat(ui),
            VistaActiva::Devoluciones => self.ui_devoluciones(ui),
            VistaActiva::Reportes => self.ui_reportes(ctx, ui),
            VistaActiva::PromocionesIA => self.ui_promociones_ia(ui),
            VistaActiva::CortesCaja => self.ui_cortes_caja(ui),
            VistaActiva::MermasAjustes => self.ui_mermas_ajustes(ui),
        });

        // Captura automática para documentación si se invocó con --capturar-docs <dir>
        if let Some(dir) = self.captura_dir.clone() {
            let mut img_recibida: Option<std::sync::Arc<egui::ColorImage>> = None;
            ctx.input(|i| {
                for ev in &i.events {
                    if let egui::Event::Screenshot { image, .. } = ev {
                        img_recibida = Some(image.clone());
                    }
                }
            });

            if let Some(img) = img_recibida {
                let nombre_archivo = if self.captura_paso == 1 {
                    "10_rust_gui_catalogo.png"
                } else {
                    "10b_rust_gui_pos.png"
                };
                let ruta = std::path::Path::new(&dir).join(nombre_archivo);
                let _ = image::save_buffer(
                    &ruta,
                    img.as_raw(),
                    img.width() as u32,
                    img.height() as u32,
                    image::ColorType::Rgba8,
                );
                println!("RUST CAPTURED: {} ({}x{})", ruta.display(), img.width(), img.height());

                if self.captura_paso == 1 {
                    self.vista = VistaActiva::PuntoVenta;
                    self.carrito.clear();
                    for (needle, cant) in [
                        ("coca cola original 600ml", 1),
                        ("papas sabritas original", 1),
                        ("agua purificada ciel 1l", 2),
                    ] {
                        if let Some(p) = self.productos.iter().find(|p| p.nombre.to_lowercase().contains(needle)).cloned() {
                            let sub = p.precio_venta * cant as f64;
                            self.carrito.push(PartidaCarrito { producto: p, cantidad: cant, subtotal: sub });
                        }
                    }
                    self.monto_recibido_str = String::from("100");
                    self.captura_paso = 2;
                    self.captura_frames = 0;
                } else {
                    self.captura_dir = None;
                    ctx.send_viewport_cmd(egui::ViewportCommand::Close);
                }
            } else {
                self.captura_frames = self.captura_frames.saturating_add(1);
                if self.captura_paso == 0 && self.captura_frames >= 6 {
                    self.captura_paso = 1;
                    ctx.send_viewport_cmd(egui::ViewportCommand::Screenshot);
                } else if self.captura_paso == 2 && self.captura_frames >= 6 {
                    self.captura_paso = 3;
                    ctx.send_viewport_cmd(egui::ViewportCommand::Screenshot);
                }
            }
            ctx.request_repaint();
        }
    }
}

impl TienditaRustApp {
    // -------------------------------------------------------------------------
    // 1. PUNTO DE VENTA (CON IMÁGENES EN RESULTADOS, PROMOS, DESC %, IVA 16%)
    // -------------------------------------------------------------------------
    fn ui_punto_venta(&mut self, ctx: &egui::Context, ui: &mut egui::Ui) {
        let desc_pct = self.parse_descuento_manual();
        let mut carrito_preview = self.carrito.clone();
        let resumen_preview = if carrito_preview.is_empty() {
            None
        } else {
            let pago_tmp = self.monto_recibido_str.trim().parse::<f64>().unwrap_or(0.0);
            calcular_venta_con_promos(&mut carrito_preview, &self.promociones, desc_pct, f64::MAX)
                .ok()
                .map(|mut r| {
                    r.cambio = (pago_tmp - r.total_final).max(0.0);
                    r
                })
        };

        let mut id_agregar: Option<(u32, i32)> = None;

        ui.columns(2, |cols| {
            // Izquierda: Buscador con miniaturas + Carrito
            let left = &mut cols[0];
            egui::Frame::none()
                .fill(egui::Color32::WHITE)
                .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
                .rounding(10.0)
                .inner_margin(egui::Margin::same(12.0))
                .show(left, |ui| {
                    ui.label(egui::RichText::new("1. Escanear o Buscar Producto").strong().size(13.5));
                    ui.horizontal(|ui| {
                        let resp = ui.add(
                            egui::TextEdit::singleline(&mut self.busqueda_pos)
                                .hint_text("Nombre, código de barras o QR [Enter]...")
                                .desired_width(ui.available_width() - 95.0),
                        );
                        ui.label("Cant:");
                        ui.add(egui::TextEdit::singleline(&mut self.cant_pos_str).desired_width(42.0));

                        let q = self.busqueda_pos.trim().to_uppercase();
                        if resp.lost_focus() && ui.input(|i| i.key_pressed(egui::Key::Enter)) && !q.is_empty() {
                            if let Some(p) = self.productos.iter().find(|p| {
                                p.activo
                                    && (p.codigo_barras.eq_ignore_ascii_case(&q)
                                        || p.codigo_qr.eq_ignore_ascii_case(&q)
                                        || p.nombre.to_uppercase().contains(&q))
                            }) {
                                let cant = self.cant_pos_str.trim().parse::<i32>().unwrap_or(1).max(1);
                                id_agregar = Some((p.id, cant));
                                self.busqueda_pos.clear();
                                self.cant_pos_str = String::from("1");
                                resp.request_focus();
                            }
                        }
                    });

                    ui.add_space(6.0);
                    let q = self.busqueda_pos.trim().to_uppercase();
                    let matches: Vec<(u32, String, String, f64, i32, String)> = self
                        .productos
                        .iter()
                        .filter(|p| {
                            p.activo
                                && (q.is_empty()
                                    || p.nombre.to_uppercase().contains(&q)
                                    || p.codigo_barras.to_uppercase().contains(&q)
                                    || p.codigo_qr.to_uppercase().contains(&q))
                        })
                        .take(10)
                        .map(|p| (p.id, p.nombre.clone(), p.codigo_barras.clone(), p.precio_venta, p.stock_actual, p.imagen.clone()))
                        .collect();

                    let cant_def = self.cant_pos_str.trim().parse::<i32>().unwrap_or(1).max(1);
                    egui::ScrollArea::vertical()
                        .id_salt("scroll_pos_search_1a1")
                        .max_height(215.0)
                        .show(ui, |ui| {
                            for (id, nom, cb, precio, stock, img_nom) in &matches {
                                let tex = self.obtener_imagen_producto(ctx, img_nom);
                                ui.horizontal(|ui| {
                                    if let Some(t) = &tex {
                                        ui.add(egui::Image::new(t).fit_to_exact_size(egui::vec2(34.0, 34.0)).rounding(5.0));
                                    }
                                    if ui.button("+").clicked() {
                                        id_agregar = Some((*id, cant_def));
                                    }
                                    ui.vertical(|ui| {
                                        ui.label(egui::RichText::new(nom).strong().size(12.2));
                                        ui.label(
                                            egui::RichText::new(format!("{}  •  Stock: {}", cb, stock))
                                                .size(10.5)
                                                .color(egui::Color32::from_rgb(100, 116, 139)),
                                        );
                                    });
                                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                        ui.label(
                                            egui::RichText::new(format!("${:.2}", precio))
                                                .strong()
                                                .color(egui::Color32::from_rgb(21, 128, 61)),
                                        );
                                    });
                                });
                                ui.separator();
                            }
                        });
                });

            left.add_space(8.0);

            egui::Frame::none()
                .fill(egui::Color32::WHITE)
                .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
                .rounding(10.0)
                .inner_margin(egui::Margin::same(12.0))
                .show(left, |ui| {
                    ui.horizontal(|ui| {
                        ui.label(egui::RichText::new(format!("Carrito ({} partidas)", self.carrito.len())).strong().size(13.5));
                        ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                            if ui.button("Limpiar Ticket").clicked() {
                                self.carrito.clear();
                                self.descuento_manual_str = String::from("0");
                                self.monto_recibido_str.clear();
                            }
                        });
                    });
                    ui.separator();

                    let mut quitar_idx = None;
                    let mut cambio_cant: Option<(usize, i32)> = None;
                    egui::ScrollArea::vertical()
                        .id_salt("scroll_pos_cart_1a1")
                        .max_height(250.0)
                        .show(ui, |ui| {
                            if self.carrito.is_empty() {
                                ui.label(egui::RichText::new("Escanea o presiona '+' en cualquier producto para comenzar.").color(egui::Color32::from_rgb(148, 163, 184)));
                            }
                            for (idx, item) in self.carrito.iter().enumerate() {
                                let sub_m = carrito_preview.get(idx).map(|c| c.subtotal).unwrap_or(item.subtotal);
                                ui.horizontal(|ui| {
                                    if ui.small_button("X").clicked() { quitar_idx = Some(idx); }
                                    if ui.small_button("-").clicked() { cambio_cant = Some((idx, -1)); }
                                    ui.label(egui::RichText::new(format!("{}", item.cantidad)).strong());
                                    if ui.small_button("+").clicked() { cambio_cant = Some((idx, 1)); }
                                    ui.label(egui::RichText::new(&item.producto.nombre).size(12.2));
                                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                        ui.label(egui::RichText::new(format!("${:.2}", sub_m)).strong());
                                    });
                                });
                                ui.separator();
                            }
                        });

                    if let Some(idx) = quitar_idx {
                        self.carrito.remove(idx);
                    } else if let Some((idx, delta)) = cambio_cant {
                        if let Some(item) = self.carrito.get_mut(idx) {
                            let nueva = item.cantidad + delta;
                            if nueva <= 0 {
                                self.carrito.remove(idx);
                            } else if nueva <= item.producto.stock_actual {
                                item.cantidad = nueva;
                                item.subtotal = (nueva as f64) * item.producto.precio_venta;
                            } else {
                                self.set_err("No hay suficiente stock para aumentar la cantidad.");
                            }
                        }
                    }
                });

            // Derecha: Panel de cobro
            let right = &mut cols[1];
            egui::Frame::none()
                .fill(egui::Color32::WHITE)
                .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
                .rounding(10.0)
                .inner_margin(egui::Margin::same(16.0))
                .show(right, |ui| {
                    let (total, sub, iva, desc, cambio, avisos) = match &resumen_preview {
                        Some(r) => (r.total_final, r.subtotal_sin_iva, r.iva_16, r.descuento_total, r.cambio, r.avisos_promos.clone()),
                        None => (0.0, 0.0, 0.0, 0.0, 0.0, Vec::new()),
                    };

                    egui::Frame::none()
                        .fill(egui::Color32::from_rgb(240, 253, 244))
                        .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(134, 239, 172)))
                        .rounding(12.0)
                        .inner_margin(egui::Margin::same(14.0))
                        .show(ui, |ui| {
                            ui.vertical_centered(|ui| {
                                ui.label(egui::RichText::new("TOTAL A COBRAR • MXN").size(11.5).strong());
                                ui.label(egui::RichText::new(format!("${:.2}", total)).size(38.0).strong().color(egui::Color32::from_rgb(21, 128, 61)));
                                ui.label(
                                    egui::RichText::new(format!("Subtotal: ${:.2}   |   IVA (16%): ${:.2}", sub, iva))
                                        .size(12.0)
                                        .strong()
                                        .color(egui::Color32::from_rgb(3, 105, 161)),
                                );
                                if desc > 0.001 {
                                    ui.add_space(4.0);
                                    ui.label(egui::RichText::new(format!("Descuento aplicado: -${:.2}", desc)).strong().color(egui::Color32::from_rgb(21, 128, 61)));
                                    for a in &avisos {
                                        ui.label(egui::RichText::new(format!("• {}", a)).size(11.0));
                                    }
                                }
                            });
                        });

                    ui.add_space(12.0);
                    ui.horizontal(|ui| {
                        ui.label(egui::RichText::new("Método:").strong());
                        egui::ComboBox::from_id_salt("cb_metodo_pos")
                            .selected_text(&self.metodo_pago)
                            .show_ui(ui, |ui| {
                                ui.selectable_value(&mut self.metodo_pago, "EFECTIVO".into(), "EFECTIVO");
                                ui.selectable_value(&mut self.metodo_pago, "TRANSFERENCIA".into(), "TRANSFERENCIA");
                            });
                        ui.add_space(10.0);
                        ui.label(egui::RichText::new("DESC.%:").strong());
                        ui.add(egui::TextEdit::singleline(&mut self.descuento_manual_str).desired_width(52.0));
                    });

                    ui.add_space(10.0);
                    ui.label(egui::RichText::new("2. Dinero Recibido (MXN)").strong());
                    ui.add(
                        egui::TextEdit::singleline(&mut self.monto_recibido_str)
                            .hint_text("Con cuánto paga el cliente...")
                            .desired_width(f32::INFINITY),
                    );
                    ui.add_space(6.0);
                    ui.horizontal(|ui| {
                        if ui.button("Exacto").clicked() && total > 0.0 {
                            self.monto_recibido_str = format!("{:.2}", total);
                        }
                        for b in [50.0, 100.0, 200.0, 500.0] {
                            if ui.button(format!("${:.0}", b)).clicked() {
                                self.monto_recibido_str = format!("{:.2}", b);
                            }
                        }
                    });

                    ui.add_space(14.0);
                    egui::Frame::none()
                        .fill(egui::Color32::from_rgb(248, 250, 252))
                        .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(203, 213, 225)))
                        .rounding(10.0)
                        .inner_margin(egui::Margin::same(12.0))
                        .show(ui, |ui| {
                            ui.vertical_centered(|ui| {
                                ui.label(egui::RichText::new("3. CAMBIO A ENTREGAR").size(11.5).strong());
                                ui.label(egui::RichText::new(format!("${:.2}", cambio)).size(32.0).strong().color(egui::Color32::from_rgb(21, 128, 61)));
                            });
                        });

                    ui.add_space(14.0);
                    let btn_cobrar = egui::Button::new(
                        egui::RichText::new("Finalizar Cobro y Generar Ticket")
                            .color(egui::Color32::WHITE)
                            .size(15.0)
                            .strong(),
                    )
                    .fill(egui::Color32::from_rgb(16, 185, 129))
                    .min_size(egui::vec2(ui.available_width(), 46.0))
                    .rounding(10.0);

                    if ui.add(btn_cobrar).clicked() {
                        self.finalizar_cobro();
                    }
                });
        });

        if let Some((id, cant)) = id_agregar {
            self.agregar_al_carrito(id, cant);
        }
    }

    // -------------------------------------------------------------------------
    // 2. CATÁLOGO E IMPRESIÓN QR (CON IMAGEN REAL + QR REAL + EDICIÓN RÁPIDA)
    // -------------------------------------------------------------------------
    fn ui_catalogo_qr(&mut self, ctx: &egui::Context, ui: &mut egui::Ui) {
        let alertas_bajo = self
            .productos
            .iter()
            .filter(|p| p.activo && p.stock_actual <= p.stock_minimo)
            .count();

        // Barra de filtros
        ui.horizontal_wrapped(|ui| {
            ui.label(egui::RichText::new("Buscar:").strong());
            ui.add(egui::TextEdit::singleline(&mut self.busqueda_cat).hint_text("Nombre, código o QR...").desired_width(175.0));

            ui.label("Categoría:");
            let cat_nom = if self.filtro_cat_id == 0 {
                String::from("Todas (20)")
            } else {
                self.categorias
                    .iter()
                    .find(|c| c.id == self.filtro_cat_id)
                    .map(|c| c.nombre.clone())
                    .unwrap_or_else(|| "Todas".into())
            };
            egui::ComboBox::from_id_salt("cb_cat_catalogo")
                .selected_text(cat_nom)
                .show_ui(ui, |ui| {
                    if ui.selectable_value(&mut self.filtro_cat_id, 0, "Todas (20)").clicked() {
                        self.filtro_sub_id = 0;
                    }
                    for c in &self.categorias {
                        if ui.selectable_value(&mut self.filtro_cat_id, c.id, &c.nombre).clicked() {
                            self.filtro_sub_id = 0;
                        }
                    }
                });

            ui.label("Subcat:");
            let sub_nom = if self.filtro_sub_id == 0 {
                String::from("Todas")
            } else {
                self.subcategorias
                    .iter()
                    .find(|s| s.id == self.filtro_sub_id)
                    .map(|s| s.nombre.clone())
                    .unwrap_or_else(|| "Todas".into())
            };
            egui::ComboBox::from_id_salt("cb_sub_catalogo")
                .selected_text(sub_nom)
                .show_ui(ui, |ui| {
                    ui.selectable_value(&mut self.filtro_sub_id, 0, "Todas");
                    for s in &self.subcategorias {
                        if self.filtro_cat_id == 0 || s.id_categoria == self.filtro_cat_id {
                            ui.selectable_value(&mut self.filtro_sub_id, s.id, &s.nombre);
                        }
                    }
                });

            egui::ComboBox::from_id_salt("cb_est_catalogo")
                .selected_text(&self.filtro_estado)
                .width(92.0)
                .show_ui(ui, |ui| {
                    for e in ["ACTIVOS", "INACTIVOS", "TODOS"] {
                        ui.selectable_value(&mut self.filtro_estado, e.into(), e);
                    }
                });

            let btn_alerta = egui::Button::new(
                egui::RichText::new(format!("Bajo Stock ({})", alertas_bajo))
                    .color(if self.solo_bajo_stock { egui::Color32::WHITE } else { egui::Color32::from_rgb(185, 28, 28) })
                    .strong(),
            )
            .fill(if self.solo_bajo_stock {
                egui::Color32::from_rgb(220, 38, 38)
            } else {
                egui::Color32::from_rgb(254, 226, 226)
            });
            if ui.add(btn_alerta).clicked() {
                self.solo_bajo_stock = !self.solo_bajo_stock;
            }
        });

        ui.add_space(8.0);

        let mut nueva_sel: Option<(u32, f64, i32)> = None;
        let mut toggle_baja: Option<u32> = None;
        let mut abrir_en_edicion: Option<Producto> = None;

        // Dividir: Izquierda Tabla (68%) | Derecha Preview Imagen + QR + Edición rápida (32%)
        let total_w = ui.available_width();
        let right_w = 310.0_f32.min(total_w * 0.35);
        let left_w = (total_w - right_w - 10.0).max(320.0);

        ui.horizontal_top(|ui| {
            // TABLA DE 400 PRODUCTOS
            ui.allocate_ui_with_layout(
                egui::vec2(left_w, ui.available_height()),
                egui::Layout::top_down(egui::Align::LEFT),
                |ui| {
                    egui::Frame::none()
                        .fill(egui::Color32::WHITE)
                        .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
                        .rounding(10.0)
                        .inner_margin(egui::Margin::same(10.0))
                        .show(ui, |ui| {
                            let q = self.busqueda_cat.trim().to_uppercase();
                            egui::ScrollArea::both()
                                .id_salt("scroll_tabla_catalogo_1a1")
                                .max_height(ui.available_height() - 6.0)
                                .show(ui, |ui| {
                                    egui::Grid::new("grid_catalogo_1a1")
                                        .striped(true)
                                        .spacing([10.0, 5.0])
                                        .show(ui, |ui| {
                                            for h in ["ID", "Código", "Producto", "Categoría", "Subcategoría", "Venta", "Stock", "Est.", "Acción"] {
                                                ui.label(egui::RichText::new(h).strong().size(11.8));
                                            }
                                            ui.end_row();

                                            for p in &self.productos {
                                                if self.filtro_estado == "ACTIVOS" && !p.activo { continue; }
                                                if self.filtro_estado == "INACTIVOS" && p.activo { continue; }
                                                if self.filtro_cat_id != 0 && p.id_categoria != self.filtro_cat_id { continue; }
                                                if self.filtro_sub_id != 0 && p.id_subcategoria != self.filtro_sub_id { continue; }
                                                if self.solo_bajo_stock && p.stock_actual > p.stock_minimo { continue; }
                                                if !q.is_empty()
                                                    && !p.nombre.to_uppercase().contains(&q)
                                                    && !p.codigo_barras.to_uppercase().contains(&q)
                                                    && !p.codigo_qr.to_uppercase().contains(&q)
                                                {
                                                    continue;
                                                }

                                                let sel = self.prod_sel_id == Some(p.id);
                                                if ui.selectable_label(sel, format!("#{}", p.id)).clicked() {
                                                    nueva_sel = Some((p.id, p.precio_venta, p.stock_actual));
                                                }
                                                ui.label(egui::RichText::new(&p.codigo_barras).size(11.0));
                                                if ui.selectable_label(sel, egui::RichText::new(&p.nombre).strong().size(11.8)).clicked() {
                                                    nueva_sel = Some((p.id, p.precio_venta, p.stock_actual));
                                                }
                                                ui.label(egui::RichText::new(&p.categoria).size(10.8));
                                                ui.label(egui::RichText::new(&p.subcategoria).size(10.8));
                                                ui.label(format!("${:.2}", p.precio_venta));
                                                let col_st = if p.stock_actual == 0 {
                                                    egui::Color32::from_rgb(220, 38, 38)
                                                } else if p.stock_actual <= p.stock_minimo {
                                                    egui::Color32::from_rgb(217, 119, 6)
                                                } else {
                                                    egui::Color32::from_rgb(21, 128, 61)
                                                };
                                                ui.label(egui::RichText::new(format!("{}/{}", p.stock_actual, p.stock_minimo)).strong().color(col_st));
                                                ui.label(if p.activo { "Activo" } else { "Baja" });
                                                ui.horizontal(|ui| {
                                                    if ui.small_button(if p.activo { "Baja" } else { "Alta" }).clicked() {
                                                        toggle_baja = Some(p.id);
                                                    }
                                                    if ui.small_button("Editar").clicked() {
                                                        abrir_en_edicion = Some(p.clone());
                                                    }
                                                });
                                                ui.end_row();
                                            }
                                        });
                                });
                        });
                },
            );

            ui.add_space(8.0);

            // PANEL DERECHO: IMAGEN REAL + CÓDIGO QR REAL + EDICIÓN RÁPIDA
            ui.allocate_ui_with_layout(
                egui::vec2(right_w, ui.available_height()),
                egui::Layout::top_down(egui::Align::LEFT),
                |ui| {
                    let prod_sel = self
                        .prod_sel_id
                        .and_then(|id| self.productos.iter().find(|p| p.id == id))
                        .cloned();

                    egui::Frame::none()
                        .fill(egui::Color32::WHITE)
                        .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
                        .rounding(10.0)
                        .inner_margin(egui::Margin::same(12.0))
                        .show(ui, |ui| {
                            if let Some(p) = prod_sel {
                                egui::ScrollArea::vertical().id_salt("scroll_preview_cat_qr").show(ui, |ui| {
                                    ui.vertical_centered(|ui| {
                                        ui.label(egui::RichText::new(&p.nombre).strong().size(14.0));
                                        ui.label(
                                            egui::RichText::new(format!("{} • {}", p.categoria, p.subcategoria))
                                                .size(11.0)
                                                .color(egui::Color32::from_rgb(100, 116, 139)),
                                        );
                                        ui.add_space(6.0);

                                        // IMAGEN REAL DEL PRODUCTO
                                        let tex_img = self.obtener_imagen_producto(ctx, &p.imagen);
                                        egui::Frame::none()
                                            .fill(egui::Color32::from_rgb(248, 250, 252))
                                            .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
                                            .rounding(10.0)
                                            .inner_margin(egui::Margin::same(8.0))
                                            .show(ui, |ui| {
                                                if let Some(t) = &tex_img {
                                                    ui.add(egui::Image::new(t).max_size(egui::vec2(150.0, 150.0)).rounding(8.0));
                                                } else {
                                                    ui.label("Sin imagen disponible");
                                                }
                                            });
                                        ui.label(
                                            egui::RichText::new(format!("Archivo: {}", p.imagen))
                                                .size(10.0)
                                                .color(egui::Color32::from_rgb(148, 163, 184)),
                                        );
                                        if ui.button("Cambiar Imagen del Producto").clicked() {
                                            self.cambiar_imagen_producto(p.id);
                                        }

                                        ui.add_space(8.0);
                                        ui.separator();
                                        ui.add_space(4.0);

                                        // CÓDIGO QR REAL ESCANEABLE
                                        ui.label(egui::RichText::new(format!("Etiqueta QR: {}", p.codigo_qr)).strong().size(12.0));
                                        if let Some(tex_qr) = self.obtener_qr_producto(ctx, &p.codigo_qr) {
                                            ui.add(egui::Image::new(&tex_qr).max_size(egui::vec2(145.0, 145.0)));
                                        }
                                        ui.label(
                                            egui::RichText::new(format!("${:.2} MXN  •  {}", p.precio_venta, p.contenido_neto))
                                                .strong()
                                                .size(14.0)
                                                .color(egui::Color32::from_rgb(21, 128, 61)),
                                        );
                                    });

                                    ui.add_space(8.0);
                                    ui.separator();
                                    ui.label(egui::RichText::new("Edición Rápida (SQL Server)").strong().size(12.5));
                                    ui.horizontal(|ui| {
                                        ui.label("Precio $:");
                                        ui.add(egui::TextEdit::singleline(&mut self.edicion_rapida_precio).desired_width(68.0));
                                        ui.label("Stock:");
                                        ui.add(egui::TextEdit::singleline(&mut self.edicion_rapida_stock).desired_width(52.0));
                                    });
                                    ui.add_space(6.0);
                                    if ui
                                        .add(
                                            egui::Button::new(egui::RichText::new("Guardar Precio y Stock").color(egui::Color32::WHITE).strong())
                                                .fill(egui::Color32::from_rgb(16, 185, 129))
                                                .min_size(egui::vec2(ui.available_width(), 32.0)),
                                        )
                                        .clicked()
                                    {
                                        self.guardar_edicion_rapida_catalogo();
                                    }
                                });
                            } else {
                                ui.label("Selecciona un producto de la tabla para ver su imagen y código QR.");
                            }
                        });
                },
            );
        });

        if let Some((id, pv, st)) = nueva_sel {
            self.prod_sel_id = Some(id);
            self.edicion_rapida_precio = format!("{:.2}", pv);
            self.edicion_rapida_stock = st.to_string();
        }
        if let Some(id) = toggle_baja {
            self.alternar_baja_producto(id);
        }
        if let Some(p) = abrir_en_edicion {
            self.form_prod_id = Some(p.id);
            self.form_codigo_barras = p.codigo_barras;
            self.form_codigo_qr = p.codigo_qr;
            self.form_nombre = p.nombre;
            self.form_contenido = p.contenido_neto;
            self.form_cat_id = p.id_categoria;
            self.form_sub_id = p.id_subcategoria;
            self.form_pcompra = format!("{:.2}", p.precio_compra);
            self.form_pventa = format!("{:.2}", p.precio_venta);
            self.form_stock_act = p.stock_actual.to_string();
            self.form_stock_min = p.stock_minimo.to_string();
            self.form_imagen = p.imagen;
            self.vista = VistaActiva::NuevoProducto;
        }
    }

    // -------------------------------------------------------------------------
    // 3. REGISTRAR / MODIFICAR PRODUCTO NUEVO (CON SELECTOR Y PREVIEW DE IMAGEN)
    // -------------------------------------------------------------------------
    fn ui_nuevo_producto(&mut self, ctx: &egui::Context, ui: &mut egui::Ui) {
        egui::Frame::none()
            .fill(egui::Color32::WHITE)
            .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
            .rounding(10.0)
            .inner_margin(egui::Margin::same(18.0))
            .show(ui, |ui| {
                ui.horizontal(|ui| {
                    let modo = match self.form_prod_id {
                        Some(id) => format!("Editando Producto #{}", id),
                        None => String::from("Registrar Producto Nuevo en SQL Server"),
                    };
                    ui.label(egui::RichText::new(modo).size(16.0).strong());
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        if ui.button("Limpiar / Nuevo").clicked() {
                            self.limpiar_form_producto();
                        }
                    });
                });
                ui.separator();
                ui.add_space(8.0);

                ui.columns(2, |cols| {
                    egui::Grid::new("grid_form_prod_rust")
                        .num_columns(2)
                        .spacing([12.0, 10.0])
                        .show(&mut cols[0], |ui| {
                            ui.label(egui::RichText::new("Código de Barras:").strong());
                            ui.add(egui::TextEdit::singleline(&mut self.form_codigo_barras).desired_width(240.0));
                            ui.end_row();

                            ui.label(egui::RichText::new("Código QR (opcional):").strong());
                            ui.add(egui::TextEdit::singleline(&mut self.form_codigo_qr).hint_text("Ej. PROD_NUEVO").desired_width(240.0));
                            ui.end_row();

                            ui.label(egui::RichText::new("Nombre del Producto:").strong());
                            ui.add(egui::TextEdit::singleline(&mut self.form_nombre).desired_width(240.0));
                            ui.end_row();

                            ui.label(egui::RichText::new("Contenido Neto:").strong());
                            ui.add(egui::TextEdit::singleline(&mut self.form_contenido).hint_text("Ej. 600 ml, 100 g").desired_width(240.0));
                            ui.end_row();

                            ui.label(egui::RichText::new("Categoría:").strong());
                            let cat_txt = self.categorias.iter().find(|c| c.id == self.form_cat_id).map(|c| c.nombre.clone()).unwrap_or_default();
                            egui::ComboBox::from_id_salt("cb_form_cat_rust")
                                .selected_text(cat_txt)
                                .width(240.0)
                                .show_ui(ui, |ui| {
                                    for c in &self.categorias {
                                        if ui.selectable_value(&mut self.form_cat_id, c.id, &c.nombre).clicked() {
                                            if let Some(first_sub) = self.subcategorias.iter().find(|s| s.id_categoria == c.id) {
                                                self.form_sub_id = first_sub.id;
                                            }
                                        }
                                    }
                                });
                            ui.end_row();

                            ui.label(egui::RichText::new("Subcategoría:").strong());
                            let sub_txt = self.subcategorias.iter().find(|s| s.id == self.form_sub_id).map(|s| s.nombre.clone()).unwrap_or_default();
                            egui::ComboBox::from_id_salt("cb_form_sub_rust")
                                .selected_text(sub_txt)
                                .width(240.0)
                                .show_ui(ui, |ui| {
                                    for s in &self.subcategorias {
                                        if s.id_categoria == self.form_cat_id {
                                            ui.selectable_value(&mut self.form_sub_id, s.id, &s.nombre);
                                        }
                                    }
                                });
                            ui.end_row();

                            ui.label(egui::RichText::new("Precio Compra ($):").strong());
                            ui.add(egui::TextEdit::singleline(&mut self.form_pcompra).desired_width(120.0));
                            ui.end_row();

                            ui.label(egui::RichText::new("Precio Venta ($):").strong());
                            ui.add(egui::TextEdit::singleline(&mut self.form_pventa).desired_width(120.0));
                            ui.end_row();

                            ui.label(egui::RichText::new("Stock Inicial / Mínimo:").strong());
                            ui.horizontal(|ui| {
                                ui.add(egui::TextEdit::singleline(&mut self.form_stock_act).desired_width(60.0));
                                ui.label("Mín:");
                                ui.add(egui::TextEdit::singleline(&mut self.form_stock_min).desired_width(60.0));
                            });
                            ui.end_row();
                        });

                    // Columna derecha: Imagen + Guardar
                    let right = &mut cols[1];
                    right.vertical_centered(|ui| {
                        ui.label(egui::RichText::new("Imagen del Producto").strong().size(13.5));
                        ui.add_space(8.0);
                        let img_form_ref = self.form_imagen.clone();
                        let tex = self.obtener_imagen_producto(ctx, &img_form_ref);
                        egui::Frame::none()
                            .fill(egui::Color32::from_rgb(248, 250, 252))
                            .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(203, 213, 225)))
                            .rounding(10.0)
                            .inner_margin(egui::Margin::same(12.0))
                            .show(ui, |ui| {
                                if let Some(t) = &tex {
                                    ui.add(egui::Image::new(t).max_size(egui::vec2(200.0, 200.0)).rounding(8.0));
                                } else {
                                    ui.allocate_space(egui::vec2(180.0, 120.0));
                                    ui.label("Sin imagen seleccionada");
                                }
                            });
                        ui.add_space(8.0);
                        if ui.button("Seleccionar Imagen (PNG / JPG)").clicked() {
                            if let Some(file) = rfd::FileDialog::new()
                                .add_filter("Imágenes", &["png", "jpg", "jpeg"])
                                .pick_file()
                            {
                                let qr_ref = if self.form_codigo_qr.is_empty() {
                                    self.form_codigo_barras.clone()
                                } else {
                                    self.form_codigo_qr.clone()
                                };
                                match copiar_imagen_producto(&file, &qr_ref) {
                                    Ok(nom) => {
                                        self.cache_imagenes.remove(&nom);
                                        self.form_imagen = nom;
                                        self.set_ok("Imagen cargada lista para guardar.");
                                    }
                                    Err(e) => self.set_err(e),
                                }
                            }
                        }
                        ui.add_space(16.0);
                        let lbl_btn = if self.form_prod_id.is_some() {
                            "Guardar Cambios del Producto"
                        } else {
                            "Registrar Producto en SQL Server"
                        };
                        if ui
                            .add(
                                egui::Button::new(egui::RichText::new(lbl_btn).color(egui::Color32::WHITE).strong().size(14.5))
                                    .fill(egui::Color32::from_rgb(16, 185, 129))
                                    .min_size(egui::vec2(260.0, 42.0))
                                    .rounding(8.0),
                            )
                            .clicked()
                        {
                            self.guardar_o_actualizar_producto_form();
                        }
                    });
                });
            });
    }

    // -------------------------------------------------------------------------
    // 4. CATEGORÍAS Y SUBCATEGORÍAS (PANEL DIVIDIDO 1:1)
    // -------------------------------------------------------------------------
    fn ui_categorias_subcat(&mut self, ui: &mut egui::Ui) {
        let mut accion_guardar_cat = false;
        let mut accion_mod_cat = false;
        let mut accion_baja_cat = None;
        let mut accion_guardar_sub = false;
        let mut accion_mod_sub = false;
        let mut accion_baja_sub = None;

        ui.columns(2, |cols| {
            // IZQUIERDA: CATEGORÍAS
            egui::Frame::none()
                .fill(egui::Color32::WHITE)
                .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
                .rounding(10.0)
                .inner_margin(egui::Margin::same(12.0))
                .show(&mut cols[0], |ui| {
                    ui.label(egui::RichText::new(format!("Categorías ({})", self.categorias.len())).strong().size(14.5));
                    ui.horizontal(|ui| {
                        ui.label("Nombre:");
                        ui.add(egui::TextEdit::singleline(&mut self.form_cat_nom).desired_width(150.0));
                        ui.label("Desc:");
                        ui.add(egui::TextEdit::singleline(&mut self.form_cat_desc).desired_width(140.0));
                    });
                    ui.add_space(4.0);
                    ui.horizontal(|ui| {
                        if ui.button("+ Crear Categoría").clicked() { accion_guardar_cat = true; }
                        if ui.button("Modificar Seleccionada").clicked() { accion_mod_cat = true; }
                    });
                    ui.separator();
                    egui::ScrollArea::vertical().id_salt("scroll_cats_1a1").max_height(460.0).show(ui, |ui| {
                        for c in &self.categorias {
                            let sel = self.cat_sel_id == Some(c.id);
                            ui.horizontal(|ui| {
                                if ui.selectable_label(sel, format!("#{}  {}", c.id, c.nombre)).clicked() {
                                    self.cat_sel_id = Some(c.id);
                                    self.form_cat_nom = c.nombre.clone();
                                    self.form_cat_desc = c.descripcion.clone();
                                }
                                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                    if ui.small_button(if c.activa { "Baja" } else { "Alta" }).clicked() {
                                        accion_baja_cat = Some(c.id);
                                    }
                                    ui.label(if c.activa { "Activa" } else { "Inactiva" });
                                });
                            });
                            ui.separator();
                        }
                    });
                });

            // DERECHA: SUBCATEGORÍAS
            egui::Frame::none()
                .fill(egui::Color32::WHITE)
                .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
                .rounding(10.0)
                .inner_margin(egui::Margin::same(12.0))
                .show(&mut cols[1], |ui| {
                    ui.label(egui::RichText::new(format!("Subcategorías ({})", self.subcategorias.len())).strong().size(14.5));
                    ui.horizontal(|ui| {
                        ui.label("Padre:");
                        let padre_txt = self.categorias.iter().find(|c| c.id == self.form_sub_padre_id).map(|c| c.nombre.clone()).unwrap_or_default();
                        egui::ComboBox::from_id_salt("cb_sub_padre_1a1")
                            .selected_text(padre_txt)
                            .width(190.0)
                            .show_ui(ui, |ui| {
                                for c in &self.categorias {
                                    ui.selectable_value(&mut self.form_sub_padre_id, c.id, &c.nombre);
                                }
                            });
                    });
                    ui.horizontal(|ui| {
                        ui.label("Nombre:");
                        ui.add(egui::TextEdit::singleline(&mut self.form_sub_nom).desired_width(145.0));
                        ui.label("Desc:");
                        ui.add(egui::TextEdit::singleline(&mut self.form_sub_desc).desired_width(135.0));
                    });
                    ui.add_space(4.0);
                    ui.horizontal(|ui| {
                        if ui.button("+ Crear Subcategoría").clicked() { accion_guardar_sub = true; }
                        if ui.button("Modificar Seleccionada").clicked() { accion_mod_sub = true; }
                    });
                    ui.separator();
                    egui::ScrollArea::vertical().id_salt("scroll_subs_1a1").max_height(430.0).show(ui, |ui| {
                        for s in &self.subcategorias {
                            let sel = self.sub_sel_id == Some(s.id);
                            ui.horizontal(|ui| {
                                if ui.selectable_label(sel, format!("#{} {} [{}]", s.id, s.nombre, s.nombre_categoria)).clicked() {
                                    self.sub_sel_id = Some(s.id);
                                    self.form_sub_padre_id = s.id_categoria;
                                    self.form_sub_nom = s.nombre.clone();
                                    self.form_sub_desc = s.descripcion.clone();
                                }
                                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                    if ui.small_button(if s.activa { "Baja" } else { "Alta" }).clicked() {
                                        accion_baja_sub = Some(s.id);
                                    }
                                    ui.label(if s.activa { "Activa" } else { "Inactiva" });
                                });
                            });
                            ui.separator();
                        }
                    });
                });
        });

        if accion_guardar_cat && !self.form_cat_nom.trim().is_empty() {
            let nom = self.form_cat_nom.trim().to_string();
            let desc = self.form_cat_desc.trim().to_string();
            let mut id = self.categorias.iter().map(|c| c.id).max().unwrap_or(0) + 1;
            if self.conectado_sql {
                if let Ok(id_bd) = insertar_y_obtener_id(&format!(
                    "INSERT INTO Categorias (nombre, descripcion, estado) VALUES (N'{}', N'{}', 1)",
                    sql_esc(&nom), sql_esc(&desc)
                )) {
                    id = id_bd;
                }
            }
            self.categorias.push(Categoria { id, nombre: nom.clone(), descripcion: desc, activa: true });
            self.form_cat_nom.clear();
            self.form_cat_desc.clear();
            self.set_ok(format!("Categoría '{}' creada.", nom));
        }
        if accion_mod_cat {
            if let Some(id) = self.cat_sel_id {
                let nom = self.form_cat_nom.trim().to_string();
                let desc = self.form_cat_desc.trim().to_string();
                if !nom.is_empty() {
                    if self.conectado_sql {
                        let _ = ejecutar_sql(&format!(
                            "UPDATE Categorias SET nombre=N'{}', descripcion=N'{}' WHERE id_categoria={};",
                            sql_esc(&nom), sql_esc(&desc), id
                        ));
                    }
                    if let Some(c) = self.categorias.iter_mut().find(|c| c.id == id) {
                        c.nombre = nom.clone();
                        c.descripcion = desc;
                    }
                    self.set_ok(format!("Categoría #{} actualizada.", id));
                }
            }
        }
        if let Some(id) = accion_baja_cat {
            if let Some(c) = self.categorias.iter_mut().find(|c| c.id == id) {
                c.activa = !c.activa;
                let bit = if c.activa { 1 } else { 0 };
                if self.conectado_sql {
                    let _ = ejecutar_sql(&format!("UPDATE Categorias SET estado={} WHERE id_categoria={};", bit, id));
                }
            }
        }
        if accion_guardar_sub && !self.form_sub_nom.trim().is_empty() {
            let nom = self.form_sub_nom.trim().to_string();
            let desc = self.form_sub_desc.trim().to_string();
            let padre_id = self.form_sub_padre_id;
            let padre_nom = self.categorias.iter().find(|c| c.id == padre_id).map(|c| c.nombre.clone()).unwrap_or_default();
            let mut id = self.subcategorias.iter().map(|s| s.id).max().unwrap_or(0) + 1;
            if self.conectado_sql {
                if let Ok(id_bd) = insertar_y_obtener_id(&format!(
                    "INSERT INTO Subcategorias (id_categoria, nombre, descripcion, estado) VALUES ({}, N'{}', N'{}', 1)",
                    padre_id, sql_esc(&nom), sql_esc(&desc)
                )) {
                    id = id_bd;
                }
            }
            self.subcategorias.push(Subcategoria { id, id_categoria: padre_id, nombre_categoria: padre_nom, nombre: nom.clone(), descripcion: desc, activa: true });
            self.form_sub_nom.clear();
            self.form_sub_desc.clear();
            self.set_ok(format!("Subcategoría '{}' creada.", nom));
        }
        if accion_mod_sub {
            if let Some(id) = self.sub_sel_id {
                let nom = self.form_sub_nom.trim().to_string();
                let desc = self.form_sub_desc.trim().to_string();
                let padre_id = self.form_sub_padre_id;
                let padre_nom = self.categorias.iter().find(|c| c.id == padre_id).map(|c| c.nombre.clone()).unwrap_or_default();
                if !nom.is_empty() {
                    if self.conectado_sql {
                        let _ = ejecutar_sql(&format!(
                            "UPDATE Subcategorias SET id_categoria={}, nombre=N'{}', descripcion=N'{}' WHERE id_subcategoria={};",
                            padre_id, sql_esc(&nom), sql_esc(&desc), id
                        ));
                    }
                    if let Some(s) = self.subcategorias.iter_mut().find(|s| s.id == id) {
                        s.id_categoria = padre_id;
                        s.nombre_categoria = padre_nom;
                        s.nombre = nom;
                        s.descripcion = desc;
                    }
                    self.set_ok(format!("Subcategoría #{} actualizada.", id));
                }
            }
        }
        if let Some(id) = accion_baja_sub {
            if let Some(s) = self.subcategorias.iter_mut().find(|s| s.id == id) {
                s.activa = !s.activa;
                let bit = if s.activa { 1 } else { 0 };
                if self.conectado_sql {
                    let _ = ejecutar_sql(&format!("UPDATE Subcategorias SET estado={} WHERE id_subcategoria={};", bit, id));
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // 5. DEVOLUCIONES (PARCIAL / TOTAL + COMPROBANTE + REINTEGRO SQL SERVER)
    // -------------------------------------------------------------------------
    fn ui_devoluciones(&mut self, ui: &mut egui::Ui) {
        let mut dev_parcial: Option<(u32, u32, i32)> = None;
        let mut dev_total_folio: Option<u32> = None;

        ui.horizontal(|ui| {
            ui.label(egui::RichText::new("Buscar Folio:").strong());
            ui.add(egui::TextEdit::singleline(&mut self.buscar_folio_dev).hint_text("Ej. 1, 2, 3...").desired_width(110.0));
            ui.label(egui::RichText::new("Cant. parcial:").strong());
            ui.add(egui::TextEdit::singleline(&mut self.cant_dev_parcial).desired_width(45.0));
            ui.label(egui::RichText::new("Motivo:").strong());
            ui.add(egui::TextEdit::singleline(&mut self.motivo_dev).desired_width(280.0));
        });
        ui.add_space(6.0);

        ui.columns(2, |cols| {
            egui::Frame::none()
                .fill(egui::Color32::WHITE)
                .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
                .rounding(10.0)
                .inner_margin(egui::Margin::same(12.0))
                .show(&mut cols[0], |ui| {
                    ui.label(egui::RichText::new("Tickets Cobrados").strong().size(14.0));
                    ui.separator();
                    let filtro = self.buscar_folio_dev.trim();
                    egui::ScrollArea::vertical().id_salt("scroll_v_dev_1a1").max_height(240.0).show(ui, |ui| {
                        for t in &self.tickets {
                            if !filtro.is_empty() && !t.folio.to_string().contains(filtro) {
                                continue;
                            }
                            let sel = self.folio_sel_dev == Some(t.folio);
                            if ui
                                .selectable_label(
                                    sel,
                                    format!("Ticket #{} | {} | ${:.2} | {} | {}", t.folio, t.fecha_hora, t.total, t.metodo_pago, t.estado),
                                )
                                .clicked()
                            {
                                self.folio_sel_dev = Some(t.folio);
                            }
                        }
                    });
                });

            egui::Frame::none()
                .fill(egui::Color32::WHITE)
                .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
                .rounding(10.0)
                .inner_margin(egui::Margin::same(12.0))
                .show(&mut cols[1], |ui| {
                    ui.label(egui::RichText::new("Partidas del Ticket Seleccionado").strong().size(14.0));
                    ui.separator();
                    let cant_p = self.cant_dev_parcial.trim().parse::<i32>().unwrap_or(1).max(1);
                    if let Some(folio) = self.folio_sel_dev {
                        if let Some(t) = self.tickets.iter().find(|tk| tk.folio == folio) {
                            for p in &t.partidas {
                                let disp = (p.cantidad - p.cantidad_devuelta).max(0);
                                ui.horizontal(|ui| {
                                    ui.label(format!("{} (Vend: {} | Dev: {} | Disp: {})", p.nombre, p.cantidad, p.cantidad_devuelta, disp));
                                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                        if ui.add_enabled(disp > 0, egui::Button::new("Devolución Parcial")).clicked() {
                                            dev_parcial = Some((folio, p.id_producto, cant_p));
                                        }
                                    });
                                });
                                ui.separator();
                            }
                            ui.add_space(6.0);
                            if ui
                                .add(
                                    egui::Button::new(egui::RichText::new("Devolución Total Ticket").color(egui::Color32::WHITE).strong())
                                        .fill(egui::Color32::from_rgb(220, 38, 38)),
                                )
                                .clicked()
                            {
                                dev_total_folio = Some(folio);
                            }
                        }
                    }
                });
        });

        if let Some((f, id_p, c)) = dev_parcial {
            self.procesar_devolucion(f, id_p, c, false);
        }
        if let Some(f) = dev_total_folio {
            let items: Vec<(u32, i32)> = self
                .tickets
                .iter()
                .find(|t| t.folio == f)
                .map(|t| {
                    t.partidas
                        .iter()
                        .filter_map(|p| {
                            let d = p.cantidad - p.cantidad_devuelta;
                            if d > 0 { Some((p.id_producto, d)) } else { None }
                        })
                        .collect()
                })
                .unwrap_or_default();
            for (id_p, d) in items {
                self.procesar_devolucion(f, id_p, d, true);
            }
        }

        ui.add_space(8.0);
        egui::Frame::none()
            .fill(egui::Color32::WHITE)
            .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
            .rounding(10.0)
            .inner_margin(egui::Margin::same(12.0))
            .show(ui, |ui| {
                ui.label(egui::RichText::new(format!("Historial de Devoluciones ({})", self.devoluciones.len())).strong());
                ui.separator();
                egui::ScrollArea::vertical().id_salt("scroll_hist_dev_1a1").max_height(180.0).show(ui, |ui| {
                    for d in &self.devoluciones {
                        ui.label(format!(
                            "Dev #{} | Ticket #{} [{}] | {} | {} x '{}' | Reembolso: ${:.2} | {}",
                            d.id, d.folio_venta, d.tipo, d.fecha_hora, d.cantidad, d.producto, d.monto_reembolsado, d.motivo
                        ));
                    }
                });
            });
    }

    // -------------------------------------------------------------------------
    // 6. REPORTES (LOS 13 REPORTES OFICIALES CON LOGO, FILTROS Y EXPORTACIÓN)
    // -------------------------------------------------------------------------
    fn ui_reportes(&mut self, ctx: &egui::Context, ui: &mut egui::Ui) {
        let mut regenerar = false;
        let mut exportar = false;

        egui::Frame::none()
            .fill(egui::Color32::WHITE)
            .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
            .rounding(10.0)
            .inner_margin(egui::Margin::same(12.0))
            .show(ui, |ui| {
                ui.horizontal_wrapped(|ui| {
                    ui.label(egui::RichText::new("Reporte:").strong());
                    let actual_lbl = CATALOGO_REPORTES
                        .iter()
                        .find(|r| r.codigo == self.rep_sel_codigo)
                        .map(|r| format!("[{}] {}", r.modulo, r.titulo))
                        .unwrap_or_default();
                    egui::ComboBox::from_id_salt("cb_rep_rust_13")
                        .selected_text(actual_lbl)
                        .width(260.0)
                        .show_ui(ui, |ui| {
                            for r in &CATALOGO_REPORTES {
                                if ui.selectable_value(&mut self.rep_sel_codigo, r.codigo.into(), format!("[{}] {}", r.modulo, r.titulo)).clicked() {
                                    regenerar = true;
                                }
                            }
                        });

                    ui.label("Inicio:");
                    ui.add(egui::TextEdit::singleline(&mut self.rep_fecha_ini).desired_width(88.0));
                    ui.label("Fin:");
                    ui.add(egui::TextEdit::singleline(&mut self.rep_fecha_fin).desired_width(88.0));

                    ui.label("Cat:");
                    let c_txt = if self.rep_cat_id == 0 {
                        String::from("Todas")
                    } else {
                        self.categorias.iter().find(|c| c.id == self.rep_cat_id).map(|c| c.nombre.clone()).unwrap_or_default()
                    };
                    egui::ComboBox::from_id_salt("cb_rep_cat")
                        .selected_text(c_txt)
                        .width(130.0)
                        .show_ui(ui, |ui| {
                            if ui.selectable_value(&mut self.rep_cat_id, 0, "Todas").clicked() {
                                self.rep_sub_id = 0;
                                regenerar = true;
                            }
                            for c in &self.categorias {
                                if ui.selectable_value(&mut self.rep_cat_id, c.id, &c.nombre).clicked() {
                                    self.rep_sub_id = 0;
                                    regenerar = true;
                                }
                            }
                        });

                    if ui.button("Vista Previa").clicked() { regenerar = true; }
                    if ui
                        .add(
                            egui::Button::new(egui::RichText::new("Exportar / Imprimir PDF").color(egui::Color32::WHITE).strong())
                                .fill(egui::Color32::from_rgb(15, 23, 42)),
                        )
                        .clicked()
                    {
                        regenerar = true;
                        exportar = true;
                    }
                });
            });

        if regenerar {
            self.actualizar_vista_previa_reporte();
        }
        if exportar {
            if let Some(rep) = &self.reporte_actual {
                match exportar_reporte_html_imprimible(rep) {
                    Ok(ruta) => self.set_ok(format!("Reporte exportado y abierto: {}", ruta.display())),
                    Err(e) => self.set_err(e),
                }
            }
        }

        ui.add_space(8.0);
        let logo = self.asegurar_logo(ctx);
        if let Some(rep) = &self.reporte_actual {
            egui::Frame::none()
                .fill(egui::Color32::WHITE)
                .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(203, 213, 225)))
                .rounding(10.0)
                .inner_margin(egui::Margin::same(14.0))
                .show(ui, |ui| {
                    // Encabezado estilo JasperReports
                    egui::Frame::none()
                        .fill(egui::Color32::from_rgb(15, 23, 42))
                        .rounding(8.0)
                        .inner_margin(egui::Margin::same(12.0))
                        .show(ui, |ui| {
                            ui.horizontal(|ui| {
                                if let Some(t) = &logo {
                                    ui.add(egui::Image::new(t).max_size(egui::vec2(48.0, 48.0)).rounding(6.0));
                                }
                                ui.vertical(|ui| {
                                    ui.label(egui::RichText::new("TIENDITA DE LA ESQUINA — REPORTE OFICIAL").color(egui::Color32::from_rgb(52, 211, 153)).size(10.5).strong());
                                    ui.label(egui::RichText::new(&rep.titulo).color(egui::Color32::WHITE).size(16.0).strong());
                                    ui.label(egui::RichText::new(&rep.filtro_desc).color(egui::Color32::from_rgb(203, 213, 225)).size(11.0));
                                });
                                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                    ui.label(egui::RichText::new(format!("Generado: {}", rep.fecha_generacion)).color(egui::Color32::from_rgb(203, 213, 225)).size(11.0));
                                });
                            });
                        });

                    ui.add_space(8.0);
                    egui::ScrollArea::both().id_salt("scroll_rep_preview").max_height(360.0).show(ui, |ui| {
                        egui::Grid::new("grid_rep_preview")
                            .striped(true)
                            .spacing([14.0, 5.0])
                            .show(ui, |ui| {
                                for c in &rep.columnas {
                                    ui.label(egui::RichText::new(c).strong().size(12.0));
                                }
                                ui.end_row();
                                for fila in &rep.filas {
                                    for celda in fila {
                                        ui.label(egui::RichText::new(celda).size(11.5));
                                    }
                                    ui.end_row();
                                }
                            });
                    });
                    ui.add_space(8.0);
                    egui::Frame::none()
                        .fill(egui::Color32::from_rgb(220, 252, 231))
                        .rounding(6.0)
                        .inner_margin(egui::Margin::same(8.0))
                        .show(ui, |ui| {
                            ui.label(egui::RichText::new(&rep.resumen_pie).strong().color(egui::Color32::from_rgb(21, 128, 61)));
                        });
                });
        }
    }

    // -------------------------------------------------------------------------
    // 7. PROMOCIONES MANUALES + MOTOR IA + REABASTECIMIENTO SUGERIDO
    // -------------------------------------------------------------------------
    fn ui_promociones_ia(&mut self, ui: &mut egui::Ui) {
        egui::Frame::none()
            .fill(egui::Color32::WHITE)
            .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
            .rounding(10.0)
            .inner_margin(egui::Margin::same(12.0))
            .show(ui, |ui| {
                ui.horizontal_wrapped(|ui| {
                    if ui
                        .add(
                            egui::Button::new(egui::RichText::new("Generar Sugerencias IA (Market Basket + Rotación + Margen)").color(egui::Color32::WHITE).strong())
                                .fill(egui::Color32::from_rgb(37, 99, 235))
                                .min_size(egui::vec2(390.0, 34.0)),
                        )
                        .clicked()
                    {
                        let nuevas = analizar_y_generar_promociones(&self.productos, &self.tickets);
                        let n = nuevas.len();
                        for p in nuevas {
                            if !self.promociones.iter().any(|x| x.titulo == p.titulo) {
                                self.promociones.push(p);
                            }
                        }
                        self.set_ok(format!("Motor IA completado: {} propuestas analíticas generadas.", n));
                    }
                });
                ui.separator();
                ui.label(egui::RichText::new("Crear Promoción Manual").strong());
                ui.horizontal_wrapped(|ui| {
                    egui::ComboBox::from_id_salt("cb_promo_tipo_1a1")
                        .selected_text(&self.promo_tipo)
                        .width(120.0)
                        .show_ui(ui, |ui| {
                            for t in ["COMBO", "2X1", "3X2", "DESCUENTO", "PRECIO ESPECIAL", "LIQUIDACIÓN"] {
                                ui.selectable_value(&mut self.promo_tipo, t.into(), t);
                            }
                        });
                    ui.label("Título:");
                    ui.add(egui::TextEdit::singleline(&mut self.promo_titulo).desired_width(170.0));
                    ui.label("QR 1:");
                    ui.add(egui::TextEdit::singleline(&mut self.promo_prod1_qr).desired_width(120.0));
                    if self.promo_tipo == "COMBO" {
                        ui.label("QR 2:");
                        ui.add(egui::TextEdit::singleline(&mut self.promo_prod2_qr).desired_width(120.0));
                    }
                    ui.label("Precio/%:");
                    ui.add(egui::TextEdit::singleline(&mut self.promo_valor_str).desired_width(60.0));
                    if ui.button("+ Guardar Promo").clicked() && !self.promo_titulo.trim().is_empty() {
                        let val = self.promo_valor_str.trim().parse::<f64>().unwrap_or(0.0);
                        let mut cods = vec![self.promo_prod1_qr.trim().to_string()];
                        if self.promo_tipo == "COMBO" && !self.promo_prod2_qr.trim().is_empty() {
                            cods.push(self.promo_prod2_qr.trim().to_string());
                        }
                        let id = self.promociones.iter().map(|p| p.id).max().unwrap_or(0) + 1;
                        let tit = self.promo_titulo.trim().to_string();
                        self.promociones.push(Promocion {
                            id,
                            tipo: TipoPromocion::desde_texto(&self.promo_tipo, val),
                            titulo: tit.clone(),
                            detalle: if self.promo_detalle.is_empty() { format!("Promoción {} vigente", self.promo_tipo) } else { self.promo_detalle.clone() },
                            precio_combo: val,
                            justificacion: String::from("Creada manualmente"),
                            codigos_afectados: cods,
                            activa: true,
                        });
                        self.promo_titulo.clear();
                        self.set_ok(format!("Promoción '{}' agregada y activa en caja.", tit));
                    }
                });
            });

        ui.add_space(8.0);
        let mut borrar_idx = None;
        egui::Frame::none()
            .fill(egui::Color32::WHITE)
            .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
            .rounding(10.0)
            .inner_margin(egui::Margin::same(12.0))
            .show(ui, |ui| {
                ui.label(egui::RichText::new(format!("Promociones Vigentes ({})", self.promociones.len())).strong());
                ui.separator();
                egui::ScrollArea::vertical().id_salt("scroll_promos_1a1").max_height(190.0).show(ui, |ui| {
                    for (idx, p) in self.promociones.iter_mut().enumerate() {
                        ui.horizontal(|ui| {
                            ui.checkbox(&mut p.activa, "");
                            ui.vertical(|ui| {
                                ui.label(egui::RichText::new(format!("[{}] {}", p.tipo.etiqueta(), p.titulo)).strong());
                                ui.label(format!("{}  |  {}", p.detalle, p.justificacion));
                            });
                            ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                if ui.small_button("Eliminar").clicked() {
                                    borrar_idx = Some(idx);
                                }
                            });
                        });
                        ui.separator();
                    }
                });
            });
        if let Some(i) = borrar_idx {
            self.promociones.remove(i);
        }

        ui.add_space(8.0);
        let reabasto = analizar_reabastecimiento(&self.productos);
        let inv_tot: f64 = reabasto.iter().map(|r| r.costo_estimado).sum();
        egui::Frame::none()
            .fill(egui::Color32::WHITE)
            .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
            .rounding(10.0)
            .inner_margin(egui::Margin::same(12.0))
            .show(ui, |ui| {
                ui.horizontal(|ui| {
                    ui.label(egui::RichText::new(format!("Reabastecimiento Sugerido ({} artículos)", reabasto.len())).strong());
                    ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                        ui.label(egui::RichText::new(format!("Inversión estimada: ${:.2} MXN", inv_tot)).strong().color(egui::Color32::from_rgb(185, 28, 28)));
                    });
                });
                ui.separator();
                egui::ScrollArea::vertical().id_salt("scroll_reab_1a1").max_height(160.0).show(ui, |ui| {
                    egui::Grid::new("grid_reab_1a1").striped(true).spacing([12.0, 4.0]).show(ui, |ui| {
                        for h in ["Producto", "Categoría", "Stock", "Mín.", "Pedir", "Costo Est."] {
                            ui.label(egui::RichText::new(h).strong());
                        }
                        ui.end_row();
                        for r in &reabasto {
                            ui.label(&r.nombre);
                            ui.label(&r.categoria);
                            ui.label(egui::RichText::new(r.stock_actual.to_string()).strong().color(egui::Color32::from_rgb(220, 38, 38)));
                            ui.label(r.stock_minimo.to_string());
                            ui.label(format!("{} pzas", r.cantidad_pedir));
                            ui.label(format!("${:.2}", r.costo_estimado));
                            ui.end_row();
                        }
                    });
                });
            });
    }

    // -------------------------------------------------------------------------
    // 8. CORTES DE CAJA (KPIs EN VIVO + ARQUEO + HISTORIAL SQL SERVER)
    // -------------------------------------------------------------------------
    fn ui_cortes_caja(&mut self, ui: &mut egui::Ui) {
        let id_corte = self.id_corte_activo();
        let saldo_ini = self.corte_activo().map(|c| c.saldo_inicial).unwrap_or(350.0);
        let ventas_ef: f64 = self
            .tickets
            .iter()
            .filter(|t| t.id_corte == id_corte && t.metodo_pago.eq_ignore_ascii_case("EFECTIVO"))
            .map(|t| t.total)
            .sum();
        let ventas_tr: f64 = self
            .tickets
            .iter()
            .filter(|t| t.id_corte == id_corte && !t.metodo_pago.eq_ignore_ascii_case("EFECTIVO"))
            .map(|t| t.total)
            .sum();
        let ventas_tot = ventas_ef + ventas_tr;
        let efectivo_esp = saldo_ini + ventas_ef;

        ui.columns(3, |cols| {
            let cards = [
                ("SALDO INICIAL", format!("${:.2}", saldo_ini), egui::Color32::from_rgb(30, 41, 59)),
                ("VENTAS TURNO (EF / TR)", format!("${:.2} (${:.0} / ${:.0})", ventas_tot, ventas_ef, ventas_tr), egui::Color32::from_rgb(3, 105, 161)),
                ("EFECTIVO ESPERADO EN CAJA", format!("${:.2}", efectivo_esp), egui::Color32::from_rgb(21, 128, 61)),
            ];
            for (i, (tit, val, col)) in cards.iter().enumerate() {
                egui::Frame::none()
                    .fill(egui::Color32::WHITE)
                    .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
                    .rounding(10.0)
                    .inner_margin(egui::Margin::same(14.0))
                    .show(&mut cols[i], |ui| {
                        ui.label(egui::RichText::new(*tit).size(11.0).strong().color(egui::Color32::from_rgb(100, 116, 139)));
                        ui.label(egui::RichText::new(val).size(22.0).strong().color(*col));
                    });
            }
        });

        ui.add_space(10.0);
        egui::Frame::none()
            .fill(egui::Color32::WHITE)
            .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
            .rounding(10.0)
            .inner_margin(egui::Margin::same(14.0))
            .show(ui, |ui| {
                ui.label(egui::RichText::new(format!("Cerrar Turno #{}", id_corte)).strong().size(14.5));
                ui.horizontal_wrapped(|ui| {
                    ui.label("Dinero real contado ($):");
                    ui.add(egui::TextEdit::singleline(&mut self.dinero_real_corte_str).desired_width(110.0));
                    if let Ok(real) = self.dinero_real_corte_str.trim().parse::<f64>() {
                        let diff = ((real - efectivo_esp) * 100.0).round() / 100.0;
                        let (lbl, col) = if diff.abs() < 0.005 {
                            ("CUADRADO ($0.00)".into(), egui::Color32::from_rgb(21, 128, 61))
                        } else if diff < 0.0 {
                            (format!("FALTANTE (-${:.2})", diff.abs()), egui::Color32::from_rgb(220, 38, 38))
                        } else {
                            (format!("SOBRANTE (+${:.2})", diff), egui::Color32::from_rgb(37, 99, 235))
                        };
                        ui.label(egui::RichText::new(lbl).strong().color(col).size(14.0));
                    }
                    ui.label("Observaciones:");
                    ui.add(egui::TextEdit::singleline(&mut self.obs_corte).desired_width(220.0));
                    if ui
                        .add(
                            egui::Button::new(egui::RichText::new("Cerrar Turno y Guardar Corte").color(egui::Color32::WHITE).strong())
                                .fill(egui::Color32::from_rgb(220, 38, 38)),
                        )
                        .clicked()
                    {
                        self.cerrar_turno_corte();
                    }
                });
            });

        ui.add_space(10.0);
        egui::Frame::none()
            .fill(egui::Color32::WHITE)
            .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
            .rounding(10.0)
            .inner_margin(egui::Margin::same(12.0))
            .show(ui, |ui| {
                ui.label(egui::RichText::new("Historial de Cortes de Caja").strong().size(14.0));
                ui.separator();
                egui::ScrollArea::vertical().id_salt("scroll_cortes_1a1").max_height(280.0).show(ui, |ui| {
                    egui::Grid::new("grid_cortes_1a1").striped(true).spacing([12.0, 5.0]).show(ui, |ui| {
                        for h in ["ID", "Apertura", "Cierre", "Saldo Ini.", "Ventas Sist.", "Real Caja", "Diferencia", "Estado", "Tickets"] {
                            ui.label(egui::RichText::new(h).strong());
                        }
                        ui.end_row();
                        for c in &self.cortes {
                            ui.label(format!("#{}", c.id));
                            ui.label(&c.fecha_apertura);
                            ui.label(&c.fecha_cierre);
                            ui.label(format!("${:.2}", c.saldo_inicial));
                            ui.label(format!("${:.2}", c.total_ventas_sistema));
                            ui.label(format!("${:.2}", c.dinero_real_caja));
                            ui.label(format!("${:.2}", c.diferencia));
                            ui.label(egui::RichText::new(&c.estado).strong());
                            ui.label(c.total_tickets.to_string());
                            ui.end_row();
                        }
                    });
                });
            });
    }

    // -------------------------------------------------------------------------
    // 9. MERMAS Y AJUSTES DE INVENTARIO (AUDITORÍA COMPLETA)
    // -------------------------------------------------------------------------
    fn ui_mermas_ajustes(&mut self, ui: &mut egui::Ui) {
        egui::Frame::none()
            .fill(egui::Color32::WHITE)
            .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
            .rounding(10.0)
            .inner_margin(egui::Margin::same(14.0))
            .show(ui, |ui| {
                ui.label(egui::RichText::new("Registrar Movimiento de Inventario").strong().size(14.5));
                ui.horizontal_wrapped(|ui| {
                    let prod_txt = self
                        .productos
                        .iter()
                        .find(|p| p.id == self.inv_prod_id)
                        .map(|p| format!("{} (Stock: {})", p.nombre, p.stock_actual))
                        .unwrap_or_default();
                    egui::ComboBox::from_id_salt("cb_inv_prod_1a1")
                        .selected_text(prod_txt)
                        .width(260.0)
                        .show_ui(ui, |ui| {
                            for p in &self.productos {
                                ui.selectable_value(&mut self.inv_prod_id, p.id, format!("{} (Stock: {})", p.nombre, p.stock_actual));
                            }
                        });

                    egui::ComboBox::from_id_salt("cb_inv_tipo_1a1")
                        .selected_text(&self.inv_tipo_mov)
                        .width(155.0)
                        .show_ui(ui, |ui| {
                            for t in ["ENTRADA", "SALIDA", "AJUSTE_INVENTARIO", "MERMA_ROBO"] {
                                ui.selectable_value(&mut self.inv_tipo_mov, t.into(), t);
                            }
                        });

                    ui.label(if self.inv_tipo_mov == "AJUSTE_INVENTARIO" { "Stock físico:" } else { "Cantidad:" });
                    ui.add(egui::TextEdit::singleline(&mut self.inv_cant_str).desired_width(60.0));
                    ui.label("Motivo:");
                    ui.add(egui::TextEdit::singleline(&mut self.inv_motivo).desired_width(180.0));
                    if ui
                        .add(
                            egui::Button::new(egui::RichText::new("Aplicar Ajuste").color(egui::Color32::WHITE).strong())
                                .fill(egui::Color32::from_rgb(220, 38, 38)),
                        )
                        .clicked()
                    {
                        self.aplicar_movimiento_inventario();
                    }
                });
            });

        ui.add_space(10.0);
        egui::Frame::none()
            .fill(egui::Color32::WHITE)
            .stroke(egui::Stroke::new(1.0_f32, egui::Color32::from_rgb(226, 232, 240)))
            .rounding(10.0)
            .inner_margin(egui::Margin::same(12.0))
            .show(ui, |ui| {
                ui.label(egui::RichText::new(format!("Bitácora de Auditoría ({} movimientos)", self.movimientos.len())).strong().size(14.0));
                ui.separator();
                egui::ScrollArea::both().id_salt("scroll_auditoria_1a1").max_height(420.0).show(ui, |ui| {
                    egui::Grid::new("grid_auditoria_1a1").striped(true).spacing([12.0, 5.0]).show(ui, |ui| {
                        for h in ["ID", "Fecha y Hora", "Código", "Producto", "Tipo", "Cant.", "Ant.", "Nuevo", "Pérdida Est.", "Motivo"] {
                            ui.label(egui::RichText::new(h).strong());
                        }
                        ui.end_row();
                        for m in &self.movimientos {
                            ui.label(format!("#{}", m.id));
                            ui.label(&m.fecha_hora);
                            ui.label(&m.codigo_barras);
                            ui.label(&m.producto);
                            let col = match m.tipo.as_str() {
                                "ENTRADA" | "DEVOLUCION" => egui::Color32::from_rgb(21, 128, 61),
                                "AJUSTE_INVENTARIO" => egui::Color32::from_rgb(217, 119, 6),
                                _ => egui::Color32::from_rgb(220, 38, 38),
                            };
                            ui.label(egui::RichText::new(&m.tipo).strong().color(col));
                            ui.label(m.cantidad.to_string());
                            ui.label(m.stock_anterior.to_string());
                            ui.label(m.stock_nuevo.to_string());
                            ui.label(format!("${:.2}", m.perdida_estimada));
                            ui.label(&m.motivo);
                            ui.end_row();
                        }
                    });
                });
            });
    }
}

fn main() -> eframe::Result<()> {
    if std::env::args().any(|a| a == "--cli") {
        let datos = cargar_datos_sistema();
        println!("=== TIENDITAPOS RUST 1:1 ===");
        println!("{}\n", datos.mensaje_origen);
        let promos = analizar_y_generar_promociones(&datos.productos, &datos.tickets);
        println!("=== MOTOR ANALÍTICO IA ===");
        for p in &promos {
            println!("• [{}] {} -> {} | {}", p.tipo.etiqueta(), p.titulo, p.detalle, p.justificacion);
        }
        let reabasto = analizar_reabastecimiento(&datos.productos);
        println!("\n=== REABASTECIMIENTO SUGERIDO ({} artículos) ===", reabasto.len());
        for r in reabasto.iter().take(5) {
            println!("• {} (Stock: {}/{}) -> Pedir {} pzas (${:.2})", r.nombre, r.stock_actual, r.stock_minimo, r.cantidad_pedir, r.costo_estimado);
        }
        return Ok(());
    }

    let mut captura_dir: Option<String> = None;
    let args: Vec<String> = std::env::args().collect();
    if let Some(pos) = args.iter().position(|a| a == "--capturar-docs") {
        if let Some(dir) = args.get(pos + 1) {
            captura_dir = Some(dir.clone());
        }
    }

    let opciones = eframe::NativeOptions {
        viewport: egui::ViewportBuilder::default()
            .with_title("TienditaPOS — Conversión 1:1 Nativa en Rust (SQL Server + Imágenes + QR + 13 Reportes + IA)")
            .with_inner_size([1360.0, 820.0])
            .with_min_inner_size([1024.0, 660.0]),
        ..Default::default()
    };

    eframe::run_native(
        "TienditaPOS Rust 1:1",
        opciones,
        Box::new(move |_cc| {
            let mut app = TienditaRustApp::new();
            if let Some(dir) = captura_dir {
                app.vista = VistaActiva::CatalogoQR;
                if let Some(p) = app.productos.iter().find(|p| p.nombre.to_lowercase().contains("coca cola original 1.5l")).cloned() {
                    app.prod_sel_id = Some(p.id);
                    app.edicion_rapida_precio = format!("{:.2}", p.precio_venta);
                    app.edicion_rapida_stock = p.stock_actual.to_string();
                }
                app.captura_dir = Some(dir);
            }
            Ok(Box::new(app))
        }),
    )
}
