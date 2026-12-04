use std::collections::HashMap;
use std::path::Path;
use std::sync::Arc;

use chrono::Local;
use eframe::egui;

use crate::librerias::servidor_web::{ahora_ms, generar_o_leer_json_cacheado, resolver_dir_web, SharedWeb};
use crate::librerias::tunel_en_linea::ControlTunel;
use crate::librerias::{ia_promociones, qr_pdf};
use crate::modelo::{
    bd, reconocer_codigo_mx, Categoria, CorteCaja, CuentaTienda, DetalleCarrito,
    DevolucionResumen, MovimientoAuditoria, ParFrecuente, Producto, PromocionSugerida,
    ResumenEjecutivoMes, Subcategoria, VentaResumen,
};

#[derive(Clone, Copy, PartialEq, Eq)]
pub enum VistaTab {
    Ventas,
    Catalogo,
    NuevoProducto,
    Categorias,
    Devoluciones,
    Reportes,
    Promociones,
    Cortes,
    Mermas,
}

impl VistaTab {
    pub fn titulo(self) -> (&'static str, &'static str) {
        match self {
            Self::Ventas => ("Punto de Venta", "Venta rapida: 1. Escaneo -> 2. Dinero -> 3. Cambio [ENTER]"),
            Self::Catalogo => ("Catalogo e Impresion QR", "Edicion rapida en tiempo real sincronizada con tu pagina en linea"),
            Self::NuevoProducto => ("Registrar Producto Nuevo", "Alta y edicion de productos con reconocimiento GS1 Mexico"),
            Self::Categorias => ("Categorias y Subcategorias", "Organizacion del inventario de la tienda"),
            Self::Devoluciones => ("Devoluciones y Reembolsos", "Reposicion de inventario y control de tickets"),
            Self::Reportes => ("Reportes PDF (13 Reportes)", "Generacion profesional lista para imprimir o presentar"),
            Self::Promociones => ("Promociones Vigentes e IA", "Chequeo automatico mensual sin duplicados ligado a tu web"),
            Self::Cortes => ("Cortes de Caja", "Apertura de turno, arqueo y cierre de efectivo"),
            Self::Mermas => ("Mermas y Ajustes", "Auditoria de entradas, salidas y perdidas de inventario"),
        }
    }
}

pub struct AppEstado {
    pub rt: tokio::runtime::Runtime,
    pub shared_web: SharedWeb,
    pub tunel: Arc<ControlTunel>,

    pub tab_activa: VistaTab,
    pub bd_conectada: bool,
    pub cuenta_activa: CuentaTienda,
    pub mensaje_estado: String,
    pub alerta_titulo: String,
    pub alerta_texto: String,

    // Datos maestros
    pub categorias: Vec<Categoria>,
    pub subcategorias: Vec<Subcategoria>,
    pub productos: Vec<Producto>,
    pub promociones: Vec<PromocionSugerida>,
    pub ventas: Vec<VentaResumen>,
    pub devoluciones: Vec<DevolucionResumen>,
    pub auditoria: Vec<MovimientoAuditoria>,
    pub cortes: Vec<CorteCaja>,
    pub resumen_mensual: Vec<ResumenEjecutivoMes>,
    pub ventas_recientes_ia: HashMap<String, i32>,
    pub pares_ia: Vec<ParFrecuente>,

    // POS Ventas
    pub pos_busqueda: String,
    pub pos_carrito: Vec<DetalleCarrito>,
    pub pos_descuento: String,
    pub pos_pago: String,
    pub pos_metodo: String,
    pub pos_msg: String,

    // Catalogo & QR
    pub cat_busqueda: String,
    pub cat_filtro_cat: String,
    pub cat_solo_bajo_stock: bool,
    pub prod_seleccionado_idx: Option<usize>,
    pub ed_precio: String,
    pub ed_stock: String,
    pub ed_status: String,
    pub qr_cache_url: String,
    pub qr_textura: Option<egui::TextureHandle>,

    // Nuevo Producto
    pub np_id_edit: i32,
    pub np_barras: String,
    pub np_qr: String,
    pub np_nombre: String,
    pub np_contenido: String,
    pub np_cat_idx: usize,
    pub np_sub_idx: usize,
    pub np_precio_compra: String,
    pub np_precio_venta: String,
    pub np_stock: String,
    pub np_stock_min: String,
    pub np_desc: String,

