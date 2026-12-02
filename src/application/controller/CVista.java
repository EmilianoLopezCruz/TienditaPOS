package application.controller;

import application.modelo.*;
import application.reportes.ReporteBase;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;

public class CVista {

    @FXML private Label lblServidorInfo;
    @FXML private Button btnCopiarLinkPublico;
    @FXML private Label lblNombreTiendaMarca;
    @FXML private Label lblEsloganTiendaMarca;
    @FXML private TabPane tabPrincipal;

    // SIDEBAR MODULAR
    @FXML private Button btnNavVentas;
    @FXML private Button btnNavCatalogo;
    @FXML private Button btnNavNuevoProd;
    @FXML private Button btnNavCategorias;
    @FXML private Button btnNavDevoluciones;
    @FXML private Button btnNavReportes;
    @FXML private Button btnNavPromociones;
    @FXML private Button btnNavCortes;
    @FXML private Button btnNavMermas;

    // TOPBAR CONTEXTUAL
    @FXML private Label lblTituloVista;
    @FXML private Label lblSubtituloVista;
    @FXML private Button btnIrAMiPagina;
    @FXML private Button btnCuentaTienda;
    @FXML private Label lblFechaHoy;
    @FXML private Label lblTurnoBadge;
    @FXML private Label lblResumenItems;
    @FXML private Label lblQrNombrePreview;
    @FXML private Label lblQrPrecioPreview;

    // PUNTO DE VENTA (COBRO + IVA + TICKET)
    @FXML private TextField txtCodigoVenta;
    @FXML private TextField txtCantidadVenta;
    @FXML private Button btnAgregarCarrito;
    @FXML private Button btnQuitarCarrito;
    @FXML private Button btnLimpiarCarrito;

    @FXML private TableView<DetalleVenta> tCarrito;
    @FXML private TableColumn<DetalleVenta, String> tcCarCodigo;
    @FXML private TableColumn<DetalleVenta, String> tcCarProducto;
    @FXML private TableColumn<DetalleVenta, Integer> tcCarCantidad;
    @FXML private TableColumn<DetalleVenta, Double> tcCarPrecio;
    @FXML private TableColumn<DetalleVenta, Double> tcCarSubtotal;

    @FXML private Label lblTotalCobro;
    @FXML private Label lblSubtotalVenta;
    @FXML private Label lblIvaVenta;
    @FXML private HBox boxDescuentoPromo;
    @FXML private Label lblAvisoPromo;
    @FXML private ComboBox<String> cbMetodoPago;
    @FXML private TextField txtMontoRecibido;
    @FXML private Label lblCambioCalculado;
    @FXML private Button btnCobrar;

    @FXML private Button btnCashExacto;
    @FXML private Button btnCash50;
    @FXML private Button btnCash100;
    @FXML private Button btnCash200;
    @FXML private Button btnCash500;

    // CATÁLOGO DE PRODUCTOS (400+ PRODUCTOS, SUBCATEGORÍAS, IMÁGENES, BAJA LÓGICA)
    @FXML private ComboBox<Categoria> cbFiltroCat;
    @FXML private ComboBox<Subcategoria> cbFiltroSubcat;
    @FXML private ComboBox<String> cbFiltroEstado;
    @FXML private TextField txtBuscarCatalogo;
    @FXML private Button btnAlertaStockBajo;
    @FXML private TableView<Producto> tProductos;
    @FXML private TableColumn<Producto, String> tcProdCodigo;
    @FXML private TableColumn<Producto, String> tcProdQR;
    @FXML private TableColumn<Producto, String> tcProdNombre;
    @FXML private TableColumn<Producto, String> tcProdContenido;
    @FXML private TableColumn<Producto, String> tcProdCategoria;
    @FXML private TableColumn<Producto, String> tcProdSubcat;
    @FXML private TableColumn<Producto, String> tcProdPrecioCompra;
    @FXML private TableColumn<Producto, String> tcProdPrecioVenta;
    @FXML private TableColumn<Producto, String> tcProdStockActual;
    @FXML private TableColumn<Producto, String> tcProdStockMinimo;
    @FXML private TableColumn<Producto, String> tcProdEstado;

