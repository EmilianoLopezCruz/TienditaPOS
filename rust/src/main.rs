mod controlador;
mod librerias;
mod modelo;
mod vista;

use controlador::AppEstado;
use eframe::egui;
use librerias::qr_pdf;
use vista::TienditaAppRust;

fn cargar_icono_ventana() -> Option<egui::IconData> {
    let rutas = [
        "src\\application\\recursos\\logo_tiendita.png",
        "..\\src\\application\\recursos\\logo_tiendita.png",
        "C:\\Users\\Usuario\\.gemini\\antigravity\\scratch\\TienditaPOS\\src\\application\\recursos\\logo_tiendita.png",
    ];
    for r in rutas {
        if let Ok(bytes) = std::fs::read(r) {
            if let Ok(img) = image::load_from_memory(&bytes) {
                let rgba = img.to_rgba8();
                let (w, h) = rgba.dimensions();
                return Some(egui::IconData {
                    rgba: rgba.into_raw(),
                    width: w,
                    height: h,
                });
            }
        }
    }
    None
}

fn main() {
    let args: Vec<String> = std::env::args().collect();
    if args.iter().any(|a| a == "--exportar-reportes") {
        let estado = AppEstado::inicializar(true);
        println!(
            "Categorias: {} | Subcategorias: {} | Productos: {}",
            estado.categorias.len(),
            estado.subcategorias.len(),
            estado.productos.len()
        );
        let n = qr_pdf::exportar_todos_los_13(
            &estado.productos,
            &estado.ventas,
            &estado.devoluciones,
            &estado.auditoria,
            &estado.cortes,
            &estado.resumen_mensual,
            &estado.promociones,
        );
        println!("AUTO_EXPORT_RUST_PDF={}", n);
        std::process::exit(if n == 13 { 0 } else { 1 });
    }

    let estado = AppEstado::inicializar(false);
    let mut viewport = egui::ViewportBuilder::default()
        .with_maximized(true)
        .with_min_inner_size([1100.0, 680.0]);
    if let Some(icon) = cargar_icono_ventana() {
        viewport = viewport.with_icon(icon);
    }

    let opciones = eframe::NativeOptions {
        viewport,
        ..Default::default()
    };

    let _ = eframe::run_native(
        "Sistema de Tienda - Tiendita de la Esquina (Rust + SQL Server + En Linea)",
        opciones,
        Box::new(|_cc| Ok(Box::new(TienditaAppRust::nuevo(estado)))),
    );
}