    // Categorias y Subcategorias
    pub nc_nombre: String,
    pub nc_desc: String,
    pub ns_cat_idx: usize,
    pub ns_nombre: String,
    pub ns_desc: String,

    // Devoluciones
    pub dev_filtro: String,
    pub dev_motivo: String,
    pub dev_folio_sel: Option<i32>,

    // Promociones IA
    pub ia_resumen_msg: String,
    pub pm_tipo: String,
    pub pm_titulo: String,
    pub pm_prod1_idx: usize,
    pub pm_prod2_idx: usize,
    pub pm_precio: String,

    // Cortes
    pub corte_saldo_ini: String,
    pub corte_dinero_real: String,
    pub corte_obs: String,

    // Mermas
    pub m_prod_idx: usize,
    pub m_tipo: String,
    pub m_cantidad: String,
    pub m_motivo: String,

    // Modal Cuentas y Tienda
    pub mostrar_modal_cuenta: bool,
    pub modal_tab_registro: bool,
    pub auth_user: String,
    pub auth_pass: String,
    pub auth_msg: String,
    pub reg_user: String,
    pub reg_correo: String,
    pub reg_pass: String,
    pub reg_tienda: String,
    pub reg_slogan: String,

    // Control de cambios para canal en tiempo real ntfy.sh
    pub prev_relay_productos: HashMap<String, (i64, i32, bool, String)>,
    pub prev_relay_promos_firma: String,
}