    @FXML private ImageView imgProductoCatalogo;
    @FXML private Label lblEditProductoNom;
    @FXML private TextField txtEditPrecioVenta;
    @FXML private TextField txtEditStock;
    @FXML private TextField txtEditPrecioCompra;
    @FXML private Button btnConfirmarCambioRapido;
    @FXML private Button btnCambiarImagenCat;
    @FXML private Button btnBajaLogicaProd;
    @FXML private Label lblStatusCambioRapido;
    @FXML private Button btnImprimirTicketSeleccionado;

    // ALTA / EDICIÓN DE PRODUCTO
    @FXML private TextField txtProdCodigo;
    @FXML private TextField txtProdQrId;
    @FXML private TextField txtProdNom;
    @FXML private ComboBox<Categoria> cbProdCat;
    @FXML private ComboBox<Subcategoria> cbProdSubcat;
    @FXML private TextField txtProdCont;
    @FXML private TextField txtProdCompra;
    @FXML private TextField txtProdVenta;
    @FXML private TextField txtProdStockAct;
    @FXML private TextField txtProdStockMin;
    @FXML private ImageView imgProductoForm;
    @FXML private Button btnSeleccionarImagenProd;
    @FXML private Button btnGuardarProd;
    @FXML private Button btnActualizarProd;
    @FXML private Button btnLimpiarFormProd;

    @FXML private ImageView imgCodigoQR;
    @FXML private Label lblUrlCliente;
    @FXML private Button btnAbrirUrlCliente;
    @FXML private Button btnImprimirPlanilla;
    @FXML private Button btnImprimirEtiqueta;
    @FXML private Button btnImprimirTicket;

    // ADMINISTRAR CATEGORÍAS Y SUBCATEGORÍAS
    @FXML private TextField txtCatNom;
    @FXML private TextField txtCatDesc;
    @FXML private Button btnGuardarCat;
    @FXML private Button btnModificarCat;
    @FXML private Button btnBajaCat;
    @FXML private TableView<Categoria> tCategorias;
    @FXML private TableColumn<Categoria, String> tcCatId;
    @FXML private TableColumn<Categoria, String> tcCatNom;
    @FXML private TableColumn<Categoria, String> tcCatDesc;
    @FXML private TableColumn<Categoria, String> tcCatEstado;

    @FXML private ComboBox<Categoria> cbSubcatPadre;
    @FXML private TextField txtSubcatNom;
    @FXML private TextField txtSubcatDesc;
    @FXML private Button btnGuardarSubcat;
    @FXML private Button btnModificarSubcat;
    @FXML private Button btnBajaSubcat;
    @FXML private TableView<Subcategoria> tSubcategorias;
    @FXML private TableColumn<Subcategoria, String> tcSubId;
    @FXML private TableColumn<Subcategoria, String> tcSubCatNom;
    @FXML private TableColumn<Subcategoria, String> tcSubNom;
    @FXML private TableColumn<Subcategoria, String> tcSubEstado;

    // DEVOLUCIONES
    @FXML private TextField txtBuscarFolioDev;
    @FXML private Button btnBuscarVentaDev;
    @FXML private TableView<Venta> tVentasDev;
    @FXML private TableColumn<Venta, String> tcVenFolio;
    @FXML private TableColumn<Venta, String> tcVenFecha;
    @FXML private TableColumn<Venta, String> tcVenTotal;
    @FXML private TableColumn<Venta, String> tcVenMetodo;
    @FXML private TableColumn<Venta, String> tcVenEstado;

    @FXML private TableView<DetalleVenta> tDetalleVentaDev;
    @FXML private TableColumn<DetalleVenta, String> tcDetCod;
    @FXML private TableColumn<DetalleVenta, String> tcDetProd;
    @FXML private TableColumn<DetalleVenta, Integer> tcDetCant;
    @FXML private TableColumn<DetalleVenta, Double> tcDetPrecio;
    @FXML private TableColumn<DetalleVenta, Double> tcDetSub;

    @FXML private TextField txtCantDevolver;
    @FXML private TextField txtMotivoDev;
    @FXML private Button btnDevolucionParcial;
    @FXML private Button btnDevolucionTotal;

    @FXML private TableView<Devolucion> tDevolucionesHist;
    @FXML private TableColumn<Devolucion, String> tcDevId;
    @FXML private TableColumn<Devolucion, String> tcDevFolio;
    @FXML private TableColumn<Devolucion, String> tcDevTipo;
    @FXML private TableColumn<Devolucion, String> tcDevProd;
    @FXML private TableColumn<Devolucion, String> tcDevMonto;

