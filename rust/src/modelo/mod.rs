pub mod bd;

use chrono::{Datelike, Local, NaiveDate};
use serde::{Deserialize, Serialize};
use sha2::{Digest, Sha256};

#[derive(Clone, Debug, PartialEq, Serialize, Deserialize)]
pub struct Producto {
    pub id_producto: i32,
    pub codigo_barras: String,
    pub codigo_qr: String,
    pub nombre: String,
    pub contenido_neto: String,
    pub categoria: String,
    pub subcategoria: String,
    pub precio_compra: f64,
    pub precio_venta: f64,
    pub stock_actual: i32,
    pub stock_minimo: i32,
    pub estado: bool,
    pub descripcion: String,
    pub id_categoria: i32,
    pub id_subcategoria: i32,
    pub imagen: String,
}

impl Producto {
    pub fn disponible(&self) -> bool {
        self.estado && self.stock_actual > 0
    }

    pub fn precio_fmt(&self) -> String {
        format!("{:.2}", self.precio_venta)
    }
}

#[derive(Clone, Debug, PartialEq, Serialize, Deserialize)]
pub struct Categoria {
    pub id_categoria: i32,
    pub nombre: String,
    pub descripcion: String,
    pub estado: bool,
}

#[derive(Clone, Debug, PartialEq, Serialize, Deserialize)]
pub struct Subcategoria {
    pub id_subcategoria: i32,
    pub id_categoria: i32,
    pub categoria: String,
    pub nombre: String,
    pub descripcion: String,
    pub estado: bool,
}

#[derive(Clone, Debug, PartialEq)]
pub struct DetalleCarrito {
    pub id_producto: i32,
    pub codigo_barras: String,
    pub codigo_qr: String,
    pub nombre: String,
    pub cantidad: i32,
    pub precio_unitario: f64,
}

impl DetalleCarrito {
    pub fn subtotal(&self) -> f64 {
        (self.cantidad as f64) * self.precio_unitario
    }
}

#[derive(Clone, Debug, PartialEq, Serialize, Deserialize)]
pub struct CuentaTienda {
    pub id_cuenta: i32,
    pub usuario: String,
    pub correo: String,
    pub nombre_tienda: String,
    pub slug_tienda: String,
    pub slogan: String,
    pub color_tema: String,
    pub rol: String,
    pub estado: bool,
}

impl Default for CuentaTienda {
    fn default() -> Self {
        Self {
            id_cuenta: 1,
            usuario: "tiendita".to_string(),
            correo: "dueno@tiendita.mx".to_string(),
            nombre_tienda: "Tiendita de la Esquina".to_string(),
            slug_tienda: "tiendita".to_string(),
            slogan: "Verificador Oficial de Precios, Promociones y Lista Virtual".to_string(),
            color_tema: "#10b981".to_string(),
            rol: "DUENO".to_string(),
            estado: true,
        }
    }
}

#[derive(Clone, Debug, PartialEq, Serialize, Deserialize)]
pub struct PromocionSugerida {
    pub id_promocion: i32,
    pub id_cuenta: i32,
    pub tipo: String,
    pub titulo: String,
    pub descripcion: String,
    pub productos_qr: String,
    pub precio_combo: String,
    pub fecha_inicio: String,
    pub fecha_fin: String,
    pub activa: bool,
}

impl PromocionSugerida {
    pub fn fin_de_mes_actual(hoy: NaiveDate) -> NaiveDate {
        let (anio, mes) = if hoy.month() == 12 {
            (hoy.year() + 1, 1)
        } else {
            (hoy.year(), hoy.month() + 1)
        };
        NaiveDate::from_ymd_opt(anio, mes, 1)
            .and_then(|d| d.pred_opt())
            .unwrap_or(hoy)
    }

    pub fn esta_vencida(&self, hoy: NaiveDate) -> bool {
        if !self.activa {
            return true;
        }
        if let Ok(fin) = NaiveDate::parse_from_str(self.fecha_fin.trim(), "%Y-%m-%d") {
            return hoy > fin;
        }
        false
    }

    pub fn producto_principal(&self) -> String {
        self.productos_qr
            .split(',')
            .map(|s| s.trim())
            .find(|s| !s.is_empty())
            .unwrap_or("")
            .to_string()
    }