impl AppEstado {
    pub fn inicializar(solo_exportar: bool) -> Self {
        let rt = tokio::runtime::Builder::new_multi_thread()
            .enable_all()
            .build()
            .expect("No se pudo iniciar runtime Tokio");

        let shared_web = Arc::new(std::sync::RwLock::new(
            crate::librerias::servidor_web::EstadoCatalogoWeb::nuevo(8080),
        ));
        let tunel = Arc::new(ControlTunel::nuevo());

        let (
            bd_ok,
            cats,
            subs,
            prods,
            promos,
            ventas,
            devs,
            aud,
            cortes,
            resumen,
            ctas,
            ventas_ia,
            pares_ia,
        ) = rt.block_on(async {
            let ok = bd::verificar_conexion().await;
            if ok {
                let cats = bd::cargar_categorias().await.unwrap_or_default();
                let subs = bd::cargar_subcategorias().await.unwrap_or_default();
                let prods = bd::cargar_productos_cuenta(1).await.unwrap_or_default();
                let promos = bd::cargar_promociones_cuenta(1).await.unwrap_or_default();
                let ventas = bd::cargar_ventas().await.unwrap_or_default();
                let devs = bd::cargar_devoluciones().await.unwrap_or_default();
                let aud = bd::cargar_auditoria().await.unwrap_or_default();
                let cortes = bd::cargar_cortes().await.unwrap_or_default();
                let resumen = bd::cargar_resumen_ejecutivo().await.unwrap_or_default();
                let ctas = bd::listar_cuentas_activas().await.unwrap_or_default();
                let (v_ia, p_ia) = bd::cargar_estadisticas_ia().await.unwrap_or_default();
                (true, cats, subs, prods, promos, ventas, devs, aud, cortes, resumen, ctas, v_ia, p_ia)
            } else {
                let (p_loc, c_loc, pr_loc) = bd::cargar_fallback_desde_json(&resolver_dir_web());
                (
                    false,
                    c_loc,
                    Vec::new(),
                    p_loc,
                    pr_loc,
                    Vec::new(),
                    Vec::new(),
                    Vec::new(),
                    Vec::new(),
                    Vec::new(),
                    vec![CuentaTienda::default()],
                    HashMap::new(),
                    Vec::new(),
                )
            }
        });

        let cuenta_def = ctas.first().cloned().unwrap_or_default();
        if let Ok(mut st) = shared_web.write() {
            st.cuenta = cuenta_def.clone();
            st.cuentas = if ctas.is_empty() {
                vec![cuenta_def.clone()]
            } else {
                ctas
            };
            st.productos = prods.clone();
            st.promociones = promos.clone();
            st.version = ahora_ms();
        }

        if !solo_exportar {
            let puerto = crate::librerias::servidor_web::iniciar_servidor_axum(rt.handle(), Arc::clone(&shared_web));
            let json_ini = generar_o_leer_json_cacheado(&shared_web);
            let dir_web = resolver_dir_web();
            let web_clone = Arc::clone(&shared_web);
            tunel.iniciar_async(puerto, dir_web, json_ini, move |url| {
                if let Ok(mut st) = web_clone.write() {
                    st.url_publica = url;
                }
            });
        }

        let mut app = Self {
            rt,
            shared_web,
            tunel,
            tab_activa: VistaTab::Ventas,
            bd_conectada: bd_ok,
            cuenta_activa: cuenta_def,
            mensaje_estado: if bd_ok {
                "SQL Server conectado".to_string()
            } else {
                "Modo Local (sin SQL Server)".to_string()
            },
            alerta_titulo: String::new(),
            alerta_texto: String::new(),
            categorias: cats,
            subcategorias: subs,
            productos: prods,
            promociones: promos,
            ventas,
            devoluciones: devs,
            auditoria: aud,
            cortes,
            resumen_mensual: resumen,
            ventas_recientes_ia: ventas_ia,
            pares_ia,
            pos_busqueda: String::new(),
            pos_carrito: Vec::new(),
            pos_descuento: "0.00".to_string(),
            pos_pago: String::new(),
            pos_metodo: "EFECTIVO".to_string(),
            pos_msg: String::new(),
            cat_busqueda: String::new(),
            cat_filtro_cat: "Todas".to_string(),
            cat_solo_bajo_stock: false,
            prod_seleccionado_idx: None,
            ed_precio: String::new(),
            ed_stock: String::new(),
            ed_status: String::new(),
            qr_cache_url: String::new(),
            qr_textura: None,
            np_id_edit: 0,
            np_barras: String::new(),
            np_qr: String::new(),
            np_nombre: String::new(),
            np_contenido: String::new(),
            np_cat_idx: 0,
            np_sub_idx: 0,
            np_precio_compra: String::new(),
            np_precio_venta: String::new(),
            np_stock: "10".to_string(),
            np_stock_min: "5".to_string(),
            np_desc: String::new(),
            nc_nombre: String::new(),
            nc_desc: String::new(),
            ns_cat_idx: 0,
            ns_nombre: String::new(),
            ns_desc: String::new(),
            dev_filtro: String::new(),
            dev_motivo: "Cambio solicitado por cliente".to_string(),
            dev_folio_sel: None,
            ia_resumen_msg: String::new(),
            pm_tipo: "DESCUENTO".to_string(),
            pm_titulo: String::new(),
            pm_prod1_idx: 0,
            pm_prod2_idx: 1,
            pm_precio: String::new(),
            corte_saldo_ini: "350.00".to_string(),
            corte_dinero_real: String::new(),
            corte_obs: "Cierre de turno normal".to_string(),
            m_prod_idx: 0,
            m_tipo: "MERMA_ROBO".to_string(),
            m_cantidad: "1".to_string(),
            m_motivo: String::new(),
            mostrar_modal_cuenta: false,
            modal_tab_registro: false,
            auth_user: String::new(),
            auth_pass: String::new(),
            auth_msg: String::new(),
            reg_user: String::new(),
            reg_correo: String::new(),
            reg_pass: String::new(),
            reg_tienda: String::new(),
            reg_slogan: String::new(),
            prev_relay_productos: HashMap::new(),
            prev_relay_promos_firma: String::new(),
        };

        if !app.productos.is_empty() {
            app.seleccionar_producto(0);
        }
        app.revisar_vigencia_y_autogenerar_promos(false);
        app.sincronizar_web_y_json();
        app
    }

    pub fn url_base_activa(&self) -> String {
        let u = self.tunel.get_url();
        if !u.is_empty() {
            u
        } else {
            let p = self.shared_web.read().map(|g| g.puerto).unwrap_or(8080);
            format!("http://127.0.0.1:{}", p)
        }
    }

