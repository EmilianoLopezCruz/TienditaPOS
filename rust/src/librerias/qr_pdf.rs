use std::collections::HashMap;
use std::fs::File;
use std::io::BufWriter;
use std::path::{Path, PathBuf};

use chrono::Local;
use image::{DynamicImage, Luma, Rgba, RgbaImage};
use printpdf::path::{PaintMode, WindingOrder};
use printpdf::{BuiltinFont, Color, Line, Mm, PdfDocument, PdfLayerReference, Point, Polygon, Rgb};
use qrcode::{Color as QrColor, QrCode};

use crate::modelo::{
    CorteCaja, CuentaTienda, DetalleCarrito, DevolucionResumen, MovimientoAuditoria, Producto,
    PromocionSugerida, ResumenEjecutivoMes, VentaResumen,
};

pub fn ruta_escritorio(sub: &str) -> PathBuf {
    let base = std::env::var("USERPROFILE")
        .map(PathBuf::from)
        .unwrap_or_else(|_| PathBuf::from("."));
    let desktop = base.join("Desktop");
    let root = if desktop.is_dir() { desktop } else { base };
    let dir = root.join(sub);
    let _ = std::fs::create_dir_all(&dir);
    dir
}

pub fn generar_qr_rgba(contenido: &str, escala: u32) -> (Vec<u8>, usize, usize) {
    let code = QrCode::new(contenido.as_bytes()).unwrap_or_else(|_| QrCode::new(b"tiendita").unwrap());
    let width = code.width();
    let pad = 2usize;
    let total_mods = width + pad * 2;
    let px = (total_mods * escala as usize).max(64);
    let img: RgbaImage = image::ImageBuffer::from_fn(px as u32, px as u32, |x, y| {
        let mx = (x as usize) / (escala as usize);
        let my = (y as usize) / (escala as usize);
        if mx < pad || my < pad || mx >= width + pad || my >= width + pad {
            Rgba([255, 255, 255, 255])
        } else if code[(mx - pad, my - pad)] == QrColor::Dark {
            Rgba([15, 23, 42, 255])
        } else {
            Rgba([255, 255, 255, 255])
        }
    });
    (img.into_raw(), px, px)
}

pub fn guardar_qr_png(contenido: &str, destino: &Path) -> Result<(), String> {
    if let Some(parent) = destino.parent() {
        std::fs::create_dir_all(parent).map_err(|e| e.to_string())?;
    }
    let code = QrCode::new(contenido.as_bytes()).map_err(|e| e.to_string())?;
    let img = code.render::<Luma<u8>>().min_dimensions(260, 260).build();
    DynamicImage::ImageLuma8(img)
        .save(destino)
        .map_err(|e| e.to_string())
}

pub fn generar_lote_qr_cuenta(
    cuenta: &CuentaTienda,
    productos: &[Producto],
    url_base: &str,
) -> usize {
    let dir = ruta_escritorio(&format!("QR_Sistema_de_Tienda\\{}", cuenta.slug_tienda));
    let base = url_base.trim_end_matches('/');
    let mut count = 0usize;
    for p in productos {
        if p.codigo_qr.trim().is_empty() {
            continue;
        }
        let url = format!(
            "{}/?tienda={}&codigo={}",
            base,
            urlencoding::encode(&cuenta.slug_tienda),
            urlencoding::encode(p.codigo_qr.trim())
        );
        let limpio: String = p
            .codigo_qr
            .chars()
            .map(|c| if c.is_ascii_alphanumeric() || c == '_' || c == '-' { c } else { '_' })
            .collect();
        if guardar_qr_png(&url, &dir.join(format!("{}.png", limpio))).is_ok() {
            count += 1;
        }
    }
    count
}

fn limpiar_latin(s: &str) -> String {
    s.chars()
        .map(|c| match c {
            '—' | '–' => '-',
            '·' => '-',
            '“' | '”' => '"',
            '‘' | '’' => '\'',
            '¡' => '!',
            '¿' => '?',
            c if (c as u32) <= 255 => c,
            _ => ' ',
        })
        .collect()
}