    // REPORTES JASPERREPORTS
    @FXML private ComboBox<ReporteBase> cbReporteJasper;
    @FXML private DatePicker dpFechaInicioRep;
    @FXML private DatePicker dpFechaFinRep;
    @FXML private ComboBox<Categoria> cbCatReporte;
    @FXML private ComboBox<Subcategoria> cbSubcatReporte;
    @FXML private Button btnGenerarPreviewRep;
    @FXML private Button btnExportarPdfRep;
    @FXML private Button btnAbrirVisorJasper;
    @FXML private Button btnExportarTodosPdfRep;
    @FXML private Button btnPagAntRep;
    @FXML private Label lblPagRep;
    @FXML private Button btnPagSigRep;
    @FXML private ImageView imgPreviewJasper;

    // PROMOCIONES E IA
    @FXML private ComboBox<String> cbPromoTipo;
    @FXML private TextField txtPromoTitulo;
    @FXML private TextField txtPromoDetalle;
    @FXML private TextField txtPromoPrecio;
    @FXML private ComboBox<Producto> cbPromoProducto;
    @FXML private TextField txtPromoNota;
    @FXML private Button btnCrearPromo;
    @FXML private Button btnEliminarPromo;
    @FXML private ComboBox<Producto> cbPromoProducto2;
    @FXML private TextField txtPromoPrecioExtra;
    @FXML private Button btnModificarPromo;
    @FXML private Button btnLimpiarPromo;
    @FXML private Button btnGenerarIA;
    @FXML private Button btnAplicarPromosIA;
    @FXML private Label lblEstadoIA;
    @FXML private TableView<PromocionSugerida> tPromosSugeridas;
    @FXML private TableColumn<PromocionSugerida, String> tcPromoTipo;
    @FXML private TableColumn<PromocionSugerida, String> tcPromoTitulo;
    @FXML private TableColumn<PromocionSugerida, String> tcPromoDetalle;
    @FXML private TableColumn<PromocionSugerida, String> tcPromoPrecio;
    @FXML private TableColumn<PromocionSugerida, String> tcPromoJustificacion;

    // CORTES DE CAJA
    @FXML private Label lblCorteSaldoInicial;
    @FXML private Label lblCorteVentasSistema;
    @FXML private Label lblCorteTotalEsperado;
    @FXML private TextField txtDineroRealCaja;
    @FXML private Label lblDiferenciaCorte;
    @FXML private Button btnCerrarTurno;

    @FXML private TableView<CorteCaja> tCortes;
    @FXML private TableColumn<CorteCaja, String> tcCorteId;
    @FXML private TableColumn<CorteCaja, String> tcCorteApertura;
    @FXML private TableColumn<CorteCaja, String> tcCorteCierre;
    @FXML private TableColumn<CorteCaja, String> tcCorteInicial;
    @FXML private TableColumn<CorteCaja, String> tcCorteVentas;
    @FXML private TableColumn<CorteCaja, String> tcCorteReal;
    @FXML private TableColumn<CorteCaja, String> tcCorteDif;
    @FXML private TableColumn<CorteCaja, String> tcCorteEstado;
    @FXML private TableColumn<CorteCaja, String> tcCorteTickets;

    // AUDITORIA DE INCONSISTENCIAS Y MERMAS
    @FXML private ComboBox<Producto> cbAuditoriaProducto;
    @FXML private ComboBox<String> cbAuditoriaTipo;
    @FXML private TextField txtAuditoriaCantidad;
    @FXML private TextField txtAuditoriaMotivo;
    @FXML private Button btnRegistrarMovimiento;

    @FXML private TableView<MovimientoInventario> tAuditoria;
    @FXML private TableColumn<MovimientoInventario, String> tcAudId;
    @FXML private TableColumn<MovimientoInventario, String> tcAudFecha;
    @FXML private TableColumn<MovimientoInventario, String> tcAudProducto;
    @FXML private TableColumn<MovimientoInventario, String> tcAudTipo;
    @FXML private TableColumn<MovimientoInventario, String> tcAudCantidad;
    @FXML private TableColumn<MovimientoInventario, String> tcAudStockAnt;
    @FXML private TableColumn<MovimientoInventario, String> tcAudStockNuevo;
    @FXML private TableColumn<MovimientoInventario, String> tcAudPerdida;
    @FXML private TableColumn<MovimientoInventario, String> tcAudMotivo;

