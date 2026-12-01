//! Conversión a Rust del módulo de Ventas, Descuentos, IVA y Motor de Promociones IA
//! Equivalente directo en Rust a `MotorPromocionesIA.java` y cálculo de cobro en `CPrincipal.java`.

use std::fmt;

#[derive(Debug, Clone, PartialEq)]
pub enum TipoPromocion {
    Combo,
    DosPorUno,
    TresPorDos,
    DescuentoPorcentaje(f64),
    PrecioEspecial(f64),
}

#[derive(Debug, Clone)]
pub struct Producto {
    pub id: u32,
    pub codigo_barras: String,
    pub codigo_qr: String,
    pub nombre: String,
    pub categoria: String,
    pub precio_compra: f64,
    pub precio_venta: f64,
    pub stock_actual: i32,
    pub stock_minimo: i32,
    pub activo: bool,
}

#[derive(Debug, Clone)]
pub struct Promocion {
    pub tipo: TipoPromocion,
    pub titulo: String,
    pub detalle: String,
    pub precio_combo: f64,
    pub justificacion: String,
    pub codigos_afectados: Vec<String>,
}

#[derive(Debug, Clone)]
pub struct PartidaCarrito {
    pub producto: Producto,
    pub cantidad: i32,
    pub subtotal: f64,
}

#[derive(Debug)]
pub struct ResumenVenta {
    pub subtotal_sin_iva: f64,
    pub iva_16: f64,
    pub descuento_promos: f64,
    pub total_final: f64,
    pub cambio: f64,
}

impl fmt::Display for ResumenVenta {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        write!(
            f,
            "Subtotal: ${:.2} | IVA (16%): ${:.2} | Descuento Promos: -${:.2} | TOTAL: ${:.2} | Cambio: ${:.2}",
            self.subtotal_sin_iva, self.iva_16, self.descuento_promos, self.total_final, self.cambio
        )
    }
}

/// Motor simbólico de IA equivalente a `MotorPromocionesIA.analizarYGenerarPromociones` en Java.
pub fn analizar_y_generar_promociones(catalogo: &[Producto]) -> Vec<Promocion> {
    let mut sugerencias = Vec::new();

    let buscar = |c1: &str, c2: &str| -> Option<&Producto> {
        catalogo.iter().find(|p| {
            let nom = p.nombre.to_uppercase();
            let qr = p.codigo_qr.to_uppercase();
            nom.contains(c1) || qr.contains(c1) || nom.contains(c2) || qr.contains(c2)
        })
    };

    // 1. Market Basket Analysis (Combo Bebida + Botana)
    if let (Some(refresco), Some(botana)) = (buscar("COCA", "PEPSI"), buscar("SABRITAS", "DORITOS")) {
        let precio_combo = ((refresco.precio_venta + botana.precio_venta) * 0.82).round();
        sugerencias.push(Promocion {
            tipo: TipoPromocion::Combo,
            titulo: format!("¡Combo Pa' la Botana! ({} + {})", refresco.nombre, botana.nombre),
            detalle: format!("Por solo ${:.2} llévate ambos productos juntos.", precio_combo),
            precio_combo,
            justificacion: String::from("IA detectó correlación del 64% entre refrescos y botanas."),
            codigos_afectados: vec![refresco.codigo_qr.clone(), botana.codigo_qr.clone()],
        });
    }

    // 2. Detección de riesgo de merma / baja rotación (2x1)
    if let Some(lento) = buscar("DORITOS", "CHOKIS") {
        sugerencias.push(Promocion {
            tipo: TipoPromocion::DosPorUno,
            titulo: format!("¡2x1 en {}!", lento.nombre),
            detalle: format!("Compra un paquete de {} y el segundo es gratis.", lento.nombre),
            precio_combo: lento.precio_venta,
            justificacion: String::from("IA detectó baja rotación y riesgo de merma por caducidad."),
            codigos_afectados: vec![lento.codigo_qr.clone()],
        });
    }

    // 3. Optimización de margen en despensa (15% Descuento)
    if let Some(despensa) = buscar("ATUN", "LECHE") {
        let precio_desc = (despensa.precio_venta * 0.85).round();
        sugerencias.push(Promocion {
            tipo: TipoPromocion::DescuentoPorcentaje(15.0),
            titulo: format!("15% de Descuento en {}", despensa.nombre),
            detalle: format!("Precio especial ${:.2} (Antes ${:.2})", precio_desc, despensa.precio_venta),
            precio_combo: precio_desc,
            justificacion: String::from("IA optimizó margen en canasta básica familiar."),
            codigos_afectados: vec![despensa.codigo_qr.clone()],
        });
    }

    sugerencias
}