    pub fn url_qr_producto(&self, codigo_qr: &str) -> String {
        format!(
            "{}/?tienda={}&codigo={}",
            self.url_base_activa().trim_end_matches('/'),
            urlencoding::encode(&self.cuenta_activa.slug_tienda),
            urlencoding::encode(codigo_qr.trim())
        )
    }

    pub fn url_admin_tienda(&self) -> String {
        format!(
            "{}/?tienda={}&admin=1",
            self.url_base_activa().trim_end_matches('/'),
            urlencoding::encode(&self.cuenta_activa.slug_tienda)
        )
    }

    pub fn abrir_enlace_en_linea_async(&self, codigo_qr: Option<String>, modo_admin: bool) {
        let tunel_ref = Arc::clone(&self.tunel);
        let slug = self.cuenta_activa.slug_tienda.clone();
        let puerto = self.shared_web.read().map(|g| g.puerto).unwrap_or(8080);
        std::thread::spawn(move || {
            let url_pub = tunel_ref.esperar_url(std::time::Duration::from_secs(15));
            let base = if !url_pub.is_empty() {
                url_pub
            } else {
                format!("http://127.0.0.1:{}", puerto)
            };
            let mut full = format!("{}/?tienda={}", base.trim_end_matches('/'), urlencoding::encode(&slug));
            if let Some(cod) = codigo_qr.as_deref().map(str::trim).filter(|s| !s.is_empty()) {
                full.push_str("&codigo=");
                full.push_str(&urlencoding::encode(cod));
            }
            if modo_admin {
                full.push_str("&admin=1");
            }
            abrir_url(&full);
        });
    }

    pub fn sincronizar_web_y_json(&mut self) {
        let ver = ahora_ms();
        if let Ok(mut st) = self.shared_web.write() {
            st.cuenta = self.cuenta_activa.clone();
            st.productos = self.productos.clone();
            st.promociones = self.promociones.clone();
            st.version = ver;
        }
        let _ = generar_o_leer_json_cacheado(&self.shared_web);

        let hoy = Local::now().date_naive();
        let promos_vig: Vec<&PromocionSugerida> = self
            .promociones
            .iter()
            .filter(|pr| !pr.esta_vencida(hoy))
            .collect();

        let mut cambios_p = Vec::new();
        let mut nuevo_mapa = HashMap::with_capacity(self.productos.len());
        let es_inicial = self.prev_relay_productos.is_empty();

        for p in &self.productos {
            let p_cent = (p.precio_venta * 100.0).round() as i64;
            let disp = p.disponible();
            let promo_t = promos_vig
                .iter()
                .find(|pr| pr.codigos_lista().iter().any(|c| c.eq_ignore_ascii_case(&p.codigo_qr)))
                .map(|pr| pr.tipo.clone())
                .unwrap_or_default();
            let cur = (p_cent, p.stock_actual, disp, promo_t.clone());

            if !es_inicial {
                if let Some(old) = self.prev_relay_productos.get(&p.codigo_qr) {
                    if *old != cur {
                        let pm_val = if promo_t.is_empty() {
                            serde_json::Value::Null
                        } else {
                            serde_json::Value::String(promo_t)
                        };
                        cambios_p.push(serde_json::json!({
                            "c": p.codigo_qr,
                            "pr": (p.precio_venta * 100.0).round() / 100.0,
                            "s": p.stock_actual,
                            "d": disp,
                            "pm": pm_val
                        }));
                    }
                }
            }
            nuevo_mapa.insert(p.codigo_qr.clone(), cur);
        }
        self.prev_relay_productos = nuevo_mapa;

        let promos_arr: Vec<serde_json::Value> = promos_vig
            .iter()
            .map(|pr| {
                let badge = if pr.tipo.eq_ignore_ascii_case("2X1") || pr.tipo.eq_ignore_ascii_case("3X2") {
                    "badge-2x1"
                } else if pr.tipo.eq_ignore_ascii_case("DESCUENTO") || pr.tipo.eq_ignore_ascii_case("PRECIO ESPECIAL") {
                    "badge-desc"
                } else {
                    "badge-combo"
                };
                serde_json::json!({
                    "tipo": pr.tipo,
                    "titulo": pr.titulo,
                    "detalle": pr.descripcion,
                    "precioCombo": pr.precio_combo,
                    "ahorro": pr.descripcion,
                    "justificacion": pr.descripcion,
                    "fechaInicio": pr.fecha_inicio,
                    "fechaFin": pr.fecha_fin,
                    "vigencia": format!("{} al {}", pr.fecha_inicio, pr.fecha_fin),
                    "productosAfectados": pr.codigos_lista(),
                    "badgeClass": badge
                })
            })
            .collect();
        let promos_firma = serde_json::to_string(&promos_arr).unwrap_or_default();
        let cambio_promos = !es_inicial && promos_firma != self.prev_relay_promos_firma;
        self.prev_relay_promos_firma = promos_firma;

        if self.tunel.es_modo_relay_activo() && (!cambios_p.is_empty() || cambio_promos) {
            let mut body = serde_json::json!({
                "v": ver,
                "slug": self.cuenta_activa.slug_tienda
            });
            if !cambios_p.is_empty() {
                body["p"] = serde_json::Value::Array(cambios_p);
            }
            if cambio_promos {
                body["promos"] = serde_json::Value::Array(promos_arr);
            }
            self.tunel.publicar_delta_relay_async(body.to_string());
        }
    }