fn dibujar_qr_vector(layer: &PdfLayerReference, contenido: &str, x_mm: f32, y_mm: f32, size_mm: f32) {
    let Ok(code) = QrCode::new(contenido.as_bytes()) else {
        return;
    };
    let n = code.width();
    if n == 0 {
        return;
    }
    let mod_mm = size_mm / (n as f32);
    layer.set_fill_color(Color::Rgb(Rgb::new(0.05, 0.09, 0.16, None)));
    for row in 0..n {
        for col in 0..n {
            if code[(col, row)] == QrColor::Dark {
                let x0 = x_mm + (col as f32) * mod_mm;
                let y0 = y_mm + ((n - 1 - row) as f32) * mod_mm;
                let x1 = x0 + mod_mm;
                let y1 = y0 + mod_mm;
                let rect = Polygon {
                    rings: vec![vec![
                        (Point::new(Mm(x0), Mm(y0)), false),
                        (Point::new(Mm(x1), Mm(y0)), false),
                        (Point::new(Mm(x1), Mm(y1)), false),
                        (Point::new(Mm(x0), Mm(y1)), false),
                    ]],
                    mode: PaintMode::Fill,
                    winding_order: WindingOrder::NonZero,
                };
                layer.add_polygon(rect);
            }
        }
    }
}

fn dibujar_linea(layer: &PdfLayerReference, x0: f32, y0: f32, x1: f32, y1: f32) {
    layer.set_outline_color(Color::Rgb(Rgb::new(0.8, 0.85, 0.9, None)));
    layer.set_outline_thickness(0.8);
    let line = Line {
        points: vec![
            (Point::new(Mm(x0), Mm(y0)), false),
            (Point::new(Mm(x1), Mm(y1)), false),
        ],
        is_closed: false,
    };
    layer.add_line(line);
}

pub fn generar_etiqueta_producto_pdf(
    tienda: &CuentaTienda,
    prod: &Producto,
    url_qr: &str,
) -> Result<PathBuf, String> {
    let dir = ruta_escritorio("Etiquetas_TienditaPOS");
    let path = dir.join(format!("Etiqueta_{}.pdf", prod.codigo_qr));
    let (doc, p1, l1) = PdfDocument::new("Etiqueta Anaquel QR", Mm(90.0), Mm(60.0), "L1");
    let font = doc.add_builtin_font(BuiltinFont::Helvetica).map_err(|e| e.to_string())?;
    let font_b = doc.add_builtin_font(BuiltinFont::HelveticaBold).map_err(|e| e.to_string())?;
    let layer = doc.get_page(p1).get_layer(l1);

    layer.set_fill_color(Color::Rgb(Rgb::new(0.06, 0.09, 0.16, None)));
    layer.use_text(limpiar_latin(&tienda.nombre_tienda), 8.0, Mm(5.0), Mm(53.0), &font);
    layer.use_text(limpiar_latin(&acortar_texto(&prod.nombre, 26)), 10.0, Mm(5.0), Mm(45.0), &font_b);
    layer.use_text(limpiar_latin(&prod.contenido_neto), 8.0, Mm(5.0), Mm(39.0), &font);
    layer.use_text(format!("${:.2}", prod.precio_venta), 22.0, Mm(5.0), Mm(23.0), &font_b);
    layer.use_text(format!("COD: {}", prod.codigo_qr), 7.0, Mm(5.0), Mm(11.0), &font);
    layer.use_text("Escanea QR para ver precio en linea", 6.5, Mm(5.0), Mm(5.0), &font);
    dibujar_qr_vector(&layer, url_qr, 56.0, 12.0, 29.0);

    doc.save(&mut BufWriter::new(File::create(&path).map_err(|e| e.to_string())?))
        .map_err(|e| e.to_string())?;
    Ok(path)
}

