use eframe::egui::{self, Color32, Rounding, RichText, Stroke, Vec2};

use crate::controlador::{abrir_archivo, AppEstado, VistaTab};
use crate::librerias::qr_pdf;
use crate::modelo::{bd, fecha_hoy_corta};

const SIDEBAR_BG: Color32 = Color32::from_rgb(15, 23, 42);
const CANVAS_BG: Color32 = Color32::from_rgb(248, 250, 252);
const EMERALD: Color32 = Color32::from_rgb(16, 185, 129);
const EMERALD_DARK: Color32 = Color32::from_rgb(5, 150, 105);
const SLATE_TEXT: Color32 = Color32::from_rgb(30, 41, 59);
const MUTED_TEXT: Color32 = Color32::from_rgb(100, 116, 139);
const CARD_BORDER: Color32 = Color32::from_rgb(226, 232, 240);

pub struct TienditaAppRust {
    pub estado: AppEstado,
}

impl TienditaAppRust {
    pub fn nuevo(estado: AppEstado) -> Self {
        Self { estado }
    }
}

impl eframe::App for TienditaAppRust {
    fn update(&mut self, ctx: &egui::Context, _frame: &mut eframe::Frame) {
        configurar_estilo(ctx);
        ctx.request_repaint_after(std::time::Duration::from_millis(800));

        // Sidebar izquierdo oscuro (#0f172a) idéntico a VistaPOS.fxml
        egui::SidePanel::left("sidebar_nav")
            .exact_width(220.0)
            .resizable(false)
            .frame(egui::Frame::none().fill(SIDEBAR_BG).inner_margin(egui::Margin::same(14.0)))
            .show(ctx, |ui| self.dibujar_sidebar(ctx, ui));

        // Area principal derecha (#f8fafc)
        egui::CentralPanel::default()
            .frame(egui::Frame::none().fill(CANVAS_BG).inner_margin(egui::Margin::same(16.0)))
            .show(ctx, |ui| {
                self.dibujar_topbar(ui);
                ui.add_space(10.0);

                egui::ScrollArea::vertical().show(ui, |ui| match self.estado.tab_activa {
                    VistaTab::Ventas => self.tab_ventas(ui),
                    VistaTab::Catalogo => self.tab_catalogo(ctx, ui),
                    VistaTab::NuevoProducto => self.tab_nuevo_producto(ui),
                    VistaTab::Categorias => self.tab_categorias(ui),
                    VistaTab::Devoluciones => self.tab_devoluciones(ui),
                    VistaTab::Reportes => self.tab_reportes(ui),
                    VistaTab::Promociones => self.tab_promociones(ui),
                    VistaTab::Cortes => self.tab_cortes(ui),
                    VistaTab::Mermas => self.tab_mermas(ui),
                });
            });

        self.dibujar_modal_cuenta(ctx);
        self.dibujar_modal_alerta(ctx);
    }

    fn on_exit(&mut self, _gl: Option<&eframe::glow::Context>) {
        self.estado.tunel.detener();
    }
}

impl TienditaAppRust {
    fn dibujar_sidebar(&mut self, ctx: &egui::Context, ui: &mut egui::Ui) {
        ui.label(
            RichText::new(&self.estado.cuenta_activa.nombre_tienda)
                .size(16.0)
                .strong()
                .color(Color32::WHITE),
        );
        ui.label(
            RichText::new("Punto de Venta - QR (Rust)")
                .size(11.5)
                .color(Color32::from_rgb(148, 163, 184)),
        );
        ui.add_space(14.0);

        let nav_items = [
            (VistaTab::Ventas, "Punto de Venta"),
            (VistaTab::Catalogo, "Catalogo y QR"),
            (VistaTab::NuevoProducto, "Producto Nuevo"),
            (VistaTab::Categorias, "Categorias y Subcat."),
            (VistaTab::Devoluciones, "Devoluciones"),
            (VistaTab::Reportes, "Reportes PDF"),
            (VistaTab::Promociones, "Promociones e IA"),
            (VistaTab::Cortes, "Cortes de Caja"),
            (VistaTab::Mermas, "Mermas y Ajustes"),
        ];

        for (tab, label) in nav_items {
            let activa = self.estado.tab_activa == tab;
            let fill = if activa { EMERALD } else { Color32::TRANSPARENT };
            let text_col = if activa {
                Color32::WHITE
            } else {
                Color32::from_rgb(203, 213, 225)
            };
            let btn = egui::Button::new(RichText::new(label).size(13.0).color(text_col).strong())
                .fill(fill)
                .min_size(Vec2::new(192.0, 34.0))
                .rounding(Rounding::same(8.0));
            if ui.add(btn).clicked() {
                self.estado.tab_activa = tab;
            }
            ui.add_space(2.0);
        }

        ui.add_space(12.0);
        ui.separator();
        ui.add_space(8.0);

        if ui
            .add(
                egui::Button::new(RichText::new("Ir a Mi Pagina (Admin)").size(12.5).color(Color32::WHITE))
                    .fill(Color32::from_rgb(30, 41, 59))
                    .min_size(Vec2::new(192.0, 32.0))
                    .rounding(Rounding::same(7.0)),
            )
            .clicked()
        {
            self.estado.sincronizar_web_y_json();
            self.estado.abrir_enlace_en_linea_async(None, true);
        }
        ui.add_space(4.0);
        if ui
            .add(
                egui::Button::new(RichText::new("Cuentas y Tienda").size(12.5).color(Color32::WHITE))
                    .fill(Color32::from_rgb(30, 41, 59))
                    .min_size(Vec2::new(192.0, 32.0))
                    .rounding(Rounding::same(7.0)),
            )
            .clicked()
        {
            self.estado.mostrar_modal_cuenta = true;
            self.estado.auth_msg.clear();
        }

        ui.with_layout(egui::Layout::bottom_up(egui::Align::LEFT), |ui| {
            let url_pub = self.estado.tunel.get_url();
            let linea_red = if !url_pub.is_empty() {
                "En linea - Tiempo Real"
            } else {
                "Conectando tunel HTTPS..."
            };
            let bd_txt = if self.estado.bd_conectada {
                "SQL Server BD"
            } else {
                "Modo Local"
            };
            let frame = egui::Frame::none()
                .fill(Color32::from_rgb(30, 41, 59))
                .rounding(Rounding::same(8.0))
                .inner_margin(egui::Margin::same(10.0));
            frame.show(ui, |ui| {
                ui.label(RichText::new(bd_txt).size(11.5).strong().color(EMERALD));
                ui.label(RichText::new(linea_red).size(11.0).color(Color32::WHITE));
                if !url_pub.is_empty() && ui.small_button("Copiar enlace en linea").clicked() {
                    ctx.copy_text(url_pub);
                }
            });
        });
    }