    pub fn seleccionar_producto(&mut self, idx: usize) {
        if let Some(p) = self.productos.get(idx) {
            self.prod_seleccionado_idx = Some(idx);
            self.ed_precio = format!("{:.2}", p.precio_venta);
            self.ed_stock = p.stock_actual.to_string();
            self.qr_cache_url.clear();
        }
    }

    pub fn asegurar_textura_qr(&mut self, ctx: &egui::Context, url: &str) {
        if self.qr_cache_url == url && self.qr_textura.is_some() {
            return;
        }
        let (rgba, w, h) = qr_pdf::generar_qr_rgba(url, 6);
        let img = egui::ColorImage::from_rgba_unmultiplied([w, h], &rgba);
        self.qr_textura = Some(ctx.load_texture("qr_preview", img, egui::TextureOptions::NEAREST));
        self.qr_cache_url = url.to_string();
    }

    pub fn pos_totales(&self) -> (f64, f64, f64, f64, f64) {
        let bruto: f64 = self.pos_carrito.iter().map(|i| i.subtotal()).sum();
        let desc: f64 = self.pos_descuento.trim().parse::<f64>().unwrap_or(0.0).max(0.0).min(bruto);
        let total = (bruto - desc).max(0.0);
        let subtotal = total / 1.16;
        let iva = total - subtotal;
        let pagado: f64 = self.pos_pago.trim().parse::<f64>().unwrap_or(0.0);
        let cambio = (pagado - total).max(0.0);
        (subtotal, iva, desc, total, cambio)
    }

    pub fn pos_agregar_por_busqueda(&mut self) {
        let q = self.pos_busqueda.trim().to_lowercase();
        if q.is_empty() {
            return;
        }
        let encontrado = self
            .productos
            .iter()
            .position(|p| p.codigo_barras.eq_ignore_ascii_case(&q) || p.codigo_qr.eq_ignore_ascii_case(&q))
            .or_else(|| {
                self.productos
                    .iter()
                    .position(|p| p.nombre.to_lowercase().contains(&q))
            });

        if let Some(idx) = encontrado {
            self.pos_agregar_producto_idx(idx);
            self.pos_busqueda.clear();
        } else {
            self.pos_msg = format!("No se encontro producto para '{}'", q);
        }
    }

    pub fn pos_agregar_producto_idx(&mut self, idx: usize) {
        let Some(p) = self.productos.get(idx).cloned() else {
            return;
        };
        if p.stock_actual <= 0 {
            self.pos_msg = format!("Sin existencias de {}", p.nombre);
            return;
        }
        if let Some(item) = self.pos_carrito.iter_mut().find(|c| c.id_producto == p.id_producto) {
            if item.cantidad + 1 > p.stock_actual {
                self.pos_msg = format!("Stock maximo alcanzado para {}", p.nombre);
                return;
            }
            item.cantidad += 1;
        } else {
            self.pos_carrito.push(DetalleCarrito {
                id_producto: p.id_producto,
                codigo_barras: p.codigo_barras,
                codigo_qr: p.codigo_qr,
                nombre: p.nombre.clone(),
                cantidad: 1,
                precio_unitario: p.precio_venta,
            });
        }
        self.pos_msg = format!("Agregado: {}", p.nombre);
    }