    // =========================================================================
    // GETTERS DE VISTA (MVC DUAL PASIVO)
    // =========================================================================
    public Label getLblServidorInfo() { return lblServidorInfo; }
    public Button getBtnCopiarLinkPublico() { return btnCopiarLinkPublico; }
    public Label getLblNombreTiendaMarca() { return lblNombreTiendaMarca; }
    public Label getLblEsloganTiendaMarca() { return lblEsloganTiendaMarca; }
    public TabPane getTabPrincipal() { return tabPrincipal; }

    public Button getBtnNavVentas() { return btnNavVentas; }
    public Button getBtnNavCatalogo() { return btnNavCatalogo; }
    public Button getBtnNavNuevoProd() { return btnNavNuevoProd; }
    public Button getBtnNavCategorias() { return btnNavCategorias; }
    public Button getBtnNavDevoluciones() { return btnNavDevoluciones; }
    public Button getBtnNavReportes() { return btnNavReportes; }
    public Button getBtnNavPromociones() { return btnNavPromociones; }
    public Button getBtnNavCortes() { return btnNavCortes; }
    public Button getBtnNavMermas() { return btnNavMermas; }

    public Button getBtnNavInventario() { return btnNavCatalogo != null ? btnNavCatalogo : btnNavVentas; }
    public Button getBtnNavPromosIA() { return btnNavPromociones != null ? btnNavPromociones : btnNavVentas; }

    public Label getLblTituloVista() { return lblTituloVista; }
    public Label getLblSubtituloVista() { return lblSubtituloVista; }
    public Button getBtnIrAMiPagina() { return btnIrAMiPagina; }
    public Button getBtnCuentaTienda() { return btnCuentaTienda; }
    public Label getLblFechaHoy() { return lblFechaHoy; }
    public Label getLblTurnoBadge() { return lblTurnoBadge; }
    public Label getLblResumenItems() { return lblResumenItems; }
    public Label getLblQrNombrePreview() { return lblQrNombrePreview; }
    public Label getLblQrPrecioPreview() { return lblQrPrecioPreview; }

    public TextField getTxtCodigoVenta() { return txtCodigoVenta; }
    public TextField getTxtCantidadVenta() { return txtCantidadVenta; }
    public Button getBtnAgregarCarrito() { return btnAgregarCarrito; }
    public Button getBtnQuitarCarrito() { return btnQuitarCarrito; }
    public Button getBtnLimpiarCarrito() { return btnLimpiarCarrito; }

    public TableView<DetalleVenta> getTCarrito() { return tCarrito; }
    public TableColumn<DetalleVenta, String> getTcCarCodigo() { return tcCarCodigo; }
    public TableColumn<DetalleVenta, String> getTcCarProducto() { return tcCarProducto; }
    public TableColumn<DetalleVenta, Integer> getTcCarCantidad() { return tcCarCantidad; }
    public TableColumn<DetalleVenta, Double> getTcCarPrecio() { return tcCarPrecio; }
    public TableColumn<DetalleVenta, Double> getTcCarSubtotal() { return tcCarSubtotal; }

    public Label getLblTotalCobro() { return lblTotalCobro; }
    public Label getLblSubtotalVenta() { return lblSubtotalVenta; }
    public Label getLblIvaVenta() { return lblIvaVenta; }
    public HBox getBoxDescuentoPromo() { return boxDescuentoPromo; }
    public Label getLblAvisoPromo() { return lblAvisoPromo; }
    public ComboBox<String> getCbMetodoPago() { return cbMetodoPago; }
    public TextField getTxtMontoRecibido() { return txtMontoRecibido; }
    public Label getLblCambioCalculado() { return lblCambioCalculado; }
    public Button getBtnCobrar() { return btnCobrar; }

    public Button getBtnCashExacto() { return btnCashExacto; }
    public Button getBtnCash50() { return btnCash50; }
    public Button getBtnCash100() { return btnCash100; }
    public Button getBtnCash200() { return btnCash200; }
    public Button getBtnCash500() { return btnCash500; }