    fn dibujar_topbar(&self, ui: &mut egui::Ui) {
        let (titulo, sub) = self.estado.tab_activa.titulo();
        let bajo_stock = self
            .estado
            .productos
            .iter()
            .filter(|p| p.stock_actual <= p.stock_minimo)
            .count();

        card_frame().show(ui, |ui| {
            ui.horizontal(|ui| {
                ui.vertical(|ui| {
                    ui.label(RichText::new(titulo).size(19.0).strong().color(SLATE_TEXT));
                    ui.label(RichText::new(sub).size(12.0).color(MUTED_TEXT));
                });
                ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                    pill_label(ui, &format!("Hoy: {}", fecha_hoy_corta()), Color32::from_rgb(241, 245, 249), SLATE_TEXT);
                    pill_label(
                        ui,
                        &format!("Stock bajo: {}", bajo_stock),
                        if bajo_stock > 0 { Color32::from_rgb(254, 243, 199) } else { Color32::from_rgb(220, 252, 231) },
                        if bajo_stock > 0 { Color32::from_rgb(180, 83, 9) } else { Color32::from_rgb(21, 128, 61) },
                    );
                    pill_label(
                        ui,
                        &format!("@{}" , self.estado.cuenta_activa.usuario),
                        Color32::from_rgb(209, 250, 229),
                        Color32::from_rgb(6, 95, 70),
                    );
                });
            });
        });
    }

    fn tab_ventas(&mut self, ui: &mut egui::Ui) {
        ui.columns(2, |cols| {
            // Izquierda: Buscador + Catalogo rapido
            card_frame().show(&mut cols[0], |ui| {
                ui.label(RichText::new("Escaneo o Busqueda Rapida").size(14.5).strong().color(SLATE_TEXT));
                ui.horizontal(|ui| {
                    let resp = ui.add(
                        egui::TextEdit::singleline(&mut self.estado.pos_busqueda)
                            .hint_text("Codigo de barras, QR o nombre...")
                            .desired_width(290.0),
                    );
                    if resp.lost_focus() && ui.input(|i| i.key_pressed(egui::Key::Enter)) {
                        self.estado.pos_agregar_por_busqueda();
                    }
                    if primary_btn(ui, "Agregar [Enter]").clicked() {
                        self.estado.pos_agregar_por_busqueda();
                    }
                });
                ui.add_space(8.0);

                let filtro = self.estado.pos_busqueda.trim().to_lowercase();
                let mut indices = Vec::new();
                for (i, p) in self.estado.productos.iter().enumerate() {
                    if filtro.is_empty()
                        || p.nombre.to_lowercase().contains(&filtro)
                        || p.codigo_barras.to_lowercase().contains(&filtro)
                        || p.codigo_qr.to_lowercase().contains(&filtro)
                    {
                        indices.push(i);
                        if indices.len() >= 35 {
                            break;
                        }
                    }
                }

                let mut agregar_idx: Option<usize> = None;
                egui::ScrollArea::vertical().max_height(460.0).show(ui, |ui| {
                    for idx in indices {
                        let p = &self.estado.productos[idx];
                        ui.horizontal(|ui| {
                            if ui.button("+").clicked() {
                                agregar_idx = Some(idx);
                            }
                            ui.label(RichText::new(&p.nombre).strong());
                            ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                ui.label(RichText::new(format!("Stock: {}", p.stock_actual)).size(11.5).color(MUTED_TEXT));
                                ui.label(RichText::new(format!("${:.2}", p.precio_venta)).strong().color(EMERALD_DARK));
                            });
                        });
                        ui.separator();
                    }
                });
                if let Some(i) = agregar_idx {
                    self.estado.pos_agregar_producto_idx(i);
                }
            });

            // Derecha: Carrito y Cobro
            card_frame().show(&mut cols[1], |ui| {
                ui.label(RichText::new("Ticket en Curso").size(14.5).strong().color(SLATE_TEXT));
                let mut eliminar_idx: Option<usize> = None;
                let mut delta_idx: Option<(usize, i32)> = None;

                egui::ScrollArea::vertical().max_height(250.0).show(ui, |ui| {
                    if self.estado.pos_carrito.is_empty() {
                        ui.label(RichText::new("Carrito vacio. Escanea o selecciona un producto.").color(MUTED_TEXT));
                    }
                    for (i, it) in self.estado.pos_carrito.iter().enumerate() {
                        ui.horizontal(|ui| {
                            if ui.small_button("-").clicked() {
                                delta_idx = Some((i, -1));
                            }
                            ui.label(format!("{}x", it.cantidad));
                            if ui.small_button("+").clicked() {
                                delta_idx = Some((i, 1));
                            }
                            ui.label(RichText::new(&it.nombre).strong());
                            ui.with_layout(egui::Layout::right_to_left(egui::Align::Center), |ui| {
                                if ui.small_button("X").clicked() {
                                    eliminar_idx = Some(i);
                                }
                                ui.label(RichText::new(format!("${:.2}", it.subtotal())).strong());
                            });
                        });
                        ui.separator();
                    }
                });

                if let Some((i, d)) = delta_idx {
                    let nueva_c = self.estado.pos_carrito[i].cantidad + d;
                    if nueva_c <= 0 {
                        self.estado.pos_carrito.remove(i);
                    } else {
                        self.estado.pos_carrito[i].cantidad = nueva_c;
                    }
                }
                if let Some(i) = eliminar_idx {
                    self.estado.pos_carrito.remove(i);
                }

                ui.add_space(10.0);
                let (subtotal, iva, desc, total, cambio) = self.estado.pos_totales();
                ui.horizontal(|ui| {
                    ui.label("Descuento ($):");
                    ui.add(egui::TextEdit::singleline(&mut self.estado.pos_descuento).desired_width(80.0));
                    ui.label("Metodo:");
                    egui::ComboBox::from_id_salt("cb_metodo_pago")
                        .selected_text(&self.estado.pos_metodo)
                        .show_ui(ui, |ui| {
                            ui.selectable_value(&mut self.estado.pos_metodo, "EFECTIVO".to_string(), "EFECTIVO");
                            ui.selectable_value(&mut self.estado.pos_metodo, "TRANSFERENCIA".to_string(), "TRANSFERENCIA");
                        });
                });

                ui.add_space(6.0);
                ui.label(format!("Subtotal: ${:.2} | IVA (16%): ${:.2} | Desc: ${:.2}", subtotal, iva, desc));
                ui.label(RichText::new(format!("TOTAL A COBRAR: ${:.2}", total)).size(24.0).strong().color(EMERALD_DARK));

                if self.estado.pos_metodo == "EFECTIVO" {
                    ui.horizontal(|ui| {
                        ui.label("Dinero recibido ($):");
                        let r = ui.add(egui::TextEdit::singleline(&mut self.estado.pos_pago).desired_width(110.0));
                        if r.lost_focus() && ui.input(|i| i.key_pressed(egui::Key::Enter)) {
                            self.estado.pos_cobrar();
                        }
                        ui.label(RichText::new(format!("Cambio: ${:.2}", cambio)).size(16.0).strong().color(SLATE_TEXT));
                    });
                }

                ui.add_space(8.0);
                ui.horizontal(|ui| {
                    if primary_btn(ui, "COBRAR Y TICKET PDF").clicked() {
                        self.estado.pos_cobrar();
                    }
                    if ui.button("Vaciar Carrito").clicked() {
                        self.estado.pos_carrito.clear();
                    }
                });
                if !self.estado.pos_msg.is_empty() {
                    ui.add_space(6.0);
                    ui.label(RichText::new(&self.estado.pos_msg).strong().color(EMERALD_DARK));
                }
            });
        });
    }

    fn tab_catalogo(&mut self, ctx: &egui::Context, ui: &mut egui::Ui) {
        card_frame().show(ui, |ui| {
            ui.horizontal(|ui| {
                ui.label("Buscar:");
                ui.add(egui::TextEdit::singleline(&mut self.estado.cat_busqueda).hint_text("Nombre, QR o barras...").desired_width(220.0));
                ui.label("Categoria:");
                egui::ComboBox::from_id_salt("cb_cat_filtro")
                    .selected_text(&self.estado.cat_filtro_cat)
                    .show_ui(ui, |ui| {
                        ui.selectable_value(&mut self.estado.cat_filtro_cat, "Todas".to_string(), "Todas");
                        for c in &self.estado.categorias {
                            ui.selectable_value(&mut self.estado.cat_filtro_cat, c.nombre.clone(), &c.nombre);
                        }
                    });
                ui.checkbox(&mut self.estado.cat_solo_bajo_stock, "Solo bajo stock");
            });
        });

        ui.add_space(8.0);
        ui.columns(2, |cols| {
            // Tabla catalogo
            card_frame().show(&mut cols[0], |ui| {
                let q = self.estado.cat_busqueda.trim().to_lowercase();
                let mut filtrados = Vec::new();
                for (idx, p) in self.estado.productos.iter().enumerate() {
                    if self.estado.cat_filtro_cat != "Todas" && p.categoria != self.estado.cat_filtro_cat {
                        continue;
                    }
                    if self.estado.cat_solo_bajo_stock && p.stock_actual > p.stock_minimo {
                        continue;
                    }
                    if q.is_empty()
                        || p.nombre.to_lowercase().contains(&q)
                        || p.codigo_qr.to_lowercase().contains(&q)
                        || p.codigo_barras.to_lowercase().contains(&q)
                    {
                        filtrados.push(idx);
                    }
                }

                ui.label(RichText::new(format!("Mostrando {} productos", filtrados.len())).size(12.0).color(MUTED_TEXT));
                let mut clic_idx: Option<usize> = None;
                egui::ScrollArea::vertical().max_height(500.0).show(ui, |ui| {
                    for idx in filtrados {
                        let p = &self.estado.productos[idx];
                        let sel = self.estado.prod_seleccionado_idx == Some(idx);
                        let lbl = format!("{} | ${:.2} | Stock: {} | {}", p.codigo_qr, p.precio_venta, p.stock_actual, p.nombre);
                        if ui.selectable_label(sel, lbl).clicked() {
                            clic_idx = Some(idx);
                        }
                    }
                });
                if let Some(i) = clic_idx {
                    self.estado.seleccionar_producto(i);
                }
            });

            // Panel derecho: QR en vivo + Edicion rapida tiempo real
            card_frame().show(&mut cols[1], |ui| {
                if let Some(idx) = self.estado.prod_seleccionado_idx {
                    let prod = self.estado.productos[idx].clone();
                    let url_qr = self.estado.url_qr_producto(&prod.codigo_qr);
                    self.estado.asegurar_textura_qr(ctx, &url_qr);

                    ui.label(RichText::new(&prod.nombre).size(16.0).strong().color(SLATE_TEXT));
                    ui.label(format!("{} | Codigo QR: {}", prod.contenido_neto, prod.codigo_qr));
                    ui.add_space(6.0);

                    ui.horizontal(|ui| {
                        if let Some(tex) = &self.estado.qr_textura {
                            let img_resp = ui.add(
                                egui::Image::new((tex.id(), Vec2::splat(160.0)))
                                    .sense(egui::Sense::click()),
                            );
                            if img_resp.hovered() {
                                ctx.set_cursor_icon(egui::CursorIcon::PointingHand);
                            }
                            if img_resp.clicked() {
                                self.estado
                                    .abrir_enlace_en_linea_async(Some(prod.codigo_qr.clone()), false);
                            }
                        }
                        ui.vertical(|ui| {
                            ui.label(RichText::new(format!("${:.2}", prod.precio_venta)).size(28.0).strong().color(EMERALD_DARK));
                            ui.label(format!("Stock actual: {} unidades", prod.stock_actual));
                            ui.add_space(6.0);
                            ui.label(RichText::new("Edicion Rapida (BD + En Linea)").strong());
                            ui.horizontal(|ui| {
                                ui.label("Precio:");
                                ui.add(egui::TextEdit::singleline(&mut self.estado.ed_precio).desired_width(75.0));
                                ui.label("Stock:");
                                ui.add(egui::TextEdit::singleline(&mut self.estado.ed_stock).desired_width(60.0));
                            });
                            if primary_btn(ui, "Guardar y Sincronizar Ahora").clicked() {
                                self.estado.aplicar_edicion_rapida();
                            }
                            if !self.estado.ed_status.is_empty() {
                                ui.label(RichText::new(&self.estado.ed_status).size(11.5).color(EMERALD_DARK));
                            }
                        });
                    });

                    ui.add_space(6.0);
                    let es_https = url_qr.starts_with("https://");
                    let url_texto = if es_https {
                        format!("En linea (clic o escanea): {}", url_qr)
                    } else {
                        "Conectando enlace publico en linea...".to_string()
                    };
                    if ui
                        .add(egui::Link::new(RichText::new(url_texto).size(11.5).color(if es_https { EMERALD_DARK } else { MUTED_TEXT })))
                        .clicked()
                    {
                        self.estado
                            .abrir_enlace_en_linea_async(Some(prod.codigo_qr.clone()), false);
                    }
                    ui.add_space(6.0);
                    ui.horizontal(|ui| {
                        if ui.button("Etiqueta PDF").clicked() {
                            if let Ok(p) = qr_pdf::generar_etiqueta_producto_pdf(&self.estado.cuenta_activa, &prod, &url_qr) {
                                abrir_archivo(&p);
                            }
                        }
                        if ui.button("Planilla Completa PDF").clicked() {
                            if let Ok(p) = qr_pdf::generar_planilla_etiquetas_pdf(
                                &self.estado.cuenta_activa,
                                &self.estado.productos,
                                &self.estado.url_base_activa(),
                            ) {
                                abrir_archivo(&p);
                            }
                        }
                        if ui.button("Abrir Web Cliente").clicked() {
                            self.estado
                                .abrir_enlace_en_linea_async(Some(prod.codigo_qr.clone()), false);
                        }
                        if ui.button("Generar Lote PNG").clicked() {
                            let n = qr_pdf::generar_lote_qr_cuenta(
                                &self.estado.cuenta_activa,
                                &self.estado.productos,
                                &self.estado.url_base_activa(),
                            );
                            self.estado.alerta("QRs Exportados", &format!("Se generaron {} archivos PNG ligados al enlace en linea.", n));
                        }
                    });
                } else {
                    ui.label("Selecciona un producto de la lista.");
                }
            });
        });
    }

    fn tab_nuevo_producto(&mut self, ui: &mut egui::Ui) {
        card_frame().show(ui, |ui| {
            ui.label(RichText::new("Alta / Edicion de Producto").size(15.0).strong().color(SLATE_TEXT));
            egui::Grid::new("grid_nuevo_prod").num_columns(2).spacing([14.0, 8.0]).show(ui, |ui| {
                ui.label("Codigo de Barras:");
                ui.add(egui::TextEdit::singleline(&mut self.estado.np_barras).desired_width(260.0));
                ui.end_row();

                ui.label("Analisis GS1 Mexico:");
                ui.label(RichText::new(self.estado.info_gs1_actual()).color(EMERALD_DARK));
                ui.end_row();

                ui.label("Codigo QR (opcional auto):");
                ui.add(egui::TextEdit::singleline(&mut self.estado.np_qr).desired_width(260.0));
                ui.end_row();

                ui.label("Nombre:");
                ui.add(egui::TextEdit::singleline(&mut self.estado.np_nombre).desired_width(320.0));
                ui.end_row();

                ui.label("Contenido Neto:");
                ui.add(egui::TextEdit::singleline(&mut self.estado.np_contenido).desired_width(200.0));
                ui.end_row();

                ui.label("Categoria:");
                let cat_sel = self.estado.categorias.get(self.estado.np_cat_idx).map(|c| c.nombre.clone()).unwrap_or_else(|| "General".to_string());
                egui::ComboBox::from_id_salt("cb_np_cat").selected_text(cat_sel).show_ui(ui, |ui| {
                    for (i, c) in self.estado.categorias.iter().enumerate() {
                        ui.selectable_value(&mut self.estado.np_cat_idx, i, &c.nombre);
                    }
                });
                ui.end_row();

                ui.label("Precio Compra ($):");
                ui.add(egui::TextEdit::singleline(&mut self.estado.np_precio_compra).desired_width(140.0));
                ui.end_row();

                ui.label("Precio Venta ($):");
                ui.add(egui::TextEdit::singleline(&mut self.estado.np_precio_venta).desired_width(140.0));
                ui.end_row();

                ui.label("Stock Inicial:");
                ui.add(egui::TextEdit::singleline(&mut self.estado.np_stock).desired_width(140.0));
                ui.end_row();

                ui.label("Stock Minimo:");
                ui.add(egui::TextEdit::singleline(&mut self.estado.np_stock_min).desired_width(140.0));
                ui.end_row();

                ui.label("Descripcion:");
                ui.add(egui::TextEdit::singleline(&mut self.estado.np_desc).desired_width(360.0));
                ui.end_row();
            });
            ui.add_space(10.0);
            if primary_btn(ui, "Guardar Producto en SQL Server y Web").clicked() {
                self.estado.guardar_producto_nuevo();
            }
        });
    }

    fn tab_categorias(&mut self, ui: &mut egui::Ui) {
        ui.columns(2, |cols| {
            card_frame().show(&mut cols[0], |ui| {
                ui.label(RichText::new("Nueva Categoria").size(15.0).strong());
                ui.add(egui::TextEdit::singleline(&mut self.estado.nc_nombre).hint_text("Nombre categoria..."));
                ui.add(egui::TextEdit::singleline(&mut self.estado.nc_desc).hint_text("Descripcion..."));
                if primary_btn(ui, "Agregar Categoria").clicked() && !self.estado.nc_nombre.trim().is_empty() {
                    if self.estado.bd_conectada {
                        let _ = self.estado.rt.block_on(bd::insertar_categoria(&self.estado.nc_nombre, &self.estado.nc_desc));
                        if let Ok(cats) = self.estado.rt.block_on(bd::cargar_categorias()) {
                            self.estado.categorias = cats;
                        }
                    }
                    self.estado.nc_nombre.clear();
                    self.estado.nc_desc.clear();
                }
                ui.separator();
                egui::ScrollArea::vertical().max_height(340.0).show(ui, |ui| {
                    for c in &self.estado.categorias {
                        ui.label(format!("#{} - {}", c.id_categoria, c.nombre));
                    }
                });
            });

            card_frame().show(&mut cols[1], |ui| {
                ui.label(RichText::new("Nueva Subcategoria").size(15.0).strong());
                let cat_sel = self.estado.categorias.get(self.estado.ns_cat_idx).map(|c| c.nombre.clone()).unwrap_or_else(|| "General".to_string());
                egui::ComboBox::from_id_salt("cb_ns_cat").selected_text(cat_sel).show_ui(ui, |ui| {
                    for (i, c) in self.estado.categorias.iter().enumerate() {
                        ui.selectable_value(&mut self.estado.ns_cat_idx, i, &c.nombre);
                    }
                });
                ui.add(egui::TextEdit::singleline(&mut self.estado.ns_nombre).hint_text("Nombre subcategoria..."));
                ui.add(egui::TextEdit::singleline(&mut self.estado.ns_desc).hint_text("Descripcion..."));
                if primary_btn(ui, "Agregar Subcategoria").clicked() && !self.estado.ns_nombre.trim().is_empty() {
                    if let Some(c) = self.estado.categorias.get(self.estado.ns_cat_idx) {
                        if self.estado.bd_conectada {
                            let _ = self.estado.rt.block_on(bd::insertar_subcategoria(c.id_categoria, &self.estado.ns_nombre, &self.estado.ns_desc));
                            if let Ok(subs) = self.estado.rt.block_on(bd::cargar_subcategorias()) {
                                self.estado.subcategorias = subs;
                            }
                        }
                    }
                    self.estado.ns_nombre.clear();
                    self.estado.ns_desc.clear();
                }
                ui.separator();
                egui::ScrollArea::vertical().max_height(340.0).show(ui, |ui| {
                    for s in &self.estado.subcategorias {
                        ui.label(format!("{} > {}", s.categoria, s.nombre));
                    }
                });
            });
        });
    }

    fn tab_devoluciones(&mut self, ui: &mut egui::Ui) {
        ui.columns(2, |cols| {
            card_frame().show(&mut cols[0], |ui| {
                ui.label(RichText::new("Tickets de Venta Recientes").size(14.5).strong());
                ui.horizontal(|ui| {
                    ui.label("Motivo:");
                    ui.add(egui::TextEdit::singleline(&mut self.estado.dev_motivo).desired_width(220.0));
                });
                let mut dev_folio: Option<i32> = None;
                egui::ScrollArea::vertical().max_height(420.0).show(ui, |ui| {
                    for v in &self.estado.ventas {
                        ui.horizontal(|ui| {
                            ui.label(format!("Ticket #{} | {} | ${:.2} | {}", v.folio, v.fecha_hora, v.total, v.estado));
                            if v.estado != "DEVUELTA_TOTAL" && ui.small_button("Devolver Total").clicked() {
                                dev_folio = Some(v.folio);
                            }
                        });
                        ui.separator();
                    }
                });
                if let Some(f) = dev_folio {
                    if self.estado.bd_conectada {
                        match self.estado.rt.block_on(bd::registrar_devolucion_total(
                            self.estado.cuenta_activa.id_cuenta,
                            f,
                            &self.estado.dev_motivo,
                        )) {
                            Ok(m) => {
                                if let Ok(p) = self.estado.rt.block_on(bd::cargar_productos_cuenta(self.estado.cuenta_activa.id_cuenta)) {
                                    self.estado.productos = p;
                                }
                                self.estado.sincronizar_web_y_json();
                                self.estado.recargar_historiales_bd();
                                self.estado.alerta("Devolucion Completada", &format!("Reembolso ${:.2} aplicado al ticket #{} y stock repuesto.", m, f));
                            }
                            Err(e) => self.estado.alerta("Aviso", &e),
                        }
                    }
                }
            });

            card_frame().show(&mut cols[1], |ui| {
                ui.label(RichText::new("Historial de Devoluciones").size(14.5).strong());
                egui::ScrollArea::vertical().max_height(460.0).show(ui, |ui| {
                    for d in &self.estado.devoluciones {
                        ui.label(format!(
                            "#{} (Ticket #{}) - {} x{} | Reembolso: ${:.2} | {}",
                            d.id_devolucion, d.folio_venta, d.producto, d.cantidad, d.monto_reembolsado, d.motivo
                        ));
                        ui.separator();
                    }
                });
            });
        });
    }

    fn tab_reportes(&mut self, ui: &mut egui::Ui) {
        card_frame().show(ui, |ui| {
            ui.horizontal(|ui| {
                ui.label(RichText::new("Centro de Reportes PDF (Equivalentes JasperReports)").size(15.5).strong());
                if primary_btn(ui, "Exportar Todos (13 PDFs)").clicked() {
                    let n = qr_pdf::exportar_todos_los_13(
                        &self.estado.productos,
                        &self.estado.ventas,
                        &self.estado.devoluciones,
                        &self.estado.auditoria,
                        &self.estado.cortes,
                        &self.estado.resumen_mensual,
                        &self.estado.promociones,
                    );
                    let dir = qr_pdf::ruta_escritorio("Reportes_TienditaPOS");
                    abrir_archivo(&dir);
                    self.estado.alerta("Exportacion Completa", &format!("Se generaron {} reportes PDF en Escritorio\\Reportes_TienditaPOS.", n));
                }
            });
        });
        ui.add_space(10.0);

        let bloques = [
            (
                "Inventario",
                vec![
                    ("inv_general", "1. Inventario General"),
                    ("inv_bajo_stock", "2. Alertas de Bajo Stock"),
                    ("inv_por_categoria", "3. Inventario por Categoria"),
                    ("inv_por_subcategoria", "4. Inventario por Subcategoria"),
                ],
            ),
            (
                "Ventas y Promociones",
                vec![
                    ("ventas_diarias", "5. Ventas Diarias"),
                    ("ventas_periodo", "6. Ventas por Periodo"),
                    ("ventas_mas_vendidos", "7. Destacados y Precios"),
                    ("ventas_por_categoria", "8. Promociones Vigentes"),
                ],
            ),
            (
                "Devoluciones",
                vec![
                    ("devoluciones_periodo", "9. Devoluciones por Periodo"),
                    ("devoluciones_productos", "10. Productos Devueltos"),
                ],
            ),
            (
                "Cortes y Resumen Ejecutivo",
                vec![
                    ("resumen_estadisticas", "11. Cortes de Caja"),
                    ("resumen_comparativo", "12. Auditoria e Inconsistencias"),
                    ("resumen_ingresos", "13. Resumen Ejecutivo Ingresos"),
                ],
            ),
        ];

        for (titulo_b, items) in bloques {
            card_frame().show(ui, |ui| {
                ui.label(RichText::new(titulo_b).size(14.0).strong().color(SLATE_TEXT));
                ui.horizontal_wrapped(|ui| {
                    for (clave, etiqueta) in items {
                        if ui.button(etiqueta).clicked() {
                            match qr_pdf::exportar_reporte_por_clave(
                                clave,
                                &self.estado.productos,
                                &self.estado.ventas,
                                &self.estado.devoluciones,
                                &self.estado.auditoria,
                                &self.estado.cortes,
                                &self.estado.resumen_mensual,
                                &self.estado.promociones,
                            ) {
                                Ok(path) => abrir_archivo(&path),
                                Err(e) => self.estado.alerta("Error PDF", &e),
                            }
                        }
                    }
                });
            });
            ui.add_space(6.0);
        }
    }

    fn tab_promociones(&mut self, ui: &mut egui::Ui) {
        card_frame().show(ui, |ui| {
            ui.horizontal(|ui| {
                if primary_btn(ui, "Analizar con IA (Chequeo Mensual)").clicked() {
                    self.estado.revisar_vigencia_y_autogenerar_promos(true);
                }
                ui.label(RichText::new(&self.estado.ia_resumen_msg).color(EMERALD_DARK));
            });
        });

        ui.add_space(8.0);
        ui.columns(2, |cols| {
            card_frame().show(&mut cols[0], |ui| {
                ui.label(RichText::new("Crear Promocion Manual (Vinculada a Web)").size(14.5).strong());
                egui::ComboBox::from_id_salt("cb_pm_tipo").selected_text(&self.estado.pm_tipo).show_ui(ui, |ui| {
                    ui.selectable_value(&mut self.estado.pm_tipo, "DESCUENTO".to_string(), "DESCUENTO");
                    ui.selectable_value(&mut self.estado.pm_tipo, "2X1".to_string(), "2X1");
                    ui.selectable_value(&mut self.estado.pm_tipo, "COMBO".to_string(), "COMBO");
                });
                ui.add(egui::TextEdit::singleline(&mut self.estado.pm_titulo).hint_text("Titulo promocion..."));
                let p1_nom = self.estado.productos.get(self.estado.pm_prod1_idx).map(|p| p.nombre.clone()).unwrap_or_default();
                egui::ComboBox::from_id_salt("cb_pm_p1").selected_text(p1_nom).show_ui(ui, |ui| {
                    for (i, p) in self.estado.productos.iter().enumerate() {
                        ui.selectable_value(&mut self.estado.pm_prod1_idx, i, &p.nombre);
                    }
                });
                if self.estado.pm_tipo == "COMBO" {
                    let p2_nom = self.estado.productos.get(self.estado.pm_prod2_idx).map(|p| p.nombre.clone()).unwrap_or_default();
                    egui::ComboBox::from_id_salt("cb_pm_p2").selected_text(p2_nom).show_ui(ui, |ui| {
                        for (i, p) in self.estado.productos.iter().enumerate() {
                            ui.selectable_value(&mut self.estado.pm_prod2_idx, i, &p.nombre);
                        }
                    });
                }
                ui.add(egui::TextEdit::singleline(&mut self.estado.pm_precio).hint_text("Precio oferta ($)..."));
                if primary_btn(ui, "Publicar Promocion en BD y En Linea").clicked() {
                    self.estado.crear_promo_manual();
                }
            });

            card_frame().show(&mut cols[1], |ui| {
                ui.label(RichText::new(format!("Promociones Activas ({})", self.estado.promociones.len())).size(14.5).strong());
                let mut eliminar_i: Option<usize> = None;
                egui::ScrollArea::vertical().max_height(400.0).show(ui, |ui| {
                    for (i, pr) in self.estado.promociones.iter().enumerate() {
                        ui.horizontal(|ui| {
                            ui.vertical(|ui| {
                                ui.label(RichText::new(format!("[{}] {}", pr.tipo, pr.titulo)).strong());
                                ui.label(format!("{} | Oferta: ${} | Vence: {}", pr.productos_qr, pr.precio_combo, pr.fecha_fin));
                            });
                            if ui.small_button("Eliminar").clicked() {
                                eliminar_i = Some(i);
                            }
                        });
                        ui.separator();
                    }
                });
                if let Some(i) = eliminar_i {
                    self.estado.promociones.remove(i);
                    if self.estado.bd_conectada {
                        let _ = self.estado.rt.block_on(bd::sincronizar_promociones_bd(
                            self.estado.cuenta_activa.id_cuenta,
                            &self.estado.promociones,
                        ));
                    }
                    self.estado.sincronizar_web_y_json();
                }
            });
        });
    }

    fn tab_cortes(&mut self, ui: &mut egui::Ui) {
        let abierto = self.estado.cortes.iter().find(|c| c.estado == "ABIERTO").cloned();
        card_frame().show(ui, |ui| {
            if let Some(c) = abierto {
                let esperado = c.saldo_inicial + c.total_ventas_sistema;
                ui.label(RichText::new(format!("Turno #{} ABIERTO | Saldo Inicial: ${:.2} | Ventas: ${:.2} | Esperado: ${:.2}", c.id_corte, c.saldo_inicial, c.total_ventas_sistema, esperado)).strong().color(EMERALD_DARK));
                ui.horizontal(|ui| {
                    ui.label("Dinero real en caja ($):");
                    ui.add(egui::TextEdit::singleline(&mut self.estado.corte_dinero_real).desired_width(110.0));
                    ui.label("Observaciones:");
                    ui.add(egui::TextEdit::singleline(&mut self.estado.corte_obs).desired_width(240.0));
                    if primary_btn(ui, "Cerrar Corte").clicked() {
                        if let Ok(real) = self.estado.corte_dinero_real.trim().parse::<f64>() {
                            if self.estado.bd_conectada {
                                let _ = self.estado.rt.block_on(bd::cerrar_corte(c.id_corte, real, esperado, &self.estado.corte_obs));
                                self.estado.recargar_historiales_bd();
                            }
                        }
                    }
                });
            } else {
                ui.horizontal(|ui| {
                    ui.label("Sin turno abierto. Saldo inicial ($):");
                    ui.add(egui::TextEdit::singleline(&mut self.estado.corte_saldo_ini).desired_width(110.0));
                    if primary_btn(ui, "Abrir Turno de Caja").clicked() {
                        let s = self.estado.corte_saldo_ini.trim().parse::<f64>().unwrap_or(350.0);
                        if self.estado.bd_conectada {
                            let _ = self.estado.rt.block_on(bd::abrir_corte(s));
                            self.estado.recargar_historiales_bd();
                        }
                    }
                });
            }
        });
        ui.add_space(8.0);
        card_frame().show(ui, |ui| {
            ui.label(RichText::new("Historial de Cortes").size(14.5).strong());
            egui::ScrollArea::vertical().max_height(400.0).show(ui, |ui| {
                for c in &self.estado.cortes {
                    ui.label(format!(
                        "Corte #{} [{}] | Apertura: {} | Ventas: ${:.2} | Dif: ${:.2} | {}",
                        c.id_corte, c.estado, c.fecha_apertura, c.total_ventas_sistema, c.diferencia, c.observaciones
                    ));
                    ui.separator();
                }
            });
        });
    }

    fn tab_mermas(&mut self, ui: &mut egui::Ui) {
        card_frame().show(ui, |ui| {
            ui.label(RichText::new("Registrar Entrada / Merma / Ajuste").size(14.5).strong());
            ui.horizontal(|ui| {
                let p_nom = self.estado.productos.get(self.estado.m_prod_idx).map(|p| p.nombre.clone()).unwrap_or_default();
                egui::ComboBox::from_id_salt("cb_merma_prod").selected_text(p_nom).show_ui(ui, |ui| {
                    for (i, p) in self.estado.productos.iter().enumerate() {
                        ui.selectable_value(&mut self.estado.m_prod_idx, i, &p.nombre);
                    }
                });
                egui::ComboBox::from_id_salt("cb_merma_tipo").selected_text(&self.estado.m_tipo).show_ui(ui, |ui| {
                    ui.selectable_value(&mut self.estado.m_tipo, "ENTRADA".to_string(), "ENTRADA");
                    ui.selectable_value(&mut self.estado.m_tipo, "MERMA_ROBO".to_string(), "MERMA_ROBO");
                    ui.selectable_value(&mut self.estado.m_tipo, "AJUSTE_INVENTARIO".to_string(), "AJUSTE_INVENTARIO");
                });
                ui.add(egui::TextEdit::singleline(&mut self.estado.m_cantidad).desired_width(60.0));
                ui.add(egui::TextEdit::singleline(&mut self.estado.m_motivo).hint_text("Motivo...").desired_width(220.0));
                if primary_btn(ui, "Aplicar Ajuste").clicked() {
                    if let (Some(prod), Ok(cant)) = (self.estado.productos.get(self.estado.m_prod_idx).cloned(), self.estado.m_cantidad.trim().parse::<i32>()) {
                        if cant > 0 && self.estado.bd_conectada {
                            if let Ok(nuevo_stk) = self.estado.rt.block_on(bd::registrar_ajuste_inventario(
                                self.estado.cuenta_activa.id_cuenta,
                                prod.id_producto,
                                &self.estado.m_tipo,
                                cant,
                                prod.stock_actual,
                                &self.estado.m_motivo,
                            )) {
                                self.estado.productos[self.estado.m_prod_idx].stock_actual = nuevo_stk;
                                self.estado.sincronizar_web_y_json();
                                self.estado.recargar_historiales_bd();
                                self.estado.m_motivo.clear();
                            }
                        }
                    }
                }
            });
        });
        ui.add_space(8.0);
        card_frame().show(ui, |ui| {
            ui.label(RichText::new("Auditoria de Movimientos").size(14.5).strong());
            egui::ScrollArea::vertical().max_height(400.0).show(ui, |ui| {
                for m in &self.estado.auditoria {
                    ui.label(format!(
                        "{} | {} | {} x{} ({} -> {}) | Perdida: ${:.2} | {}",
                        m.fecha_hora, m.producto, m.tipo_movimiento, m.cantidad, m.stock_anterior, m.stock_nuevo, m.costo_perdida_estimada, m.motivo
                    ));
                    ui.separator();
                }
            });
        });
    }

    fn dibujar_modal_cuenta(&mut self, ctx: &egui::Context) {
        if !self.estado.mostrar_modal_cuenta {
            return;
        }
        let mut abrir = self.estado.mostrar_modal_cuenta;
        egui::Window::new("Cuentas y Tienda - SQL Server")
            .open(&mut abrir)
            .collapsible(false)
            .resizable(false)
            .show(ctx, |ui| {
                ui.horizontal(|ui| {
                    ui.selectable_value(&mut self.estado.modal_tab_registro, false, "Iniciar Sesion");
                    ui.selectable_value(&mut self.estado.modal_tab_registro, true, "Crear Tienda Nueva");
                });
                ui.separator();

                if !self.estado.modal_tab_registro {
                    ui.label("Usuario o correo:");
                    ui.text_edit_singleline(&mut self.estado.auth_user);
                    ui.label("Contrasena:");
                    ui.add(egui::TextEdit::singleline(&mut self.estado.auth_pass).password(true));
                    ui.add_space(6.0);
                    if primary_btn(ui, "Iniciar Sesion").clicked() {
                        if let Ok(Some(cta)) = self.estado.rt.block_on(bd::autenticar_cuenta(&self.estado.auth_user, &self.estado.auth_pass)) {
                            self.estado.cambiar_cuenta_activa(cta);
                            self.estado.mostrar_modal_cuenta = false;
                        } else {
                            self.estado.auth_msg = "Credenciales incorrectas.".to_string();
                        }
                    }
                } else {
                    ui.label("Usuario:");
                    ui.text_edit_singleline(&mut self.estado.reg_user);
                    ui.label("Correo:");
                    ui.text_edit_singleline(&mut self.estado.reg_correo);
                    ui.label("Contrasena:");
                    ui.add(egui::TextEdit::singleline(&mut self.estado.reg_pass).password(true));
                    ui.label("Nombre Tienda:");
                    ui.text_edit_singleline(&mut self.estado.reg_tienda);
                    ui.label("Slogan:");
                    ui.text_edit_singleline(&mut self.estado.reg_slogan);
                    ui.add_space(6.0);
                    if primary_btn(ui, "Crear Usuario y Tienda").clicked() {
                        match self.estado.rt.block_on(bd::registrar_cuenta(
                            &self.estado.reg_user,
                            &self.estado.reg_correo,
                            &self.estado.reg_pass,
                            &self.estado.reg_tienda,
                            &self.estado.reg_slogan,
                        )) {
                            Ok(nueva) => {
                                self.estado.cambiar_cuenta_activa(nueva.clone());
                                let qrs = qr_pdf::generar_lote_qr_cuenta(&nueva, &self.estado.productos, &self.estado.url_base_activa());
                                self.estado.mostrar_modal_cuenta = false;
                                self.estado.alerta("Tienda Creada", &format!("Cuenta '{}' lista con {} QRs en Escritorio.", nueva.nombre_tienda, qrs));
                            }
                            Err(e) => self.estado.auth_msg = e,
                        }
                    }
                }
                if !self.estado.auth_msg.is_empty() {
                    ui.label(RichText::new(&self.estado.auth_msg).color(Color32::from_rgb(220, 38, 38)));
                }
            });
        if !abrir {
            self.estado.mostrar_modal_cuenta = false;
        }
    }

    fn dibujar_modal_alerta(&mut self, ctx: &egui::Context) {
        if self.estado.alerta_texto.is_empty() {
            return;
        }
        let mut cerrar = false;
        egui::Window::new(&self.estado.alerta_titulo)
            .collapsible(false)
            .resizable(false)
            .anchor(egui::Align2::CENTER_CENTER, [0.0, 0.0])
            .show(ctx, |ui| {
                ui.label(&self.estado.alerta_texto);
                ui.add_space(8.0);
                if primary_btn(ui, "Aceptar").clicked() {
                    cerrar = true;
                }
            });
        if cerrar {
            self.estado.alerta_texto.clear();
        }
    }
}