    pub fn pos_cobrar(&mut self) {
        if self.pos_carrito.is_empty() {
            self.pos_msg = "Agrega productos al carrito primero.".to_string();
            return;
        }
        let (subtotal, iva, desc, total, cambio) = self.pos_totales();
        let pagado: f64 = if self.pos_metodo == "TRANSFERENCIA" {
            total
        } else {
            self.pos_pago.trim().parse::<f64>().unwrap_or(0.0)
        };
        if pagado + 0.001 < total {
            self.pos_msg = format!("Monto insuficiente: faltan ${:.2}", total - pagado);
            return;
        }
        let id_corte = self
            .cortes
            .iter()
            .find(|c| c.estado == "ABIERTO")
            .map(|c| c.id_corte)
            .unwrap_or(1);

        let items = self.pos_carrito.clone();
        let folio = if self.bd_conectada {
            match self.rt.block_on(bd::registrar_venta(
                self.cuenta_activa.id_cuenta,
                id_corte,
                &items,
                subtotal,
                iva,
                desc,
                total,
                pagado,
                cambio,
                &self.pos_metodo,
            )) {
                Ok(f) => f,
                Err(e) => {
                    self.pos_msg = format!("Error BD: {}", e);
                    return;
                }
            }
        } else {
            (self.ventas.len() as i32) + 100
        };

        for it in &items {
            if let Some(p) = self.productos.iter_mut().find(|x| x.id_producto == it.id_producto) {
                p.stock_actual = (p.stock_actual - it.cantidad).max(0);
            }
        }

        let url_tienda = format!(
            "{}/?tienda={}",
            self.url_base_activa().trim_end_matches('/'),
            urlencoding::encode(&self.cuenta_activa.slug_tienda)
        );
        if let Ok(pdf_path) = qr_pdf::generar_ticket_venta_pdf(
            &self.cuenta_activa,
            folio,
            &items,
            subtotal,
            iva,
            desc,
            total,
            pagado,
            cambio,
            &self.pos_metodo,
            &url_tienda,
        ) {
            abrir_archivo(&pdf_path);
        }

        self.pos_carrito.clear();
        self.pos_pago.clear();
        self.pos_descuento = "0.00".to_string();
        self.pos_msg = format!("Venta #{} cobrada! Cambio: ${:.2}", folio, cambio);
        self.sincronizar_web_y_json();
        self.recargar_historiales_bd();
    }

    pub fn aplicar_edicion_rapida(&mut self) {
        let Some(idx) = self.prod_seleccionado_idx else {
            return;
        };
        let Ok(precio) = self.ed_precio.trim().parse::<f64>() else {
            self.ed_status = "Precio invalido.".to_string();
            return;
        };
        let Ok(stock) = self.ed_stock.trim().parse::<i32>() else {
            self.ed_status = "Stock invalido.".to_string();
            return;
        };
        if precio < 0.0 || stock < 0 {
            self.ed_status = "Precio o stock no pueden ser negativos.".to_string();
            return;
        }

        let prod_actualizado = {
            let p = &mut self.productos[idx];
            p.precio_venta = precio;
            p.stock_actual = stock;
            p.clone()
        };

        if self.bd_conectada {
            let _ = self.rt.block_on(bd::actualizar_precio_stock(
                self.cuenta_activa.id_cuenta,
                prod_actualizado.id_producto,
                precio,
                stock,
            ));
        }

        if ia_promociones::recalcular_promos_por_producto(
            &prod_actualizado,
            &self.productos,
            &mut self.promociones,
        ) && self.bd_conectada
        {
            let _ = self
                .rt
                .block_on(bd::sincronizar_promociones_bd(self.cuenta_activa.id_cuenta, &self.promociones));
        }

        self.sincronizar_web_y_json();
        self.ed_status = if self.tunel.esta_conectado() {
            format!("Actualizado en BD, QR y En Linea (${:.2})", precio)
        } else {
            format!("Actualizado en BD y QR Local (${:.2})", precio)
        };
    }

