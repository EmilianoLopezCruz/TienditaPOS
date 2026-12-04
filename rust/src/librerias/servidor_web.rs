use std::collections::HashMap;
use std::net::SocketAddr;
use std::path::PathBuf;
use std::sync::{Arc, RwLock};
use std::time::{SystemTime, UNIX_EPOCH};

use axum::extract::{Query, State};
use axum::http::{header, HeaderValue, StatusCode};
use axum::response::{IntoResponse, Json};
use axum::routing::{get, post};
use axum::Router;
use chrono::Local;
use serde::{Deserialize, Serialize};
use tower_http::cors::CorsLayer;
use tower_http::services::ServeDir;

use super::qr_pdf;
use crate::modelo::{bd, CuentaTienda, Producto, PromocionSugerida};

#[derive(Clone)]
pub struct EstadoCatalogoWeb {
    pub cuenta: CuentaTienda,
    pub productos: Vec<Producto>,
    pub promociones: Vec<PromocionSugerida>,
    pub cuentas: Vec<CuentaTienda>,
    pub version: u64,
    pub json_cache_ver: u64,
    pub json_cache_body: String,
    pub url_publica: String,
    pub puerto: u16,
}

impl EstadoCatalogoWeb {
    pub fn nuevo(puerto: u16) -> Self {
        Self {
            cuenta: CuentaTienda::default(),
            productos: Vec::new(),
            promociones: Vec::new(),
            cuentas: vec![CuentaTienda::default()],
            version: ahora_ms(),
            json_cache_ver: 0,
            json_cache_body: String::new(),
            url_publica: String::new(),
            puerto,
        }
    }
}

pub fn ahora_ms() -> u64 {
    SystemTime::now()
        .duration_since(UNIX_EPOCH)
        .map(|d| d.as_millis() as u64)
        .unwrap_or(1)
}

pub type SharedWeb = Arc<RwLock<EstadoCatalogoWeb>>;

pub fn resolver_dir_web() -> PathBuf {
    let candidatos = [
        PathBuf::from("web"),
        PathBuf::from("..\\web"),
        PathBuf::from("C:\\Users\\Usuario\\.gemini\\antigravity\\scratch\\TienditaPOS\\web"),
    ];
    for c in candidatos {
        if c.join("index.html").is_file() {
            return c;
        }
    }
    PathBuf::from("C:\\Users\\Usuario\\.gemini\\antigravity\\scratch\\TienditaPOS\\web")
}

pub fn resolver_dir_imagenes() -> PathBuf {
    let candidatos = [
        PathBuf::from("src\\application\\recursos\\productos"),
        PathBuf::from("..\\src\\application\\recursos\\productos"),
        PathBuf::from("C:\\Users\\Usuario\\.gemini\\antigravity\\scratch\\TienditaPOS\\src\\application\\recursos\\productos"),
    ];
    for c in candidatos {
        if c.is_dir() {
            return c;
        }
    }
    PathBuf::from("C:\\Users\\Usuario\\.gemini\\antigravity\\scratch\\TienditaPOS\\src\\application\\recursos\\productos")
}

pub fn iniciar_servidor_axum(rt: &tokio::runtime::Handle, shared: SharedWeb) -> u16 {
    let (tx, rx) = std::sync::mpsc::channel::<u16>();
    let dir_web = resolver_dir_web();
    let dir_imgs = resolver_dir_imagenes();

    rt.spawn(async move {
        let mut puerto = 8080u16;
        let mut listener = None;
        for _ in 0..5 {
            let addr: SocketAddr = ([0, 0, 0, 0], puerto).into();
            if let Ok(l) = tokio::net::TcpListener::bind(addr).await {
                listener = Some(l);
                break;
            }
            puerto += 1;
        }
        let Some(tcp) = listener else {
            let _ = tx.send(8080);
            return;
        };
        if let Ok(mut st) = shared.write() {
            st.puerto = puerto;
        }
        let _ = tx.send(puerto);

        let app = Router::new()
            .route("/api/live", get(handler_api_live))
            .route("/productos.json", get(handler_productos_json))
            .route("/api/auth/login", post(handler_login))
            .route("/api/auth/register", post(handler_register))
            .nest_service("/recursos/productos", ServeDir::new(dir_imgs))
            .fallback_service(ServeDir::new(dir_web))
            .layer(CorsLayer::permissive())
            .with_state(shared);

        println!("Servidor Web Rust activo en http://127.0.0.1:{}", puerto);
        let _ = axum::serve(tcp, app).await;
    });

    rx.recv_timeout(std::time::Duration::from_secs(3)).unwrap_or(8080)
}