pub fn generar_planilla_etiquetas_pdf(
    tienda: &CuentaTienda,
    productos: &[Producto],
    url_base: &str,
) -> Result<PathBuf, String> {
    let dir = ruta_escritorio("Etiquetas_TienditaPOS");
    let path = dir.join(format!("Planilla_Etiquetas_{}.pdf", tienda.slug_tienda));
    let (doc, mut page_id, mut layer_id) = PdfDocument::new("Planilla QR", Mm(215.9), Mm(279.4), "L1");
    let font = doc.add_builtin_font(BuiltinFont::Helvetica).map_err(|e| e.to_string())?;
    let font_b = doc.add_builtin_font(BuiltinFont::HelveticaBold).map_err(|e| e.to_string())?;

    let cols = 3usize;
    let rows = 5usize;
    let per_page = cols * rows;
    let card_w = 63.0f32;
    let card_h = 48.0f32;
    let base = url_base.trim_end_matches('/');

    for (idx, p) in productos.iter().enumerate() {
        if idx > 0 && idx % per_page == 0 {
            let (np, nl) = doc.add_page(Mm(215.9), Mm(279.4), "L1");
            page_id = np;
            layer_id = nl;
        }
        let local_idx = idx % per_page;
        let col = local_idx % cols;
        let row = local_idx / cols;
        let x = 10.0 + (col as f32) * (card_w + 3.0);
        let y = 225.0 - (row as f32) * (card_h + 4.0);
        let layer = doc.get_page(page_id).get_layer(layer_id);

        layer.set_fill_color(Color::Rgb(Rgb::new(0.06, 0.09, 0.16, None)));
        layer.use_text(limpiar_latin(&acortar_texto(&p.nombre, 20)), 8.0, Mm(x + 2.0), Mm(y + 40.0), &font_b);
        layer.use_text(format!("${:.2}", p.precio_venta), 13.0, Mm(x + 2.0), Mm(y + 28.0), &font_b);
        layer.use_text(limpiar_latin(&p.contenido_neto), 7.0, Mm(x + 2.0), Mm(y + 20.0), &font);
        layer.use_text(acortar_texto(&p.codigo_qr, 16), 6.5, Mm(x + 2.0), Mm(y + 8.0), &font);

        let url = format!(
            "{}/?tienda={}&codigo={}",
            base,
            urlencoding::encode(&tienda.slug_tienda),
            urlencoding::encode(&p.codigo_qr)
        );
        dibujar_qr_vector(&layer, &url, x + 36.0, y + 6.0, 24.0);
        dibujar_linea(&layer, x, y + 2.0, x + card_w, y + 2.0);
    }

    doc.save(&mut BufWriter::new(File::create(&path).map_err(|e| e.to_string())?))
        .map_err(|e| e.to_string())?;
    Ok(path)
}

pub fn generar_ticket_venta_pdf(
    tienda: &CuentaTienda,
    folio: i32,
    items: &[DetalleCarrito],
    subtotal: f64,
    iva: f64,
    descuento: f64,
    total: f64,
    pagado: f64,
    cambio: f64,
    metodo: &str,
    url_tienda: &str,
) -> Result<PathBuf, String> {
    let dir = ruta_escritorio("Tickets_TienditaPOS");
    let path = dir.join(format!("Ticket_Venta_{}.pdf", folio));
    let alto = (130.0 + (items.len() as f32) * 7.5).max(150.0);
    let (doc, p1, l1) = PdfDocument::new("Ticket de Venta", Mm(80.0), Mm(alto), "L1");
    let font = doc.add_builtin_font(BuiltinFont::Helvetica).map_err(|e| e.to_string())?;
    let font_b = doc.add_builtin_font(BuiltinFont::HelveticaBold).map_err(|e| e.to_string())?;
    let layer = doc.get_page(p1).get_layer(l1);

    let mut y = alto - 10.0;
    layer.use_text(limpiar_latin(&tienda.nombre_tienda), 11.0, Mm(5.0), Mm(y), &font_b);
    y -= 5.0;
    layer.use_text(format!("Ticket #{} - {}", folio, Local::now().format("%d/%m/%Y %H:%M")), 7.5, Mm(5.0), Mm(y), &font);
    y -= 4.0;
    dibujar_linea(&layer, 4.0, y, 76.0, y);
    y -= 5.0;

    for it in items {
        layer.use_text(
            format!("{}x {}  ${:.2}", it.cantidad, limpiar_latin(&acortar_texto(&it.nombre, 22)), it.subtotal()),
            7.5,
            Mm(5.0),
            Mm(y),
            &font,
        );
        y -= 5.5;
    }

    dibujar_linea(&layer, 4.0, y, 76.0, y);
    y -= 5.0;
    layer.use_text(format!("Subtotal: ${:.2} | IVA: ${:.2}", subtotal, iva), 7.5, Mm(5.0), Mm(y), &font);
    y -= 4.5;
    if descuento > 0.0 {
        layer.use_text(format!("Descuento: -${:.2}", descuento), 7.5, Mm(5.0), Mm(y), &font);
        y -= 4.5;
    }
    layer.use_text(format!("TOTAL ({}): ${:.2}", metodo, total), 10.0, Mm(5.0), Mm(y), &font_b);
    y -= 5.0;
    layer.use_text(format!("Recibido: ${:.2} | Cambio: ${:.2}", pagado, cambio), 8.0, Mm(5.0), Mm(y), &font);
    y -= 32.0;
    dibujar_qr_vector(&layer, url_tienda, 26.0, y.max(8.0), 26.0);
    layer.use_text("Escanea para catalogo y precios en linea", 6.5, Mm(14.0), Mm((y - 4.0).max(3.0)), &font);

    doc.save(&mut BufWriter::new(File::create(&path).map_err(|e| e.to_string())?))
        .map_err(|e| e.to_string())?;
    Ok(path)
}