    pub fn guardar_producto_nuevo(&mut self) {
        let nom = self.np_nombre.trim().to_string();
        let bar = self.np_barras.trim().to_string();
        if nom.is_empty() || bar.is_empty() {
            self.alerta("Campos requeridos", "Ingresa al menos codigo de barras y nombre.");
            return;
        }
        let pc = self.np_precio_compra.trim().parse::<f64>().unwrap_or(0.0);
        let pv = self.np_precio_venta.trim().parse::<f64>().unwrap_or(0.0);
        let st = self.np_stock.trim().parse::<i32>().unwrap_or(0);
        let sm = self.np_stock_min.trim().parse::<i32>().unwrap_or(5);
        let cat = self.categorias.get(self.np_cat_idx).cloned().unwrap_or(Categoria {
            id_categoria: 1,
            nombre: "General".to_string(),
            descripcion: String::new(),
            estado: true,
        });
        let subs_cat: Vec<&Subcategoria> = self
            .subcategorias
            .iter()
            .filter(|s| s.id_categoria == cat.id_categoria)
            .collect();
        let sub = subs_cat.get(self.np_sub_idx).copied();

        let qr = if self.np_qr.trim().is_empty() {
            format!(
                "PROD_{}",
                bar.chars()
                    .filter(|c| c.is_ascii_alphanumeric())
                    .collect::<String>()
            )
        } else {
            self.np_qr.trim().to_string()
        };

        let mut nuevo = Producto {
            id_producto: self.np_id_edit,
            codigo_barras: bar,
            codigo_qr: qr,
            nombre: nom,
            contenido_neto: self.np_contenido.trim().to_string(),
            categoria: cat.nombre,
            subcategoria: sub.map(|s| s.nombre.clone()).unwrap_or_else(|| "General".to_string()),
            precio_compra: pc,
            precio_venta: pv,
            stock_actual: st,
            stock_minimo: sm,
            estado: true,
            descripcion: self.np_desc.trim().to_string(),
            id_categoria: cat.id_categoria,
            id_subcategoria: sub.map(|s| s.id_subcategoria).unwrap_or(0),
            imagen: String::new(),
        };

        if self.bd_conectada {
            match self.rt.block_on(bd::guardar_o_actualizar_producto(self.cuenta_activa.id_cuenta, &nuevo)) {
                Ok(id) => nuevo.id_producto = id,
                Err(e) => {
                    self.alerta("Error BD", &e);
                    return;
                }
            }
        } else if nuevo.id_producto == 0 {
            nuevo.id_producto = (self.productos.len() as i32) + 1;
        }

        if let Some(pos) = self.productos.iter().position(|p| p.id_producto == nuevo.id_producto) {
            self.productos[pos] = nuevo.clone();
        } else {
            self.productos.push(nuevo.clone());
        }

        self.sincronizar_web_y_json();
        self.alerta("Producto Guardado", &format!("{} guardado y disponible en tu catalogo en linea.", nuevo.nombre));
        self.np_id_edit = 0;
        self.np_barras.clear();
        self.np_qr.clear();
        self.np_nombre.clear();
        self.np_contenido.clear();
        self.np_precio_compra.clear();
        self.np_precio_venta.clear();
        self.np_desc.clear();
    }

    pub fn revisar_vigencia_y_autogenerar_promos(&mut self, mostrar_aviso: bool) {
        let hoy = Local::now().date_naive();
        let res = ia_promociones::analizar_con_chequeos(
            &self.productos,
            &self.promociones,
            self.cuenta_activa.id_cuenta,
            hoy,
            &self.ventas_recientes_ia,
            &self.pares_ia,
        );
        self.ia_resumen_msg = res.resumen.clone();

        if !res.vencidas_detectadas.is_empty() || !res.nuevas_generadas.is_empty() {
            let mut lista = res.vigentes_conservadas;
            lista.extend(res.nuevas_generadas);
            self.promociones = lista;
            if self.bd_conectada {
                let _ = self.rt.block_on(bd::sincronizar_promociones_bd(
                    self.cuenta_activa.id_cuenta,
                    &self.promociones,
                ));
            }
            self.sincronizar_web_y_json();
        }

        if mostrar_aviso {
            self.alerta("Analisis IA Mensual", &self.ia_resumen_msg.clone());
        }
    }