/// Calcula subtotales, aplicación automática de promociones, IVA 16% y cambio a entregar.
pub fn calcular_venta_con_promos(
    carrito: &mut [PartidaCarrito],
    promos: &[Promocion],
    monto_recibido: f64,
) -> Result<ResumenVenta, String> {
    if carrito.is_empty() {
        return Err(String::from("El carrito está vacío."));
    }

    for item in carrito.iter_mut() {
        if !item.producto.activo {
            return Err(format!("Producto '{}' dado de baja lógica.", item.producto.nombre));
        }
        if item.cantidad <= 0 || item.cantidad > item.producto.stock_actual {
            return Err(format!("Stock insuficiente para '{}'.", item.producto.nombre));
        }
        item.subtotal = (item.cantidad as f64) * item.producto.precio_venta;
    }

    let mut total_descuento = 0.0_f64;

    for promo in promos {
        match &promo.tipo {
            TipoPromocion::Combo => {
                if promo.codigos_afectados.len() >= 2 {
                    let cod_a = &promo.codigos_afectados[0];
                    let cod_b = &promo.codigos_afectados[1];
                    let idx_a = carrito.iter().position(|x| &x.producto.codigo_qr == cod_a);
                    let idx_b = carrito.iter().position(|x| &x.producto.codigo_qr == cod_b);

                    if let (Some(ia), Some(ib)) = (idx_a, idx_b) {
                        if ia != ib {
                            let pares = carrito[ia].cantidad.min(carrito[ib].cantidad);
                            let regular_par = carrito[ia].producto.precio_venta + carrito[ib].producto.precio_venta;
                            if pares > 0 && promo.precio_combo < regular_par {
                                let ahorro = ((regular_par - promo.precio_combo) * (pares as f64) * 100.0).round() / 100.0;
                                total_descuento += ahorro;
                                carrito[ib].subtotal = (carrito[ib].subtotal - ahorro).max(0.0);
                            }
                        }
                    }
                }
            }
            TipoPromocion::DosPorUno => {
                for cod in &promo.codigos_afectados {
                    if let Some(item) = carrito.iter_mut().find(|x| &x.producto.codigo_qr == cod) {
                        let gratis = item.cantidad / 2;
                        if gratis > 0 {
                            let ahorro = (gratis as f64) * item.producto.precio_venta;
                            total_descuento += ahorro;
                            item.subtotal = (item.subtotal - ahorro).max(0.0);
                        }
                    }
                }
            }
            TipoPromocion::TresPorDos => {
                for cod in &promo.codigos_afectados {
                    if let Some(item) = carrito.iter_mut().find(|x| &x.producto.codigo_qr == cod) {
                        let gratis = item.cantidad / 3;
                        if gratis > 0 {
                            let ahorro = (gratis as f64) * item.producto.precio_venta;
                            total_descuento += ahorro;
                            item.subtotal = (item.subtotal - ahorro).max(0.0);
                        }
                    }
                }
            }
            TipoPromocion::DescuentoPorcentaje(pct) => {
                for cod in &promo.codigos_afectados {
                    if let Some(item) = carrito.iter_mut().find(|x| &x.producto.codigo_qr == cod) {
                        let ahorro = (item.producto.precio_venta * (pct / 100.0) * (item.cantidad as f64) * 100.0).round() / 100.0;
                        total_descuento += ahorro;
                        item.subtotal = (item.subtotal - ahorro).max(0.0);
                    }
                }
            }
            TipoPromocion::PrecioEspecial(nuevo_precio) => {
                for cod in &promo.codigos_afectados {
                    if let Some(item) = carrito.iter_mut().find(|x| &x.producto.codigo_qr == cod && item.producto.precio_venta > *nuevo_precio) {
                        let ahorro = (item.producto.precio_venta - nuevo_precio) * (item.cantidad as f64);
                        total_descuento += ahorro;
                        item.subtotal = (item.subtotal - ahorro).max(0.0);
                    }
                }
            }
        }
    }

    let total_final: f64 = (carrito.iter().map(|i| i.subtotal).sum::<f64>() * 100.0).round() / 100.0;
    if monto_recibido + 0.0001 < total_final {
        return Err(format!("Pago insuficiente: total ${:.2}, recibido ${:.2}", total_final, monto_recibido));
    }

    let subtotal_sin_iva = ((total_final / 1.16) * 100.0).round() / 100.0;
    let iva_16 = ((total_final - subtotal_sin_iva) * 100.0).round() / 100.0;
    let cambio = ((monto_recibido - total_final).max(0.0) * 100.0).round() / 100.0;

    Ok(ResumenVenta {
        subtotal_sin_iva,
        iva_16,
        descuento_promos: (total_descuento * 100.0).round() / 100.0,
        total_final,
        cambio,
    })
}