pub fn generar_reporte_tabla_pdf(
    archivo_nombre: &str,
    titulo: &str,
    subtitulo: &str,
    headers: &[(&str, f32)],
    filas: &[Vec<String>],
) -> Result<PathBuf, String> {
    let dir = ruta_escritorio("Reportes_TienditaPOS");
    let path = dir.join(archivo_nombre);
    let (doc, mut page_id, mut layer_id) = PdfDocument::new(titulo, Mm(279.4), Mm(215.9), "L1");
    let font = doc.add_builtin_font(BuiltinFont::Helvetica).map_err(|e| e.to_string())?;
    let font_b = doc.add_builtin_font(BuiltinFont::HelveticaBold).map_err(|e| e.to_string())?;

    let escribir_encabezado = |layer: &PdfLayerReference| {
        layer.set_fill_color(Color::Rgb(Rgb::new(0.06, 0.09, 0.16, None)));
        layer.use_text(limpiar_latin(titulo), 15.0, Mm(14.0), Mm(200.0), &font_b);
        layer.use_text(
            format!("{} | Generado: {}", limpiar_latin(subtitulo), Local::now().format("%d/%m/%Y %H:%M")),
            9.0,
            Mm(14.0),
            Mm(193.0),
            &font,
        );
        let mut x = 14.0f32;
        for (h, w) in headers {
            layer.use_text(limpiar_latin(h), 8.5, Mm(x), Mm(183.0), &font_b);
            x += *w;
        }
        dibujar_linea(layer, 14.0, 180.0, 265.0, 180.0);
    };

    {
        let layer = doc.get_page(page_id).get_layer(layer_id);
        escribir_encabezado(&layer);
    }

    let mut y = 174.0f32;
    for fila in filas {
        if y < 16.0 {
            let (np, nl) = doc.add_page(Mm(279.4), Mm(215.9), "L1");
            page_id = np;
            layer_id = nl;
            let layer = doc.get_page(page_id).get_layer(layer_id);
            escribir_encabezado(&layer);
            y = 174.0;
        }
        let layer = doc.get_page(page_id).get_layer(layer_id);
        let mut x = 14.0f32;
        for (idx, (_, w)) in headers.iter().enumerate() {
            let val = fila.get(idx).map(|s| s.as_str()).unwrap_or("");
            let max_chars = ((*w / 2.1) as usize).max(6);
            layer.use_text(limpiar_latin(&acortar_texto(val, max_chars)), 7.8, Mm(x), Mm(y), &font);
            x += *w;
        }
        y -= 6.0;
    }

    doc.save(&mut BufWriter::new(File::create(&path).map_err(|e| e.to_string())?))
        .map_err(|e| e.to_string())?;
    Ok(path)
}