    pub fn crear_promo_manual(&mut self) {
        let tit = self.pm_titulo.trim().to_string();
        if tit.is_empty() {
            self.alerta("Falta titulo", "Escribe un titulo para la promocion.");
            return;
        }
        let Some(p1) = self.productos.get(self.pm_prod1_idx) else {
            return;
        };
        let cods = if self.pm_tipo == "COMBO" {
            if let Some(p2) = self.productos.get(self.pm_prod2_idx) {
                format!("{},{}", p1.codigo_qr, p2.codigo_qr)
            } else {
                p1.codigo_qr.clone()
            }
        } else {
            p1.codigo_qr.clone()
        };
        let precio_val = self.pm_precio.trim().parse::<f64>().unwrap_or(p1.precio_venta);
        let hoy = Local::now().date_naive();
        let fin = PromocionSugerida::fin_de_mes_actual(hoy);
        self.promociones.push(PromocionSugerida {
            id_promocion: 0,
            id_cuenta: self.cuenta_activa.id_cuenta,
            tipo: self.pm_tipo.clone(),
            titulo: tit,
            descripcion: format!("Promocion {} en {} a ${:.2}", self.pm_tipo, p1.nombre, precio_val),
            productos_qr: cods,
            precio_combo: format!("{:.2}", precio_val),
            fecha_inicio: hoy.format("%Y-%m-%d").to_string(),
            fecha_fin: fin.format("%Y-%m-%d").to_string(),
            activa: true,
        });

        if self.bd_conectada {
            let _ = self
                .rt
                .block_on(bd::sincronizar_promociones_bd(self.cuenta_activa.id_cuenta, &self.promociones));
        }
        self.pm_titulo.clear();
        self.pm_precio.clear();
        self.sincronizar_web_y_json();
        self.ia_resumen_msg = "Promocion agregada y sincronizada en linea.".to_string();
    }

    pub fn recargar_historiales_bd(&mut self) {
        if !self.bd_conectada {
            return;
        }
        let (v, d, a, c, r) = self.rt.block_on(async {
            (
                bd::cargar_ventas().await.unwrap_or_default(),
                bd::cargar_devoluciones().await.unwrap_or_default(),
                bd::cargar_auditoria().await.unwrap_or_default(),
                bd::cargar_cortes().await.unwrap_or_default(),
                bd::cargar_resumen_ejecutivo().await.unwrap_or_default(),
            )
        });
        self.ventas = v;
        self.devoluciones = d;
        self.auditoria = a;
        self.cortes = c;
        self.resumen_mensual = r;
    }

    pub fn cambiar_cuenta_activa(&mut self, cta: CuentaTienda) {
        self.cuenta_activa = cta;
        if self.bd_conectada {
            let id = self.cuenta_activa.id_cuenta;
            let (p, pr) = self.rt.block_on(async {
                (
                    bd::cargar_productos_cuenta(id).await.unwrap_or_default(),
                    bd::cargar_promociones_cuenta(id).await.unwrap_or_default(),
                )
            });
            self.productos = p;
            self.promociones = pr;
        }
        self.revisar_vigencia_y_autogenerar_promos(false);
        self.sincronizar_web_y_json();
        if !self.productos.is_empty() {
            self.seleccionar_producto(0);
        }
    }

    pub fn alerta(&mut self, titulo: &str, texto: &str) {
        self.alerta_titulo = titulo.to_string();
        self.alerta_texto = texto.to_string();
    }

    pub fn info_gs1_actual(&self) -> String {
        reconocer_codigo_mx(&self.np_barras)
    }
}

pub fn abrir_archivo(ruta: &Path) {
    let mut cmd = std::process::Command::new("cmd");
    cmd.args(["/C", "start", "", &ruta.to_string_lossy()]);
    #[cfg(windows)]
    {
        use std::os::windows::process::CommandExt;
        cmd.creation_flags(0x08000000);
    }
    let _ = cmd.spawn();
}

pub fn abrir_url(url: &str) {
    let mut cmd = std::process::Command::new("cmd");
    cmd.args(["/C", "start", "", url]);
    #[cfg(windows)]
    {
        use std::os::windows::process::CommandExt;
        cmd.creation_flags(0x08000000);
    }
    let _ = cmd.spawn();
}