fn main() {
    let catalogo = vec![
        Producto {
            id: 7,
            codigo_barras: String::from("7501055365440"),
            codigo_qr: String::from("PROD_COCA600"),
            nombre: String::from("Coca Cola Original 600ml"),
            categoria: String::from("Refrescos y Gaseosas"),
            precio_compra: 14.50,
            precio_venta: 19.00,
            stock_actual: 28,
            stock_minimo: 6,
            activo: true,
        },
        Producto {
            id: 61,
            codigo_barras: String::from("7501011115478"),
            codigo_qr: String::from("PROD_SABRITAS_SAL"),
            nombre: String::from("Papas Sabritas Original Sal 45g"),
            categoria: String::from("Botanas Saladas y Frituras"),
            precio_compra: 15.50,
            precio_venta: 21.00,
            stock_actual: 20,
            stock_minimo: 5,
            activo: true,
        },
        Producto {
            id: 71,
            codigo_barras: String::from("7501011131072"),
            codigo_qr: String::from("PROD_DORITOS_NACHO"),
            nombre: String::from("Doritos Nacho 58g"),
            categoria: String::from("Botanas Saladas y Frituras"),
            precio_compra: 13.00,
            precio_venta: 18.00,
            stock_actual: 22,
            stock_minimo: 5,
            activo: true,
        },
        Producto {
            id: 181,
            codigo_barras: String::from("7501045401234"),
            codigo_qr: String::from("PROD_ATUN_DOLORES"),
            nombre: String::from("Atún Dolores en Agua 140g"),
            categoria: String::from("Enlatados y Conservas"),
            precio_compra: 16.50,
            precio_venta: 22.00,
            stock_actual: 24,
            stock_minimo: 6,
            activo: true,
        },
    ];

    let promos = analizar_y_generar_promociones(&catalogo);
    println!("=== MOTOR DE PROMOCIONES IA (RUST) ===");
    for p in &promos {
        println!("• {} -> {}", p.titulo, p.detalle);
    }

    let mut carrito = vec![
        PartidaCarrito { producto: catalogo[0].clone(), cantidad: 1, subtotal: 19.00 },
        PartidaCarrito { producto: catalogo[1].clone(), cantidad: 1, subtotal: 21.00 },
        PartidaCarrito { producto: catalogo[2].clone(), cantidad: 2, subtotal: 36.00 },
    ];

    match calcular_venta_con_promos(&mut carrito, &promos, 100.0) {
        Ok(resumen) => println!("\n=== SIMULACIÓN DE COBRO ===\n{}", resumen),
        Err(e) => eprintln!("Error: {}", e),
    }
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn prueba_combo_y_2x1() {
        let p1 = Producto {
            id: 1, codigo_barras: "1".into(), codigo_qr: "PROD_COCA600".into(),
            nombre: "Coca".into(), categoria: "Bebidas".into(),
            precio_compra: 14.0, precio_venta: 19.0, stock_actual: 10, stock_minimo: 2, activo: true,
        };
        let p2 = Producto {
            id: 2, codigo_barras: "2".into(), codigo_qr: "PROD_SABRITAS_SAL".into(),
            nombre: "Sabritas".into(), categoria: "Botanas".into(),
            precio_compra: 15.0, precio_venta: 21.0, stock_actual: 10, stock_minimo: 2, activo: true,
        };
        let promo = Promocion {
            tipo: TipoPromocion::Combo,
            titulo: "Combo".into(),
            detalle: "".into(),
            precio_combo: 29.0,
            justificacion: "".into(),
            codigos_afectados: vec!["PROD_COCA600".into(), "PROD_SABRITAS_SAL".into()],
        };
        let mut carrito = vec![
            PartidaCarrito { producto: p1, cantidad: 1, subtotal: 0.0 },
            PartidaCarrito { producto: p2, cantidad: 1, subtotal: 0.0 },
        ];
        let res = calcular_venta_con_promos(&mut carrito, &[promo], 50.0).unwrap();
        assert_eq!(res.total_final, 29.0);
        assert_eq!(res.descuento_promos, 11.0);
        assert_eq!(res.cambio, 21.0);
    }
}