fn configurar_estilo(ctx: &egui::Context) {
    let mut style = (*ctx.style()).clone();
    style.visuals = egui::Visuals::light();
    style.visuals.widgets.inactive.bg_stroke = Stroke::new(1.0_f32, CARD_BORDER);
    style.spacing.item_spacing = Vec2::new(8.0, 6.0);
    ctx.set_style(style);
}

fn card_frame() -> egui::Frame {
    egui::Frame::none()
        .fill(Color32::WHITE)
        .stroke(Stroke::new(1.0_f32, CARD_BORDER))
        .rounding(Rounding::same(10.0))
        .inner_margin(egui::Margin::same(14.0))
}

fn primary_btn(ui: &mut egui::Ui, label: &str) -> egui::Response {
    ui.add(
        egui::Button::new(RichText::new(label).color(Color32::WHITE).strong())
            .fill(EMERALD)
            .min_size(Vec2::new(0.0, 32.0))
            .rounding(Rounding::same(7.0)),
    )
}

fn pill_label(ui: &mut egui::Ui, texto: &str, bg: Color32, fg: Color32) {
    egui::Frame::none()
        .fill(bg)
        .rounding(Rounding::same(12.0))
        .inner_margin(egui::Margin::symmetric(10.0, 4.0))
        .show(ui, |ui| {
            ui.label(RichText::new(texto).size(11.5).strong().color(fg));
        });
}