#[derive(Deserialize)]
struct LiveQuery {
    codigo: Option<String>,
}

async fn handler_api_live(
    State(shared): State<SharedWeb>,
    Query(q): Query<LiveQuery>,
) -> impl IntoResponse {
    let hoy = Local::now().date_naive();
    let body = {
        let guard = shared.read().unwrap();
        if let Some(cod) = q.codigo.as_deref().map(str::trim).filter(|s| !s.is_empty()) {
            if let Some(p) = guard.productos.iter().find(|x| {
                x.codigo_qr.eq_ignore_ascii_case(cod) || x.codigo_barras.eq_ignore_ascii_case(cod)
            }) {
                let promo = guard
                    .promociones
                    .iter()
                    .find(|pr| {
                        !pr.esta_vencida(hoy)
                            && pr.codigos_lista().iter().any(|c| c.eq_ignore_ascii_case(&p.codigo_qr))
                    });
                let (ptitulo, pdet, ptipo) = match promo {
                    Some(pr) => (pr.titulo.as_str(), pr.descripcion.as_str(), pr.tipo.as_str()),
                    None => ("Sin promociones vigentes", "Precio regular", "NINGUNA"),
                };
                serde_json::json!({
                    "version": guard.version,
                    "encontrado": true,
                    "codigo": p.codigo_qr,
                    "nombre": p.nombre,
                    "precio": format!("{:.2}", p.precio_venta),
                    "stock": p.stock_actual,
                    "disponible": p.disponible(),
                    "promo": ptitulo,
                    "promoDetalle": pdet,
                    "promoTipo": ptipo
                })
            } else {
                serde_json::json!({
                    "version": guard.version,
                    "encontrado": false
                })
            }
        } else {
            serde_json::json!({
                "version": guard.version,
                "total": guard.productos.len(),
                "promos": guard.promociones.len()
            })
        }
    };

    (
        StatusCode::OK,
        [(header::CACHE_CONTROL, HeaderValue::from_static("no-cache, no-store, must-revalidate"))],
        Json(body),
    )
}

async fn handler_productos_json(State(shared): State<SharedWeb>) -> impl IntoResponse {
    let json_text = generar_o_leer_json_cacheado(&shared);
    (
        StatusCode::OK,
        [
            (header::CONTENT_TYPE, HeaderValue::from_static("application/json; charset=UTF-8")),
            (header::CACHE_CONTROL, HeaderValue::from_static("no-cache, no-store, must-revalidate")),
        ],
        json_text,
    )
}

pub fn generar_o_leer_json_cacheado(shared: &SharedWeb) -> String {
    {
        let st = shared.read().unwrap();
        if st.json_cache_ver == st.version && !st.json_cache_body.is_empty() {
            return st.json_cache_body.clone();
        }
    }

    let (ver, activa, prods, promos, cuentas) = {
        let st = shared.read().unwrap();
        (
            st.version,
            st.cuenta.clone(),
            st.productos.clone(),
            st.promociones.clone(),
            st.cuentas.clone(),
        )
    };

    let hoy = Local::now().date_naive();
    let promos_vig: Vec<&PromocionSugerida> = promos.iter().filter(|p| !p.esta_vencida(hoy)).collect();

    let mut cuentas_json = Vec::new();
    let mut tiendas_map = serde_json::Map::new();
    let lista_ctas = if cuentas.is_empty() {
        vec![activa.clone()]
    } else {
        cuentas
    };

    for cta in &lista_ctas {
        cuentas_json.push(serde_json::json!({
            "id": cta.id_cuenta,
            "nombreTienda": cta.nombre_tienda,
            "slug": cta.slug_tienda,
            "slogan": cta.slogan,
            "rol": cta.rol
        }));

        let prods_arr: Vec<serde_json::Value> = prods
            .iter()
            .map(|p| {
                let promo_opt = promos_vig.iter().find(|pr| {
                    pr.codigos_lista().iter().any(|c| c.eq_ignore_ascii_case(&p.codigo_qr))
                });
                let promo_val = promo_opt
                    .map(|pr| serde_json::Value::String(pr.tipo.clone()))
                    .unwrap_or(serde_json::Value::Null);
                let img_ruta = if p.imagen.trim().is_empty() {
                    "img/placeholder.svg".to_string()
                } else if p.imagen.contains('/') {
                    p.imagen.clone()
                } else {
                    format!("img/{}", p.imagen.trim())
                };
                serde_json::json!({
                    "codigoQr": p.codigo_qr,
                    "codigoBarras": p.codigo_barras,
                    "nombre": p.nombre,
                    "categoria": p.categoria.to_uppercase(),
                    "subcategoria": p.subcategoria,
                    "contenido": p.contenido_neto,
                    "descripcion": p.descripcion,
                    "precio": (p.precio_venta * 100.0).round() / 100.0,
                    "stock": p.stock_actual,
                    "disponible": p.disponible(),
                    "imagen": img_ruta,
                    "promo": promo_val
                })
            })
            .collect();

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

        tiendas_map.insert(
            cta.slug_tienda.clone(),
            serde_json::json!({
                "idCuenta": cta.id_cuenta,
                "nombre": cta.nombre_tienda,
                "slug": cta.slug_tienda,
                "slogan": cta.slogan,
                "direccion": "Tu tiendita de confianza",
                "color": cta.color_tema,
                "productos": prods_arr,
                "promociones": promos_arr
            }),
        );
    }

    let root = serde_json::json!({
        "version": ver,
        "cuentas": cuentas_json,
        "tiendas": tiendas_map
    });
    let out = serde_json::to_string_pretty(&root).unwrap_or_else(|_| "{}".to_string());

    if let Ok(mut st) = shared.write() {
        st.json_cache_ver = ver;
        st.json_cache_body = out.clone();
    }
    let dir_web = resolver_dir_web();
    let _ = std::fs::write(dir_web.join("productos.json"), &out);
    out
}