    public ComboBox<Categoria> getCbFiltroCat() { return cbFiltroCat; }
    public ComboBox<Subcategoria> getCbFiltroSubcat() { return cbFiltroSubcat; }
    public ComboBox<String> getCbFiltroEstado() { return cbFiltroEstado; }
    public TextField getTxtBuscarCatalogo() { return txtBuscarCatalogo; }
    public Button getBtnAlertaStockBajo() { return btnAlertaStockBajo; }
    public TableView<Producto> getTProductos() { return tProductos; }
    public TableColumn<Producto, String> getTcProdCodigo() { return tcProdCodigo; }
    public TableColumn<Producto, String> getTcProdQR() { return tcProdQR; }
    public TableColumn<Producto, String> getTcProdNombre() { return tcProdNombre; }
    public TableColumn<Producto, String> getTcProdContenido() { return tcProdContenido; }
    public TableColumn<Producto, String> getTcProdCategoria() { return tcProdCategoria; }
    public TableColumn<Producto, String> getTcProdSubcat() { return tcProdSubcat; }
    public TableColumn<Producto, String> getTcProdPrecioCompra() { return tcProdPrecioCompra; }
    public TableColumn<Producto, String> getTcProdPrecioVenta() { return tcProdPrecioVenta; }
    public TableColumn<Producto, String> getTcProdStockActual() { return tcProdStockActual; }
    public TableColumn<Producto, String> getTcProdStockMinimo() { return tcProdStockMinimo; }
    public TableColumn<Producto, String> getTcProdEstado() { return tcProdEstado; }

    public ImageView getImgProductoCatalogo() { return imgProductoCatalogo; }
    public Label getLblEditProductoNom() { return lblEditProductoNom; }
    public TextField getTxtEditPrecioVenta() { return txtEditPrecioVenta; }
    public TextField getTxtEditStock() { return txtEditStock; }
    public TextField getTxtEditPrecioCompra() { return txtEditPrecioCompra; }
    public Button getBtnConfirmarCambioRapido() { return btnConfirmarCambioRapido; }
    public Button getBtnCambiarImagenCat() { return btnCambiarImagenCat; }
    public Button getBtnBajaLogicaProd() { return btnBajaLogicaProd; }
    public Label getLblStatusCambioRapido() { return lblStatusCambioRapido; }
    public Button getBtnImprimirTicketSeleccionado() { return btnImprimirTicketSeleccionado; }

    public TextField getTxtProdCodigo() { return txtProdCodigo; }
    public TextField getTxtProdQrId() { return txtProdQrId; }
    public TextField getTxtProdNom() { return txtProdNom; }
    public ComboBox<Categoria> getCbProdCat() { return cbProdCat; }
    public ComboBox<Subcategoria> getCbProdSubcat() { return cbProdSubcat; }
    public TextField getTxtProdCont() { return txtProdCont; }
    public TextField getTxtProdCompra() { return txtProdCompra; }
    public TextField getTxtProdVenta() { return txtProdVenta; }
    public TextField getTxtProdStockAct() { return txtProdStockAct; }
    public TextField getTxtProdStockMin() { return txtProdStockMin; }
    public ImageView getImgProductoForm() { return imgProductoForm; }
    public Button getBtnSeleccionarImagenProd() { return btnSeleccionarImagenProd; }
    public Button getBtnGuardarProd() { return btnGuardarProd; }
    public Button getBtnActualizarProd() { return btnActualizarProd; }
    public Button getBtnLimpiarFormProd() { return btnLimpiarFormProd; }

    public ImageView getImgCodigoQR() { return imgCodigoQR; }
    public Label getLblUrlCliente() { return lblUrlCliente; }
    public Button getBtnAbrirUrlCliente() { return btnAbrirUrlCliente; }
    public Button getBtnImprimirPlanilla() { return btnImprimirPlanilla; }
    public Button getBtnImprimirEtiqueta() { return btnImprimirEtiqueta; }
    public Button getBtnImprimirTicket() { return btnImprimirTicket; }

    public TextField getTxtCatNom() { return txtCatNom; }
    public TextField getTxtCatDesc() { return txtCatDesc; }
    public Button getBtnGuardarCat() { return btnGuardarCat; }
    public Button getBtnModificarCat() { return btnModificarCat; }
    public Button getBtnBajaCat() { return btnBajaCat; }
    public TableView<Categoria> getTCategorias() { return tCategorias; }
    public TableColumn<Categoria, String> getTcCatId() { return tcCatId; }
    public TableColumn<Categoria, String> getTcCatNom() { return tcCatNom; }
    public TableColumn<Categoria, String> getTcCatDesc() { return tcCatDesc; }
    public TableColumn<Categoria, String> getTcCatEstado() { return tcCatEstado; }

