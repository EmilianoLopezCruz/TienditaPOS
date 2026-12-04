use std::collections::{HashMap, HashSet};

use chrono::NaiveDate;

use crate::modelo::{ParFrecuente, Producto, PromocionSugerida};

pub const MAX_PROMOS_MENSUALES: usize = 3;

#[derive(Clone, Debug)]
pub struct ResultadoAnalisisIA {
    pub nuevas_generadas: Vec<PromocionSugerida>,
    pub vigentes_conservadas: Vec<PromocionSugerida>,
    pub vencidas_detectadas: Vec<PromocionSugerida>,
    pub resumen: String,
}

pub fn analizar_con_chequeos(
    productos: &[Producto],
    promos_existentes: &[PromocionSugerida],
    id_cuenta: i32,
    hoy: NaiveDate,
    ventas_recientes: &HashMap<String, i32>,
    pares_frecuentes: &[ParFrecuente],
) -> ResultadoAnalisisIA {
    let ini_mes = hoy.format("%Y-%m-%d").to_string();
    let fin_mes = PromocionSugerida::fin_de_mes_actual(hoy)
        .format("%Y-%m-%d")
        .to_string();

    let mut vigentes = Vec::new();
    let mut vencidas = Vec::new();
    let mut codigos_cubiertos: HashSet<String> = HashSet::new();

    for p in promos_existentes {
        if p.esta_vencida(hoy) {
            vencidas.push(p.clone());
        } else {
            vigentes.push(p.clone());
            for c in p.codigos_lista() {
                codigos_cubiertos.insert(c.to_uppercase());
            }
        }
    }

    let faltantes = MAX_PROMOS_MENSUALES.saturating_sub(vigentes.len());
    if faltantes == 0 {
        let resumen = format!(
            "Chequeo mensual OK: ya tienes {} promociones vigentes hasta fin de mes; no se agregaron duplicados.",
            vigentes.len()
        );
        return ResultadoAnalisisIA {
            nuevas_generadas: Vec::new(),
            vigentes_conservadas: vigentes,
            vencidas_detectadas: vencidas,
            resumen,
        };
    }

    let mut por_qr: HashMap<String, &Producto> = HashMap::new();
    let mut ordenados: Vec<&Producto> = Vec::new();
    for p in productos {
        if p.estado && p.precio_venta > 0.0 {
            por_qr.insert(p.codigo_qr.to_uppercase(), p);
            ordenados.push(p);
        }
    }

    let ya_tiene_tipo = |lista: &[PromocionSugerida], nuevas: &[PromocionSugerida], tipo: &str| -> bool {
        lista.iter().chain(nuevas.iter()).any(|x| x.tipo.eq_ignore_ascii_case(tipo))
    };

    let mut nuevas = Vec::new();

    // 1. Combo frecuente de tickets pasados
    if nuevas.len() < faltantes && !ya_tiene_tipo(&vigentes, &nuevas, "COMBO") {
        for par in pares_frecuentes {
            let k1 = par.qr1.to_uppercase();
            let k2 = par.qr2.to_uppercase();
            if codigos_cubiertos.contains(&k1) || codigos_cubiertos.contains(&k2) {
                continue;
            }
            if let (Some(p1), Some(p2)) = (por_qr.get(&k1), por_qr.get(&k2)) {
                let suma = p1.precio_venta + p2.precio_venta;
                let combo = (suma * 0.85 * 100.0).round() / 100.0;
                nuevas.push(PromocionSugerida {
                    id_promocion: 0,
                    id_cuenta,
                    tipo: "COMBO".to_string(),
                    titulo: format!("Combo {} + {}", acortar(&p1.nombre), acortar(&p2.nombre)),
                    descripcion: format!(
                        "Comprados juntos en {} tickets recientes: lleva {} y {} por ${:.2} (antes ${:.2})",
                        par.veces, acortar(&p1.nombre), acortar(&p2.nombre), combo, suma
                    ),
                    productos_qr: format!("{},{}", p1.codigo_qr, p2.codigo_qr),
                    precio_combo: format!("{:.2}", combo),
                    fecha_inicio: ini_mes.clone(),
                    fecha_fin: fin_mes.clone(),
                    activa: true,
                });
                codigos_cubiertos.insert(k1);
                codigos_cubiertos.insert(k2);
                break;
            }
        }
    }

    // 2. Descuento para producto de alta demanda
    if nuevas.len() < faltantes && !ya_tiene_tipo(&vigentes, &nuevas, "DESCUENTO") {
        ordenados.sort_by(|a, b| {
            let va = ventas_recientes.get(&a.codigo_qr).copied().unwrap_or(0);
            let vb = ventas_recientes.get(&b.codigo_qr).copied().unwrap_or(0);
            vb.cmp(&va).then_with(|| b.stock_actual.cmp(&a.stock_actual))
        });
        for p in &ordenados {
            let k = p.codigo_qr.to_uppercase();
            if codigos_cubiertos.contains(&k) {
                continue;
            }
            let precio_desc = (p.precio_venta * 0.85 * 100.0).round() / 100.0;
            nuevas.push(PromocionSugerida {
                id_promocion: 0,
                id_cuenta,
                tipo: "DESCUENTO".to_string(),
                titulo: format!("15% Descuento en {}", acortar(&p.nombre)),
                descripcion: format!(
                    "15% de descuento directo este mes en {}: de ${:.2} a solo ${:.2}",
                    p.nombre, p.precio_venta, precio_desc
                ),
                productos_qr: p.codigo_qr.clone(),
                precio_combo: format!("{:.2}", precio_desc),
                fecha_inicio: ini_mes.clone(),
                fecha_fin: fin_mes.clone(),
                activa: true,
            });
            codigos_cubiertos.insert(k);
            break;
        }
    }

    // 3. 2x1 / Liquidacion por mayor inventario disponible
    if nuevas.len() < faltantes {
        ordenados.sort_by(|a, b| b.stock_actual.cmp(&a.stock_actual));
        for p in &ordenados {
            if nuevas.len() >= faltantes {
                break;
            }
            let k = p.codigo_qr.to_uppercase();
            if codigos_cubiertos.contains(&k) || p.stock_actual < 4 {
                continue;
            }
            let tipo = if !ya_tiene_tipo(&vigentes, &nuevas, "2X1") {
                "2X1"
            } else {
                "DESCUENTO"
            };
            let precio_promo = if tipo == "2X1" {
                p.precio_venta
            } else {
                (p.precio_venta * 0.80 * 100.0).round() / 100.0
            };
            let desc = if tipo == "2X1" {
                format!(
                    "Lleva 2 unidades de {} ({}) por ${:.2} aprovechando inventario vigente ({} pzas)",
                    p.nombre, p.contenido_neto, p.precio_venta, p.stock_actual
                )
            } else {
                format!(
                    "20% de descuento mensual en {} para rotar inventario ({} pzas): ${:.2}",
                    p.nombre, p.stock_actual, precio_promo
                )
            };
            nuevas.push(PromocionSugerida {
                id_promocion: 0,
                id_cuenta,
                tipo: tipo.to_string(),
                titulo: if tipo == "2X1" {
                    format!("2x1 en {}", acortar(&p.nombre))
                } else {
                    format!("Oferta del Mes: {}", acortar(&p.nombre))
                },
                descripcion: desc,
                productos_qr: p.codigo_qr.clone(),
                precio_combo: format!("{:.2}", precio_promo),
                fecha_inicio: ini_mes.clone(),
                fecha_fin: fin_mes.clone(),
                activa: true,
            });
            codigos_cubiertos.insert(k);
        }
    }

    let resumen = format!(
        "Chequeo mensual: {} vencidas limpiadas, {} vigentes conservadas y {} nuevas generadas (hasta {}).",
        vencidas.len(),
        vigentes.len(),
        nuevas.len(),
        fin_mes
    );
    ResultadoAnalisisIA {
        nuevas_generadas: nuevas,
        vigentes_conservadas: vigentes,
        vencidas_detectadas: vencidas,
        resumen,
    }
}

