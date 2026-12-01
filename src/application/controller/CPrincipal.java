package application.controller;

import application.Librerias.GeneradorQR;
import application.Librerias.GeneradorTicketsPDF;
import application.Librerias.ImpresorEtiquetasPDF;
import application.Librerias.ListCrud;
import application.Librerias.MotorPromocionesIA;
import application.Librerias.ServicioConsultasBD;
import application.Librerias.ServicioReportesJasper;
import application.reportes.ReporteBase;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;
import net.sf.jasperreports.engine.JasperPrint;
import java.io.File;
import java.io.FileInputStream;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import application.modelo.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.awt.Desktop;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CPrincipal {

    private CVista vista;
    private static ListCrud<Producto> listaproducto;
    private static ListCrud<Categoria> listacategoria;
    private static ListCrud<Subcategoria> listasubcategoria;
    private static ListCrud<DetalleVenta> listacarrito = new ListCrud<>();
    private static ListCrud<MovimientoInventario> listaauditoria = new ListCrud<>();
    private static ListCrud<CorteCaja> listacortes = new ListCrud<>();
    private static ListCrud<PromocionSugerida> listapromociones = new ListCrud<>();
    private static ListCrud<Venta> listaventas = new ListCrud<>();
    private static ListCrud<DetalleVenta> listadetalledev = new ListCrud<>();
    private static ListCrud<Devolucion> listadevoluciones = new ListCrud<>();

    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DecimalFormat df = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));

    private static double totalVentaActual = 0.0;
    private static double descuentoPromoActual = 0.0;
    private static double subtotalBaseActual = 0.0;
    private static double ivaActual = 0.0;
    private static int idCorteActivo = 1;
    private static double saldoInicialActivo = 350.00;
    private static double ventasSistemaActivo = 0.00;
    private static double ventasEfectivoActivo = 0.00;
    private static int ticketsTurnoActivo = 0;
    private static String fechaAperturaActiva = fechaHoraActual();

    private boolean filtroSoloBajoStock = false;
    private String imagenTemporalForm = "";
    private JasperPrint jasperPrintActual = null;
    private int paginaActualJasper = 0;

    public CPrincipal(CVista vista2, ListCrud<Producto> listaproducto, ListCrud<Categoria> listacategoria) {
        this(vista2, listaproducto, listacategoria, new ListCrud<>());
    }

    public CPrincipal(CVista vista2, ListCrud<Producto> listaproducto,
                      ListCrud<Categoria> listacategoria, ListCrud<Subcategoria> listasubcategoria) {
        this.vista = vista2;
        CPrincipal.listaproducto = listaproducto;
        CPrincipal.listacategoria = listacategoria;
        CPrincipal.listasubcategoria = (listasubcategoria != null) ? listasubcategoria : new ListCrud<>();

        inicializarComponentes();
        configurarNavegacionSidebar();
        configurarTablas();
        configurarEventos();
        cargarAuditoria();
        cargarCortes();
        cargarVentasYDevolucionesDesdeBD();
        actualizarResumenCorte();
        actualizarBadgeAlertas();
        actualizarEtiquetasTiles();

        // Mostrar URL base del servidor móvil QR, estado BD y fecha actual
        String estadoBd = ConexionBD.isServicioDesconectado() ? "Modo Local" : "SQL Server BD";
        this.vista.getLblServidorInfo().setText("● " + estadoBd + "\n" + ServidorQR.obtenerUrlBase());
        if (this.vista.getLblFechaHoy() != null) {
            String fechaCorta = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.forLanguageTag("es-MX")));
            this.vista.getLblFechaHoy().setText(fechaCorta);
        }

        if (listaproducto.cantidad() > 0) {
            this.vista.getTProductos().getSelectionModel().selectFirst();
        }
    }

    private void configurarNavegacionSidebar() {
        Button[] botonesNav = new Button[]{
                this.vista.getBtnNavVentas(),
                this.vista.getBtnNavCatalogo(),
                this.vista.getBtnNavNuevoProd(),
                this.vista.getBtnNavCategorias(),
                this.vista.getBtnNavDevoluciones(),
                this.vista.getBtnNavReportes(),
                this.vista.getBtnNavPromociones(),
                this.vista.getBtnNavCortes(),
                this.vista.getBtnNavMermas()
        };
        String[] titulos = new String[]{
                "Punto de Venta",
                "Catálogo e Impresión QR",
                "Registrar Producto Nuevo",
                "Categorías y Subcategorías",
                "Gestión de Devoluciones",
                "Reportes JasperReports",
                "Promociones e Inteligencia Artificial",
                "Cortes de Caja",
                "Mermas e Inconsistencias"
        };
        String[] subtitulos = new String[]{
                "Venta rápida con IVA, promociones automáticas y generación de ticket PDF [ENTER]",
                "400+ productos, 20 categorías, 40 subcategorías, imágenes, baja lógica y códigos QR",
                "Escaneo inteligente, asignación de categoría/subcategoría, imagen y alta directa a BD",
                "Administración completa de categorías y subcategorías en SQL Server",
                "Consulta de tickets, devolución total o parcial, reintegro a stock y comprobante PDF",
                "13 reportes oficiales .jrxml conectados directo por JDBC a SQL Server con vista previa y PDF",
                "Promociones manuales y sugerencias automáticas con MotorPromocionesIA",
                "Arqueo de turno en vivo separando efectivo físico y transferencias",
                "Registro auditable de mermas, robo hormiga, ajustes y resurtidos"
        };

        for (int i = 0; i < botonesNav.length; i++) {
            final int idx = i;
            if (botonesNav[i] != null) {
                botonesNav[i].setOnAction(e -> this.vista.getTabPrincipal().getSelectionModel().select(idx));
            }
        }

        this.vista.getTabPrincipal().getSelectionModel().selectedIndexProperty().addListener((obs, ant, nuevo) -> {
            int idx = (nuevo != null) ? nuevo.intValue() : 0;
            for (int i = 0; i < botonesNav.length; i++) {
                if (botonesNav[i] != null) {
                    botonesNav[i].getStyleClass().remove("nav-btn-active");
                    if (i == idx) {
                        botonesNav[i].getStyleClass().add("nav-btn-active");
                    }
                }
            }
            if (idx >= 0 && idx < titulos.length) {
                if (this.vista.getLblTituloVista() != null) {
                    this.vista.getLblTituloVista().setText(titulos[idx]);
                }
                if (this.vista.getLblSubtituloVista() != null) {
                    this.vista.getLblSubtituloVista().setText(subtitulos[idx]);
                }
            }
            if (idx == 1) {
                if (this.vista.getTProductos().getSelectionModel().getSelectedItem() == null && listaproducto.cantidad() > 0) {
                    this.vista.getTProductos().getSelectionModel().selectFirst();
                } else if (this.vista.getTProductos().getSelectionModel().getSelectedItem() != null) {
                    Producto p = this.vista.getTProductos().getSelectionModel().getSelectedItem();
                    actualizarVistaQR(p.getCodigoQr(), p.getNombre(), p.getContenidoNeto(), p.getPrecioVenta());
                    mostrarImagenProducto(this.vista.getImgProductoCatalogo(), p.getImagen());
                }
                actualizarBadgeAlertas();
            } else if (idx == 2) {
                this.vista.getTxtProdCodigo().requestFocus();
            } else if (idx == 4) {
                cargarVentasYDevolucionesDesdeBD();
            }
        });
    }

    private static String fechaHoraActual() {
        return LocalDateTime.now().format(FMT_FECHA);
    }

    private void inicializarComponentes() {
        // Métodos de pago
        ObservableList<String> metodos = FXCollections.observableArrayList("EFECTIVO", "TRANSFERENCIA");
        this.vista.getCbMetodoPago().setItems(metodos);
        this.vista.getCbMetodoPago().getSelectionModel().selectFirst();

        // Categorías y Subcategorías en Tab Productos y Filtros
        this.vista.getCbProdCat().setItems(listacategoria.obtenerTodos());
        if (this.vista.getCbSubcatPadre() != null) {
            this.vista.getCbSubcatPadre().setItems(listacategoria.obtenerTodos());
        }
        if (this.vista.getCbFiltroCat() != null) {
            ObservableList<Categoria> catsFiltro = FXCollections.observableArrayList();
            catsFiltro.add(new Categoria("0", "Todas las Categorías", "", "1"));
            catsFiltro.addAll(listacategoria.obtenerTodos());
            this.vista.getCbFiltroCat().setItems(catsFiltro);
            this.vista.getCbFiltroCat().getSelectionModel().selectFirst();
        }
        if (this.vista.getCbFiltroSubcat() != null) {
            actualizarComboSubcategoriasFiltro("0");
        }
        if (this.vista.getCbFiltroEstado() != null) {
            this.vista.getCbFiltroEstado().setItems(FXCollections.observableArrayList("ACTIVOS", "INACTIVOS", "TODOS"));
            this.vista.getCbFiltroEstado().getSelectionModel().selectFirst();
        }
        if (this.vista.getCbProdSubcat() != null) {
            this.vista.getCbProdSubcat().setItems(listasubcategoria.obtenerTodos());
        }

        // Reportes JasperReports (13 reportes oficiales POO)
        if (this.vista.getCbReporteJasper() != null) {
            this.vista.getCbReporteJasper().setItems(ServicioReportesJasper.obtenerCatalogoReportes());
            this.vista.getCbReporteJasper().getSelectionModel().selectFirst();
        }
        if (this.vista.getDpFechaInicioRep() != null) {
            this.vista.getDpFechaInicioRep().setValue(LocalDate.now().minusMonths(2));
        }
        if (this.vista.getDpFechaFinRep() != null) {
            this.vista.getDpFechaFinRep().setValue(LocalDate.now());
        }
        if (this.vista.getCbCatReporte() != null) {
            ObservableList<Categoria> catsRep = FXCollections.observableArrayList();
            catsRep.add(new Categoria("0", "Todas", "", "1"));
            catsRep.addAll(listacategoria.obtenerTodos());
            this.vista.getCbCatReporte().setItems(catsRep);
            this.vista.getCbCatReporte().getSelectionModel().selectFirst();
        }
        if (this.vista.getCbSubcatReporte() != null) {
            ObservableList<Subcategoria> subsRep = FXCollections.observableArrayList();
            subsRep.add(new Subcategoria("0", "0", "Todas", "Todas", "", "1"));
            subsRep.addAll(listasubcategoria.obtenerTodos());
            this.vista.getCbSubcatReporte().setItems(subsRep);
            this.vista.getCbSubcatReporte().getSelectionModel().selectFirst();
        }

        // ComboBox de auditoría
        this.vista.getCbAuditoriaProducto().setItems(listaproducto.obtenerTodos());
        ObservableList<String> tiposMov = FXCollections.observableArrayList(
                "MERMA_ROBO", "AJUSTE_INVENTARIO", "ENTRADA"
        );
        this.vista.getCbAuditoriaTipo().setItems(tiposMov);
        this.vista.getCbAuditoriaTipo().getSelectionModel().selectFirst();

        // Cargar promociones activas en la lista del modelo
        listapromociones.obtenerTodos().clear();
        for (PromocionSugerida ps : ServidorQR.obtenerPromocionesVigentes()) {
            listapromociones.agregar(ps);
        }
    }

    @SuppressWarnings("deprecation")
    private void configurarTablas() {
        // Ajuste automático de ancho en todas las tablas (sin columna fantasma a la derecha)
        this.vista.getTCarrito().setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        this.vista.getTProductos().setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        this.vista.getTAuditoria().setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        this.vista.getTCortes().setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        // Placeholders en español
        this.vista.getTCarrito().setPlaceholder(new Label("Ticket vacío — escanea un producto o usa los botones rápidos de arriba"));
        this.vista.getTProductos().setPlaceholder(new Label("No hay productos registrados en el catálogo"));
        this.vista.getTAuditoria().setPlaceholder(new Label("Aún no se han registrado movimientos de auditoría"));
        this.vista.getTCortes().setPlaceholder(new Label("Sin cortes de caja registrados todavía"));

        // 1. Tabla Carrito
        this.vista.getTcCarCodigo().setCellValueFactory(new PropertyValueFactory<>("codigoBarras"));
        this.vista.getTcCarProducto().setCellValueFactory(new PropertyValueFactory<>("nombre"));
        this.vista.getTcCarCantidad().setCellValueFactory(new PropertyValueFactory<>("cantidad"));
        this.vista.getTcCarPrecio().setCellValueFactory(new PropertyValueFactory<>("precioUnitario"));
        this.vista.getTcCarSubtotal().setCellValueFactory(new PropertyValueFactory<>("subtotal"));

        this.vista.getTcCarPrecio().setCellFactory(col -> new TableCell<DetalleVenta, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : "$" + df.format(item));
            }
        });
        this.vista.getTcCarSubtotal().setCellFactory(col -> new TableCell<DetalleVenta, Double>() {
            @Override
            protected void updateItem(Double item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText("$" + df.format(item));
                    setStyle("-fx-font-weight: 800; -fx-text-fill: #0f172a;");
                }
            }
        });
        this.vista.getTCarrito().setItems(listacarrito.obtenerTodos());

        // 2. Tabla Productos (con subcategoría, estado y alerta visual para stock bajo o agotado)
        this.vista.getTcProdCodigo().setCellValueFactory(new PropertyValueFactory<>("codigoBarras"));
        this.vista.getTcProdQR().setCellValueFactory(new PropertyValueFactory<>("codigoQr"));
        this.vista.getTcProdNombre().setCellValueFactory(new PropertyValueFactory<>("nombre"));
        this.vista.getTcProdContenido().setCellValueFactory(new PropertyValueFactory<>("contenidoNeto"));
        this.vista.getTcProdCategoria().setCellValueFactory(new PropertyValueFactory<>("categoria"));
        if (this.vista.getTcProdSubcat() != null) {
            this.vista.getTcProdSubcat().setCellValueFactory(new PropertyValueFactory<>("subcategoria"));
        }
        this.vista.getTcProdPrecioCompra().setCellValueFactory(new PropertyValueFactory<>("precioCompra"));
        this.vista.getTcProdPrecioVenta().setCellValueFactory(new PropertyValueFactory<>("precioVenta"));
        this.vista.getTcProdStockActual().setCellValueFactory(new PropertyValueFactory<>("stockActual"));
        this.vista.getTcProdStockMinimo().setCellValueFactory(new PropertyValueFactory<>("stockMinimo"));
        if (this.vista.getTcProdEstado() != null) {
            this.vista.getTcProdEstado().setCellValueFactory(new PropertyValueFactory<>("estadoTexto"));
        }

        this.vista.getTcProdPrecioCompra().setCellFactory(col -> new TableCell<Producto, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : formatearMonedaTexto(item));
            }
        });
        this.vista.getTcProdPrecioVenta().setCellFactory(col -> new TableCell<Producto, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(formatearMonedaTexto(item));
                    setStyle("-fx-font-weight: 800; -fx-text-fill: #15803d;");
                }
            }
        });
        this.vista.getTProductos().setRowFactory(tv -> new TableRow<Producto>() {
            @Override
            protected void updateItem(Producto item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("row-low-stock", "row-out-stock");
                if (!empty && item != null) {
                    int stock = parseEnteroSeguro(item.getStockActual(), 0);
                    int min = parseEnteroSeguro(item.getStockMinimo(), 0);
                    if (stock <= 0) {
                        getStyleClass().add("row-out-stock");
                    } else if (stock <= min) {
                        getStyleClass().add("row-low-stock");
                    }
                }
            }
        });
        this.vista.getTProductos().setItems(listaproducto.obtenerTodos());

        // 3. Tabla Auditoría (con color por tipo de movimiento)
        this.vista.getTcAudId().setCellValueFactory(new PropertyValueFactory<>("idMovimiento"));
        this.vista.getTcAudFecha().setCellValueFactory(new PropertyValueFactory<>("fechaHora"));
        this.vista.getTcAudProducto().setCellValueFactory(new PropertyValueFactory<>("producto"));
        this.vista.getTcAudTipo().setCellValueFactory(new PropertyValueFactory<>("tipoMovimiento"));
        this.vista.getTcAudCantidad().setCellValueFactory(new PropertyValueFactory<>("cantidad"));
        this.vista.getTcAudStockAnt().setCellValueFactory(new PropertyValueFactory<>("stockAnterior"));
        this.vista.getTcAudStockNuevo().setCellValueFactory(new PropertyValueFactory<>("stockNuevo"));
        this.vista.getTcAudPerdida().setCellValueFactory(new PropertyValueFactory<>("costoPerdida"));
        this.vista.getTcAudMotivo().setCellValueFactory(new PropertyValueFactory<>("motivo"));

        this.vista.getTcAudTipo().setCellFactory(col -> new TableCell<MovimientoInventario, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if ("MERMA_ROBO".equalsIgnoreCase(item)) {
                        setStyle("-fx-font-weight: 800; -fx-text-fill: #dc2626;");
                    } else if ("AJUSTE_INVENTARIO".equalsIgnoreCase(item)) {
                        setStyle("-fx-font-weight: 800; -fx-text-fill: #d97706;");
                    } else if ("ENTRADA".equalsIgnoreCase(item)) {
                        setStyle("-fx-font-weight: 800; -fx-text-fill: #15803d;");
                    } else {
                        setStyle("-fx-font-weight: 700; -fx-text-fill: #1d4ed8;");
                    }
                }
            }
        });
        this.vista.getTAuditoria().setItems(listaauditoria.obtenerTodos());

        // 4. Tabla Cortes (con color en estado y diferencia)
        this.vista.getTcCorteId().setCellValueFactory(new PropertyValueFactory<>("idCorte"));
        this.vista.getTcCorteApertura().setCellValueFactory(new PropertyValueFactory<>("fechaApertura"));
        this.vista.getTcCorteCierre().setCellValueFactory(new PropertyValueFactory<>("fechaCierre"));
        this.vista.getTcCorteInicial().setCellValueFactory(new PropertyValueFactory<>("saldoInicial"));
        this.vista.getTcCorteVentas().setCellValueFactory(new PropertyValueFactory<>("totalVentasSistema"));
        this.vista.getTcCorteReal().setCellValueFactory(new PropertyValueFactory<>("dineroRealCaja"));
        this.vista.getTcCorteDif().setCellValueFactory(new PropertyValueFactory<>("diferencia"));
        this.vista.getTcCorteEstado().setCellValueFactory(new PropertyValueFactory<>("estado"));
        this.vista.getTcCorteTickets().setCellValueFactory(new PropertyValueFactory<>("totalTickets"));

        this.vista.getTcCorteEstado().setCellFactory(col -> new TableCell<CorteCaja, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if ("ABIERTO".equalsIgnoreCase(item)) {
                        setStyle("-fx-font-weight: 800; -fx-text-fill: #15803d;");
                    } else {
                        setStyle("-fx-font-weight: 700; -fx-text-fill: #475569;");
                    }
                }
            }
        });
        this.vista.getTcCorteDif().setCellFactory(col -> new TableCell<CorteCaja, String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if (item.startsWith("-")) {
                        setStyle("-fx-font-weight: 800; -fx-text-fill: #dc2626;");
                    } else if ("$0.00".equals(item)) {
                        setStyle("-fx-font-weight: 700; -fx-text-fill: #15803d;");
                    } else {
                        setStyle("-fx-font-weight: 800; -fx-text-fill: #1d4ed8;");
                    }
                }
            }
        });
        this.vista.getTCortes().setItems(listacortes.obtenerTodos());

        // 5. Tabla de Promociones Vigentes del Mes
        if (this.vista.getTPromosSugeridas() != null) {
            this.vista.getTPromosSugeridas().setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
            this.vista.getTPromosSugeridas().setPlaceholder(new Label("No hay promociones registradas para este mes"));

            this.vista.getTcPromoTipo().setCellValueFactory(new PropertyValueFactory<>("tipo"));
            this.vista.getTcPromoTitulo().setCellValueFactory(new PropertyValueFactory<>("titulo"));
            this.vista.getTcPromoDetalle().setCellValueFactory(new PropertyValueFactory<>("detalle"));
            this.vista.getTcPromoPrecio().setCellValueFactory(new PropertyValueFactory<>("precioCombo"));
            this.vista.getTcPromoJustificacion().setCellValueFactory(new PropertyValueFactory<>("justificacion"));

            this.vista.getTcPromoTipo().setCellFactory(col -> new TableCell<PromocionSugerida, String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setStyle("");
                    } else {
                        setText(item);
                        if ("COMBO".equalsIgnoreCase(item)) {
                            setStyle("-fx-font-weight: 800; -fx-text-fill: #059669; -fx-alignment: CENTER;");
                        } else if ("2X1".equalsIgnoreCase(item)) {
                            setStyle("-fx-font-weight: 800; -fx-text-fill: #dc2626; -fx-alignment: CENTER;");
                        } else if ("DESCUENTO".equalsIgnoreCase(item)) {
                            setStyle("-fx-font-weight: 800; -fx-text-fill: #7c3aed; -fx-alignment: CENTER;");
                        } else {
                            setStyle("-fx-font-weight: 700; -fx-text-fill: #1d4ed8; -fx-alignment: CENTER;");
                        }
                    }
                }
            });

            this.vista.getTcPromoPrecio().setCellFactory(col -> new TableCell<PromocionSugerida, String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null || item.trim().isEmpty()) {
                        setText(null);
                        setStyle("");
                    } else if ("0".equals(item.trim()) || "0.00".equals(item.trim())) {
                        setText("Directo en Caja");
                        setStyle("-fx-text-fill: #64748b; -fx-alignment: CENTER-RIGHT; -fx-font-weight: 700;");
                    } else {
                        setText(formatearMonedaTexto(item));
                        setStyle("-fx-font-weight: 800; -fx-text-fill: #0f172a; -fx-alignment: CENTER-RIGHT;");
                    }
                }
            });

            this.vista.getTPromosSugeridas().setItems(listapromociones.obtenerTodos());
        }

        // 6. Tablas de Categorías y Subcategorías
        if (this.vista.getTCategorias() != null) {
            this.vista.getTCategorias().setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
            this.vista.getTcCatId().setCellValueFactory(new PropertyValueFactory<>("idCategoria"));
            this.vista.getTcCatNom().setCellValueFactory(new PropertyValueFactory<>("nombre"));
            this.vista.getTcCatDesc().setCellValueFactory(new PropertyValueFactory<>("descripcion"));
            this.vista.getTcCatEstado().setCellValueFactory(new PropertyValueFactory<>("estado"));
            this.vista.getTCategorias().setItems(listacategoria.obtenerTodos());
        }
        if (this.vista.getTSubcategorias() != null) {
            this.vista.getTSubcategorias().setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
            this.vista.getTcSubId().setCellValueFactory(new PropertyValueFactory<>("idSubcategoria"));
            this.vista.getTcSubCatNom().setCellValueFactory(new PropertyValueFactory<>("nombreCategoria"));
            this.vista.getTcSubNom().setCellValueFactory(new PropertyValueFactory<>("nombre"));
            this.vista.getTcSubEstado().setCellValueFactory(new PropertyValueFactory<>("estado"));
            this.vista.getTSubcategorias().setItems(listasubcategoria.obtenerTodos());
        }

        // 7. Tablas de Devoluciones
        if (this.vista.getTVentasDev() != null) {
            this.vista.getTVentasDev().setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
            this.vista.getTcVenFolio().setCellValueFactory(new PropertyValueFactory<>("folio"));
            this.vista.getTcVenFecha().setCellValueFactory(new PropertyValueFactory<>("fechaHora"));
            this.vista.getTcVenTotal().setCellValueFactory(new PropertyValueFactory<>("total"));
            this.vista.getTcVenMetodo().setCellValueFactory(new PropertyValueFactory<>("metodoPago"));
            this.vista.getTcVenEstado().setCellValueFactory(new PropertyValueFactory<>("estado"));
            this.vista.getTVentasDev().setItems(listaventas.obtenerTodos());
        }
        if (this.vista.getTDetalleVentaDev() != null) {
            this.vista.getTDetalleVentaDev().setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
            this.vista.getTcDetCod().setCellValueFactory(new PropertyValueFactory<>("codigoBarras"));
            this.vista.getTcDetProd().setCellValueFactory(new PropertyValueFactory<>("nombre"));
            this.vista.getTcDetCant().setCellValueFactory(new PropertyValueFactory<>("cantidad"));
            this.vista.getTcDetPrecio().setCellValueFactory(new PropertyValueFactory<>("precioUnitario"));
            this.vista.getTcDetSub().setCellValueFactory(new PropertyValueFactory<>("subtotal"));
            this.vista.getTDetalleVentaDev().setItems(listadetalledev.obtenerTodos());
        }
        if (this.vista.getTDevolucionesHist() != null) {
            this.vista.getTDevolucionesHist().setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
            this.vista.getTcDevId().setCellValueFactory(new PropertyValueFactory<>("idDevolucion"));
            this.vista.getTcDevFolio().setCellValueFactory(new PropertyValueFactory<>("folioVenta"));
            this.vista.getTcDevTipo().setCellValueFactory(new PropertyValueFactory<>("tipoDevolucion"));
            this.vista.getTcDevProd().setCellValueFactory(new PropertyValueFactory<>("producto"));
            this.vista.getTcDevMonto().setCellValueFactory(new PropertyValueFactory<>("montoReembolsado"));
            this.vista.getTDevolucionesHist().setItems(listadevoluciones.obtenerTodos());
        }
    }

    private void configurarEventos() {
        // FLUJO POR FASES CON TECLA ENTER:
        // Fase 1: Escaneo activo. Si tiene código -> agrega. Si está vacío -> avanza a Fase 2 (Pago)
        this.vista.getTxtCodigoVenta().setOnAction(e -> {
            String cod = this.vista.getTxtCodigoVenta().getText().trim();
            if (!cod.isEmpty()) {
                agregarProductoAlCarrito();
            } else {
                if (listacarrito.cantidad() > 0) {
                    this.vista.getTxtMontoRecibido().requestFocus();
                    this.vista.getTxtMontoRecibido().selectAll();
                } else {
                    mostrarAlerta("Ticket Vacío", "Escanee o ingrese al menos un producto antes de cobrar.");
                }
            }
        });
        this.vista.getBtnAgregarCarrito().setOnAction(e -> agregarProductoAlCarrito());

        // Fase 2: Monto recibido. Al dar Enter calcula cambio y avanza a Fase 3 (Confirmar cobro)
        this.vista.getTxtMontoRecibido().setOnAction(e -> {
            String rec = this.vista.getTxtMontoRecibido().getText().trim();
            if (rec.isEmpty()) {
                this.vista.getTxtMontoRecibido().setText(String.format(Locale.US, "%.2f", totalVentaActual));
            }
            actualizarCambioEnVivo();
            Double pagado = parseDoubleSeguro(this.vista.getTxtMontoRecibido().getText());
            if (pagado != null && pagado >= totalVentaActual) {
                this.vista.getBtnCobrar().requestFocus();
            } else {
                mostrarAlerta("Monto Insuficiente", "El dinero recibido es menor al total del ticket.");
            }
        });

        // Buscador dinámico y filtros directos a BD en catálogo de productos
        if (this.vista.getTxtBuscarCatalogo() != null) {
            this.vista.getTxtBuscarCatalogo().textProperty().addListener((obs, ant, txt) -> aplicarFiltrosCatalogo());
        }
        if (this.vista.getCbFiltroCat() != null) {
            this.vista.getCbFiltroCat().valueProperty().addListener((obs, ant, catSel) -> {
                String idCat = (catSel != null && catSel.getIdCategoria() != null) ? catSel.getIdCategoria() : "0";
                actualizarComboSubcategoriasFiltro(idCat);
                aplicarFiltrosCatalogo();
            });
        }
        if (this.vista.getCbFiltroSubcat() != null) {
            this.vista.getCbFiltroSubcat().valueProperty().addListener((obs, ant, subSel) -> aplicarFiltrosCatalogo());
        }
        if (this.vista.getCbFiltroEstado() != null) {
            this.vista.getCbFiltroEstado().valueProperty().addListener((obs, ant, est) -> aplicarFiltrosCatalogo());
        }
        if (this.vista.getBtnAlertaStockBajo() != null) {
            this.vista.getBtnAlertaStockBajo().setOnAction(e -> {
                filtroSoloBajoStock = !filtroSoloBajoStock;
                this.vista.getBtnAlertaStockBajo().setStyle(filtroSoloBajoStock
                        ? "-fx-background-color: #dc2626; -fx-text-fill: white; -fx-font-weight: 800;" : "");
                aplicarFiltrosCatalogo();
            });
        }
        if (this.vista.getCbProdCat() != null) {
            this.vista.getCbProdCat().valueProperty().addListener((obs, ant, catSel) -> filtrarSubcategoriasEnFormulario(catSel));
        }
        if (this.vista.getBtnBajaLogicaProd() != null) {
            this.vista.getBtnBajaLogicaProd().setOnAction(e -> alternarBajaLogicaProducto());
        }
        if (this.vista.getBtnCambiarImagenCat() != null) {
            this.vista.getBtnCambiarImagenCat().setOnAction(e -> seleccionarImagenParaCatalogo());
        }
        if (this.vista.getBtnSeleccionarImagenProd() != null) {
            this.vista.getBtnSeleccionarImagenProd().setOnAction(e -> seleccionarImagenParaFormulario());
        }

        // Auto-llenado en Alta de Producto al escanear código (excepto cantidad)
        this.vista.getTxtProdCodigo().setOnAction(e -> autollenarFormularioPorCodigo());
        this.vista.getTxtProdCodigo().focusedProperty().addListener((obs, ant, tieneFoco) -> {
            if (!tieneFoco) autollenarFormularioPorCodigo();
        });
        if (this.vista.getTxtProdStockAct() != null) {
            this.vista.getTxtProdStockAct().setOnAction(e -> guardarProducto());
        }
        if (this.vista.getBtnLimpiarFormProd() != null) {
            this.vista.getBtnLimpiarFormProd().setOnAction(e -> limpiarFormularioProducto());
        }

        // Botones de Billetes Rápidos
        this.vista.getBtnCashExacto().setOnAction(e -> {
            if (totalVentaActual > 0) {
                this.vista.getTxtMontoRecibido().setText(String.format(Locale.US, "%.2f", totalVentaActual));
            }
        });
        this.vista.getBtnCash50().setOnAction(e -> this.vista.getTxtMontoRecibido().setText("50.00"));
        this.vista.getBtnCash100().setOnAction(e -> this.vista.getTxtMontoRecibido().setText("100.00"));
        this.vista.getBtnCash200().setOnAction(e -> this.vista.getTxtMontoRecibido().setText("200.00"));
        this.vista.getBtnCash500().setOnAction(e -> this.vista.getTxtMontoRecibido().setText("500.00"));

        // Quitar y limpiar carrito
        this.vista.getBtnQuitarCarrito().setOnAction(e -> {
            DetalleVenta seleccionado = this.vista.getTCarrito().getSelectionModel().getSelectedItem();
            if (seleccionado != null) {
                listacarrito.eliminar(seleccionado);
                recalcularTotalCarrito();
            }
        });

        this.vista.getBtnLimpiarCarrito().setOnAction(e -> {
            listacarrito.obtenerTodos().clear();
            this.vista.getTxtMontoRecibido().clear();
            recalcularTotalCarrito();
        });

        // Cálculo dinámico de cambio
        this.vista.getTxtMontoRecibido().textProperty().addListener((obs, anterior, nuevo) -> actualizarCambioEnVivo());

        // Si cambia el método de pago a TRANSFERENCIA y hay total, reflejar cambio 0
        this.vista.getCbMetodoPago().valueProperty().addListener((obs, ant, nuevo) -> actualizarCambioEnVivo());

        // Cobrar venta
        this.vista.getBtnCobrar().setOnAction(e -> realizarCobro());

        // Selección en tabla de productos
        this.vista.getTProductos().getSelectionModel().selectedItemProperty().addListener((obs, ant, fila) -> {
            if (fila != null) {
                cargarProductoEnFormulario(fila);
            }
        });

        // Botón abrir vista cliente en navegador
        this.vista.getBtnAbrirUrlCliente().setOnAction(e -> {
            try {
                String url = this.vista.getLblUrlCliente().getText();
                if (url != null && url.startsWith("http")) {
                    Desktop.getDesktop().browse(new URI(url));
                }
            } catch (Exception ex) {
                mostrarAlerta("Error", "No se pudo abrir el navegador: " + ex.getMessage());
            }
        });

        // Guardar y modificar producto
        this.vista.getBtnGuardarProd().setOnAction(e -> guardarProducto());
        this.vista.getBtnActualizarProd().setOnAction(e -> modificarProducto());

        // Registrar inconsistencia / merma / ajuste
        this.vista.getBtnRegistrarMovimiento().setOnAction(e -> registrarInconsistencia());

        // Cálculo dinámico de diferencia en corte de caja
        this.vista.getTxtDineroRealCaja().textProperty().addListener((obs, ant, nuevo) -> actualizarDiferenciaCorteEnVivo());

        // Cerrar corte de turno
        this.vista.getBtnCerrarTurno().setOnAction(e -> cerrarCorteTurno());

        // Impresión física de etiquetas y códigos QR para anaqueles y rollo térmico
        if (this.vista.getBtnImprimirPlanilla() != null) {
            this.vista.getBtnImprimirPlanilla().setOnAction(e -> imprimirPlanillaCarta());
        }
        if (this.vista.getBtnImprimirEtiqueta() != null) {
            this.vista.getBtnImprimirEtiqueta().setOnAction(e -> imprimirEtiquetaIndividual());
        }
        if (this.vista.getBtnImprimirTicket() != null) {
            this.vista.getBtnImprimirTicket().setOnAction(e -> imprimirRolloTermico());
        }

        // Publicación de promociones vigentes al portal web y códigos QR
        if (this.vista.getBtnAplicarPromosIA() != null) {
            this.vista.getBtnAplicarPromosIA().setOnAction(e -> aplicarPromocionesAlSistema());
        }

        // Acciones para Modificación Rápida de Precio y Stock en Tiempo Real
        if (this.vista.getBtnConfirmarCambioRapido() != null) {
            this.vista.getBtnConfirmarCambioRapido().setOnAction(e -> confirmarCambioRapido());
        }
        if (this.vista.getTxtEditPrecioVenta() != null) {
            this.vista.getTxtEditPrecioVenta().setOnAction(e -> confirmarCambioRapido());
        }
        if (this.vista.getTxtEditStock() != null) {
            this.vista.getTxtEditStock().setOnAction(e -> confirmarCambioRapido());
        }
        if (this.vista.getTxtEditPrecioCompra() != null) {
            this.vista.getTxtEditPrecioCompra().setOnAction(e -> confirmarCambioRapido());
        }

        // Impresión térmica del QR seleccionado individualmente
        if (this.vista.getBtnImprimirTicketSeleccionado() != null) {
            this.vista.getBtnImprimirTicketSeleccionado().setOnAction(e -> imprimirTicketTermicoIndividual());
        }

        // Configuración y eventos para Promociones al gusto del vendedor
        if (this.vista.getCbPromoTipo() != null) {
            this.vista.getCbPromoTipo().setItems(FXCollections.observableArrayList(
                "COMBO", "2X1", "3X2", "DESCUENTO", "PRECIO ESPECIAL", "LIQUIDACIÓN"
            ));
            this.vista.getCbPromoTipo().getSelectionModel().selectFirst();
            this.vista.getCbPromoTipo().valueProperty().addListener((obs, ant, nuevo) -> actualizarCamposComboDinamico());
        }
        if (this.vista.getCbPromoProducto() != null) {
            this.vista.getCbPromoProducto().setItems(listaproducto.obtenerTodos());
            this.vista.getCbPromoProducto().valueProperty().addListener((obs, ant, nuevo) -> actualizarCamposComboDinamico());
        }
        if (this.vista.getCbPromoProducto2() != null) {
            this.vista.getCbPromoProducto2().setItems(listaproducto.obtenerTodos());
            this.vista.getCbPromoProducto2().valueProperty().addListener((obs, ant, nuevo) -> actualizarCamposComboDinamico());
        }
        if (this.vista.getTxtPromoPrecioExtra() != null) {
            this.vista.getTxtPromoPrecioExtra().textProperty().addListener((obs, ant, nuevo) -> actualizarCamposComboDinamico());
        }
        if (this.vista.getTPromosSugeridas() != null) {
            this.vista.getTPromosSugeridas().getSelectionModel().selectedItemProperty().addListener((obs, ant, sel) -> {
                if (sel != null) cargarPromocionEnFormulario(sel);
            });
        }
        if (this.vista.getBtnCrearPromo() != null) {
            this.vista.getBtnCrearPromo().setOnAction(e -> crearPromocionPersonalizada());
        }
        if (this.vista.getBtnModificarPromo() != null) {
            this.vista.getBtnModificarPromo().setOnAction(e -> modificarPromocionSeleccionada());
        }
        if (this.vista.getBtnLimpiarPromo() != null) {
            this.vista.getBtnLimpiarPromo().setOnAction(e -> limpiarFormularioPromocion());
        }
        if (this.vista.getBtnEliminarPromo() != null) {
            this.vista.getBtnEliminarPromo().setOnAction(e -> eliminarPromocionSeleccionada());
        }
        if (this.vista.getBtnGenerarIA() != null) {
            this.vista.getBtnGenerarIA().setOnAction(e -> generarPromocionesConIA());
        }

        // Categorías y Subcategorías CRUD
        if (this.vista.getTCategorias() != null) {
            this.vista.getTCategorias().getSelectionModel().selectedItemProperty().addListener((obs, a, c) -> {
                if (c != null) {
                    this.vista.getTxtCatNom().setText(c.getNombre());
                    this.vista.getTxtCatDesc().setText(c.getDescripcion());
                }
            });
        }
        if (this.vista.getBtnGuardarCat() != null) this.vista.getBtnGuardarCat().setOnAction(e -> guardarCategoria());
        if (this.vista.getBtnModificarCat() != null) this.vista.getBtnModificarCat().setOnAction(e -> modificarCategoria());
        if (this.vista.getBtnBajaCat() != null) this.vista.getBtnBajaCat().setOnAction(e -> alternarBajaCategoria());

        if (this.vista.getTSubcategorias() != null) {
            this.vista.getTSubcategorias().getSelectionModel().selectedItemProperty().addListener((obs, a, s) -> {
                if (s != null) {
                    this.vista.getTxtSubcatNom().setText(s.getNombre());
                    this.vista.getTxtSubcatDesc().setText(s.getDescripcion());
                    for (Categoria c : listacategoria.obtenerTodos()) {
                        if (c.getIdCategoria().equals(s.getIdCategoria())) {
                            this.vista.getCbSubcatPadre().setValue(c);
                            break;
                        }
                    }
                }
            });
        }
        if (this.vista.getBtnGuardarSubcat() != null) this.vista.getBtnGuardarSubcat().setOnAction(e -> guardarSubcategoria());
        if (this.vista.getBtnModificarSubcat() != null) this.vista.getBtnModificarSubcat().setOnAction(e -> modificarSubcategoria());
        if (this.vista.getBtnBajaSubcat() != null) this.vista.getBtnBajaSubcat().setOnAction(e -> alternarBajaSubcategoria());

        // Devoluciones
        if (this.vista.getBtnBuscarVentaDev() != null) {
            this.vista.getBtnBuscarVentaDev().setOnAction(e -> buscarVentaParaDevolucion());
        }
        if (this.vista.getTxtBuscarFolioDev() != null) {
            this.vista.getTxtBuscarFolioDev().setOnAction(e -> buscarVentaParaDevolucion());
        }
        if (this.vista.getTVentasDev() != null) {
            this.vista.getTVentasDev().getSelectionModel().selectedItemProperty().addListener((obs, a, v) -> {
                if (v != null) cargarDetalleVentaParaDevolucion(v.getFolio());
            });
        }
        if (this.vista.getBtnDevolucionParcial() != null) {
            this.vista.getBtnDevolucionParcial().setOnAction(e -> procesarDevolucion(false));
        }
        if (this.vista.getBtnDevolucionTotal() != null) {
            this.vista.getBtnDevolucionTotal().setOnAction(e -> procesarDevolucion(true));
        }

        // Reportes JasperReports
        if (this.vista.getBtnGenerarPreviewRep() != null) {
            this.vista.getBtnGenerarPreviewRep().setOnAction(e -> generarVistaPreviaJasper());
        }
        if (this.vista.getBtnExportarPdfRep() != null) {
            this.vista.getBtnExportarPdfRep().setOnAction(e -> exportarPdfJasper());
        }
        if (this.vista.getBtnAbrirVisorJasper() != null) {
            this.vista.getBtnAbrirVisorJasper().setOnAction(e -> abrirVisorNativoJasper());
        }
        if (this.vista.getBtnPagAntRep() != null) {
            this.vista.getBtnPagAntRep().setOnAction(e -> mostrarPaginaJasper(paginaActualJasper - 1));
        }
        if (this.vista.getBtnPagSigRep() != null) {
            this.vista.getBtnPagSigRep().setOnAction(e -> mostrarPaginaJasper(paginaActualJasper + 1));
        }
    }

    private void cargarProductoEnFormulario(Producto fila) {
        this.vista.getTxtProdCodigo().setText(fila.getCodigoBarras());
        this.vista.getTxtProdQrId().setText(fila.getCodigoQr());
        this.vista.getTxtProdNom().setText(fila.getNombre());
        this.vista.getTxtProdCont().setText(fila.getContenidoNeto());
        this.vista.getTxtProdCompra().setText(fila.getPrecioCompra());
        this.vista.getTxtProdVenta().setText(fila.getPrecioVenta());
        this.vista.getTxtProdStockAct().setText(fila.getStockActual());
        this.vista.getTxtProdStockMin().setText(fila.getStockMinimo());

        // Actualizar barra de edición rápida de precio y existencias en tiempo real
        if (this.vista.getLblEditProductoNom() != null) {
            this.vista.getLblEditProductoNom().setText(fila.getNombre());
        }
        if (this.vista.getTxtEditPrecioVenta() != null) {
            this.vista.getTxtEditPrecioVenta().setText(fila.getPrecioVenta());
        }
        if (this.vista.getTxtEditStock() != null) {
            this.vista.getTxtEditStock().setText(fila.getStockActual());
        }
        if (this.vista.getTxtEditPrecioCompra() != null) {
            this.vista.getTxtEditPrecioCompra().setText(fila.getPrecioCompra());
        }
        if (this.vista.getLblStatusCambioRapido() != null) {
            this.vista.getLblStatusCambioRapido().setText("● Listo para modificar. Pulsa ENTER para confirmar el cambio");
            this.vista.getLblStatusCambioRapido().setStyle("-fx-text-fill: #0369a1;");
        }

        // Seleccionar categoría y subcategoría correspondiente en el ComboBox
        for (Categoria c : listacategoria.obtenerTodos()) {
            if (c.getNombre() != null && c.getNombre().equalsIgnoreCase(fila.getCategoria())) {
                this.vista.getCbProdCat().setValue(c);
                filtrarSubcategoriasEnFormulario(c);
                break;
            }
        }
        if (this.vista.getCbProdSubcat() != null && fila.getSubcategoria() != null) {
            for (Subcategoria s : this.vista.getCbProdSubcat().getItems()) {
                if (s.getNombre() != null && s.getNombre().equalsIgnoreCase(fila.getSubcategoria())) {
                    this.vista.getCbProdSubcat().setValue(s);
                    break;
                }
            }
        }

        imagenTemporalForm = (fila.getImagen() != null) ? fila.getImagen() : "";
        mostrarImagenProducto(this.vista.getImgProductoCatalogo(), fila.getImagen());
        mostrarImagenProducto(this.vista.getImgProductoForm(), fila.getImagen());

        actualizarVistaQR(fila.getCodigoQr(), fila.getNombre(), fila.getContenidoNeto(), fila.getPrecioVenta());
    }

    private void actualizarVistaQR(String codigoQr, String nombre, String contenido, String precioVenta) {
        String urlQR = ServidorQR.obtenerUrlProducto(codigoQr);
        this.vista.getLblUrlCliente().setText(urlQR);
        WritableImage qrImg = GeneradorQR.generarCodigoQR(urlQR, 180, 180);
        this.vista.getImgCodigoQR().setImage(qrImg);

        if (this.vista.getLblQrNombrePreview() != null) {
            String titulo = (nombre != null ? nombre : "Producto")
                    + (contenido != null && !contenido.trim().isEmpty() ? " · " + contenido.trim() : "");
            this.vista.getLblQrNombrePreview().setText(titulo);
        }
        if (this.vista.getLblQrPrecioPreview() != null) {
            this.vista.getLblQrPrecioPreview().setText(formatearMonedaTexto(precioVenta));
        }
    }

    private void actualizarEtiquetasTiles() {
        // En esta versión se removieron los mosaicos de distracción en POS para mantener
        // una interfaz limpia y libre de confusiones para el cajero.
    }

    public void agregarPorCodigo(String codigo) {
        this.vista.getTxtCodigoVenta().setText(codigo);
        agregarProductoAlCarrito();
    }

    private void agregarProductoAlCarrito() {
        String codigoRaw = this.vista.getTxtCodigoVenta().getText().trim();
        if (codigoRaw.isEmpty()) return;

        Producto encontrado = buscarProductoEnCatalogo(codigoRaw);

        if (encontrado == null) {
            String codigoLimpio = normalizarCodigoEscaneado(codigoRaw);
            Producto nuevoRegistrado = solicitarRegistroRapidoProducto(codigoLimpio);
            if (nuevoRegistrado != null) {
                encontrado = nuevoRegistrado;
            } else {
                return;
            }
        }

        if ("0".equals(encontrado.getEstado())) {
            mostrarAlerta("Producto Inactivo (Baja Lógica)", "El producto '" + encontrado.getNombre() + "' está dado de baja. Reactívelo en el catálogo si desea venderlo.");
            return;
        }

        int cantidad;
        try {
            cantidad = Integer.parseInt(this.vista.getTxtCantidadVenta().getText().trim());
        } catch (NumberFormatException ex) {
            mostrarAlerta("Cantidad Inválida", "Ingrese un número entero mayor a 0 en cantidad.");
            return;
        }

        if (cantidad <= 0) {
            mostrarAlerta("Cantidad Inválida", "La cantidad debe ser mayor a 0.");
            return;
        }

        int stockActual = parseEnteroSeguro(encontrado.getStockActual(), 0);
        int cantidadYaEnCarrito = 0;
        DetalleVenta itemExistente = null;
        for (DetalleVenta item : listacarrito.obtenerTodos()) {
            if (item.getIdProducto().equals(encontrado.getIdProducto())) {
                cantidadYaEnCarrito = item.getCantidad();
                itemExistente = item;
                break;
            }
        }

        if (stockActual < (cantidadYaEnCarrito + cantidad)) {
            int disponibles = Math.max(stockActual - cantidadYaEnCarrito, 0);
            mostrarAlerta(
                    "Stock Insuficiente",
                    "Solo quedan " + stockActual + " piezas en inventario"
                            + (cantidadYaEnCarrito > 0
                                ? " (ya tienes " + cantidadYaEnCarrito + " en el carrito; puedes agregar " + disponibles + " más)."
                                : ".")
            );
            return;
        }

        Double precio = parseDoubleSeguro(encontrado.getPrecioVenta());
        if (precio == null || precio < 0) {
            mostrarAlerta("Precio Inválido", "El producto '" + encontrado.getNombre() + "' no tiene un precio de venta válido.");
            return;
        }

        if (itemExistente != null) {
            itemExistente.setPrecioUnitario(precio);
            itemExistente.setCantidad(itemExistente.getCantidad() + cantidad);
            this.vista.getTCarrito().refresh();
        } else {
            DetalleVenta nuevoItem = new DetalleVenta(
                    encontrado.getIdProducto(),
                    encontrado.getCodigoBarras(),
                    encontrado.getNombre(),
                    cantidad,
                    precio
            );
            listacarrito.agregar(nuevoItem);
        }

        this.vista.getTxtCodigoVenta().clear();
        this.vista.getTxtCantidadVenta().setText("1");
        this.vista.getTxtCodigoVenta().requestFocus();
        recalcularTotalCarrito();
    }

    private void recalcularTotalCarrito() {
        // 1. Restablecer el subtotal regular de cada partida en el carrito
        for (DetalleVenta item : listacarrito.obtenerTodos()) {
            item.setSubtotal(item.getCantidad() * item.getPrecioUnitario());
        }

        double totalDescuentoPromos = 0.0;
        StringBuilder sbAvisos = new StringBuilder();

        // 2. Aplicar cada promoción activa del sistema sobre el carrito
        if (listapromociones != null && listapromociones.cantidad() > 0) {
            for (PromocionSugerida promo : listapromociones.obtenerTodos()) {
                String tipo = (promo.getTipo() != null) ? promo.getTipo().trim().toUpperCase() : "";
                String[] prodsAfectados = promo.getCodigosArray();
                if (prodsAfectados.length == 0) continue;

                if ("COMBO".equals(tipo)) {
                    if (prodsAfectados.length >= 2) {
                        DetalleVenta itemA = buscarItemEnCarrito(prodsAfectados[0]);
                        DetalleVenta itemB = buscarItemEnCarrito(prodsAfectados[1]);
                        if (itemA != null && itemB != null && itemA != itemB) {
                            int pares = Math.min(itemA.getCantidad(), itemB.getCantidad());
                            if (pares > 0) {
                                double regularPair = itemA.getPrecioUnitario() + itemB.getPrecioUnitario();
                                double precioCombo = promo.getPrecioNumerico();
                                if (precioCombo > 0 && precioCombo < regularPair) {
                                    double ahorroPorPar = regularPair - precioCombo;
                                    double ahorroTotal = Math.round(ahorroPorPar * pares * 100.0) / 100.0;
                                    totalDescuentoPromos += ahorroTotal;
                                    itemB.setSubtotal(Math.max(0.0, itemB.getSubtotal() - ahorroTotal));
                                    if (sbAvisos.length() > 0) sbAvisos.append(" • ");
                                    sbAvisos.append(promo.getTitulo()).append(" (-$").append(df.format(ahorroTotal)).append(")");
                                }
                            }
                        }
                    }
                } else if ("2X1".equals(tipo)) {
                    for (String cod : prodsAfectados) {
                        DetalleVenta item = buscarItemEnCarrito(cod);
                        if (item != null) {
                            int gratis = item.getCantidad() / 2;
                            if (gratis > 0) {
                                double ahorro = Math.round(gratis * item.getPrecioUnitario() * 100.0) / 100.0;
                                totalDescuentoPromos += ahorro;
                                item.setSubtotal(Math.max(0.0, item.getSubtotal() - ahorro));
                                if (sbAvisos.length() > 0) sbAvisos.append(" • ");
                                sbAvisos.append("2x1 ").append(item.getNombre()).append(" (-$").append(df.format(ahorro)).append(")");
                            }
                        }
                    }
                } else if ("3X2".equals(tipo)) {
                    for (String cod : prodsAfectados) {
                        DetalleVenta item = buscarItemEnCarrito(cod);
                        if (item != null) {
                            int gratis = item.getCantidad() / 3;
                            if (gratis > 0) {
                                double ahorro = Math.round(gratis * item.getPrecioUnitario() * 100.0) / 100.0;
                                totalDescuentoPromos += ahorro;
                                item.setSubtotal(Math.max(0.0, item.getSubtotal() - ahorro));
                                if (sbAvisos.length() > 0) sbAvisos.append(" • ");
                                sbAvisos.append("3x2 ").append(item.getNombre()).append(" (-$").append(df.format(ahorro)).append(")");
                            }
                        }
                    }
                } else if ("DESCUENTO".equals(tipo)) {
                    for (String cod : prodsAfectados) {
                        DetalleVenta item = buscarItemEnCarrito(cod);
                        if (item != null) {
                            double precioUnit = item.getPrecioUnitario();
                            double pNum = promo.getPrecioNumerico();
                            double ahorroUnit = 0.0;
                            if (pNum > 0 && pNum < precioUnit) {
                                ahorroUnit = precioUnit - pNum;
                            } else {
                                double pct = extraerPorcentaje(promo.getTitulo() + " " + promo.getDetalle());
                                if (pct > 0) {
                                    ahorroUnit = precioUnit * (pct / 100.0);
                                }
                            }
                            if (ahorroUnit > 0) {
                                double ahorro = Math.round(ahorroUnit * item.getCantidad() * 100.0) / 100.0;
                                totalDescuentoPromos += ahorro;
                                item.setSubtotal(Math.max(0.0, item.getSubtotal() - ahorro));
                                if (sbAvisos.length() > 0) sbAvisos.append(" • ");
                                sbAvisos.append(promo.getTitulo()).append(" (-$").append(df.format(ahorro)).append(")");
                            }
                        }
                    }
                } else if ("PRECIO ESPECIAL".equals(tipo) || "LIQUIDACIÓN".equals(tipo)) {
                    for (String cod : prodsAfectados) {
                        DetalleVenta item = buscarItemEnCarrito(cod);
                        if (item != null) {
                            double precioUnit = item.getPrecioUnitario();
                            double pNum = promo.getPrecioNumerico();
                            if (pNum > 0 && pNum < precioUnit) {
                                double ahorro = Math.round((precioUnit - pNum) * item.getCantidad() * 100.0) / 100.0;
                                totalDescuentoPromos += ahorro;
                                item.setSubtotal(Math.max(0.0, item.getSubtotal() - ahorro));
                                if (sbAvisos.length() > 0) sbAvisos.append(" • ");
                                sbAvisos.append(promo.getTitulo()).append(" (-$").append(df.format(ahorro)).append(")");
                            }
                        }
                    }
                }
            }
        }

        // 3. Sumar subtotales actualizados, IVA (16% desglosado), descuento y total de piezas
        totalVentaActual = 0.0;
        int totalPiezas = 0;
        for (DetalleVenta item : listacarrito.obtenerTodos()) {
            totalVentaActual += item.getSubtotal();
            totalPiezas += item.getCantidad();
        }
        totalVentaActual = Math.round(totalVentaActual * 100.0) / 100.0;
        descuentoPromoActual = Math.round(totalDescuentoPromos * 100.0) / 100.0;
        subtotalBaseActual = Math.round((totalVentaActual / 1.16) * 100.0) / 100.0;
        ivaActual = Math.round((totalVentaActual - subtotalBaseActual) * 100.0) / 100.0;

        this.vista.getLblTotalCobro().setText("$" + df.format(totalVentaActual));
        if (this.vista.getLblSubtotalVenta() != null) {
            this.vista.getLblSubtotalVenta().setText("Subtotal: $" + df.format(subtotalBaseActual));
        }
        if (this.vista.getLblIvaVenta() != null) {
            this.vista.getLblIvaVenta().setText("IVA (16%): $" + df.format(ivaActual));
        }
        if (this.vista.getLblResumenItems() != null) {
            this.vista.getLblResumenItems().setText(totalPiezas == 1 ? "1 artículo" : totalPiezas + " artículos");
        }

        // 4. Mostrar u ocultar la insignia visual de descuento en la tarjeta de total
        if (this.vista.getBoxDescuentoPromo() != null && this.vista.getLblAvisoPromo() != null) {
            if (totalDescuentoPromos > 0.001) {
                this.vista.getBoxDescuentoPromo().setVisible(true);
                this.vista.getBoxDescuentoPromo().setManaged(true);
                this.vista.getLblAvisoPromo().setText("🎉 Promoción aplicada: -$" + df.format(totalDescuentoPromos) + " [" + sbAvisos.toString() + "]");
            } else {
                this.vista.getBoxDescuentoPromo().setVisible(false);
                this.vista.getBoxDescuentoPromo().setManaged(false);
            }
        }

        this.vista.getTCarrito().refresh();
        actualizarCambioEnVivo();
    }

    private DetalleVenta buscarItemEnCarrito(String clave) {
        if (clave == null || clave.trim().isEmpty()) return null;
        String c = clave.trim();
        for (DetalleVenta item : listacarrito.obtenerTodos()) {
            if (c.equalsIgnoreCase(item.getCodigoBarras()) || c.equalsIgnoreCase(item.getIdProducto())) {
                return item;
            }
        }
        Producto prod = buscarProductoEnCatalogo(c);
        if (prod != null) {
            for (DetalleVenta item : listacarrito.obtenerTodos()) {
                if ((prod.getIdProducto() != null && prod.getIdProducto().equalsIgnoreCase(item.getIdProducto()))
                        || (prod.getCodigoBarras() != null && prod.getCodigoBarras().equalsIgnoreCase(item.getCodigoBarras()))) {
                    return item;
                }
            }
        }
        return null;
    }

    private double extraerPorcentaje(String texto) {
        if (texto == null) return 0.0;
        Pattern p = Pattern.compile("(\\d+(\\.\\d+)?)\\s*%");
        Matcher m = p.matcher(texto);
        if (m.find()) {
            try {
                return Double.parseDouble(m.group(1));
            } catch (Exception ignored) {}
        }
        return 0.0;
    }

    private void actualizarCambioEnVivo() {
        String txt = this.vista.getTxtMontoRecibido().getText();
        if (txt == null || txt.trim().isEmpty()) {
            this.vista.getLblCambioCalculado().setText("$0.00");
            return;
        }
        Double pagado = parseDoubleSeguro(txt);
        if (pagado == null) {
            this.vista.getLblCambioCalculado().setText("$0.00");
            return;
        }
        double cambio = pagado - totalVentaActual;
        this.vista.getLblCambioCalculado().setText("$" + df.format(Math.max(cambio, 0.0)));
    }

    private void realizarCobro() {
        if (listacarrito.cantidad() == 0) {
            mostrarAlerta("Carrito Vacío", "No hay productos en el ticket actual.");
            return;
        }

        // Verificar nuevamente existencias antes de confirmar el cobro
        for (DetalleVenta item : listacarrito.obtenerTodos()) {
            Producto prod = buscarProductoPorId(item.getIdProducto());
            int stockActual = (prod != null) ? parseEnteroSeguro(prod.getStockActual(), 0) : 0;
            if (stockActual < item.getCantidad()) {
                mostrarAlerta("Stock Insuficiente", "El producto '" + item.getNombre() + "' solo cuenta con " + stockActual + " piezas.");
                return;
            }
        }

        String metodo = this.vista.getCbMetodoPago().getValue();
        if (metodo == null || metodo.trim().isEmpty()) {
            metodo = "EFECTIVO";
        }

        double montoRecibido;
        String txtRec = this.vista.getTxtMontoRecibido().getText().trim();
        if (txtRec.isEmpty()) {
            montoRecibido = totalVentaActual;
        } else {
            Double parsed = parseDoubleSeguro(txtRec);
            if (parsed == null || parsed < 0) {
                mostrarAlerta("Error en Monto", "Por favor ingrese un monto recibido válido.");
                return;
            }
            montoRecibido = parsed;
        }

        if (montoRecibido + 0.0001 < totalVentaActual) {
            mostrarAlerta("Pago Insuficiente", "El dinero recibido es menor al total del ticket.");
            return;
        }

        double cambio = Math.max(montoRecibido - totalVentaActual, 0.0);
        String fechaAhora = fechaHoraActual();

        // Registrar en BD dentro de una transacción atómica si está conectada
        int folioGenerado = ticketsTurnoActivo + 1;
        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            Connection conn = conexion.getConexion();
            if (conn != null) {
                boolean autoCommitOriginal = conn.getAutoCommit();
                conn.setAutoCommit(false);
                try {
                    BaseDatos bd = new BaseDatos(conn);
                    int folioBd = bd.insertarYObtenerId(
                            "INSERT INTO Ventas (subtotal, iva, descuento, total, monto_pagado, cambio, metodo_pago, estado, id_corte) VALUES (?, ?, ?, ?, ?, ?, ?, 'COMPLETADA', ?)",
                            subtotalBaseActual, ivaActual, descuentoPromoActual, totalVentaActual, montoRecibido, cambio, metodo, idCorteActivo
                    );
                    if (folioBd <= 0) {
                        throw new SQLException("No se pudo generar el folio de venta en SQL Server.");
                    }
                    folioGenerado = folioBd;

                    for (DetalleVenta item : listacarrito.obtenerTodos()) {
                        Producto prod = buscarProductoPorId(item.getIdProducto());
                        int stockAnt = (prod != null) ? parseEnteroSeguro(prod.getStockActual(), 0) : 0;
                        int stockNvo = Math.max(stockAnt - item.getCantidad(), 0);
                        int idProdInt = parseEnteroSeguro(item.getIdProducto(), 0);

                        boolean okDet = bd.ejecutar(
                                "INSERT INTO Detalle_Ventas (folio_venta, id_producto, cantidad, cantidad_devuelta, precio_unitario, subtotal) VALUES (?, ?, ?, 0, ?, ?)",
                                folioGenerado, idProdInt, item.getCantidad(), item.getPrecioUnitario(), item.getSubtotal()
                        );
                        boolean okStock = bd.ejecutar(
                                "UPDATE Productos SET stock_actual = ? WHERE id_producto = ?",
                                stockNvo, idProdInt
                        );
                        boolean okMov = bd.ejecutar(
                                "INSERT INTO Movimientos_Inventario (id_producto, tipo_movimiento, cantidad, stock_anterior, stock_nuevo, motivo, folio_venta) VALUES (?, 'SALIDA_VENTA', ?, ?, ?, ?, ?)",
                                idProdInt, item.getCantidad(), stockAnt, stockNvo, "Venta Ticket #" + folioGenerado, folioGenerado
                        );
                        if (!okDet || !okStock || !okMov) {
                            throw new SQLException("Fallo al registrar detalle o descuento de inventario del producto " + item.getNombre());
                        }
                    }

                    boolean okCorte = bd.ejecutar(
                            "UPDATE Cortes_Caja SET total_ventas_sistema = (SELECT ISNULL(SUM(total), 0) FROM Ventas WHERE id_corte = ?) WHERE id_corte = ?",
                            idCorteActivo, idCorteActivo
                    );
                    if (!okCorte) {
                        throw new SQLException("No se pudo actualizar el total de ventas del corte activo.");
                    }

                    conn.commit();
                } catch (SQLException ex) {
                    try {
                        conn.rollback();
                    } catch (SQLException ignored) {}
                    System.err.println("❌ Transacción de venta revertida (rollback): " + ex.getMessage());
                    mostrarAlerta("Error en Base de Datos", "No se pudo completar la venta en SQL Server. Se revirtió la operación para mantener la integridad de los datos.");
                    return;
                } finally {
                    try {
                        conn.setAutoCommit(autoCommitOriginal);
                    } catch (SQLException ignored) {}
                }
            }
        } catch (SQLException ex) {
            System.err.println("❌ Error al manejar la transacción de venta: " + ex.getMessage());
            mostrarAlerta("Error en Base de Datos", "No se pudo iniciar la transacción de cobro: " + ex.getMessage());
            return;
        }

        // Descontar en memoria local y registrar movimiento real en bitácora
        for (DetalleVenta item : listacarrito.obtenerTodos()) {
            Producto prod = buscarProductoPorId(item.getIdProducto());
            if (prod != null) {
                int stockAnt = parseEnteroSeguro(prod.getStockActual(), 0);
                int stockNvo = Math.max(stockAnt - item.getCantidad(), 0);
                prod.setStockActual(String.valueOf(stockNvo));

                MovimientoInventario mov = new MovimientoInventario(
                        String.valueOf(siguienteIdAuditoria()),
                        fechaAhora,
                        prod.getCodigoBarras(),
                        prod.getNombre(),
                        "SALIDA_VENTA",
                        String.valueOf(item.getCantidad()),
                        String.valueOf(stockAnt),
                        String.valueOf(stockNvo),
                        "$0.00",
                        "Venta Ticket #" + folioGenerado + " (" + metodo + ")"
                );
                listaauditoria.agregar(mov);
            }
        }
        this.vista.getTProductos().refresh();
        ServidorQR.sincronizarCatalogoMemoria();
        actualizarBadgeAlertas();
        actualizarEtiquetasTiles();

        ventasSistemaActivo += totalVentaActual;
        if ("EFECTIVO".equalsIgnoreCase(metodo)) {
            ventasEfectivoActivo += totalVentaActual;
        }
        ticketsTurnoActivo++;

        // Generar Ticket de Venta oficial en PDF
        List<DetalleVenta> copiaTicket = new ArrayList<>(listacarrito.obtenerTodos());
        File ticketPdf = GeneradorTicketsPDF.generarTicketVenta(
                folioGenerado, fechaAhora, metodo, copiaTicket,
                subtotalBaseActual, ivaActual, descuentoPromoActual,
                totalVentaActual, montoRecibido, cambio, true
        );

        mostrarAlerta(
                "Cobro Exitoso",
                "✅ Ticket #" + folioGenerado + " Cobrado con Éxito (" + metodo + ")\n\n"
                        + "Subtotal: $" + df.format(subtotalBaseActual)
                        + "\nIVA (16%): $" + df.format(ivaActual)
                        + (descuentoPromoActual > 0.001 ? "\nDescuento Promos: -$" + df.format(descuentoPromoActual) : "")
                        + "\nTotal: $" + df.format(totalVentaActual)
                        + "\nRecibido: $" + df.format(montoRecibido)
                        + "\nCambio: $" + df.format(cambio)
                        + (ticketPdf != null ? "\n\n🧾 Ticket PDF guardado en: " + ticketPdf.getName() : "")
        );

        listacarrito.obtenerTodos().clear();
        this.vista.getTxtCodigoVenta().clear();
        this.vista.getTxtMontoRecibido().clear();
        this.vista.getLblCambioCalculado().setText("$0.00");
        recalcularTotalCarrito();
        actualizarResumenCorte();
        this.vista.getTxtCodigoVenta().requestFocus();
    }

    private void guardarProducto() {
        String codigo = this.vista.getTxtProdCodigo().getText().trim();
        String qr = this.vista.getTxtProdQrId().getText().trim();
        String nombre = this.vista.getTxtProdNom().getText().trim();
        Categoria cat = this.vista.getCbProdCat().getValue();
        String cont = this.vista.getTxtProdCont().getText().trim();
        String compraStr = this.vista.getTxtProdCompra().getText().trim();
        String ventaStr = this.vista.getTxtProdVenta().getText().trim();
        String stockStr = this.vista.getTxtProdStockAct().getText().trim();
        String minStr = this.vista.getTxtProdStockMin().getText().trim();

        if (codigo.isEmpty()) {
            mostrarAlerta("Código Requerido", "Pase el código de barras por el escáner antes de guardar.");
            this.vista.getTxtProdCodigo().requestFocus();
            return;
        }

        if (stockStr.isEmpty()) {
            mostrarAlerta("Cantidad Requerida", "Por favor ingrese la cantidad de piezas recibidas en la tienda y presione ENTER para guardar.");
            this.vista.getTxtProdStockAct().requestFocus();
            return;
        }

        if (nombre.isEmpty() || cat == null || ventaStr.isEmpty()) {
            mostrarAlerta("Datos Incompletos", "Complete al menos código de barras, nombre, categoría y precio de venta.");
            return;
        }

        if (qr.isEmpty()) {
            qr = "PROD_" + codigo;
            this.vista.getTxtProdQrId().setText(qr);
        }

        for (Producto p : listaproducto.obtenerTodos()) {
            if (p.getCodigoBarras().equalsIgnoreCase(codigo)) {
                mostrarAlerta("Código Duplicado", "Ya existe un producto con el código de barras '" + codigo + "'. Use 'Modificar' para actualizarlo.");
                return;
            }
            if (p.getCodigoQr() != null && p.getCodigoQr().equalsIgnoreCase(qr)) {
                mostrarAlerta("QR Duplicado", "Ya existe un producto con el ID QR '" + qr + "'.");
                return;
            }
        }

        Double precioCompra = compraStr.isEmpty() ? 0.0 : parseDoubleSeguro(compraStr);
        Double precioVenta = parseDoubleSeguro(ventaStr);
        Integer stockActual = stockStr.isEmpty() ? 0 : parseEnteroNullable(stockStr);
        Integer stockMinimo = minStr.isEmpty() ? 5 : parseEnteroNullable(minStr);

        if (precioCompra == null || precioCompra < 0 || precioVenta == null || precioVenta < 0) {
            mostrarAlerta("Precios Inválidos", "Ingrese precios numéricos mayores o iguales a 0.");
            return;
        }
        if (stockActual == null || stockActual < 0 || stockMinimo == null || stockMinimo < 0) {
            mostrarAlerta("Stock Inválido", "Ingrese cantidades enteras mayores o iguales a 0 en stock actual y mínimo.");
            return;
        }

        String pCompraFmt = String.format(Locale.US, "%.2f", precioCompra);
        String pVentaFmt = String.format(Locale.US, "%.2f", precioVenta);
        int idNuevo = siguienteIdProducto();
        Subcategoria sub = (this.vista.getCbProdSubcat() != null) ? this.vista.getCbProdSubcat().getValue() : null;
        String idSubStr = (sub != null && sub.getIdSubcategoria() != null) ? sub.getIdSubcategoria() : "1";
        String nomSubStr = (sub != null && sub.getNombre() != null) ? sub.getNombre() : "General";
        String imgGuardar = (imagenTemporalForm != null && !imagenTemporalForm.isEmpty()) ? imagenTemporalForm : "";

        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            if (conexion.getConexion() != null) {
                BaseDatos bd = new BaseDatos(conexion.getConexion());
                int idBd = bd.insertarYObtenerId(
                        "INSERT INTO Productos (codigo_barras, codigo_qr, nombre, descripcion, contenido_neto, precio_compra, precio_venta, stock_actual, stock_minimo, estado, imagen, id_categoria, id_subcategoria) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 1, ?, ?, ?)",
                        codigo, qr, nombre, nombre, cont, precioCompra, precioVenta, stockActual, stockMinimo, imgGuardar, parseEnteroSeguro(cat.getIdCategoria(), 1), parseEnteroSeguro(idSubStr, 1)
                );
                if (idBd > 0) {
                    idNuevo = idBd;
                }
            }
        }

        Producto nuevo = new Producto(
                String.valueOf(idNuevo), codigo, qr, nombre, cont, cat.getNombre(),
                pCompraFmt, pVentaFmt, String.valueOf(stockActual), String.valueOf(stockMinimo), "1", nombre,
                cat.getIdCategoria(), idSubStr, nomSubStr, imgGuardar
        );
        listaproducto.agregar(nuevo);
        ServidorQR.sincronizarCatalogoMemoria();
        sincronizarProductosJsonEnDisco();
        actualizarBadgeAlertas();
        this.vista.getTProductos().getSelectionModel().select(nuevo);
        actualizarEtiquetasTiles();
        actualizarVistaQR(qr, nombre, cont, pVentaFmt);
        mostrarAlerta("Éxito", "✅ ¡Producto '" + nombre + "' registrado con éxito!\n\n"
                + "Código de barras: " + codigo + "\n"
                + "Identificador QR: " + qr + "\n"
                + "Stock ingresado: " + stockActual + " piezas\n"
                + "Precio de venta: $" + pVentaFmt + "\n\n"
                + "El código QR ha sido generado y el producto ya está visible en el catálogo y portal web.");
        limpiarFormularioProducto();
        this.vista.getTxtProdCodigo().requestFocus();
    }

    private void modificarProducto() {
        String codigo = this.vista.getTxtProdCodigo().getText().trim();
        String qr = this.vista.getTxtProdQrId().getText().trim();
        String nombre = this.vista.getTxtProdNom().getText().trim();
        Categoria cat = this.vista.getCbProdCat().getValue();
        String cont = this.vista.getTxtProdCont().getText().trim();
        String compraStr = this.vista.getTxtProdCompra().getText().trim();
        String ventaStr = this.vista.getTxtProdVenta().getText().trim();
        String stockStr = this.vista.getTxtProdStockAct().getText().trim();
        String minStr = this.vista.getTxtProdStockMin().getText().trim();

        if (codigo.isEmpty()) {
            mostrarAlerta("Atención", "Seleccione un producto para modificar.");
            return;
        }

        Producto objetivo = null;
        for (Producto p : listaproducto.obtenerTodos()) {
            if (p.getCodigoBarras().equalsIgnoreCase(codigo)) {
                objetivo = p;
                break;
            }
        }
        if (objetivo == null) {
            mostrarAlerta("Producto No Encontrado", "No existe un producto con el código de barras '" + codigo + "'.");
            return;
        }

        if (nombre.isEmpty() || ventaStr.isEmpty()) {
            mostrarAlerta("Datos Incompletos", "El nombre y el precio de venta son obligatorios.");
            return;
        }

        Double precioCompra = compraStr.isEmpty() ? parseDoubleSeguro(objetivo.getPrecioCompra()) : parseDoubleSeguro(compraStr);
        Double precioVenta = parseDoubleSeguro(ventaStr);
        Integer stockActual = parseEnteroNullable(stockStr);
        Integer stockMinimo = minStr.isEmpty() ? parseEnteroSeguro(objetivo.getStockMinimo(), 5) : parseEnteroNullable(minStr);

        if (precioCompra == null || precioCompra < 0 || precioVenta == null || precioVenta < 0) {
            mostrarAlerta("Precios Inválidos", "Ingrese precios numéricos mayores o iguales a 0.");
            return;
        }
        if (stockActual == null || stockActual < 0 || stockMinimo == null || stockMinimo < 0) {
            mostrarAlerta("Stock Inválido", "Ingrese cantidades enteras mayores o iguales a 0 en stock.");
            return;
        }

        String nuevoQr = qr.isEmpty() ? objetivo.getCodigoQr() : qr;
        for (Producto otro : listaproducto.obtenerTodos()) {
            if (otro != objetivo && otro.getCodigoQr() != null && otro.getCodigoQr().equalsIgnoreCase(nuevoQr)) {
                mostrarAlerta("QR Duplicado", "Otro producto ya utiliza el ID QR '" + nuevoQr + "'.");
                return;
            }
        }

        String pCompraFmt = String.format(Locale.US, "%.2f", precioCompra);
        String pVentaFmt = String.format(Locale.US, "%.2f", precioVenta);

        Subcategoria subMod = (this.vista.getCbProdSubcat() != null) ? this.vista.getCbProdSubcat().getValue() : null;
        objetivo.setCodigoQr(nuevoQr);
        objetivo.setNombre(nombre);
        objetivo.setContenidoNeto(cont);
        if (cat != null) {
            objetivo.setCategoria(cat.getNombre());
            objetivo.setIdCategoria(cat.getIdCategoria());
        }
        if (subMod != null) {
            objetivo.setSubcategoria(subMod.getNombre());
            objetivo.setIdSubcategoria(subMod.getIdSubcategoria());
        }
        if (imagenTemporalForm != null && !imagenTemporalForm.isEmpty()) {
            objetivo.setImagen(imagenTemporalForm);
        }
        objetivo.setPrecioCompra(pCompraFmt);
        objetivo.setPrecioVenta(pVentaFmt);
        objetivo.setStockActual(String.valueOf(stockActual));
        objetivo.setStockMinimo(String.valueOf(stockMinimo));
        this.vista.getTProductos().refresh();
        ServidorQR.sincronizarCatalogoMemoria();
        sincronizarProductosJsonEnDisco();
        actualizarBadgeAlertas();
        actualizarVistaQR(nuevoQr, nombre, cont, pVentaFmt);
        actualizarEtiquetasTiles();

        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            if (conexion.getConexion() != null) {
                BaseDatos bd = new BaseDatos(conexion.getConexion());
                if (cat != null) {
                    bd.ejecutar(
                            "UPDATE Productos SET codigo_qr = ?, nombre = ?, contenido_neto = ?, precio_compra = ?, precio_venta = ?, stock_actual = ?, stock_minimo = ?, id_categoria = ?, id_subcategoria = ?, imagen = ? WHERE codigo_barras = ?",
                            nuevoQr, nombre, cont, precioCompra, precioVenta, stockActual, stockMinimo,
                            parseEnteroSeguro(cat.getIdCategoria(), 1),
                            parseEnteroSeguro(objetivo.getIdSubcategoria(), 1),
                            objetivo.getImagen(), codigo
                    );
                } else {
                    bd.ejecutar(
                            "UPDATE Productos SET codigo_qr = ?, nombre = ?, contenido_neto = ?, precio_compra = ?, precio_venta = ?, stock_actual = ?, stock_minimo = ?, imagen = ? WHERE codigo_barras = ?",
                            nuevoQr, nombre, cont, precioCompra, precioVenta, stockActual, stockMinimo, objetivo.getImagen(), codigo
                    );
                }
            }
        }

        mostrarAlerta("Éxito", "Producto actualizado correctamente.");
    }

    private void registrarInconsistencia() {
        Producto prod = this.vista.getCbAuditoriaProducto().getValue();
        String tipo = this.vista.getCbAuditoriaTipo().getValue();
        String cantStr = this.vista.getTxtAuditoriaCantidad().getText().trim();
        String motivo = this.vista.getTxtAuditoriaMotivo().getText().trim();

        if (prod == null || tipo == null || cantStr.isEmpty()) {
            mostrarAlerta("Atención", "Seleccione el producto, el tipo de movimiento y la cantidad.");
            return;
        }

        Integer cantidad = parseEnteroNullable(cantStr);
        if (cantidad == null || cantidad <= 0) {
            mostrarAlerta("Cantidad Inválida", "Ingrese una cantidad entera mayor a 0.");
            return;
        }

        int stockAnt = parseEnteroSeguro(prod.getStockActual(), 0);
        boolean esEntrada = "ENTRADA".equalsIgnoreCase(tipo);

        if (!esEntrada && cantidad > stockAnt) {
            mostrarAlerta("Stock Insuficiente", "No puedes descontar " + cantidad + " piezas porque el stock actual es " + stockAnt + ".");
            return;
        }

        int stockNvo = esEntrada ? (stockAnt + cantidad) : (stockAnt - cantidad);
        double precioCompra = parseDoubleSeguro(prod.getPrecioCompra()) != null ? parseDoubleSeguro(prod.getPrecioCompra()) : 0.0;
        double perdida = esEntrada ? 0.0 : (cantidad * precioCompra);

        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            Connection conn = conexion.getConexion();
            if (conn != null) {
                boolean autoCommitOriginal = conn.getAutoCommit();
                conn.setAutoCommit(false);
                try {
                    BaseDatos bd = new BaseDatos(conn);
                    int idProdInt = parseEnteroSeguro(prod.getIdProducto(), 0);
                    boolean okStock = bd.ejecutar("UPDATE Productos SET stock_actual = ? WHERE id_producto = ?", stockNvo, idProdInt);
                    boolean okMov = bd.ejecutar(
                            "INSERT INTO Movimientos_Inventario (id_producto, tipo_movimiento, cantidad, stock_anterior, stock_nuevo, motivo) VALUES (?, ?, ?, ?, ?, ?)",
                            idProdInt, tipo, cantidad, stockAnt, stockNvo, motivo
                    );
                    if (!okStock || !okMov) {
                        throw new SQLException("No se pudo registrar el ajuste de inventario en SQL Server.");
                    }
                    conn.commit();
                } catch (SQLException ex) {
                    try {
                        conn.rollback();
                    } catch (SQLException ignored) {}
                    System.err.println("❌ Transacción de merma/ajuste revertida (rollback): " + ex.getMessage());
                    mostrarAlerta("Error en Base de Datos", "No se pudo guardar el movimiento en SQL Server. Se revirtió la operación.");
                    return;
                } finally {
                    try {
                        conn.setAutoCommit(autoCommitOriginal);
                    } catch (SQLException ignored) {}
                }
            }
        } catch (SQLException ex) {
            System.err.println("❌ Error al manejar transacción de inventario: " + ex.getMessage());
            mostrarAlerta("Error en Base de Datos", "No se pudo registrar el ajuste: " + ex.getMessage());
            return;
        }

        prod.setStockActual(String.valueOf(stockNvo));
        this.vista.getTProductos().refresh();
        ServidorQR.sincronizarCatalogoMemoria();
        actualizarEtiquetasTiles();

        MovimientoInventario mov = new MovimientoInventario(
                String.valueOf(siguienteIdAuditoria()),
                fechaHoraActual(),
                prod.getCodigoBarras(),
                prod.getNombre(),
                tipo,
                String.valueOf(cantidad),
                String.valueOf(stockAnt),
                String.valueOf(stockNvo),
                "$" + df.format(perdida),
                motivo.isEmpty() ? "Sin observaciones" : motivo
        );
        listaauditoria.agregar(mov);

        mostrarAlerta("Ajuste Registrado", "Se actualizó el inventario para '" + prod.getNombre() + "' (Stock: " + stockAnt + " → " + stockNvo + ").");
        this.vista.getTxtAuditoriaCantidad().clear();
        this.vista.getTxtAuditoriaMotivo().clear();
    }

    private void actualizarDiferenciaCorteEnVivo() {
        double efectivoEsperado = saldoInicialActivo + ventasEfectivoActivo;
        String txt = this.vista.getTxtDineroRealCaja().getText();
        if (txt == null || txt.trim().isEmpty()) {
            this.vista.getLblDiferenciaCorte().setText("$0.00");
            this.vista.getLblDiferenciaCorte().setStyle("-fx-font-size: 20px; -fx-font-weight: 900; -fx-text-fill: #64748b;");
            return;
        }
        Double real = parseDoubleSeguro(txt);
        if (real == null) {
            this.vista.getLblDiferenciaCorte().setText("Inválido");
            this.vista.getLblDiferenciaCorte().setStyle("-fx-font-size: 20px; -fx-font-weight: 900; -fx-text-fill: #dc2626;");
            return;
        }
        double dif = real - efectivoEsperado;
        if (Math.abs(dif) < 0.005) {
            this.vista.getLblDiferenciaCorte().setText("$0.00 (Cuadrado)");
            this.vista.getLblDiferenciaCorte().setStyle("-fx-font-size: 20px; -fx-font-weight: 900; -fx-text-fill: #15803d;");
        } else if (dif < 0) {
            this.vista.getLblDiferenciaCorte().setText("-$" + df.format(Math.abs(dif)) + " (Faltante)");
            this.vista.getLblDiferenciaCorte().setStyle("-fx-font-size: 20px; -fx-font-weight: 900; -fx-text-fill: #dc2626;");
        } else {
            this.vista.getLblDiferenciaCorte().setText("+$" + df.format(dif) + " (Sobrante)");
            this.vista.getLblDiferenciaCorte().setStyle("-fx-font-size: 20px; -fx-font-weight: 900; -fx-text-fill: #1d4ed8;");
        }
    }

    private void cerrarCorteTurno() {
        String dineroRealStr = this.vista.getTxtDineroRealCaja().getText().trim();
        if (dineroRealStr.isEmpty()) {
            mostrarAlerta("Cierre de Caja", "Ingrese el dinero real contado físicamente en la caja.");
            return;
        }

        Double dineroRealObj = parseDoubleSeguro(dineroRealStr);
        if (dineroRealObj == null || dineroRealObj < 0) {
            mostrarAlerta("Dato Inválido", "Ingrese una cantidad numérica mayor o igual a 0.");
            return;
        }

        double dineroReal = dineroRealObj;
        double efectivoEsperado = saldoInicialActivo + ventasEfectivoActivo;
        double ventasTransferencia = Math.max(ventasSistemaActivo - ventasEfectivoActivo, 0.0);
        double diferencia = dineroReal - efectivoEsperado;
        String fechaCierre = fechaHoraActual();

        String etiquetaObs = (Math.abs(diferencia) < 0.005)
                ? "CUADRADO"
                : (diferencia < 0 ? "FALTANTE" : "SOBRANTE");

        int siguienteCorteId = idCorteActivo + 1;
        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            Connection conn = conexion.getConexion();
            if (conn != null) {
                boolean autoCommitOriginal = conn.getAutoCommit();
                conn.setAutoCommit(false);
                try {
                    BaseDatos bd = new BaseDatos(conn);
                    boolean okCierre = bd.ejecutar(
                            "UPDATE Cortes_Caja SET fecha_cierre = GETDATE(), dinero_real_caja = ?, diferencia = ?, estado = 'CERRADO', observaciones = ? WHERE id_corte = ?",
                            dineroReal, diferencia, "Cierre realizado: " + etiquetaObs, idCorteActivo
                    );
                    int nuevoCorteBd = bd.insertarYObtenerId(
                            "INSERT INTO Cortes_Caja (saldo_inicial, total_ventas_sistema, estado, observaciones) VALUES (350.00, 0.00, 'ABIERTO', 'Nuevo turno')"
                    );
                    if (!okCierre || nuevoCorteBd <= 0) {
                        throw new SQLException("No se pudo cerrar el corte actual o abrir el siguiente turno.");
                    }
                    siguienteCorteId = nuevoCorteBd;
                    conn.commit();
                } catch (SQLException ex) {
                    try {
                        conn.rollback();
                    } catch (SQLException ignored) {}
                    System.err.println("❌ Transacción de corte de caja revertida (rollback): " + ex.getMessage());
                    mostrarAlerta("Error en Base de Datos", "No se pudo cerrar el corte en SQL Server. Se revirtió la operación.");
                    return;
                } finally {
                    try {
                        conn.setAutoCommit(autoCommitOriginal);
                    } catch (SQLException ignored) {}
                }
            }
        } catch (SQLException ex) {
            System.err.println("❌ Error al manejar transacción de corte: " + ex.getMessage());
            mostrarAlerta("Error en Base de Datos", "No se pudo cerrar el corte: " + ex.getMessage());
            return;
        }

        CorteCaja corteHist = new CorteCaja(
                String.valueOf(idCorteActivo),
                fechaAperturaActiva,
                fechaCierre,
                "$" + df.format(saldoInicialActivo),
                "$" + df.format(ventasSistemaActivo),
                "$" + df.format(dineroReal),
                (diferencia < 0 ? "-$" : "$") + df.format(Math.abs(diferencia)),
                "CERRADO",
                String.valueOf(ticketsTurnoActivo)
        );
        listacortes.agregar(corteHist);

        String resultado = (Math.abs(diferencia) < 0.005)
                ? "¡Caja cuadrada a la perfección!"
                : (diferencia < 0)
                    ? "⚠️ Inconsistencia detectada: Faltan $" + df.format(Math.abs(diferencia))
                    : "ℹ️ Inconsistencia detectada: Sobran $" + df.format(diferencia);

        mostrarAlerta(
                "Corte de Caja Cerrado",
                "Ventas totales del turno: $" + df.format(ventasSistemaActivo)
                        + (ventasTransferencia > 0 ? " (Transferencia: $" + df.format(ventasTransferencia) + ")" : "")
                        + "\nEfectivo Esperado en Caja: $" + df.format(efectivoEsperado)
                        + "\nEfectivo Real Contado: $" + df.format(dineroReal)
                        + "\nTickets cobrados: " + ticketsTurnoActivo
                        + "\nResultado: " + resultado
        );

        saldoInicialActivo = 350.00;
        ventasSistemaActivo = 0.00;
        ventasEfectivoActivo = 0.00;
        ticketsTurnoActivo = 0;
        fechaAperturaActiva = fechaHoraActual();
        idCorteActivo = siguienteCorteId;

        this.vista.getTxtDineroRealCaja().clear();
        actualizarResumenCorte();
    }

    public static void recargarProductos() {
        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            if (conexion.getConexion() == null) return;
            listaproducto.obtenerTodos().clear();
            BaseDatos bd = new BaseDatos(conexion.getConexion());
            ArrayList<String[]> datos = bd.consultar("VistaProductosPOS", "*", "");

            for (String[] d : datos) {
                Producto nodo = new Producto(d[0], d[1], d[2], d[3], d[4], d[5], d[6], d[7], d[8], d[9], d[10], d[11]);
                listaproducto.agregar(nodo);
            }
            ServidorQR.sincronizarCatalogoMemoria();
        }
    }

    public static void cargarAuditoria() {
        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            if (conexion.getConexion() == null) return;
            listaauditoria.obtenerTodos().clear();
            BaseDatos bd = new BaseDatos(conexion.getConexion());
            ArrayList<String[]> datos = bd.consultar("VistaAuditoriaInventario", "*", "");

            for (String[] d : datos) {
                String perdidaFmt = d[8];
                Double val = parseDoubleSeguro(d[8]);
                if (val != null) {
                    perdidaFmt = "$" + df.format(val);
                }
                MovimientoInventario nodo = new MovimientoInventario(d[0], d[1], d[2], d[3], d[4], d[5], d[6], d[7], perdidaFmt, d[9]);
                listaauditoria.agregar(nodo);
            }
        }
    }

    public static void cargarCortes() {
        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            if (conexion.getConexion() == null) return;
            listacortes.obtenerTodos().clear();
            BaseDatos bd = new BaseDatos(conexion.getConexion());
            ArrayList<String[]> datos = bd.consultar("VistaResumenCortes", "*", "");

            for (String[] d : datos) {
                CorteCaja nodo = new CorteCaja(
                        d[0],
                        d[1] != null ? d[1] : "",
                        d[2] != null ? d[2] : "En curso",
                        formatearMonedaTexto(d[3]),
                        formatearMonedaTexto(d[4]),
                        formatearMonedaTexto(d[5]),
                        formatearMonedaTexto(d[6]),
                        d[7],
                        d[9]
                );
                listacortes.agregar(nodo);
            }
        }
    }

    private void actualizarResumenCorte() {
        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            if (conexion.getConexion() != null) {
                BaseDatos bd = new BaseDatos(conexion.getConexion());
                ArrayList<String[]> datos = bd.consultar("Cortes_Caja", "*", "estado = 'ABIERTO'");

                if (!datos.isEmpty()) {
                    String[] d = datos.get(0);
                    idCorteActivo = parseEnteroSeguro(d[0], idCorteActivo);
                    if (d[1] != null && !d[1].isEmpty()) {
                        fechaAperturaActiva = d[1];
                    }
                    Double si = parseDoubleSeguro(d[3]);
                    Double vs = parseDoubleSeguro(d[4]);
                    if (si != null) saldoInicialActivo = si;
                    if (vs != null) ventasSistemaActivo = vs;

                    ArrayList<String[]> ef = bd.consultar(
                            "Ventas",
                            "ISNULL(SUM(total), 0), COUNT(folio)",
                            "id_corte = ? AND metodo_pago = 'EFECTIVO'",
                            idCorteActivo
                    );
                    if (!ef.isEmpty()) {
                        Double ve = parseDoubleSeguro(ef.get(0)[0]);
                        if (ve != null) ventasEfectivoActivo = ve;
                    }
                    ArrayList<String[]> totTickets = bd.consultar("Ventas", "COUNT(folio)", "id_corte = ?", idCorteActivo);
                    if (!totTickets.isEmpty()) {
                        ticketsTurnoActivo = parseEnteroSeguro(totTickets.get(0)[0], 0);
                    }
                }
            }
        }

        double efectivoEsperado = saldoInicialActivo + ventasEfectivoActivo;
        this.vista.getLblCorteSaldoInicial().setText("$" + df.format(saldoInicialActivo));
        this.vista.getLblCorteVentasSistema().setText("$" + df.format(ventasSistemaActivo));
        this.vista.getLblCorteTotalEsperado().setText("$" + df.format(efectivoEsperado));
        if (this.vista.getLblTurnoBadge() != null) {
            this.vista.getLblTurnoBadge().setText("● Turno #" + idCorteActivo + " Abierto");
        }
        actualizarDiferenciaCorteEnVivo();
    }

    /**
     * Extrae el código real o identificador de producto si la entrada proviene de un
     * lector que escaneó un código QR con URL (ej. https://.../?codigo=PROD_COCA600 o http://.../producto?codigo=...).
     */
    public static String normalizarCodigoEscaneado(String input) {
        if (input == null) return "";
        String s = input.trim();
        if (s.isEmpty()) return "";

        // 1. Si contiene el parámetro 'codigo=' (URL del portal web o servidor local)
        if (s.contains("codigo=")) {
            try {
                int idx = s.indexOf("codigo=");
                String valor = s.substring(idx + 7);
                int amp = valor.indexOf('&');
                if (amp != -1) valor = valor.substring(0, amp);
                int hash = valor.indexOf('#');
                if (hash != -1) valor = valor.substring(0, hash);
                valor = URLDecoder.decode(valor, StandardCharsets.UTF_8).trim();
                if (!valor.isEmpty()) {
                    return valor;
                }
            } catch (Exception ignored) {}
        }

        // 2. Si es una URL directa (ej. http://servidor/producto/PROD_COCA600)
        if (s.startsWith("http://") || s.startsWith("https://")) {
            try {
                URI uri = new URI(s);
                String path = uri.getPath();
                if (path != null && path.contains("/")) {
                    String seg = path.substring(path.lastIndexOf('/') + 1).trim();
                    if (!seg.isEmpty() && !seg.equalsIgnoreCase("producto") && !seg.equalsIgnoreCase("index.html")) {
                        return seg;
                    }
                }
            } catch (Exception ignored) {}
        }

        return s;
    }

    /**
     * Busca un producto en el catálogo por código de barras, identificador QR,
     * URL completa de código QR escaneada o ID numérico.
     */
    public static Producto buscarProductoEnCatalogo(String input) {
        if (input == null || input.trim().isEmpty() || listaproducto == null) return null;
        String raw = input.trim();
        String limpio = normalizarCodigoEscaneado(raw);

        // 1. Coincidencia exacta con el código normalizado
        for (Producto p : listaproducto.obtenerTodos()) {
            if (p == null) continue;
            if ((p.getCodigoBarras() != null && p.getCodigoBarras().equalsIgnoreCase(limpio))
                    || (p.getCodigoQr() != null && p.getCodigoQr().equalsIgnoreCase(limpio))) {
                return p;
            }
        }

        // 2. Coincidencia exacta con la entrada cruda
        for (Producto p : listaproducto.obtenerTodos()) {
            if (p == null) continue;
            if ((p.getCodigoBarras() != null && p.getCodigoBarras().equalsIgnoreCase(raw))
                    || (p.getCodigoQr() != null && p.getCodigoQr().equalsIgnoreCase(raw))) {
                return p;
            }
        }

        // 3. Coincidencia por subcadena / contenencia (si el escáner capturó una URL con el identificador QR)
        for (Producto p : listaproducto.obtenerTodos()) {
            if (p == null) continue;
            String qr = (p.getCodigoQr() != null) ? p.getCodigoQr().trim() : "";
            String cb = (p.getCodigoBarras() != null) ? p.getCodigoBarras().trim() : "";

            if (!qr.isEmpty() && (raw.contains(qr) || raw.toLowerCase().contains(qr.toLowerCase()))) {
                return p;
            }
            if (!cb.isEmpty() && raw.contains(cb)) {
                return p;
            }
        }

        // 4. Coincidencia por ID de producto
        for (Producto p : listaproducto.obtenerTodos()) {
            if (p != null && p.getIdProducto() != null && p.getIdProducto().equals(limpio)) {
                return p;
            }
        }

        return null;
    }

    private static Producto buscarProductoPorId(String idProducto) {
        if (idProducto == null) return null;
        for (Producto p : listaproducto.obtenerTodos()) {
            if (idProducto.equals(p.getIdProducto())) {
                return p;
            }
        }
        return null;
    }

    private static int siguienteIdProducto() {
        int max = 0;
        for (Producto p : listaproducto.obtenerTodos()) {
            int v = parseEnteroSeguro(p.getIdProducto(), 0);
            if (v > max) max = v;
        }
        return max + 1;
    }

    private static int siguienteIdAuditoria() {
        int max = 0;
        for (MovimientoInventario m : listaauditoria.obtenerTodos()) {
            int v = parseEnteroSeguro(m.getIdMovimiento(), 0);
            if (v > max) max = v;
        }
        return max + 1;
    }

    private static int parseEnteroSeguro(String s, int porDefecto) {
        Integer v = parseEnteroNullable(s);
        return (v != null) ? v : porDefecto;
    }

    private static Integer parseEnteroNullable(String s) {
        if (s == null || s.trim().isEmpty()) return null;
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Double parseDoubleSeguro(String s) {
        if (s == null || s.trim().isEmpty()) return null;
        try {
            return Double.parseDouble(s.trim().replace(",", "."));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String formatearMonedaTexto(String s) {
        Double v = parseDoubleSeguro(s);
        if (v == null) return "$0.00";
        return (v < 0 ? "-$" : "$") + df.format(Math.abs(v));
    }

    private void mostrarAlerta(String titulo, String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, mensaje, ButtonType.OK);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    // =========================================================================
    // REGISTRO AUTOMÁTICO AL ESCANEAR PRODUCTO NUEVO (ZERO FRICCIÓN)
    // =========================================================================
    private Producto solicitarRegistroRapidoProducto(String codigoRaw) {
        final String codigoFinal = normalizarCodigoEscaneado(codigoRaw);
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Nuevo Producto Detectado");
        confirm.setHeaderText("El código escaneado '" + codigoFinal + "' no está en el catálogo.");
        confirm.setContentText("¿Deseas darlo de alta ahora mismo de forma rápida para cobrarlo y generar su QR de inmediato?");
        Optional<ButtonType> resp = confirm.showAndWait();
        if (resp.isEmpty() || resp.get() != ButtonType.OK) {
            return null;
        }

        Dialog<Producto> dialog = new Dialog<>();
        dialog.setTitle("Alta Rápida de Producto");
        dialog.setHeaderText("Ingresa los datos del nuevo producto para integrarlo al ticket y al portal móvil.");

        ButtonType btnAceptar = new ButtonType("Registrar y Cobrar", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(btnAceptar, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16, 16, 16, 16));

        DatosProductoDeducidos ded = deducirDatosProducto(codigoFinal);
        TextField txtNom = new TextField(ded.nombre);
        txtNom.setPromptText("Ej. " + ded.nombre);

        ComboBox<Categoria> cbCat = new ComboBox<>(listacategoria.obtenerTodos());
        for (Categoria c : listacategoria.obtenerTodos()) {
            if (c.getNombre() != null && (c.getNombre().equalsIgnoreCase(ded.categoria)
                    || ded.categoria.toLowerCase().contains(c.getNombre().toLowerCase())
                    || c.getNombre().toLowerCase().contains(ded.categoria.toLowerCase()))) {
                cbCat.setValue(c);
                break;
            }
        }
        if (cbCat.getValue() == null && listacategoria.cantidad() > 0) cbCat.getSelectionModel().selectFirst();

        TextField txtCont = new TextField(ded.contenido);
        TextField txtPrecioV = new TextField(ded.precioVenta);
        txtPrecioV.setPromptText("Ej. " + ded.precioVenta);
        TextField txtPrecioC = new TextField(ded.precioCompra);
        txtPrecioC.setPromptText("Ej. " + ded.precioCompra);
        TextField txtStock = new TextField("10");

        txtPrecioV.textProperty().addListener((o, a, n) -> {
            if (txtPrecioC.getText().isEmpty()) {
                Double v = parseDoubleSeguro(n);
                if (v != null && v > 0) {
                    txtPrecioC.setText(String.format(Locale.US, "%.2f", v * 0.75));
                }
            }
        });

        grid.add(new Label("Código de Barras:"), 0, 0);
        Label lblCod = new Label(codigoFinal);
        lblCod.setStyle("-fx-font-weight: 800; -fx-text-fill: #10b981;");
        grid.add(lblCod, 1, 0);
        grid.add(new Label("Nombre Comercial:"), 0, 1);
        grid.add(txtNom, 1, 1);
        grid.add(new Label("Categoría:"), 0, 2);
        grid.add(cbCat, 1, 2);
        grid.add(new Label("Contenido / Unidad:"), 0, 3);
        grid.add(txtCont, 1, 3);
        grid.add(new Label("Precio Venta ($):"), 0, 4);
        grid.add(txtPrecioV, 1, 4);
        grid.add(new Label("Precio Compra ($):"), 0, 5);
        grid.add(txtPrecioC, 1, 5);
        grid.add(new Label("Stock Inicial:"), 0, 6);
        grid.add(txtStock, 1, 6);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == btnAceptar) {
                String nom = txtNom.getText().trim();
                String precV = txtPrecioV.getText().trim();
                if (nom.isEmpty() || precV.isEmpty()) {
                    return null;
                }
                String precC = txtPrecioC.getText().trim().isEmpty() ? precV : txtPrecioC.getText().trim();
                String st = txtStock.getText().trim().isEmpty() ? "10" : txtStock.getText().trim();
                String cont = txtCont.getText().trim().isEmpty() ? "Pieza" : txtCont.getText().trim();
                String idCat = (cbCat.getValue() != null) ? cbCat.getValue().getIdCategoria() : "1";
                String nomCat = (cbCat.getValue() != null) ? cbCat.getValue().getNombre() : "GENERAL";

                String slugQr = "PROD_" + nom.toUpperCase().replaceAll("[^A-Z0-9]", "_").replaceAll("_+", "_");
                if (slugQr.length() > 25) slugQr = slugQr.substring(0, 25);

                return new Producto(
                        "0",
                        codigoFinal,
                        slugQr,
                        nom,
                        cont,
                        nomCat,
                        precC,
                        precV,
                        st,
                        "5",
                        "1",
                        nom + " " + cont
                );
            }
            return null;
        });

        Optional<Producto> resultado = dialog.showAndWait();
        if (resultado.isPresent()) {
            Producto nuevo = resultado.get();
            String idCatPersistencia = "1";
            for (Categoria c : listacategoria.obtenerTodos()) {
                if (c.getNombre() != null && c.getNombre().equalsIgnoreCase(nuevo.getCategoria())) {
                    idCatPersistencia = c.getIdCategoria();
                    break;
                }
            }
            try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
                if (con.getConexion() != null) {
                    BaseDatos bd = new BaseDatos(con.getConexion());
                    int idGen = bd.insertarYObtenerId(
                            "Producto",
                            "codigo_barras, codigo_qr, id_categoria, nombre, descripcion, precio_compra, precio_venta, stock_actual, stock_minimo, contenido_neto, estado",
                            nuevo.getCodigoBarras(),
                            nuevo.getCodigoQr(),
                            idCatPersistencia,
                            nuevo.getNombre(),
                            nuevo.getDescripcion(),
                            nuevo.getPrecioCompra(),
                            nuevo.getPrecioVenta(),
                            nuevo.getStockActual(),
                            nuevo.getStockMinimo(),
                            nuevo.getContenidoNeto(),
                            "1"
                    );
                    if (idGen > 0) {
                        nuevo.setIdProducto(String.valueOf(idGen));
                    }
                }
            } catch (Exception ex) {
                System.err.println("ℹ️ Producto nuevo guardado en memoria local: " + ex.getMessage());
            }

            listaproducto.agregar(nuevo);
            ServidorQR.vincularCatalogo(listaproducto);
            this.vista.getTProductos().refresh();
            actualizarVistaQR(nuevo.getCodigoQr(), nuevo.getNombre(), nuevo.getContenidoNeto(), nuevo.getPrecioVenta());
            return nuevo;
        }
        return null;
    }

    // =========================================================================
    // IMPRESIÓN FÍSICA DE CÓDIGOS QR Y CENEFAS (APERTURA ÚNICA SIN ALERTAS)
    // =========================================================================
    private void imprimirPlanillaCarta() {
        if (listaproducto == null || listaproducto.cantidad() == 0) {
            mostrarAlerta("Sin Productos", "No hay productos en el catálogo para generar etiquetas.");
            return;
        }
        ImpresorEtiquetasPDF.generarPlanillaCarta(listaproducto.obtenerTodos(), ServidorQR.obtenerUrlBase());
    }

    private void imprimirEtiquetaIndividual() {
        Producto seleccionado = this.vista.getTProductos().getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            String cod = this.vista.getTxtProdCodigo().getText().trim();
            if (!cod.isEmpty()) {
                seleccionado = buscarProductoEnCatalogo(cod);
            }
        }
        if (seleccionado == null) {
            mostrarAlerta("Seleccionar Producto", "Por favor seleccione un producto o capture su código en el formulario.");
            return;
        }
        ImpresorEtiquetasPDF.generarCenefaIndividual(seleccionado, ServidorQR.obtenerUrlBase());
    }

    private void imprimirRolloTermico() {
        if (listaproducto == null || listaproducto.cantidad() == 0) {
            mostrarAlerta("Sin Productos", "No hay productos en el catálogo para generar el rollo térmico.");
            return;
        }
        ImpresorEtiquetasPDF.generarTicketTermico(listaproducto.obtenerTodos(), ServidorQR.obtenerUrlBase());
    }

    // =========================================================================
    // AUTO-LLENADO EN ALTA DE PRODUCTO (EXCEPTO CANTIDAD) Y FILTRADO
    // =========================================================================
    public static class DatosProductoDeducidos {
        public final String codigoBarras;
        public final String codigoQr;
        public final String nombre;
        public final String contenido;
        public final String categoria;
        public final String precioCompra;
        public final String precioVenta;
        public final String stockMinimo;

        public DatosProductoDeducidos(String cb, String qr, String nom, String cont, String cat, String pCompra, String pVenta, String sMin) {
            this.codigoBarras = cb;
            this.codigoQr = qr;
            this.nombre = nom;
            this.contenido = cont;
            this.categoria = cat;
            this.precioCompra = pCompra;
            this.precioVenta = pVenta;
            this.stockMinimo = sMin;
        }
    }

    private DatosProductoDeducidos deducirDatosProducto(String codigoRaw) {
        String codigoLimpio = normalizarCodigoEscaneado(codigoRaw);
        String codeUpper = codigoLimpio.toUpperCase();

        // 1. RECONOCIMIENTO POR CÓDIGO DE BARRAS EXACTO DEL CATÁLOGO (50 PRODUCTOS)
        if ("7501031311644".equals(codigoLimpio) || "PROD_PEPSI1L".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501031311644", "PROD_PEPSI1L", "Refresco Pepsi Cola 1L", "1 L", "Refrescos y Bebidas", "17.00", "23.00", "5");
        }
        if ("7501031302720".equals(codigoLimpio) || "PROD_PEPSI600".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501031302720", "PROD_PEPSI600", "Refresco Pepsi Cola 600ml", "600 ml", "Refrescos y Bebidas", "13.00", "18.00", "6");
        }
        if ("7501031311682".equals(codigoLimpio) || "PROD_PEPSI15L".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501031311682", "PROD_PEPSI15L", "Refresco Pepsi Cola 1.5L", "1.5 L", "Refrescos y Bebidas", "20.00", "27.00", "5");
        }
        if ("7501031310258".equals(codigoLimpio) || "PROD_PEPSI25L".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501031310258", "PROD_PEPSI25L", "Refresco Pepsi Cola 2.5L", "2.5 L", "Refrescos y Bebidas", "26.00", "35.00", "4");
        }
        if ("7501031310098".equals(codigoLimpio) || "PROD_PEPSI3L".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501031310098", "PROD_PEPSI3L", "Refresco Pepsi Cola 3L", "3 L", "Refrescos y Bebidas", "32.00", "43.00", "4");
        }
        if ("7501022013052".equals(codigoLimpio) || "PROD_PEPSI_BLACK".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501022013052", "PROD_PEPSI_BLACK", "Refresco Pepsi Black 600ml", "600 ml", "Refrescos y Bebidas", "13.00", "18.00", "5");
        }
        if ("7501055365440".equals(codigoLimpio) || "PROD_COCA600".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501055365440", "PROD_COCA600", "Coca Cola Original 600ml", "600 ml", "Refrescos y Bebidas", "14.50", "19.00", "6");
        }
        if ("7501055310886".equals(codigoLimpio) || "PROD_COCA15L".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501055310886", "PROD_COCA15L", "Coca Cola Original 1.5L", "1.5 L", "Refrescos y Bebidas", "22.00", "29.00", "4");
        }
        if ("7501055300078".equals(codigoLimpio) || "PROD_COCA25L".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501055300078", "PROD_COCA25L", "Coca Cola Original 2.5L", "2.5 L", "Refrescos y Bebidas", "29.00", "38.00", "4");
        }
        if ("7501055304748".equals(codigoLimpio) || "PROD_SPRITE600".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501055304748", "PROD_SPRITE600", "Refresco Sprite Lima Limón 600ml", "600 ml", "Refrescos y Bebidas", "13.50", "18.00", "5");
        }
        if ("7501055304724".equals(codigoLimpio) || "PROD_FANTA600".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501055304724", "PROD_FANTA600", "Refresco Fanta Naranja 600ml", "600 ml", "Refrescos y Bebidas", "13.50", "18.00", "5");
        }
        if ("7501031303031".equals(codigoLimpio) || "PROD_MANZANITA600".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501031303031", "PROD_MANZANITA600", "Refresco Manzanita Sol 600ml", "600 ml", "Refrescos y Bebidas", "13.00", "18.00", "5");
        }
        if ("7501031302819".equals(codigoLimpio) || "PROD_MIRINDA600".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501031302819", "PROD_MIRINDA600", "Refresco Mirinda Naranja 600ml", "600 ml", "Refrescos y Bebidas", "13.00", "18.00", "5");
        }
        if ("7501022100123".equals(codigoLimpio) || "PROD_AGUA_EPURA".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501022100123", "PROD_AGUA_EPURA", "Agua Purificada E-Pura 1L", "1 L", "Refrescos y Bebidas", "10.00", "15.00", "6");
        }
        if ("7501017004452".equals(codigoLimpio) || "PROD_BONAFONT".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501017004452", "PROD_BONAFONT", "Agua Purificada Bonafont 1L", "1 L", "Refrescos y Bebidas", "10.50", "15.50", "6");
        }
        if ("7501011115478".equals(codigoLimpio) || "PROD_SABRITAS_SAL".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501011115478", "PROD_SABRITAS_SAL", "Papas Sabritas Original Sal 45g", "45 g", "Botanas y Frituras", "15.50", "21.00", "5");
        }
        if ("7501011115591".equals(codigoLimpio) || "PROD_SABRITAS_LIMON".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501011115591", "PROD_SABRITAS_LIMON", "Papas Sabritas Limón 45g", "45 g", "Botanas y Frituras", "15.50", "21.00", "5");
        }
        if ("7501011131072".equals(codigoLimpio) || "PROD_DORITOS_NACHO".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501011131072", "PROD_DORITOS_NACHO", "Doritos Nacho 58g", "58 g", "Botanas y Frituras", "13.00", "18.00", "5");
        }
        if ("7501011134261".equals(codigoLimpio) || "PROD_DORITOS_DINAMITA".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501011134261", "PROD_DORITOS_DINAMITA", "Doritos Dinamita Chile Limón 65g", "65 g", "Botanas y Frituras", "14.00", "19.00", "5");
        }
        if ("7501011130980".equals(codigoLimpio) || "PROD_RUFFLES_QUESO".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501011130980", "PROD_RUFFLES_QUESO", "Ruffles Queso 50g", "50 g", "Botanas y Frituras", "15.00", "21.00", "5");
        }
        if ("7501011130973".equals(codigoLimpio) || "PROD_CHEETOS_TORCIDITOS".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501011130973", "PROD_CHEETOS_TORCIDITOS", "Cheetos Torciditos 55g", "55 g", "Botanas y Frituras", "11.00", "15.00", "6");
        }
        if ("7501011132642".equals(codigoLimpio) || "PROD_CHEETOS_FLAMIN".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501011132642", "PROD_CHEETOS_FLAMIN", "Cheetos Flamin Hot 52g", "52 g", "Botanas y Frituras", "11.50", "16.00", "5");
        }
        if ("7501011124019".equals(codigoLimpio) || "PROD_FRITOS_LIMON".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501011124019", "PROD_FRITOS_LIMON", "Fritos Sal y Limón 57g", "57 g", "Botanas y Frituras", "11.50", "16.00", "5");
        }
        if ("7501011127027".equals(codigoLimpio) || "PROD_TOSTITOS_VERDE".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501011127027", "PROD_TOSTITOS_VERDE", "Tostitos Salsa Verde 65g", "65 g", "Botanas y Frituras", "14.50", "20.00", "5");
        }
        if ("7501000140228".equals(codigoLimpio) || "PROD_CACAHUATES_KARATE".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501000140228", "PROD_CACAHUATES_KARATE", "Cacahuates Japoneses Karate 150g", "150 g", "Botanas y Frituras", "12.50", "17.50", "5");
        }
        if ("7501000153075".equals(codigoLimpio) || "PROD_CHOKIS".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501000153075", "PROD_CHOKIS", "Galletas Chokis Chocolate 76g", "76 g", "Galletas y Pan Dulce", "14.50", "20.00", "5");
        }
        if ("7501000153105".equals(codigoLimpio) || "PROD_EMPERADOR_CHOC".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501000153105", "PROD_EMPERADOR_CHOC", "Galletas Emperador Chocolate 101g", "101 g", "Galletas y Pan Dulce", "15.00", "21.00", "5");
        }
        if ("7501000111457".equals(codigoLimpio) || "PROD_MARIAS_GAMESA".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501000111457", "PROD_MARIAS_GAMESA", "Galletas Marías Gamesa 170g", "170 g", "Galletas y Pan Dulce", "14.00", "19.00", "6");
        }
        if ("7501000142307".equals(codigoLimpio) || "PROD_OREO".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501000142307", "PROD_OREO", "Galletas Oreo Clásica 114g", "114 g", "Galletas y Pan Dulce", "15.50", "21.50", "5");
        }
        if ("7501030467024".equals(codigoLimpio) || "PROD_PRINCIPE".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501030467024", "PROD_PRINCIPE", "Galletas Príncipe Chocolate 106g", "106 g", "Galletas y Pan Dulce", "16.00", "22.00", "5");
        }
        if ("7501000159015".equals(codigoLimpio) || "PROD_GANSITO".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501000159015", "PROD_GANSITO", "Pastelito Gansito Marinela 50g", "50 g", "Galletas y Pan Dulce", "12.00", "17.00", "6");
        }
        if ("7501000159022".equals(codigoLimpio) || "PROD_PINGUINOS".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501000159022", "PROD_PINGUINOS", "Pastelitos Pingüinos Marinela 80g", "80 g", "Galletas y Pan Dulce", "16.00", "23.00", "5");
        }
        if ("7501000159046".equals(codigoLimpio) || "PROD_DONAS_BIMBO".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501000159046", "PROD_DONAS_BIMBO", "Donas Azucaradas Bimbo 105g", "105 g", "Galletas y Pan Dulce", "17.50", "24.00", "5");
        }
        if ("7501020512345".equals(codigoLimpio) || "PROD_LECHE_LALA_ENT".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501020512345", "PROD_LECHE_LALA_ENT", "Leche Lala Entera 1L", "1 L", "Lácteos y Derivados", "21.00", "27.50", "6");
        }
        if ("7501020512352".equals(codigoLimpio) || "PROD_LECHE_LALA_DES".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501020512352", "PROD_LECHE_LALA_DES", "Leche Lala Deslactosada 1L", "1 L", "Lácteos y Derivados", "22.00", "29.00", "5");
        }
        if ("7501020521019".equals(codigoLimpio) || "PROD_LECHE_NUTRI".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501020521019", "PROD_LECHE_NUTRI", "Nutri Clásica Pasteurizada 1L", "1 L", "Lácteos y Derivados", "17.00", "22.50", "5");
        }
        if ("7501032398517".equals(codigoLimpio) || "PROD_DANONE_FRESA".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501032398517", "PROD_DANONE_FRESA", "Yoghurt Danone Bebible Fresa 220g", "220 g", "Lácteos y Derivados", "10.50", "14.50", "5");
        }
        if ("7501020531513".equals(codigoLimpio) || "PROD_QUESO_PANELA".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501020531513", "PROD_QUESO_PANELA", "Queso Panela Nochebuena 400g", "400 g", "Lácteos y Derivados", "54.00", "68.00", "3");
        }
        if ("7501045401234".equals(codigoLimpio) || "PROD_ATUN_DOLORES".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501045401234", "PROD_ATUN_DOLORES", "Atún Dolores en Agua 140g", "140 g", "Enlatados y Despensa", "16.50", "22.00", "6");
        }
        if ("7501045401241".equals(codigoLimpio) || "PROD_ATUN_DOL_ACEITE".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501045401241", "PROD_ATUN_DOL_ACEITE", "Atún Dolores en Aceite 140g", "140 g", "Enlatados y Despensa", "16.50", "22.00", "5");
        }
        if ("7501017001420".equals(codigoLimpio) || "PROD_FRIJOLES_COSTENA".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501017001420", "PROD_FRIJOLES_COSTENA", "Frijoles Refritos La Costeña 580g", "580 g", "Enlatados y Despensa", "14.50", "19.50", "5");
        }
        if ("7501005111124".equals(codigoLimpio) || "PROD_MAYONESA_MCCORMICK".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501005111124", "PROD_MAYONESA_MCCORMICK", "Mayonesa McCormick con Limón 390g", "390 g", "Enlatados y Despensa", "29.00", "38.50", "4");
        }
        if ("7501000911767".equals(codigoLimpio) || "PROD_MARUCHAN_POLLO".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501000911767", "PROD_MARUCHAN_POLLO", "Sopa Maruchan Pollo 64g", "64 g", "Enlatados y Despensa", "12.00", "17.00", "8");
        }
        if ("7501000911781".equals(codigoLimpio) || "PROD_MARUCHAN_CAMARON".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501000911781", "PROD_MARUCHAN_CAMARON", "Sopa Maruchan Camarón Habanero 64g", "64 g", "Enlatados y Despensa", "12.00", "17.00", "8");
        }
        if ("7501058617838".equals(codigoLimpio) || "PROD_CAFE_NESCAFE".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501058617838", "PROD_CAFE_NESCAFE", "Café Soluble Nescafé Clásico 120g", "120 g", "Enlatados y Despensa", "52.00", "68.00", "4");
        }
        if ("7501039120616".equals(codigoLimpio) || "PROD_ACEITE_NUTRIOLI".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501039120616", "PROD_ACEITE_NUTRIOLI", "Aceite Puro de Soya Nutrioli 850ml", "850 ml", "Enlatados y Despensa", "32.00", "42.00", "4");
        }
        if ("7501035912345".equals(codigoLimpio) || "PROD_JABON_ROSA".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501035912345", "PROD_JABON_ROSA", "Jabón Rosa Venus 100g", "100 g", "Higiene y Limpieza", "8.50", "12.50", "6");
        }
        if ("7501026027909".equals(codigoLimpio) || "PROD_JABON_ZOTE".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501026027909", "PROD_JABON_ZOTE", "Jabón Zote Blanco 200g", "200 g", "Higiene y Limpieza", "13.00", "18.00", "5");
        }
        if ("7501025400505".equals(codigoLimpio) || "PROD_CLORALEX".equals(codeUpper)) {
            return new DatosProductoDeducidos("7501025400505", "PROD_CLORALEX", "Cloralex El Rendidor 950ml", "950 ml", "Higiene y Limpieza", "14.00", "19.50", "5");
        }
        if ("7509546055533".equals(codigoLimpio) || "PROD_COLGATE".equals(codeUpper)) {
            return new DatosProductoDeducidos("7509546055533", "PROD_COLGATE", "Crema Dental Colgate Triple Acción 75ml", "75 ml", "Higiene y Limpieza", "17.50", "24.00", "5");
        }

        // 2. RECONOCIMIENTO INTELIGENTE DE PEPSI POR PRESENTACIÓN Y TAMAÑO EXACTO
        if (codeUpper.contains("PEPSI") || codigoLimpio.startsWith("75010313")) {
            // 1 Litro (Código 7501031311644, 7501031302737 o texto '1L' / '1 LITRO')
            if (codigoLimpio.equals("7501031311644") || codigoLimpio.equals("7501031302737") || codigoLimpio.equals("7501031310138")
                    || codeUpper.contains("1L") || codeUpper.contains("1 L") || codeUpper.contains("1LITRO") || codeUpper.contains("1 LITRO")
                    || (codeUpper.contains("1") && !codeUpper.contains("1.5") && !codeUpper.contains("15") && !codeUpper.contains("11682") && !codeUpper.contains("600"))) {
                return new DatosProductoDeducidos(codigoLimpio, "PROD_PEPSI1L", "Refresco Pepsi Cola 1L", "1 L", "Refrescos y Bebidas", "17.00", "23.00", "5");
            }
            // 1.5 Litros
            if (codigoLimpio.equals("7501031311682") || codigoLimpio.equals("7501031302744") || codigoLimpio.equals("7501031302741")
                    || codeUpper.contains("1.5") || codeUpper.contains("1_5") || codeUpper.contains("1500")) {
                return new DatosProductoDeducidos(codigoLimpio, "PROD_PEPSI15L", "Refresco Pepsi Cola 1.5L", "1.5 L", "Refrescos y Bebidas", "20.00", "27.00", "5");
            }
            // 2.5 Litros
            if (codigoLimpio.equals("7501031310258") || codigoLimpio.equals("7501031302751") || codeUpper.contains("2.5") || codeUpper.contains("2_5")) {
                return new DatosProductoDeducidos(codigoLimpio, "PROD_PEPSI25L", "Refresco Pepsi Cola 2.5L", "2.5 L", "Refrescos y Bebidas", "26.00", "35.00", "4");
            }
            // 3 Litros
            if (codigoLimpio.equals("7501031310098") || codigoLimpio.equals("7501031303864") || codeUpper.contains("3L") || codeUpper.contains("3 L") || codeUpper.contains("3000")) {
                return new DatosProductoDeducidos(codigoLimpio, "PROD_PEPSI3L", "Refresco Pepsi Cola 3L", "3 L", "Refrescos y Bebidas", "32.00", "43.00", "4");
            }
            // Pepsi Black
            if (codigoLimpio.equals("7501022013052") || codigoLimpio.equals("7501031311302") || codeUpper.contains("BLACK")) {
                return new DatosProductoDeducidos(codigoLimpio, "PROD_PEPSI_BLACK", "Refresco Pepsi Black 600ml", "600 ml", "Refrescos y Bebidas", "13.00", "18.00", "5");
            }
            // Lata 355ml
            if (codigoLimpio.equals("7501031311309") || codigoLimpio.equals("7501031300016") || codeUpper.contains("LATA") || codeUpper.contains("355")) {
                return new DatosProductoDeducidos(codigoLimpio, "PROD_PEPSI355", "Refresco Pepsi Cola Lata 355ml", "355 ml", "Refrescos y Bebidas", "11.00", "15.00", "5");
            }
            // 400ml / 500ml
            if (codigoLimpio.equals("7501031302741") || codigoLimpio.equals("7501031301013") || codeUpper.contains("400") || codeUpper.contains("500")) {
                return new DatosProductoDeducidos(codigoLimpio, "PROD_PEPSI400", "Refresco Pepsi Cola 400ml", "400 ml", "Refrescos y Bebidas", "10.00", "14.00", "5");
            }
            // 600ml
            if (codigoLimpio.equals("7501031302720") || codeUpper.contains("600")) {
                return new DatosProductoDeducidos(codigoLimpio, "PROD_PEPSI600", "Refresco Pepsi Cola 600ml", "600 ml", "Refrescos y Bebidas", "13.00", "18.00", "6");
            }
            // Si es Pepsi genérico sin tamaño especificado, asignar 1 Litro si tiene 1 o 600ml si no
            return new DatosProductoDeducidos(codigoLimpio, "PROD_PEPSI1L", "Refresco Pepsi Cola 1L", "1 L", "Refrescos y Bebidas", "17.00", "23.00", "5");
        }

        // 3. RECONOCIMIENTO DE COCA-COLA Y OTRAS MARCAS
        if (codeUpper.contains("COCA") || codigoLimpio.startsWith("75010553")) {
            if (codeUpper.contains("1.5") || codeUpper.contains("15") || codigoLimpio.equals("7501055310886")) {
                return new DatosProductoDeducidos(codigoLimpio, "PROD_COCA15L", "Coca Cola Original 1.5L", "1.5 L", "Refrescos y Bebidas", "22.00", "29.00", "4");
            } else if (codeUpper.contains("2.5") || codeUpper.contains("25") || codigoLimpio.equals("7501055300078")) {
                return new DatosProductoDeducidos(codigoLimpio, "PROD_COCA25L", "Coca Cola Original 2.5L", "2.5 L", "Refrescos y Bebidas", "29.00", "38.00", "4");
            } else {
                return new DatosProductoDeducidos(codigoLimpio, "PROD_COCA600", "Coca Cola Original 600ml", "600 ml", "Refrescos y Bebidas", "14.50", "19.00", "6");
            }
        }

        // 4. DEDUCCIÓN POR DEFECTO PARA OTROS CÓDIGOS
        String slug = "PROD_" + codigoLimpio.replaceAll("[^A-Za-z0-9]", "");
        if (slug.length() > 24) slug = slug.substring(0, 24);
        String catPorDefecto = (listacategoria.cantidad() > 0) ? listacategoria.obtenerTodos().get(0).getNombre() : "Enlatados y Despensa";
        return new DatosProductoDeducidos(
                codigoLimpio,
                slug,
                "Producto " + codigoLimpio,
                "Pieza",
                catPorDefecto,
                "12.00",
                "16.50",
                "5"
        );
    }

    private void autollenarFormularioPorCodigo() {
        String codigoRaw = this.vista.getTxtProdCodigo().getText().trim();
        if (codigoRaw.isEmpty()) return;

        Producto encontrado = buscarProductoEnCatalogo(codigoRaw);

        if (encontrado != null) {
            this.vista.getTxtProdCodigo().setText(encontrado.getCodigoBarras());
            this.vista.getTxtProdQrId().setText(encontrado.getCodigoQr());
            this.vista.getTxtProdNom().setText(encontrado.getNombre());
            this.vista.getTxtProdCont().setText(encontrado.getContenidoNeto());
            this.vista.getTxtProdCompra().setText(encontrado.getPrecioCompra());
            this.vista.getTxtProdVenta().setText(encontrado.getPrecioVenta());
            this.vista.getTxtProdStockMin().setText(encontrado.getStockMinimo());

            for (Categoria c : listacategoria.obtenerTodos()) {
                if (c.getNombre() != null && c.getNombre().equalsIgnoreCase(encontrado.getCategoria())) {
                    this.vista.getCbProdCat().setValue(c);
                    break;
                }
            }

            // Dejar la cantidad vacía y enfocarla (imposible de adivinar cuántas llegaron)
            this.vista.getTxtProdStockAct().clear();
            this.vista.getTxtProdStockAct().requestFocus();

            actualizarVistaQR(encontrado.getCodigoQr(), encontrado.getNombre(), encontrado.getContenidoNeto(), encontrado.getPrecioVenta());
        } else {
            // Auto-extracción inteligente de datos (reconoce Pepsi y catálogo nacional mexicano)
            DatosProductoDeducidos deducido = deducirDatosProducto(codigoRaw);

            this.vista.getTxtProdCodigo().setText(deducido.codigoBarras);
            this.vista.getTxtProdQrId().setText(deducido.codigoQr);
            this.vista.getTxtProdNom().setText(deducido.nombre);
            this.vista.getTxtProdCont().setText(deducido.contenido);
            this.vista.getTxtProdCompra().setText(deducido.precioCompra);
            this.vista.getTxtProdVenta().setText(deducido.precioVenta);
            this.vista.getTxtProdStockMin().setText(deducido.stockMinimo);

            boolean catAsignada = false;
            for (Categoria c : listacategoria.obtenerTodos()) {
                if (c.getNombre() != null && (c.getNombre().equalsIgnoreCase(deducido.categoria)
                        || deducido.categoria.toLowerCase().contains(c.getNombre().toLowerCase())
                        || c.getNombre().toLowerCase().contains(deducido.categoria.toLowerCase()))) {
                    this.vista.getCbProdCat().setValue(c);
                    catAsignada = true;
                    break;
                }
            }
            if (!catAsignada && listacategoria.cantidad() > 0) {
                this.vista.getCbProdCat().getSelectionModel().selectFirst();
            }

            // La cantidad se deja vacía y se enfoca directamente para que el usuario teclee el número y pulse ENTER
            this.vista.getTxtProdStockAct().clear();
            this.vista.getTxtProdStockAct().requestFocus();

            actualizarVistaQR(deducido.codigoQr, deducido.nombre, deducido.contenido, deducido.precioVenta);
        }
    }

    private void limpiarFormularioProducto() {
        this.vista.getTxtProdCodigo().clear();
        this.vista.getTxtProdQrId().clear();
        this.vista.getTxtProdNom().clear();
        this.vista.getTxtProdCont().clear();
        this.vista.getTxtProdCompra().clear();
        this.vista.getTxtProdVenta().clear();
        this.vista.getTxtProdStockAct().clear();
        this.vista.getTxtProdStockMin().setText("5");
        if (listacategoria.cantidad() > 0) {
            this.vista.getCbProdCat().getSelectionModel().selectFirst();
        }
        this.vista.getTxtProdCodigo().requestFocus();
    }

    private void filtrarCatalogo(String txt) {
        if (txt == null || txt.trim().isEmpty()) {
            this.vista.getTProductos().setItems(listaproducto.obtenerTodos());
            return;
        }
        String q = txt.toLowerCase().trim();
        ObservableList<Producto> filtrados = FXCollections.observableArrayList();
        for (Producto p : listaproducto.obtenerTodos()) {
            if ((p.getNombre() != null && p.getNombre().toLowerCase().contains(q))
                    || (p.getCodigoBarras() != null && p.getCodigoBarras().toLowerCase().contains(q))
                    || (p.getCategoria() != null && p.getCategoria().toLowerCase().contains(q))) {
                filtrados.add(p);
            }
        }
        this.vista.getTProductos().setItems(filtrados);
    }

    // =========================================================================
    // PROMOCIONES VIGENTES DEL MES (DIRECTAS Y CLARAS)
    // =========================================================================
    private void aplicarPromocionesAlSistema() {
        if (listapromociones.cantidad() == 0) {
            mostrarAlerta("Sin Promociones", "No hay promociones registradas para publicar.");
            return;
        }
        ServidorQR.actualizarPromocionesIA(listapromociones.obtenerTodos());
        mostrarAlerta("Promociones Publicadas",
                "¡Éxito! Las promociones del mes han sido vinculadas al portal web y a los códigos QR.\n"
                + "Cualquier cliente que escanee un anaquel o abra la página web verá las ofertas vigentes.");
    }

    // =========================================================================
    // MODIFICACIÓN EN TIEMPO REAL (PRECIO Y STOCK) & TICKET INDIVIDUAL
    // =========================================================================

    private void confirmarCambioRapido() {
        Producto sel = this.vista.getTProductos().getSelectionModel().getSelectedItem();
        if (sel == null) {
            String cod = this.vista.getTxtProdCodigo().getText().trim();
            if (!cod.isEmpty()) sel = buscarProductoEnCatalogo(cod);
        }
        if (sel == null && listaproducto.cantidad() > 0) {
            sel = listaproducto.obtenerTodos().get(0);
        }
        if (sel == null) {
            mostrarAlerta("Seleccionar Producto", "Por favor seleccione un producto de la tabla para modificar.");
            return;
        }

        String precioStr = (this.vista.getTxtEditPrecioVenta() != null) ? this.vista.getTxtEditPrecioVenta().getText().trim() : "";
        String stockStr = (this.vista.getTxtEditStock() != null) ? this.vista.getTxtEditStock().getText().trim() : "";
        String compraStr = (this.vista.getTxtEditPrecioCompra() != null) ? this.vista.getTxtEditPrecioCompra().getText().trim() : "";

        Double precioV = parseDoubleSeguro(precioStr);
        Integer stock = parseEnteroNullable(stockStr);
        Double precioC = compraStr.isEmpty() ? parseDoubleSeguro(sel.getPrecioCompra()) : parseDoubleSeguro(compraStr);

        if (precioV == null || precioV < 0) {
            mostrarAlerta("Precio Inválido", "Por favor ingrese un precio de venta numérico válido (ej. 23.50).");
            if (this.vista.getTxtEditPrecioVenta() != null) this.vista.getTxtEditPrecioVenta().requestFocus();
            return;
        }
        if (stock == null || stock < 0) {
            mostrarAlerta("Stock Inválido", "Por favor ingrese una existencia entera mayor o igual a 0.");
            if (this.vista.getTxtEditStock() != null) this.vista.getTxtEditStock().requestFocus();
            return;
        }

        String pVentaFmt = String.format(Locale.US, "%.2f", precioV);
        String pCompraFmt = (precioC != null) ? String.format(Locale.US, "%.2f", precioC) : sel.getPrecioCompra();
        String stockFmt = String.valueOf(stock);

        sel.setPrecioVenta(pVentaFmt);
        sel.setStockActual(stockFmt);
        sel.setPrecioCompra(pCompraFmt);

        // Actualizar formulario en pestaña 3 también
        this.vista.getTxtProdVenta().setText(pVentaFmt);
        this.vista.getTxtProdStockAct().setText(stockFmt);
        this.vista.getTxtProdCompra().setText(pCompraFmt);

        // Refrescar tabla y preview QR
        this.vista.getTProductos().refresh();
        actualizarVistaQR(sel.getCodigoQr(), sel.getNombre(), sel.getContenidoNeto(), pVentaFmt);
        actualizarEtiquetasTiles();

        // Sincronizar en memoria y notificar a clientes en tiempo real
        ServidorQR.sincronizarCatalogoMemoria();
        sincronizarProductosJsonEnDisco();

        if (this.vista.getLblStatusCambioRapido() != null) {
            this.vista.getLblStatusCambioRapido().setText("✅ ¡Precio $" + pVentaFmt + " y Stock (" + stockFmt + ") confirmados en tiempo real!");
            this.vista.getLblStatusCambioRapido().setStyle("-fx-text-fill: #15803d; -fx-font-weight: bold;");
        }

        // Actualizar en base de datos si está conectada
        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            if (conexion.getConexion() != null) {
                BaseDatos bd = new BaseDatos(conexion.getConexion());
                bd.ejecutar("UPDATE Productos SET precio_venta = ?, stock_actual = ?, precio_compra = ? WHERE codigo_barras = ?",
                        precioV, stock, precioC, sel.getCodigoBarras());
            }
        } catch (Exception ignored) {}
    }

    private void imprimirTicketTermicoIndividual() {
        Producto seleccionado = this.vista.getTProductos().getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            String cod = this.vista.getTxtProdCodigo().getText().trim();
            if (!cod.isEmpty()) {
                seleccionado = buscarProductoEnCatalogo(cod);
            }
        }
        if (seleccionado == null && listaproducto.cantidad() > 0) {
            seleccionado = listaproducto.obtenerTodos().get(0);
        }
        if (seleccionado == null) {
            mostrarAlerta("Seleccionar Producto", "Por favor seleccione un producto para imprimir su ticket térmico.");
            return;
        }
        ImpresorEtiquetasPDF.generarTicketTermicoIndividual(seleccionado, ServidorQR.obtenerUrlBase());
    }

    // =========================================================================
    // PROMOCIONES AL GUSTO DEL VENDEDOR & SINCRONIZACIÓN WEB
    // =========================================================================

    private void actualizarCamposComboDinamico() {
        String tipo = (this.vista.getCbPromoTipo() != null && this.vista.getCbPromoTipo().getValue() != null)
                ? this.vista.getCbPromoTipo().getValue() : "COMBO";
        Producto base = (this.vista.getCbPromoProducto() != null) ? this.vista.getCbPromoProducto().getValue() : null;
        Producto extra = (this.vista.getCbPromoProducto2() != null) ? this.vista.getCbPromoProducto2().getValue() : null;
        String extraTxt = (this.vista.getTxtPromoPrecioExtra() != null) ? this.vista.getTxtPromoPrecioExtra().getText().trim() : "";

        if ("COMBO".equalsIgnoreCase(tipo)) {
            if (base != null) {
                Double pBase = parseDoubleSeguro(base.getPrecioVenta());
                double baseVal = (pBase != null) ? pBase : 0.0;
                Double pExtra = parseDoubleSeguro(extraTxt);

                if (pExtra != null && pExtra >= 0) {
                    double totalCombo = baseVal + pExtra;
                    if (this.vista.getTxtPromoPrecio() != null) {
                        this.vista.getTxtPromoPrecio().setText(String.format(Locale.US, "%.2f", totalCombo));
                    }
                }

                if (extra != null) {
                    String extraStr = (pExtra != null && pExtra > 0) ? String.format(Locale.US, "%.2f", pExtra) : "10.00";
                    String titActual = (this.vista.getTxtPromoTitulo() != null) ? this.vista.getTxtPromoTitulo().getText().trim() : "";
                    if (titActual.isEmpty() || titActual.startsWith("¡Combo ")) {
                        this.vista.getTxtPromoTitulo().setText("¡Combo " + base.getNombre() + " + " + extra.getNombre() + "!");
                    }
                    String detActual = (this.vista.getTxtPromoDetalle() != null) ? this.vista.getTxtPromoDetalle().getText().trim() : "";
                    if (detActual.isEmpty() || detActual.startsWith("En la compra de ")) {
                        this.vista.getTxtPromoDetalle().setText("En la compra de " + base.getNombre() + ", por solo +$" + extraStr + " llévate " + extra.getNombre() + ".");
                    }
                }
            }
        } else if ("2X1".equalsIgnoreCase(tipo)) {
            if (base != null) {
                if (this.vista.getTxtPromoPrecio() != null) {
                    this.vista.getTxtPromoPrecio().setText(base.getPrecioVenta());
                }
                String titActual = (this.vista.getTxtPromoTitulo() != null) ? this.vista.getTxtPromoTitulo().getText().trim() : "";
                if (titActual.isEmpty() || titActual.startsWith("¡2x1 en ")) {
                    this.vista.getTxtPromoTitulo().setText("¡2x1 en " + base.getNombre() + "!");
                }
                String detActual = (this.vista.getTxtPromoDetalle() != null) ? this.vista.getTxtPromoDetalle().getText().trim() : "";
                if (detActual.isEmpty() || detActual.startsWith("Compra 1 ")) {
                    this.vista.getTxtPromoDetalle().setText("Compra 1 " + base.getNombre() + " y el segundo va totalmente GRATIS.");
                }
            }
        } else if ("3X2".equalsIgnoreCase(tipo)) {
            if (base != null) {
                Double pBase = parseDoubleSeguro(base.getPrecioVenta());
                double baseVal = (pBase != null) ? pBase : 0.0;
                if (this.vista.getTxtPromoPrecio() != null) {
                    this.vista.getTxtPromoPrecio().setText(String.format(Locale.US, "%.2f", baseVal * 2));
                }
                String titActual = (this.vista.getTxtPromoTitulo() != null) ? this.vista.getTxtPromoTitulo().getText().trim() : "";
                if (titActual.isEmpty() || titActual.startsWith("¡3x2 en ")) {
                    this.vista.getTxtPromoTitulo().setText("¡3x2 en " + base.getNombre() + "!");
                }
                String detActual = (this.vista.getTxtPromoDetalle() != null) ? this.vista.getTxtPromoDetalle().getText().trim() : "";
                if (detActual.isEmpty() || detActual.startsWith("Lleva 3 ")) {
                    this.vista.getTxtPromoDetalle().setText("Lleva 3 " + base.getNombre() + " y paga solo 2.");
                }
            }
        }
    }

    private void cargarPromocionEnFormulario(PromocionSugerida sel) {
        if (sel == null) return;
        if (this.vista.getCbPromoTipo() != null) {
            this.vista.getCbPromoTipo().setValue(sel.getTipo());
        }
        if (this.vista.getTxtPromoTitulo() != null) {
            this.vista.getTxtPromoTitulo().setText(sel.getTitulo());
        }
        if (this.vista.getTxtPromoDetalle() != null) {
            this.vista.getTxtPromoDetalle().setText(sel.getDetalle());
        }
        if (this.vista.getTxtPromoPrecio() != null) {
            double p = sel.getPrecioNumerico();
            this.vista.getTxtPromoPrecio().setText(p > 0 ? String.format(Locale.US, "%.2f", p) : sel.getPrecioCombo());
        }
        if (this.vista.getTxtPromoNota() != null) {
            this.vista.getTxtPromoNota().setText(sel.getJustificacion());
        }

        String baseCod = sel.getProductoBase();
        String secCod = sel.getProductoSecundario();

        Producto pBase = buscarProductoEnCatalogo(baseCod);
        Producto pSec = buscarProductoEnCatalogo(secCod);

        if (this.vista.getCbPromoProducto() != null) {
            this.vista.getCbPromoProducto().setValue(pBase);
        }
        if (this.vista.getCbPromoProducto2() != null) {
            this.vista.getCbPromoProducto2().setValue(pSec);
        }

        if (pBase != null && sel.getPrecioNumerico() > 0) {
            Double pbVal = parseDoubleSeguro(pBase.getPrecioVenta());
            double baseVal = (pbVal != null) ? pbVal : 0.0;
            double extra = Math.max(0.0, sel.getPrecioNumerico() - baseVal);
            if (this.vista.getTxtPromoPrecioExtra() != null) {
                this.vista.getTxtPromoPrecioExtra().setText(String.format(Locale.US, "%.2f", extra));
            }
        }
    }

    private void crearPromocionPersonalizada() {
        String tipo = (this.vista.getCbPromoTipo() != null && this.vista.getCbPromoTipo().getValue() != null)
                ? this.vista.getCbPromoTipo().getValue() : "COMBO";
        String titulo = (this.vista.getTxtPromoTitulo() != null) ? this.vista.getTxtPromoTitulo().getText().trim() : "";
        String detalle = (this.vista.getTxtPromoDetalle() != null) ? this.vista.getTxtPromoDetalle().getText().trim() : "";
        String precioStr = (this.vista.getTxtPromoPrecio() != null) ? this.vista.getTxtPromoPrecio().getText().trim() : "";
        String nota = (this.vista.getTxtPromoNota() != null) ? this.vista.getTxtPromoNota().getText().trim() : "Válido este mes";

        Producto prodAsociado = (this.vista.getCbPromoProducto() != null) ? this.vista.getCbPromoProducto().getValue() : null;
        Producto prodAsociado2 = (this.vista.getCbPromoProducto2() != null) ? this.vista.getCbPromoProducto2().getValue() : null;

        if (titulo.isEmpty()) {
            mostrarAlerta("Falta Título", "Por favor ingrese un título para la promoción (ej. ¡Combo Coca Cola + Sabritas por $29!).");
            if (this.vista.getTxtPromoTitulo() != null) this.vista.getTxtPromoTitulo().requestFocus();
            return;
        }

        String prodAfectado = "";
        if (prodAsociado != null) {
            prodAfectado = prodAsociado.getCodigoQr();
        }
        if ("COMBO".equalsIgnoreCase(tipo) && prodAsociado2 != null) {
            prodAfectado = (prodAfectado.isEmpty() ? "" : prodAfectado + ",") + prodAsociado2.getCodigoQr();
        }

        Double precioVal = parseDoubleSeguro(precioStr);
        String precioFmt = (precioVal != null && precioVal > 0)
                ? String.format(Locale.US, "%.2f", precioVal)
                : (!precioStr.isEmpty() ? precioStr : "0.00");

        if (detalle.isEmpty()) {
            detalle = "Promoción especial activa en mostrador: " + titulo;
        }

        PromocionSugerida nuevaPromo = new PromocionSugerida(
                tipo,
                titulo,
                detalle,
                precioFmt,
                nota,
                prodAfectado
        );

        listapromociones.agregar(nuevaPromo);
        this.vista.getTPromosSugeridas().refresh();
        ServidorQR.actualizarPromocionesIA(listapromociones.obtenerTodos());
        sincronizarProductosJsonEnDisco();
        recalcularTotalCarrito();

        limpiarFormularioPromocion();
        mostrarAlerta("Promoción Creada", "¡Éxito! La promoción \"" + titulo + "\" fue creada, guardada y activada en caja y en el portal web en tiempo real.");
    }

    private void modificarPromocionSeleccionada() {
        PromocionSugerida sel = this.vista.getTPromosSugeridas().getSelectionModel().getSelectedItem();
        if (sel == null) {
            mostrarAlerta("Seleccionar Promoción", "Por favor seleccione una promoción de la tabla para modificarla.");
            return;
        }

        String tipo = (this.vista.getCbPromoTipo() != null && this.vista.getCbPromoTipo().getValue() != null)
                ? this.vista.getCbPromoTipo().getValue() : "COMBO";
        String titulo = (this.vista.getTxtPromoTitulo() != null) ? this.vista.getTxtPromoTitulo().getText().trim() : "";
        String detalle = (this.vista.getTxtPromoDetalle() != null) ? this.vista.getTxtPromoDetalle().getText().trim() : "";
        String precioStr = (this.vista.getTxtPromoPrecio() != null) ? this.vista.getTxtPromoPrecio().getText().trim() : "";
        String nota = (this.vista.getTxtPromoNota() != null) ? this.vista.getTxtPromoNota().getText().trim() : "Válido este mes";

        Producto prodAsociado = (this.vista.getCbPromoProducto() != null) ? this.vista.getCbPromoProducto().getValue() : null;
        Producto prodAsociado2 = (this.vista.getCbPromoProducto2() != null) ? this.vista.getCbPromoProducto2().getValue() : null;

        if (titulo.isEmpty()) {
            mostrarAlerta("Falta Título", "Por favor ingrese un título para la promoción.");
            if (this.vista.getTxtPromoTitulo() != null) this.vista.getTxtPromoTitulo().requestFocus();
            return;
        }

        String prodAfectado = "";
        if (prodAsociado != null) {
            prodAfectado = prodAsociado.getCodigoQr();
        }
        if ("COMBO".equalsIgnoreCase(tipo) && prodAsociado2 != null) {
            prodAfectado = (prodAfectado.isEmpty() ? "" : prodAfectado + ",") + prodAsociado2.getCodigoQr();
        }

        Double precioVal = parseDoubleSeguro(precioStr);
        String precioFmt = (precioVal != null && precioVal > 0)
                ? String.format(Locale.US, "%.2f", precioVal)
                : (!precioStr.isEmpty() ? precioStr : "0.00");

        sel.setTipo(tipo);
        sel.setTitulo(titulo);
        sel.setDetalle(detalle);
        sel.setPrecioCombo(precioFmt);
        sel.setJustificacion(nota);
        if (!prodAfectado.isEmpty()) {
            sel.setProductosAfectados(prodAfectado);
        }

        this.vista.getTPromosSugeridas().refresh();
        ServidorQR.actualizarPromocionesIA(listapromociones.obtenerTodos());
        sincronizarProductosJsonEnDisco();
        recalcularTotalCarrito();

        mostrarAlerta("Promoción Actualizada", "¡Éxito! La promoción \"" + titulo + "\" fue actualizada en el sistema, caja registradora y portal web.");
    }

    private void eliminarPromocionSeleccionada() {
        PromocionSugerida sel = this.vista.getTPromosSugeridas().getSelectionModel().getSelectedItem();
        if (sel == null) {
            mostrarAlerta("Seleccionar Promoción", "Por favor seleccione una promoción de la tabla para eliminarla.");
            return;
        }
        listapromociones.eliminar(sel);
        this.vista.getTPromosSugeridas().refresh();
        ServidorQR.actualizarPromocionesIA(listapromociones.obtenerTodos());
        sincronizarProductosJsonEnDisco();
        recalcularTotalCarrito();
        limpiarFormularioPromocion();
        mostrarAlerta("Promoción Eliminada", "La promoción \"" + sel.getTitulo() + "\" ha sido removida del sistema.");
    }

    private void limpiarFormularioPromocion() {
        if (this.vista.getTPromosSugeridas() != null) {
            this.vista.getTPromosSugeridas().getSelectionModel().clearSelection();
        }
        if (this.vista.getTxtPromoTitulo() != null) this.vista.getTxtPromoTitulo().clear();
        if (this.vista.getTxtPromoDetalle() != null) this.vista.getTxtPromoDetalle().clear();
        if (this.vista.getTxtPromoPrecio() != null) this.vista.getTxtPromoPrecio().clear();
        if (this.vista.getTxtPromoPrecioExtra() != null) this.vista.getTxtPromoPrecioExtra().clear();
        if (this.vista.getTxtPromoNota() != null) this.vista.getTxtPromoNota().clear();
        if (this.vista.getCbPromoProducto() != null) this.vista.getCbPromoProducto().setValue(null);
        if (this.vista.getCbPromoProducto2() != null) this.vista.getCbPromoProducto2().setValue(null);
        if (this.vista.getCbPromoTipo() != null) this.vista.getCbPromoTipo().getSelectionModel().selectFirst();
    }

    private void sincronizarProductosJsonEnDisco() {
        try {
            File webDir = new File("web");
            if (!webDir.exists()) webDir = new File(System.getProperty("user.dir"), "web");
            File jsonFile = new File(webDir, "productos.json");

            StringBuilder sb = new StringBuilder();
            sb.append("{\n");
            sb.append("  \"tiendas\": {\n");
            sb.append("    \"tiendita\": {\n");
            sb.append("      \"nombre\": \"Tiendita de la Esquina\",\n");
            sb.append("      \"slogan\": \"Portal Oficial de Verificación de Precios y Promociones\",\n");
            sb.append("      \"direccion\": \"Tu tiendita de confianza\",\n");
            sb.append("      \"color\": \"#10b981\",\n");
            sb.append("      \"productos\": [\n");

            ObservableList<Producto> prods = listaproducto.obtenerTodos();
            ObservableList<PromocionSugerida> promos = listapromociones.obtenerTodos();
            for (int i = 0; i < prods.size(); i++) {
                Producto p = prods.get(i);
                double pV = 0.0;
                try { pV = Double.parseDouble(p.getPrecioVenta()); } catch (Exception ignored) {}
                int st = 0;
                try { st = Integer.parseInt(p.getStockActual()); } catch (Exception ignored) {}
                boolean disp = st > 0;
                String imgName = ServidorQR.obtenerNombreImagen(p.getCodigoQr());

                String promoTipoProd = null;
                for (PromocionSugerida pr : promos) {
                    for (String cod : pr.getCodigosArray()) {
                        if (cod.equalsIgnoreCase(p.getCodigoQr()) || cod.equalsIgnoreCase(p.getCodigoBarras())) {
                            promoTipoProd = pr.getTipo();
                            break;
                        }
                    }
                    if (promoTipoProd != null) break;
                }
                String promoJson = (promoTipoProd != null) ? "\"" + promoTipoProd.replace("\"", "\\\"") + "\"" : "null";

                sb.append("        {\n");
                sb.append("          \"codigoQr\": \"").append(p.getCodigoQr()).append("\",\n");
                sb.append("          \"codigoBarras\": \"").append(p.getCodigoBarras()).append("\",\n");
                sb.append("          \"nombre\": \"").append(p.getNombre().replace("\"", "\\\"")).append("\",\n");
                sb.append("          \"categoria\": \"").append(p.getCategoria().toUpperCase()).append("\",\n");
                sb.append("          \"contenido\": \"").append(p.getContenidoNeto()).append("\",\n");
                sb.append("          \"precio\": ").append(String.format(Locale.US, "%.2f", pV)).append(",\n");
                sb.append("          \"stock\": ").append(st).append(",\n");
                sb.append("          \"disponible\": ").append(disp).append(",\n");
                sb.append("          \"promo\": ").append(promoJson).append(",\n");
                sb.append("          \"imagen\": \"img/").append(imgName).append("\"\n");
                sb.append("        }").append(i < prods.size() - 1 ? "," : "").append("\n");
            }
            sb.append("      ],\n");
            sb.append("      \"promociones\": [\n");

            for (int j = 0; j < promos.size(); j++) {
                PromocionSugerida pr = promos.get(j);
                String badge = "badge-combo";
                if ("2X1".equalsIgnoreCase(pr.getTipo()) || "3X2".equalsIgnoreCase(pr.getTipo())) badge = "badge-2x1";
                else if ("DESCUENTO".equalsIgnoreCase(pr.getTipo()) || "PRECIO ESPECIAL".equalsIgnoreCase(pr.getTipo())) badge = "badge-desc";

                String[] codigos = pr.getCodigosArray();
                StringBuilder arrCod = new StringBuilder("[");
                for (int k = 0; k < codigos.length; k++) {
                    arrCod.append("\"").append(codigos[k].replace("\"", "\\\"")).append("\"");
                    if (k < codigos.length - 1) arrCod.append(", ");
                }
                arrCod.append("]");

                sb.append("        {\n");
                sb.append("          \"tipo\": \"").append(pr.getTipo()).append("\",\n");
                sb.append("          \"titulo\": \"").append(pr.getTitulo().replace("\"", "\\\"")).append("\",\n");
                sb.append("          \"detalle\": \"").append(pr.getDetalle().replace("\"", "\\\"")).append("\",\n");
                sb.append("          \"precioCombo\": \"").append(pr.getPrecioCombo()).append("\",\n");
                sb.append("          \"ahorro\": \"").append(pr.getJustificacion().replace("\"", "\\\"")).append("\",\n");
                sb.append("          \"justificacion\": \"").append(pr.getJustificacion().replace("\"", "\\\"")).append("\",\n");
                sb.append("          \"productosAfectados\": ").append(arrCod.toString()).append(",\n");
                sb.append("          \"badgeClass\": \"").append(badge).append("\"\n");
                sb.append("        }").append(j < promos.size() - 1 ? "," : "").append("\n");
            }
            sb.append("      ]\n");
            sb.append("    }\n");
            sb.append("  }\n");
            sb.append("}\n");

            java.nio.file.Files.writeString(jsonFile.toPath(), sb.toString(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("⚠️ Error sincronizando productos.json en disco: " + e.getMessage());
        }
    }

    // =========================================================================
    // FILTROS DIRECTOS A BD, BAJA LÓGICA, IMÁGENES Y ALERTAS DE INVENTARIO
    // =========================================================================

    private void actualizarComboSubcategoriasFiltro(String idCat) {
        if (this.vista.getCbFiltroSubcat() == null) return;
        ObservableList<Subcategoria> items = FXCollections.observableArrayList();
        items.add(new Subcategoria("0", "0", "Todas", "Todas las Subcategorías", "", "1"));
        for (Subcategoria s : listasubcategoria.obtenerTodos()) {
            if ("0".equals(idCat) || idCat.equals(s.getIdCategoria())) {
                items.add(s);
            }
        }
        this.vista.getCbFiltroSubcat().setItems(items);
        this.vista.getCbFiltroSubcat().getSelectionModel().selectFirst();
    }

    private void filtrarSubcategoriasEnFormulario(Categoria catSel) {
        if (this.vista.getCbProdSubcat() == null) return;
        ObservableList<Subcategoria> items = FXCollections.observableArrayList();
        for (Subcategoria s : listasubcategoria.obtenerTodos()) {
            if (catSel == null || (catSel.getIdCategoria() != null && catSel.getIdCategoria().equals(s.getIdCategoria()))) {
                items.add(s);
            }
        }
        this.vista.getCbProdSubcat().setItems(items);
        if (!items.isEmpty()) {
            this.vista.getCbProdSubcat().getSelectionModel().selectFirst();
        }
    }

    private void aplicarFiltrosCatalogo() {
        Categoria cat = (this.vista.getCbFiltroCat() != null) ? this.vista.getCbFiltroCat().getValue() : null;
        Subcategoria sub = (this.vista.getCbFiltroSubcat() != null) ? this.vista.getCbFiltroSubcat().getValue() : null;
        String estado = (this.vista.getCbFiltroEstado() != null && this.vista.getCbFiltroEstado().getValue() != null)
                ? this.vista.getCbFiltroEstado().getValue() : "ACTIVOS";
        String txt = (this.vista.getTxtBuscarCatalogo() != null) ? this.vista.getTxtBuscarCatalogo().getText() : "";

        String idCat = (cat != null && cat.getIdCategoria() != null) ? cat.getIdCategoria() : "0";
        String idSub = (sub != null && sub.getIdSubcategoria() != null) ? sub.getIdSubcategoria() : "0";

        if (!ConexionBD.isServicioDesconectado()) {
            // Consulta directa a SQL Server mediante VistaProductosPOS
            ServicioConsultasBD.recargarProductosDesdeBD(listaproducto, idCat, idSub, estado, filtroSoloBajoStock, txt);
            this.vista.getTProductos().setItems(listaproducto.obtenerTodos());
            this.vista.getTProductos().refresh();
        } else {
            String q = (txt != null) ? txt.toLowerCase().trim() : "";
            ObservableList<Producto> filtrados = FXCollections.observableArrayList();
            for (Producto p : listaproducto.obtenerTodos()) {
                boolean okCat = "0".equals(idCat) || (p.getCategoria() != null && cat != null && p.getCategoria().equalsIgnoreCase(cat.getNombre()));
                boolean okSub = "0".equals(idSub) || (p.getSubcategoria() != null && sub != null && p.getSubcategoria().equalsIgnoreCase(sub.getNombre()));
                boolean okEst = "TODOS".equals(estado)
                        || ("ACTIVOS".equals(estado) && !"0".equals(p.getEstado()))
                        || ("INACTIVOS".equals(estado) && "0".equals(p.getEstado()));
                boolean okStock = !filtroSoloBajoStock
                        || parseEnteroSeguro(p.getStockActual(), 0) <= parseEnteroSeguro(p.getStockMinimo(), 0);
                boolean okTxt = q.isEmpty()
                        || (p.getNombre() != null && p.getNombre().toLowerCase().contains(q))
                        || (p.getCodigoBarras() != null && p.getCodigoBarras().toLowerCase().contains(q))
                        || (p.getCategoria() != null && p.getCategoria().toLowerCase().contains(q))
                        || (p.getSubcategoria() != null && p.getSubcategoria().toLowerCase().contains(q));
                if (okCat && okSub && okEst && okStock && okTxt) {
                    filtrados.add(p);
                }
            }
            this.vista.getTProductos().setItems(filtrados);
        }
        actualizarBadgeAlertas();
    }

    private void actualizarBadgeAlertas() {
        if (this.vista.getBtnAlertaStockBajo() == null) return;
        int alertas = 0;
        for (Producto p : listaproducto.obtenerTodos()) {
            if (!"0".equals(p.getEstado())
                    && parseEnteroSeguro(p.getStockActual(), 0) <= parseEnteroSeguro(p.getStockMinimo(), 0)) {
                alertas++;
            }
        }
        this.vista.getBtnAlertaStockBajo().setText("⚠ " + alertas + " Alertas");
    }

    private void alternarBajaLogicaProducto() {
        Producto sel = this.vista.getTProductos().getSelectionModel().getSelectedItem();
        if (sel == null) {
            mostrarAlerta("Seleccionar Producto", "Seleccione un producto de la tabla para aplicar Baja Lógica / Reactivar.");
            return;
        }
        boolean activar = "0".equals(sel.getEstado());
        String nuevoEstado = activar ? "1" : "0";
        sel.setEstado(nuevoEstado);

        try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
            if (con.getConexion() != null) {
                BaseDatos bd = new BaseDatos(con.getConexion());
                bd.ejecutar("UPDATE Productos SET estado = ? WHERE codigo_barras = ?", Integer.parseInt(nuevoEstado), sel.getCodigoBarras());
            }
        } catch (Exception ignored) {}

        this.vista.getTProductos().refresh();
        ServidorQR.sincronizarCatalogoMemoria();
        sincronizarProductosJsonEnDisco();
        aplicarFiltrosCatalogo();
        mostrarAlerta(activar ? "Producto Reactivado" : "Baja Lógica Aplicada",
                "El producto '" + sel.getNombre() + "' quedó en estado: " + (activar ? "ACTIVO" : "INACTIVO (Baja Lógica)") + ".");
    }

    private void mostrarImagenProducto(javafx.scene.image.ImageView view, String nombreImg) {
        if (view == null) return;
        File f = ServicioConsultasBD.resolverArchivoImagen(nombreImg);
        if (f != null && f.exists()) {
            try (FileInputStream fis = new FileInputStream(f)) {
                view.setImage(new Image(fis));
                return;
            } catch (Exception ignored) {}
        }
        view.setImage(null);
    }

    private void seleccionarImagenParaCatalogo() {
        Producto sel = this.vista.getTProductos().getSelectionModel().getSelectedItem();
        if (sel == null) {
            mostrarAlerta("Seleccionar Producto", "Seleccione primero un producto en el catálogo.");
            return;
        }
        File archivo = abrirSelectorImagen();
        if (archivo == null) return;
        String nombreCopia = ServicioConsultasBD.copiarImagenSeleccionada(archivo, sel.getCodigoQr());
        if (!nombreCopia.isEmpty()) {
            sel.setImagen(nombreCopia);
            mostrarImagenProducto(this.vista.getImgProductoCatalogo(), nombreCopia);
            try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
                if (con.getConexion() != null) {
                    BaseDatos bd = new BaseDatos(con.getConexion());
                    bd.ejecutar("UPDATE Productos SET imagen = ? WHERE codigo_barras = ?", nombreCopia, sel.getCodigoBarras());
                }
            } catch (Exception ignored) {}
            sincronizarProductosJsonEnDisco();
            mostrarAlerta("Imagen Actualizada", "Se asignó la imagen '" + nombreCopia + "' al producto " + sel.getNombre() + ".");
        }
    }

    private void seleccionarImagenParaFormulario() {
        File archivo = abrirSelectorImagen();
        if (archivo == null) return;
        String qr = this.vista.getTxtProdQrId().getText().trim();
        if (qr.isEmpty()) qr = "PROD_" + System.currentTimeMillis();
        String nombreCopia = ServicioConsultasBD.copiarImagenSeleccionada(archivo, qr);
        if (!nombreCopia.isEmpty()) {
            imagenTemporalForm = nombreCopia;
            mostrarImagenProducto(this.vista.getImgProductoForm(), nombreCopia);
        }
    }

    private File abrirSelectorImagen() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Seleccionar Imagen del Producto");
        fc.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Imágenes (PNG, JPG, JPEG)", "*.png", "*.jpg", "*.jpeg")
        );
        return fc.showOpenDialog(this.vista.getTabPrincipal().getScene().getWindow());
    }

    // =========================================================================
    // ADMINISTRACIÓN DE CATEGORÍAS Y SUBCATEGORÍAS (CONEXIÓN DIRECTA A BD)
    // =========================================================================

    private void guardarCategoria() {
        String nom = this.vista.getTxtCatNom().getText().trim();
        String desc = this.vista.getTxtCatDesc().getText().trim();
        if (nom.isEmpty()) {
            mostrarAlerta("Nombre Requerido", "Ingrese el nombre de la categoría.");
            return;
        }
        int nuevoId = listacategoria.cantidad() + 1;
        try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
            if (con.getConexion() != null) {
                BaseDatos bd = new BaseDatos(con.getConexion());
                int idBd = bd.insertarYObtenerId("INSERT INTO Categorias (nombre, descripcion, estado) VALUES (?, ?, 1)", nom, desc);
                if (idBd > 0) nuevoId = idBd;
            }
        } catch (Exception ignored) {}

        Categoria c = new Categoria(String.valueOf(nuevoId), nom, desc, "1");
        if (!listacategoria.agregar(c)) {
            mostrarAlerta("Duplicado", "Ya existe una categoría con el nombre '" + nom + "'.");
            return;
        }
        refrescarCombosCategorias();
        this.vista.getTxtCatNom().clear();
        this.vista.getTxtCatDesc().clear();
    }

    private void modificarCategoria() {
        Categoria sel = this.vista.getTCategorias().getSelectionModel().getSelectedItem();
        if (sel == null) {
            mostrarAlerta("Seleccionar Categoría", "Seleccione una categoría de la tabla.");
            return;
        }
        String nom = this.vista.getTxtCatNom().getText().trim();
        String desc = this.vista.getTxtCatDesc().getText().trim();
        if (nom.isEmpty()) return;

        sel.setNombre(nom);
        sel.setDescripcion(desc);
        try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
            if (con.getConexion() != null) {
                BaseDatos bd = new BaseDatos(con.getConexion());
                bd.ejecutar("UPDATE Categorias SET nombre = ?, descripcion = ? WHERE id_categoria = ?", nom, desc, parseEnteroSeguro(sel.getIdCategoria(), 0));
            }
        } catch (Exception ignored) {}
        this.vista.getTCategorias().refresh();
        refrescarCombosCategorias();
    }

    private void alternarBajaCategoria() {
        Categoria sel = this.vista.getTCategorias().getSelectionModel().getSelectedItem();
        if (sel == null) return;
        String nuevoEst = "0".equals(sel.getEstado()) ? "1" : "0";
        sel.setEstado(nuevoEst);
        try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
            if (con.getConexion() != null) {
                BaseDatos bd = new BaseDatos(con.getConexion());
                bd.ejecutar("UPDATE Categorias SET estado = ? WHERE id_categoria = ?", Integer.parseInt(nuevoEst), parseEnteroSeguro(sel.getIdCategoria(), 0));
            }
        } catch (Exception ignored) {}
        this.vista.getTCategorias().refresh();
    }

    private void guardarSubcategoria() {
        Categoria padre = this.vista.getCbSubcatPadre().getValue();
        String nom = this.vista.getTxtSubcatNom().getText().trim();
        String desc = this.vista.getTxtSubcatDesc().getText().trim();
        if (padre == null || nom.isEmpty()) {
            mostrarAlerta("Datos Incompletos", "Seleccione una categoría padre e ingrese el nombre de la subcategoría.");
            return;
        }
        int nuevoId = listasubcategoria.cantidad() + 1;
        try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
            if (con.getConexion() != null) {
                BaseDatos bd = new BaseDatos(con.getConexion());
                int idBd = bd.insertarYObtenerId(
                        "INSERT INTO Subcategorias (id_categoria, nombre, descripcion, estado) VALUES (?, ?, ?, 1)",
                        parseEnteroSeguro(padre.getIdCategoria(), 1), nom, desc
                );
                if (idBd > 0) nuevoId = idBd;
            }
        } catch (Exception ignored) {}

        Subcategoria s = new Subcategoria(String.valueOf(nuevoId), padre.getIdCategoria(), padre.getNombre(), nom, desc, "1");
        if (!listasubcategoria.agregar(s)) {
            mostrarAlerta("Duplicado", "Ya existe esa subcategoría en la categoría seleccionada.");
            return;
        }
        this.vista.getTxtSubcatNom().clear();
        this.vista.getTxtSubcatDesc().clear();
        refrescarCombosCategorias();
    }

    private void modificarSubcategoria() {
        Subcategoria sel = this.vista.getTSubcategorias().getSelectionModel().getSelectedItem();
        Categoria padre = this.vista.getCbSubcatPadre().getValue();
        if (sel == null || padre == null) return;
        String nom = this.vista.getTxtSubcatNom().getText().trim();
        String desc = this.vista.getTxtSubcatDesc().getText().trim();
        if (nom.isEmpty()) return;

        sel.setIdCategoria(padre.getIdCategoria());
        sel.setNombreCategoria(padre.getNombre());
        sel.setNombre(nom);
        sel.setDescripcion(desc);
        try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
            if (con.getConexion() != null) {
                BaseDatos bd = new BaseDatos(con.getConexion());
                bd.ejecutar("UPDATE Subcategorias SET id_categoria = ?, nombre = ?, descripcion = ? WHERE id_subcategoria = ?",
                        parseEnteroSeguro(padre.getIdCategoria(), 1), nom, desc, parseEnteroSeguro(sel.getIdSubcategoria(), 0));
            }
        } catch (Exception ignored) {}
        this.vista.getTSubcategorias().refresh();
        refrescarCombosCategorias();
    }

    private void alternarBajaSubcategoria() {
        Subcategoria sel = this.vista.getTSubcategorias().getSelectionModel().getSelectedItem();
        if (sel == null) return;
        String nuevoEst = "0".equals(sel.getEstado()) ? "1" : "0";
        sel.setEstado(nuevoEst);
        try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
            if (con.getConexion() != null) {
                BaseDatos bd = new BaseDatos(con.getConexion());
                bd.ejecutar("UPDATE Subcategorias SET estado = ? WHERE id_subcategoria = ?",
                        Integer.parseInt(nuevoEst), parseEnteroSeguro(sel.getIdSubcategoria(), 0));
            }
        } catch (Exception ignored) {}
        this.vista.getTSubcategorias().refresh();
    }

    private void refrescarCombosCategorias() {
        if (this.vista.getCbFiltroCat() != null) {
            ObservableList<Categoria> catsFiltro = FXCollections.observableArrayList();
            catsFiltro.add(new Categoria("0", "Todas las Categorías", "", "1"));
            catsFiltro.addAll(listacategoria.obtenerTodos());
            this.vista.getCbFiltroCat().setItems(catsFiltro);
            this.vista.getCbFiltroCat().getSelectionModel().selectFirst();
        }
        if (this.vista.getCbCatReporte() != null) {
            ObservableList<Categoria> catsRep = FXCollections.observableArrayList();
            catsRep.add(new Categoria("0", "Todas", "", "1"));
            catsRep.addAll(listacategoria.obtenerTodos());
            this.vista.getCbCatReporte().setItems(catsRep);
            this.vista.getCbCatReporte().getSelectionModel().selectFirst();
        }
        if (this.vista.getCbSubcatReporte() != null) {
            ObservableList<Subcategoria> subsRep = FXCollections.observableArrayList();
            subsRep.add(new Subcategoria("0", "0", "Todas", "Todas", "", "1"));
            subsRep.addAll(listasubcategoria.obtenerTodos());
            this.vista.getCbSubcatReporte().setItems(subsRep);
            this.vista.getCbSubcatReporte().getSelectionModel().selectFirst();
        }
    }

    // =========================================================================
    // GESTIÓN DE DEVOLUCIONES (PARCIAL / TOTAL + REINTEGRO BD + COMPROBANTE)
    // =========================================================================

    private void cargarVentasYDevolucionesDesdeBD() {
        listaventas.obtenerTodos().clear();
        listaventas.obtenerTodos().addAll(ServicioConsultasBD.consultarVentasDesdeBD(""));
        listadevoluciones.obtenerTodos().clear();
        listadevoluciones.obtenerTodos().addAll(ServicioConsultasBD.consultarDevolucionesDesdeBD());
    }

    private void buscarVentaParaDevolucion() {
        String folio = (this.vista.getTxtBuscarFolioDev() != null) ? this.vista.getTxtBuscarFolioDev().getText().trim() : "";
        listaventas.obtenerTodos().clear();
        listaventas.obtenerTodos().addAll(ServicioConsultasBD.consultarVentasDesdeBD(folio));
        if (!listaventas.obtenerTodos().isEmpty()) {
            this.vista.getTVentasDev().getSelectionModel().selectFirst();
        } else {
            listadetalledev.obtenerTodos().clear();
        }
    }

    private void cargarDetalleVentaParaDevolucion(String folio) {
        listadetalledev.obtenerTodos().clear();
        listadetalledev.obtenerTodos().addAll(ServicioConsultasBD.consultarDetalleVentaDesdeBD(folio));
    }

    private void procesarDevolucion(boolean devolucionTotal) {
        Venta ventaSel = this.vista.getTVentasDev().getSelectionModel().getSelectedItem();
        if (ventaSel == null) {
            mostrarAlerta("Seleccionar Venta", "Seleccione un ticket de la tabla de ventas.");
            return;
        }
        if ("DEVUELTA_TOTAL".equalsIgnoreCase(ventaSel.getEstado())) {
            mostrarAlerta("Venta Ya Devuelta", "El ticket #" + ventaSel.getFolio() + " ya fue devuelto en su totalidad.");
            return;
        }

        String motivo = (this.vista.getTxtMotivoDev() != null) ? this.vista.getTxtMotivoDev().getText().trim() : "";
        if (motivo.isEmpty()) motivo = "Devolución solicitada por el cliente en mostrador";

        List<DetalleVenta> aDevolver = new ArrayList<>();
        if (devolucionTotal) {
            for (DetalleVenta dv : listadetalledev.obtenerTodos()) {
                if (dv.getCantidad() > 0) aDevolver.add(dv);
            }
        } else {
            DetalleVenta itemSel = this.vista.getTDetalleVentaDev().getSelectionModel().getSelectedItem();
            if (itemSel == null) {
                mostrarAlerta("Seleccionar Producto", "Seleccione un artículo de la tabla de detalle para devolución parcial.");
                return;
            }
            Integer cant = parseEnteroNullable(this.vista.getTxtCantDevolver().getText().trim());
            if (cant == null || cant <= 0 || cant > itemSel.getCantidad()) {
                mostrarAlerta("Cantidad Inválida", "Ingrese una cantidad entre 1 y " + itemSel.getCantidad() + ".");
                return;
            }
            DetalleVenta copia = new DetalleVenta(itemSel.getIdProducto(), itemSel.getCodigoBarras(), itemSel.getNombre(), cant, itemSel.getPrecioUnitario());
            aDevolver.add(copia);
        }

        if (aDevolver.isEmpty()) {
            mostrarAlerta("Sin Artículos", "No hay piezas disponibles por devolver en este ticket.");
            return;
        }

        double totalReembolso = 0.0;
        for (DetalleVenta d : aDevolver) totalReembolso += d.getSubtotal();
        totalReembolso = Math.round(totalReembolso * 100.0) / 100.0;

        int folioInt = parseEnteroSeguro(ventaSel.getFolio(), 0);
        int idDevGenerado = listadevoluciones.cantidad() + 1;
        String tipoDev = devolucionTotal ? "TOTAL" : "PARCIAL";
        List<String[]> itemsPdf = new ArrayList<>();

        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            Connection conn = conexion.getConexion();
            if (conn != null) {
                boolean autoCommit = conn.getAutoCommit();
                conn.setAutoCommit(false);
                try {
                    BaseDatos bd = new BaseDatos(conn);
                    int idBd = bd.insertarYObtenerId(
                            "INSERT INTO Devoluciones (folio_venta, tipo_devolucion, monto_reembolsado, motivo) VALUES (?, ?, ?, ?)",
                            folioInt, tipoDev, totalReembolso, motivo
                    );
                    if (idBd > 0) idDevGenerado = idBd;

                    for (DetalleVenta d : aDevolver) {
                        int idProdInt = parseEnteroSeguro(d.getIdProducto(), 0);
                        Producto prodMem = buscarProductoPorId(d.getIdProducto());
                        int stockAnt = (prodMem != null) ? parseEnteroSeguro(prodMem.getStockActual(), 0) : 0;
                        int stockNvo = stockAnt + d.getCantidad();

                        bd.ejecutar("INSERT INTO Detalle_Devoluciones (id_devolucion, id_producto, cantidad, precio_unitario, subtotal_reembolsado) VALUES (?, ?, ?, ?, ?)",
                                idDevGenerado, idProdInt, d.getCantidad(), d.getPrecioUnitario(), d.getSubtotal());
                        bd.ejecutar("UPDATE Detalle_Ventas SET cantidad_devuelta = cantidad_devuelta + ? WHERE folio_venta = ? AND id_producto = ?",
                                d.getCantidad(), folioInt, idProdInt);
                        bd.ejecutar("UPDATE Productos SET stock_actual = stock_actual + ? WHERE id_producto = ?",
                                d.getCantidad(), idProdInt);
                        bd.ejecutar("INSERT INTO Movimientos_Inventario (id_producto, tipo_movimiento, cantidad, stock_anterior, stock_nuevo, motivo, folio_venta) VALUES (?, 'DEVOLUCION', ?, ?, ?, ?, ?)",
                                idProdInt, d.getCantidad(), stockAnt, stockNvo, "Devolución " + tipoDev + " #" + idDevGenerado + ": " + motivo, folioInt);

                        if (prodMem != null) prodMem.setStockActual(String.valueOf(stockNvo));
                        itemsPdf.add(new String[]{d.getNombre(), String.valueOf(d.getCantidad()), df.format(d.getPrecioUnitario()), df.format(d.getSubtotal())});
                    }

                    String nuevoEstVenta = devolucionTotal ? "DEVUELTA_TOTAL" : "DEVUELTA_PARCIAL";
                    bd.ejecutar("UPDATE Ventas SET estado = ? WHERE folio = ?", nuevoEstVenta, folioInt);
                    conn.commit();
                } catch (SQLException ex) {
                    try { conn.rollback(); } catch (SQLException ignored) {}
                    mostrarAlerta("Error BD Devolución", ex.getMessage());
                    return;
                } finally {
                    try { conn.setAutoCommit(autoCommit); } catch (SQLException ignored) {}
                }
            } else {
                for (DetalleVenta d : aDevolver) {
                    Producto prodMem = buscarProductoPorId(d.getIdProducto());
                    if (prodMem != null) {
                        int nvo = parseEnteroSeguro(prodMem.getStockActual(), 0) + d.getCantidad();
                        prodMem.setStockActual(String.valueOf(nvo));
                    }
                    itemsPdf.add(new String[]{d.getNombre(), String.valueOf(d.getCantidad()), df.format(d.getPrecioUnitario()), df.format(d.getSubtotal())});
                }
            }
        } catch (SQLException ex) {
            mostrarAlerta("Error BD", ex.getMessage());
            return;
        }

        GeneradorTicketsPDF.generarComprobanteDevolucion(idDevGenerado, folioInt, fechaHoraActual(), tipoDev, motivo, itemsPdf, totalReembolso);
        cargarVentasYDevolucionesDesdeBD();
        cargarDetalleVentaParaDevolucion(ventaSel.getFolio());
        cargarAuditoria();
        this.vista.getTProductos().refresh();
        actualizarBadgeAlertas();
        mostrarAlerta("Devolución Procesada", "✅ Devolución #" + idDevGenerado + " registrada.\nExistencias reintegradas y comprobante PDF generado.");
    }

    // =========================================================================
    // REPORTES JASPERREPORTS (13 REPORTES, VISTA PREVIA JAVAFX Y EXPORTACIÓN PDF)
    // =========================================================================

    private ReporteBase prepararReporteSeleccionado() {
        ReporteBase rep = (this.vista.getCbReporteJasper() != null) ? this.vista.getCbReporteJasper().getValue() : null;
        if (rep == null) return null;
        LocalDate ini = (this.vista.getDpFechaInicioRep() != null) ? this.vista.getDpFechaInicioRep().getValue() : LocalDate.now().minusMonths(2);
        LocalDate fin = (this.vista.getDpFechaFinRep() != null) ? this.vista.getDpFechaFinRep().getValue() : LocalDate.now();
        Categoria cat = (this.vista.getCbCatReporte() != null) ? this.vista.getCbCatReporte().getValue() : null;
        Subcategoria sub = (this.vista.getCbSubcatReporte() != null) ? this.vista.getCbSubcatReporte().getValue() : null;

        Integer idCat = (cat != null) ? parseEnteroSeguro(cat.getIdCategoria(), 0) : 0;
        String nomCat = (cat != null) ? cat.getNombre() : "Todas";
        Integer idSub = (sub != null) ? parseEnteroSeguro(sub.getIdSubcategoria(), 0) : 0;
        String nomSub = (sub != null) ? sub.getNombre() : "Todas";
        rep.setFiltros(ini, fin, idCat, nomCat, idSub, nomSub);
        return rep;
    }

    private void generarVistaPreviaJasper() {
        ReporteBase rep = prepararReporteSeleccionado();
        if (rep == null) return;
        try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
            if (con.getConexion() == null) {
                mostrarAlerta("Se Requiere SQL Server", "Para generar reportes JasperReports directos de la BD, habilite TCP/IP ejecutando 'activar_sql_tcpip.bat' como Administrador.");
                return;
            }
            jasperPrintActual = rep.generarJasperPrint(con.getConexion());
            paginaActualJasper = 0;
            mostrarPaginaJasper(0);
        } catch (Exception e) {
            mostrarAlerta("Error JasperReports", "No se pudo generar la vista previa: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void mostrarPaginaJasper(int indice) {
        if (jasperPrintActual == null || jasperPrintActual.getPages() == null || jasperPrintActual.getPages().isEmpty()) {
            if (this.vista.getLblPagRep() != null) this.vista.getLblPagRep().setText("Página 0 / 0");
            if (this.vista.getImgPreviewJasper() != null) this.vista.getImgPreviewJasper().setImage(null);
            return;
        }
        int totalPags = jasperPrintActual.getPages().size();
        if (indice < 0) indice = 0;
        if (indice >= totalPags) indice = totalPags - 1;
        paginaActualJasper = indice;
        try {
            ReporteBase rep = prepararReporteSeleccionado();
            java.awt.image.BufferedImage bi = rep.renderizarPaginaPreview(jasperPrintActual, paginaActualJasper, 1.35f);
            this.vista.getImgPreviewJasper().setImage(ServicioReportesJasper.convertirBufferedImageAFx(bi));
            this.vista.getLblPagRep().setText("Página " + (paginaActualJasper + 1) + " / " + totalPags);
        } catch (Exception ignored) {}
    }

    private void exportarPdfJasper() {
        ReporteBase rep = prepararReporteSeleccionado();
        if (rep == null) return;
        try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
            if (con.getConexion() == null) {
                mostrarAlerta("Se Requiere SQL Server", "Habilite SQL Server TCP/IP ('activar_sql_tcpip.bat') para exportar el reporte desde JDBC.");
                return;
            }
            File destino = ServicioReportesJasper.obtenerArchivoSalidaPdf(rep);
            if (rep.exportarPDF(con.getConexion(), destino)) {
                if (Desktop.isDesktopSupported()) Desktop.getDesktop().open(destino);
                mostrarAlerta("PDF Exportado", "✅ Reporte '" + rep.getTitulo() + "' exportado con éxito en:\n" + destino.getAbsolutePath());
            }
        } catch (Exception e) {
            mostrarAlerta("Error PDF", e.getMessage());
        }
    }

    private void abrirVisorNativoJasper() {
        if (jasperPrintActual == null) generarVistaPreviaJasper();
        ReporteBase rep = prepararReporteSeleccionado();
        if (jasperPrintActual != null && rep != null) {
            ServicioReportesJasper.abrirVisorNativo(jasperPrintActual, rep.getTitulo());
        }
    }

    // =========================================================================
    // GENERADOR DE SUGERENCIAS IA EN VIVO
    // =========================================================================

    private void generarPromocionesConIA() {
        List<PromocionSugerida> sugerencias = MotorPromocionesIA.analizarYGenerarPromociones(listaproducto.obtenerTodos());
        if (sugerencias.isEmpty()) {
            mostrarAlerta("Motor IA", "No se encontraron candidatos suficientes en el catálogo.");
            return;
        }
        int agregadas = 0;
        for (PromocionSugerida ps : sugerencias) {
            if (listapromociones.agregar(ps)) {
                agregadas++;
            }
        }
        this.vista.getTPromosSugeridas().refresh();
        ServidorQR.actualizarPromocionesIA(listapromociones.obtenerTodos());
        sincronizarProductosJsonEnDisco();
        recalcularTotalCarrito();
        mostrarAlerta("MotorPromocionesIA Ejecutado",
                "🤖 Análisis de Canasta y Rotación completado.\nSe generaron " + sugerencias.size()
                + " propuestas (" + agregadas + " nuevas agregadas a la tabla).");
    }
}