    public ComboBox<Categoria> getCbSubcatPadre() { return cbSubcatPadre; }
    public TextField getTxtSubcatNom() { return txtSubcatNom; }
    public TextField getTxtSubcatDesc() { return txtSubcatDesc; }
    public Button getBtnGuardarSubcat() { return btnGuardarSubcat; }
    public Button getBtnModificarSubcat() { return btnModificarSubcat; }
    public Button getBtnBajaSubcat() { return btnBajaSubcat; }
    public TableView<Subcategoria> getTSubcategorias() { return tSubcategorias; }
    public TableColumn<Subcategoria, String> getTcSubId() { return tcSubId; }
    public TableColumn<Subcategoria, String> getTcSubCatNom() { return tcSubCatNom; }
    public TableColumn<Subcategoria, String> getTcSubNom() { return tcSubNom; }
    public TableColumn<Subcategoria, String> getTcSubEstado() { return tcSubEstado; }

    public TextField getTxtBuscarFolioDev() { return txtBuscarFolioDev; }
    public Button getBtnBuscarVentaDev() { return btnBuscarVentaDev; }
    public TableView<Venta> getTVentasDev() { return tVentasDev; }
    public TableColumn<Venta, String> getTcVenFolio() { return tcVenFolio; }
    public TableColumn<Venta, String> getTcVenFecha() { return tcVenFecha; }
    public TableColumn<Venta, String> getTcVenTotal() { return tcVenTotal; }
    public TableColumn<Venta, String> getTcVenMetodo() { return tcVenMetodo; }
    public TableColumn<Venta, String> getTcVenEstado() { return tcVenEstado; }

    public TableView<DetalleVenta> getTDetalleVentaDev() { return tDetalleVentaDev; }
    public TableColumn<DetalleVenta, String> getTcDetCod() { return tcDetCod; }
    public TableColumn<DetalleVenta, String> getTcDetProd() { return tcDetProd; }
    public TableColumn<DetalleVenta, Integer> getTcDetCant() { return tcDetCant; }
    public TableColumn<DetalleVenta, Double> getTcDetPrecio() { return tcDetPrecio; }
    public TableColumn<DetalleVenta, Double> getTcDetSub() { return tcDetSub; }

    public TextField getTxtCantDevolver() { return txtCantDevolver; }
    public TextField getTxtMotivoDev() { return txtMotivoDev; }
    public Button getBtnDevolucionParcial() { return btnDevolucionParcial; }
    public Button getBtnDevolucionTotal() { return btnDevolucionTotal; }

    public TableView<Devolucion> getTDevolucionesHist() { return tDevolucionesHist; }
    public TableColumn<Devolucion, String> getTcDevId() { return tcDevId; }
    public TableColumn<Devolucion, String> getTcDevFolio() { return tcDevFolio; }
    public TableColumn<Devolucion, String> getTcDevTipo() { return tcDevTipo; }
    public TableColumn<Devolucion, String> getTcDevProd() { return tcDevProd; }
    public TableColumn<Devolucion, String> getTcDevMonto() { return tcDevMonto; }

    public ComboBox<ReporteBase> getCbReporteJasper() { return cbReporteJasper; }
    public DatePicker getDpFechaInicioRep() { return dpFechaInicioRep; }
    public DatePicker getDpFechaFinRep() { return dpFechaFinRep; }
    public ComboBox<Categoria> getCbCatReporte() { return cbCatReporte; }
    public ComboBox<Subcategoria> getCbSubcatReporte() { return cbSubcatReporte; }
    public Button getBtnGenerarPreviewRep() { return btnGenerarPreviewRep; }
    public Button getBtnExportarPdfRep() { return btnExportarPdfRep; }
    public Button getBtnAbrirVisorJasper() { return btnAbrirVisorJasper; }
    public Button getBtnExportarTodosPdfRep() { return btnExportarTodosPdfRep; }
    public Button getBtnPagAntRep() { return btnPagAntRep; }
    public Label getLblPagRep() { return lblPagRep; }
    public Button getBtnPagSigRep() { return btnPagSigRep; }
    public ImageView getImgPreviewJasper() { return imgPreviewJasper; }