#[allow(clippy::too_many_arguments)]
pub fn exportar_reporte_por_clave(
    clave: &str,
    productos: &[Producto],
    ventas: &[VentaResumen],
    devoluciones: &[DevolucionResumen],
    auditoria: &[MovimientoAuditoria],
    cortes: &[CorteCaja],
    resumen: &[ResumenEjecutivoMes],
    promos: &[PromocionSugerida],
) -> Result<PathBuf, String> {
    match clave {
        "inv_general" => {
            let filas: Vec<Vec<String>> = productos
                .iter()
                .map(|p| {
                    vec![
                        p.codigo_barras.clone(),
                        p.nombre.clone(),
                        p.categoria.clone(),
                        format!("${:.2}", p.precio_compra),
                        format!("${:.2}", p.precio_venta),
                        p.stock_actual.to_string(),
                    ]
                })
                .collect();
            generar_reporte_tabla_pdf(
                "01_Inventario_General.pdf",
                "Reporte 1: Inventario General",
                &format!("{} productos registrados", productos.len()),
                &[("Cod. Barras", 35.0), ("Producto", 82.0), ("Categoria", 48.0), ("Compra", 28.0), ("Venta", 28.0), ("Stock", 22.0)],
                &filas,
            )
        }
        "inv_bajo_stock" => {
            let filas: Vec<Vec<String>> = productos
                .iter()
                .filter(|p| p.stock_actual <= p.stock_minimo)
                .map(|p| {
                    vec![
                        p.codigo_qr.clone(),
                        p.nombre.clone(),
                        p.categoria.clone(),
                        p.stock_actual.to_string(),
                        p.stock_minimo.to_string(),
                        format!("${:.2}", p.precio_venta),
                    ]
                })
                .collect();
            generar_reporte_tabla_pdf(
                "02_Inventario_Bajo_Stock.pdf",
                "Reporte 2: Alertas de Bajo Stock",
                "Productos iguales o debajo del stock minimo",
                &[("QR", 38.0), ("Producto", 86.0), ("Categoria", 48.0), ("Actual", 22.0), ("Minimo", 22.0), ("Precio", 26.0)],
                &filas,
            )
        }
        "inv_por_categoria" => {
            let mut map: HashMap<String, (usize, i32, f64)> = HashMap::new();
            for p in productos {
                let e = map.entry(p.categoria.clone()).or_insert((0, 0, 0.0));
                e.0 += 1;
                e.1 += p.stock_actual;
                e.2 += (p.stock_actual as f64) * p.precio_venta;
            }
            let filas: Vec<Vec<String>> = map
                .into_iter()
                .map(|(cat, (n, stk, val))| {
                    vec![cat, n.to_string(), stk.to_string(), format!("${:.2}", val)]
                })
                .collect();
            generar_reporte_tabla_pdf(
                "03_Inventario_Por_Categoria.pdf",
                "Reporte 3: Inventario por Categoria",
                "Resumen valorizado por categoria",
                &[("Categoria", 95.0), ("Productos", 40.0), ("Piezas Stock", 45.0), ("Valor Venta", 60.0)],
                &filas,
            )
        }
        "inv_por_subcategoria" => {
            let mut map: HashMap<String, (usize, i32)> = HashMap::new();
            for p in productos {
                let key = format!("{} / {}", p.categoria, p.subcategoria);
                let e = map.entry(key).or_insert((0, 0));
                e.0 += 1;
                e.1 += p.stock_actual;
            }
            let filas: Vec<Vec<String>> = map
                .into_iter()
                .map(|(k, (n, stk))| vec![k, n.to_string(), stk.to_string()])
                .collect();
            generar_reporte_tabla_pdf(
                "04_Inventario_Por_Subcategoria.pdf",
                "Reporte 4: Inventario por Subcategoria",
                "Desglose de articulos por subcategoria",
                &[("Categoria / Subcategoria", 145.0), ("Productos", 45.0), ("Unidades", 45.0)],
                &filas,
            )
        }
        "ventas_diarias" => {
            let filas: Vec<Vec<String>> = ventas
                .iter()
                .map(|v| {
                    vec![
                        format!("#{}", v.folio),
                        v.fecha_hora.clone(),
                        v.metodo_pago.clone(),
                        v.total_piezas.to_string(),
                        format!("${:.2}", v.iva),
                        format!("${:.2}", v.total),
                        v.estado.clone(),
                    ]
                })
                .collect();
            generar_reporte_tabla_pdf(
                "05_Ventas_Diarias.pdf",
                "Reporte 5: Ventas Diarias y Tickets",
                "Historial completo de tickets",
                &[("Folio", 22.0), ("Fecha", 45.0), ("Pago", 34.0), ("Pzas", 20.0), ("IVA", 28.0), ("Total", 34.0), ("Estado", 45.0)],
                &filas,
            )
        }
        "ventas_periodo" => {
            let filas: Vec<Vec<String>> = resumen
                .iter()
                .map(|r| {
                    vec![
                        r.periodo.clone(),
                        r.num_tickets.to_string(),
                        format!("${:.2}", r.total_subtotal),
                        format!("${:.2}", r.total_iva),
                        format!("${:.2}", r.total_ingresos),
                    ]
                })
                .collect();
            generar_reporte_tabla_pdf(
                "06_Ventas_Por_Periodo.pdf",
                "Reporte 6: Ventas por Periodo",
                "Consolidado mensual de ventas",
                &[("Periodo", 65.0), ("Tickets", 35.0), ("Subtotal", 45.0), ("IVA", 45.0), ("Total", 50.0)],
                &filas,
            )
        }
        "ventas_mas_vendidos" => {
            let mut prods = productos.to_vec();
            prods.sort_by(|a, b| b.precio_venta.partial_cmp(&a.precio_venta).unwrap_or(std::cmp::Ordering::Equal));
            let filas: Vec<Vec<String>> = prods
                .iter()
                .take(40)
                .map(|p| vec![p.codigo_qr.clone(), p.nombre.clone(), p.categoria.clone(), format!("${:.2}", p.precio_venta), p.stock_actual.to_string()])
                .collect();
            generar_reporte_tabla_pdf(
                "07_Productos_Destacados.pdf",
                "Reporte 7: Catalogo Destacado y Precios",
                "Top 40 articulos activos",
                &[("QR", 42.0), ("Producto", 95.0), ("Categoria", 52.0), ("Precio", 32.0), ("Stock", 24.0)],
                &filas,
            )
        }
        "ventas_por_categoria" => {
            let filas: Vec<Vec<String>> = promos
                .iter()
                .map(|pr| vec![pr.tipo.clone(), pr.titulo.clone(), pr.productos_qr.clone(), format!("${}", pr.precio_combo), pr.fecha_fin.clone()])
                .collect();
            generar_reporte_tabla_pdf(
                "08_Promociones_y_Categorias.pdf",
                "Reporte 8: Promociones Vigentes y Combos IA",
                "Estrategias comerciales activas del mes",
                &[("Tipo", 30.0), ("Titulo", 75.0), ("Productos QR", 65.0), ("Oferta", 30.0), ("Vence", 35.0)],
                &filas,
            )
        }
        "devoluciones_periodo" => {
            let filas: Vec<Vec<String>> = devoluciones
                .iter()
                .map(|d| vec![format!("#{}", d.id_devolucion), format!("#{}", d.folio_venta), d.fecha_hora.clone(), d.tipo_devolucion.clone(), format!("${:.2}", d.monto_reembolsado), d.motivo.clone()])
                .collect();
            generar_reporte_tabla_pdf(
                "09_Devoluciones_Periodo.pdf",
                "Reporte 9: Devoluciones por Periodo",
                "Reembolsos registrados",
                &[("ID", 20.0), ("Folio", 24.0), ("Fecha", 42.0), ("Tipo", 28.0), ("Reembolso", 32.0), ("Motivo", 95.0)],
                &filas,
            )
        }
        "devoluciones_productos" => {
            let filas: Vec<Vec<String>> = devoluciones
                .iter()
                .map(|d| vec![d.producto.clone(), d.cantidad.to_string(), format!("${:.2}", d.monto_reembolsado), d.motivo.clone()])
                .collect();
            generar_reporte_tabla_pdf(
                "10_Productos_Devueltos.pdf",
                "Reporte 10: Productos Devueltos",
                "Detalle de articulos retornados al inventario",
                &[("Producto", 95.0), ("Cant.", 25.0), ("Monto", 35.0), ("Motivo", 90.0)],
                &filas,
            )
        }
        "resumen_estadisticas" => {
            let filas: Vec<Vec<String>> = cortes
                .iter()
                .map(|c| vec![format!("#{}", c.id_corte), c.fecha_apertura.clone(), format!("${:.2}", c.saldo_inicial), format!("${:.2}", c.total_ventas_sistema), format!("${:.2}", c.diferencia), c.estado.clone()])
                .collect();
            generar_reporte_tabla_pdf(
                "11_Resumen_Cortes_Caja.pdf",
                "Reporte 11: Cortes de Caja y Estadisticas",
                "Turnos de caja y arqueos",
                &[("Corte", 24.0), ("Apertura", 48.0), ("Inicial", 35.0), ("Ventas", 40.0), ("Dif.", 35.0), ("Estado", 35.0)],
                &filas,
            )
        }
        "resumen_comparativo" => {
            let filas: Vec<Vec<String>> = auditoria
                .iter()
                .take(50)
                .map(|m| vec![m.fecha_hora.clone(), m.producto.clone(), m.tipo_movimiento.clone(), m.cantidad.to_string(), format!("{} -> {}", m.stock_anterior, m.stock_nuevo), format!("${:.2}", m.costo_perdida_estimada)])
                .collect();
            generar_reporte_tabla_pdf(
                "12_Auditoria_Movimientos.pdf",
                "Reporte 12: Auditoria y Mermas de Inventario",
                "Ultimos 50 movimientos registrados",
                &[("Fecha", 42.0), ("Producto", 78.0), ("Tipo", 40.0), ("Cant", 20.0), ("Stock", 32.0), ("Perdida", 30.0)],
                &filas,
            )
        }
        "resumen_ingresos" => {
            let filas: Vec<Vec<String>> = resumen
                .iter()
                .map(|r| vec![r.periodo.clone(), r.num_tickets.to_string(), format!("${:.2}", r.total_descuentos), format!("${:.2}", r.total_ingresos)])
                .collect();
            generar_reporte_tabla_pdf(
                "13_Resumen_Ingresos_Ejecutivo.pdf",
                "Reporte 13: Resumen Ejecutivo de Ingresos",
                "Ingresos netos y descuentos aplicados",
                &[("Periodo", 75.0), ("Tickets", 40.0), ("Descuentos", 55.0), ("Ingresos Netos", 65.0)],
                &filas,
            )
        }
        _ => Err("Clave de reporte no reconocida".to_string()),
    }
}