pub fn recalcular_promos_por_producto(
    prod: &Producto,
    productos: &[Producto],
    promos: &mut [PromocionSugerida],
) -> bool {
    if prod.precio_venta <= 0.0 {
        return false;
    }
    let qr_obj = prod.codigo_qr.trim();
    if qr_obj.is_empty() {
        return false;
    }
    let mut cambio = false;

    for pr in promos.iter_mut() {
        let cods = pr.codigos_lista();
        if !cods.iter().any(|c| c.eq_ignore_ascii_case(qr_obj)) {
            continue;
        }
        let tipo_u = pr.tipo.trim().to_uppercase();
        if cods.len() > 1 || tipo_u == "COMBO" {
            let mut suma = 0.0;
            for c in &cods {
                if let Some(p) = productos.iter().find(|x| x.codigo_qr.eq_ignore_ascii_case(c)) {
                    suma += p.precio_venta;
                }
            }
            if suma > 0.0 {
                let nuevo_combo = (suma * 0.85 * 100.0).round() / 100.0;
                pr.precio_combo = format!("{:.2}", nuevo_combo);
                cambio = true;
            }
        } else {
            let nuevo = if tipo_u == "2X1" {
                prod.precio_venta
            } else if tipo_u == "3X2" {
                (prod.precio_venta * 2.0 * 100.0).round() / 100.0
            } else {
                (prod.precio_venta * 0.85 * 100.0).round() / 100.0
            };
            pr.precio_combo = format!("{:.2}", nuevo);
            cambio = true;
        }
    }
    cambio
}

fn acortar(s: &str) -> String {
    let t = s.trim();
    if t.chars().count() <= 24 {
        t.to_string()
    } else {
        let cut: String = t.chars().take(21).collect();
        format!("{}...", cut)
    }
}