    pub fn codigos_lista(&self) -> Vec<String> {
        self.productos_qr
            .split(',')
            .map(|s| s.trim().to_string())
            .filter(|s| !s.is_empty())
            .collect()
    }
}

#[derive(Clone, Debug)]
pub struct VentaResumen {
    pub folio: i32,
    pub fecha_hora: String,
    pub subtotal: f64,
    pub iva: f64,
    pub descuento: f64,
    pub total: f64,
    pub monto_pagado: f64,
    pub cambio: f64,
    pub metodo_pago: String,
    pub estado: String,
    pub id_corte: i32,
    pub total_piezas: i32,
}

#[derive(Clone, Debug)]
pub struct VentaDetalleLinea {
    pub id_producto: i32,
    pub codigo_barras: String,
    pub producto: String,
    pub cantidad: i32,
    pub cantidad_devuelta: i32,
    pub precio_unitario: f64,
}

#[derive(Clone, Debug)]
pub struct DevolucionResumen {
    pub id_devolucion: i32,
    pub folio_venta: i32,
    pub fecha_hora: String,
    pub tipo_devolucion: String,
    pub monto_reembolsado: f64,
    pub motivo: String,
    pub producto: String,
    pub cantidad: i32,
}

#[derive(Clone, Debug)]
pub struct MovimientoAuditoria {
    pub id_movimiento: i32,
    pub fecha_hora: String,
    pub codigo_barras: String,
    pub producto: String,
    pub tipo_movimiento: String,
    pub cantidad: i32,
    pub stock_anterior: i32,
    pub stock_nuevo: i32,
    pub costo_perdida_estimada: f64,
    pub motivo: String,
}

#[derive(Clone, Debug)]
pub struct CorteCaja {
    pub id_corte: i32,
    pub fecha_apertura: String,
    pub fecha_cierre: String,
    pub saldo_inicial: f64,
    pub total_ventas_sistema: f64,
    pub dinero_real_caja: f64,
    pub diferencia: f64,
    pub estado: String,
    pub observaciones: String,
    pub total_tickets: i32,
}

#[derive(Clone, Debug)]
pub struct ResumenEjecutivoMes {
    pub periodo: String,
    pub num_tickets: i32,
    pub total_subtotal: f64,
    pub total_iva: f64,
    pub total_descuentos: f64,
    pub total_ingresos: f64,
}

#[derive(Clone, Debug)]
pub struct ParFrecuente {
    pub qr1: String,
    pub qr2: String,
    pub veces: i32,
}

pub fn sha256_hex(texto: &str) -> String {
    let mut hasher = Sha256::new();
    hasher.update(texto.as_bytes());
    hex::encode(hasher.finalize())
}

pub fn normalizar_slug(txt: &str) -> String {
    let lower = txt.trim().to_lowercase();
    let mut out = String::new();
    let mut prev_dash = false;
    for ch in lower.chars() {
        let mapped = match ch {
            'á' => 'a',
            'é' => 'e',
            'í' => 'i',
            'ó' => 'o',
            'ú' | 'ü' => 'u',
            'ñ' => 'n',
            c if c.is_ascii_alphanumeric() => c,
            _ => '-',
        };
        if mapped == '-' {
            if !prev_dash && !out.is_empty() {
                out.push('-');
                prev_dash = true;
            }
        } else {
            out.push(mapped);
            prev_dash = false;
        }
    }
    out.trim_matches('-').to_string()
}

pub fn reconocer_codigo_mx(codigo: &str) -> String {
    let c = codigo.trim();
    if c.is_empty() {
        return "Escribe o escanea un código de barras".to_string();
    }
    if c.starts_with("750") && (c.len() == 13 || c.len() == 12) {
        return format!("EAN-13 México (GS1 750) válido [{}]", c.len());
    }
    if c.len() == 13 && c.chars().all(|x| x.is_ascii_digit()) {
        return "EAN-13 Internacional válido".to_string();
    }
    if c.len() == 12 && c.chars().all(|x| x.is_ascii_digit()) {
        return "UPC-A válido (12 dígitos)".to_string();
    }
    if c.len() == 8 && c.chars().all(|x| x.is_ascii_digit()) {
        return "EAN-8 compacto válido".to_string();
    }
    format!("Código personalizado ({} caracteres)", c.len())
}

pub fn fecha_hoy_corta() -> String {
    Local::now().format("%d/%m/%Y").to_string()
}