pub fn exportar_todos_los_13(
    productos: &[Producto],
    ventas: &[VentaResumen],
    devoluciones: &[DevolucionResumen],
    auditoria: &[MovimientoAuditoria],
    cortes: &[CorteCaja],
    resumen: &[ResumenEjecutivoMes],
    promos: &[PromocionSugerida],
) -> usize {
    let claves = [
        "inv_general",
        "inv_bajo_stock",
        "inv_por_categoria",
        "inv_por_subcategoria",
        "ventas_diarias",
        "ventas_periodo",
        "ventas_mas_vendidos",
        "ventas_por_categoria",
        "devoluciones_periodo",
        "devoluciones_productos",
        "resumen_estadisticas",
        "resumen_comparativo",
        "resumen_ingresos",
    ];
    let mut ok = 0usize;
    for k in claves {
        if exportar_reporte_por_clave(k, productos, ventas, devoluciones, auditoria, cortes, resumen, promos).is_ok() {
            ok += 1;
        }
    }
    ok
}

fn acortar_texto(s: &str, max: usize) -> String {
    let t = s.trim();
    if t.chars().count() <= max {
        t.to_string()
    } else if max > 3 {
        let cut: String = t.chars().take(max - 3).collect();
        format!("{}...", cut)
    } else {
        t.chars().take(max).collect()
    }
}