    public ComboBox<String> getCbPromoTipo() { return cbPromoTipo; }
    public TextField getTxtPromoTitulo() { return txtPromoTitulo; }
    public TextField getTxtPromoDetalle() { return txtPromoDetalle; }
    public TextField getTxtPromoPrecio() { return txtPromoPrecio; }
    public ComboBox<Producto> getCbPromoProducto() { return cbPromoProducto; }
    public TextField getTxtPromoNota() { return txtPromoNota; }
    public Button getBtnCrearPromo() { return btnCrearPromo; }
    public Button getBtnEliminarPromo() { return btnEliminarPromo; }
    public ComboBox<Producto> getCbPromoProducto2() { return cbPromoProducto2; }
    public TextField getTxtPromoPrecioExtra() { return txtPromoPrecioExtra; }
    public Button getBtnModificarPromo() { return btnModificarPromo; }
    public Button getBtnLimpiarPromo() { return btnLimpiarPromo; }
    public Button getBtnGenerarIA() { return btnGenerarIA; }
    public Button getBtnAplicarPromosIA() { return btnAplicarPromosIA; }
    public Label getLblEstadoIA() { return lblEstadoIA; }
    public TableView<PromocionSugerida> getTPromosSugeridas() { return tPromosSugeridas; }
    public TableColumn<PromocionSugerida, String> getTcPromoTipo() { return tcPromoTipo; }
    public TableColumn<PromocionSugerida, String> getTcPromoTitulo() { return tcPromoTitulo; }
    public TableColumn<PromocionSugerida, String> getTcPromoDetalle() { return tcPromoDetalle; }
    public TableColumn<PromocionSugerida, String> getTcPromoPrecio() { return tcPromoPrecio; }
    public TableColumn<PromocionSugerida, String> getTcPromoJustificacion() { return tcPromoJustificacion; }

    public Label getLblCorteSaldoInicial() { return lblCorteSaldoInicial; }
    public Label getLblCorteVentasSistema() { return lblCorteVentasSistema; }
    public Label getLblCorteTotalEsperado() { return lblCorteTotalEsperado; }
    public TextField getTxtDineroRealCaja() { return txtDineroRealCaja; }
    public Label getLblDiferenciaCorte() { return lblDiferenciaCorte; }
    public Button getBtnCerrarTurno() { return btnCerrarTurno; }

    public TableView<CorteCaja> getTCortes() { return tCortes; }
    public TableColumn<CorteCaja, String> getTcCorteId() { return tcCorteId; }
    public TableColumn<CorteCaja, String> getTcCorteApertura() { return tcCorteApertura; }
    public TableColumn<CorteCaja, String> getTcCorteCierre() { return tcCorteCierre; }
    public TableColumn<CorteCaja, String> getTcCorteInicial() { return tcCorteInicial; }
    public TableColumn<CorteCaja, String> getTcCorteVentas() { return tcCorteVentas; }
    public TableColumn<CorteCaja, String> getTcCorteReal() { return tcCorteReal; }
    public TableColumn<CorteCaja, String> getTcCorteDif() { return tcCorteDif; }
    public TableColumn<CorteCaja, String> getTcCorteEstado() { return tcCorteEstado; }
    public TableColumn<CorteCaja, String> getTcCorteTickets() { return tcCorteTickets; }

    public ComboBox<Producto> getCbAuditoriaProducto() { return cbAuditoriaProducto; }
    public ComboBox<String> getCbAuditoriaTipo() { return cbAuditoriaTipo; }
    public TextField getTxtAuditoriaCantidad() { return txtAuditoriaCantidad; }
    public TextField getTxtAuditoriaMotivo() { return txtAuditoriaMotivo; }
    public Button getBtnRegistrarMovimiento() { return btnRegistrarMovimiento; }

    public TableView<MovimientoInventario> getTAuditoria() { return tAuditoria; }
    public TableColumn<MovimientoInventario, String> getTcAudId() { return tcAudId; }
    public TableColumn<MovimientoInventario, String> getTcAudFecha() { return tcAudFecha; }
    public TableColumn<MovimientoInventario, String> getTcAudProducto() { return tcAudProducto; }
    public TableColumn<MovimientoInventario, String> getTcAudTipo() { return tcAudTipo; }
    public TableColumn<MovimientoInventario, String> getTcAudCantidad() { return tcAudCantidad; }
    public TableColumn<MovimientoInventario, String> getTcAudStockAnt() { return tcAudStockAnt; }
    public TableColumn<MovimientoInventario, String> getTcAudStockNuevo() { return tcAudStockNuevo; }
    public TableColumn<MovimientoInventario, String> getTcAudPerdida() { return tcAudPerdida; }
    public TableColumn<MovimientoInventario, String> getTcAudMotivo() { return tcAudMotivo; }
}