#[derive(Deserialize)]
struct LoginReq {
    usuario: String,
    password: String,
}

#[derive(Serialize)]
struct AuthErr {
    ok: bool,
    error: String,
}

async fn handler_login(Json(req): Json<LoginReq>) -> impl IntoResponse {
    match bd::autenticar_cuenta(&req.usuario, &req.password).await {
        Ok(Some(cta)) => (
            StatusCode::OK,
            Json(serde_json::json!({ "ok": true, "cuenta": cta })),
        )
            .into_response(),
        Ok(None) => (
            StatusCode::UNAUTHORIZED,
            Json(AuthErr {
                ok: false,
                error: "Usuario o contraseña incorrectos en SQL Server.".to_string(),
            }),
        )
            .into_response(),
        Err(e) => (
            StatusCode::INTERNAL_SERVER_ERROR,
            Json(AuthErr { ok: false, error: e }),
        )
            .into_response(),
    }
}

#[derive(Deserialize)]
#[serde(rename_all = "camelCase")]
struct RegReq {
    usuario: String,
    correo: Option<String>,
    password: String,
    nombre_tienda: String,
    slogan: Option<String>,
}

async fn handler_register(
    State(shared): State<SharedWeb>,
    Json(req): Json<RegReq>,
) -> impl IntoResponse {
    match bd::registrar_cuenta(
        &req.usuario,
        req.correo.as_deref().unwrap_or(""),
        &req.password,
        &req.nombre_tienda,
        req.slogan.as_deref().unwrap_or(""),
    )
    .await
    {
        Ok(nueva) => {
            let (base_url, prods) = {
                let mut st = shared.write().unwrap();
                st.version = ahora_ms();
                st.cuentas.push(nueva.clone());
                let base = if !st.url_publica.is_empty() {
                    st.url_publica.clone()
                } else {
                    format!("http://127.0.0.1:{}", st.puerto)
                };
                (base, st.productos.clone())
            };
            let qrs = qr_pdf::generar_lote_qr_cuenta(&nueva, &prods, &base_url);
            let _ = generar_o_leer_json_cacheado(&shared);
            (
                StatusCode::OK,
                Json(serde_json::json!({
                    "ok": true,
                    "qrsGenerados": qrs,
                    "cuenta": nueva
                })),
            )
                .into_response()
        }
        Err(e) => (
            StatusCode::BAD_REQUEST,
            Json(AuthErr { ok: false, error: e }),
        )
            .into_response(),
    }
}

pub fn obtener_mapa_ventas_fallback(productos: &[Producto]) -> HashMap<String, i32> {
    let mut m = HashMap::new();
    for p in productos {
        m.insert(p.codigo_qr.clone(), (p.stock_actual / 2).max(1));
    }
    m
}
