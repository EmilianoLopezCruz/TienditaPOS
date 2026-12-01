package application.controller;

import application.modelo.*;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;

public class CVista {

    @FXML private Label lblServidorInfo;
    @FXML private TabPane tabPrincipal;

    // TAB 1: CAJA Y COBRO
    @FXML private TextField txtCodigoVenta;
    @FXML private TextField txtCantidadVenta;
    @FXML private Button btnAgregarCarrito;
    @FXML private Button btnQuitarCarrito;

    // Botones de Productos Populares (Tiles de Acceso Rápido)
    @FXML private Button btnTileCoca;
    @FXML private Button btnTileSabritas;
    @FXML private Button btnTileDoritos;
    @FXML private Button btnTileChokis;
    @FXML private Button btnTileLeche;
    @FXML private Button btnTileAtun;

    @FXML private TableView<DetalleVenta> tCarrito;
    @FXML private TableColumn<DetalleVenta, String> tcCarCodigo;
    @FXML private TableColumn<DetalleVenta, String> tcCarProducto;
    @FXML private TableColumn<DetalleVenta, Integer> tcCarCantidad;
    @FXML private TableColumn<DetalleVenta, Double> tcCarPrecio;
    @FXML private TableColumn<DetalleVenta, Double> tcCarSubtotal;

    @FXML private Label lblTotalCobro;
    @FXML private ComboBox<String> cbMetodoPago;
    @FXML private TextField txtMontoRecibido;
    @FXML private Label lblCambioCalculado;
    @FXML private Button btnCobrar;
    @FXML private Button btnLimpiarCarrito;

    // Botones de Billetes Rápidos
    @FXML private Button btnCashExacto;
    @FXML private Button btnCash50;
    @FXML private Button btnCash100;
    @FXML private Button btnCash200;
    @FXML private Button btnCash500;

    // TAB 2: INVENTARIO Y PRODUCTOS
    @FXML private TableView<Producto> tProductos;
    @FXML private TableColumn<Producto, String> tcProdCodigo;
    @FXML private TableColumn<Producto, String> tcProdQR;
    @FXML private TableColumn<Producto, String> tcProdNombre;
    @FXML private TableColumn<Producto, String> tcProdContenido;
    @FXML private TableColumn<Producto, String> tcProdCategoria;
    @FXML private TableColumn<Producto, String> tcProdPrecioCompra;
    @FXML private TableColumn<Producto, String> tcProdPrecioVenta;
    @FXML private TableColumn<Producto, String> tcProdStockActual;
    @FXML private TableColumn<Producto, String> tcProdStockMinimo;

    @FXML private TextField txtProdCodigo;
    @FXML private TextField txtProdQrId;
    @FXML private TextField txtProdNom;
    @FXML private ComboBox<Categoria> cbProdCat;
    @FXML private TextField txtProdCont;
    @FXML private TextField txtProdCompra;
    @FXML private TextField txtProdVenta;
    @FXML private TextField txtProdStockAct;
    @FXML private TextField txtProdStockMin;
    @FXML private Button btnGuardarProd;
    @FXML private Button btnActualizarProd;
    @FXML private ImageView imgCodigoQR;
    @FXML private Label lblUrlCliente;
    @FXML private Button btnAbrirUrlCliente;

    // TAB 3: AUDITORIA DE INCONSISTENCIAS Y MERMAS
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

    // TAB 4: CORTES DE CAJA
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

    // Getters de Vista
    public Label getLblServidorInfo() { return lblServidorInfo; }
    public TabPane getTabPrincipal() { return tabPrincipal; }

    public TextField getTxtCodigoVenta() { return txtCodigoVenta; }
    public TextField getTxtCantidadVenta() { return txtCantidadVenta; }
    public Button getBtnAgregarCarrito() { return btnAgregarCarrito; }
    public Button getBtnQuitarCarrito() { return btnQuitarCarrito; }

    public Button getBtnTileCoca() { return btnTileCoca; }
    public Button getBtnTileSabritas() { return btnTileSabritas; }
    public Button getBtnTileDoritos() { return btnTileDoritos; }
    public Button getBtnTileChokis() { return btnTileChokis; }
    public Button getBtnTileLeche() { return btnTileLeche; }
    public Button getBtnTileAtun() { return btnTileAtun; }

    public TableView<DetalleVenta> getTCarrito() { return tCarrito; }
    public TableColumn<DetalleVenta, String> getTcCarCodigo() { return tcCarCodigo; }
    public TableColumn<DetalleVenta, String> getTcCarProducto() { return tcCarProducto; }
    public TableColumn<DetalleVenta, Integer> getTcCarCantidad() { return tcCarCantidad; }
    public TableColumn<DetalleVenta, Double> getTcCarPrecio() { return tcCarPrecio; }
    public TableColumn<DetalleVenta, Double> getTcCarSubtotal() { return tcCarSubtotal; }

    public Label getLblTotalCobro() { return lblTotalCobro; }
    public ComboBox<String> getCbMetodoPago() { return cbMetodoPago; }
    public TextField getTxtMontoRecibido() { return txtMontoRecibido; }
    public Label getLblCambioCalculado() { return lblCambioCalculado; }
    public Button getBtnCobrar() { return btnCobrar; }
    public Button getBtnLimpiarCarrito() { return btnLimpiarCarrito; }

    public Button getBtnCashExacto() { return btnCashExacto; }
    public Button getBtnCash50() { return btnCash50; }
    public Button getBtnCash100() { return btnCash100; }
    public Button getBtnCash200() { return btnCash200; }
    public Button getBtnCash500() { return btnCash500; }

    public TableView<Producto> getTProductos() { return tProductos; }
    public TableColumn<Producto, String> getTcProdCodigo() { return tcProdCodigo; }
    public TableColumn<Producto, String> getTcProdQR() { return tcProdQR; }
    public TableColumn<Producto, String> getTcProdNombre() { return tcProdNombre; }
    public TableColumn<Producto, String> getTcProdContenido() { return tcProdContenido; }
    public TableColumn<Producto, String> getTcProdCategoria() { return tcProdCategoria; }
    public TableColumn<Producto, String> getTcProdPrecioCompra() { return tcProdPrecioCompra; }
    public TableColumn<Producto, String> getTcProdPrecioVenta() { return tcProdPrecioVenta; }
    public TableColumn<Producto, String> getTcProdStockActual() { return tcProdStockActual; }
    public TableColumn<Producto, String> getTcProdStockMinimo() { return tcProdStockMinimo; }

    public TextField getTxtProdCodigo() { return txtProdCodigo; }
    public TextField getTxtProdQrId() { return txtProdQrId; }
    public TextField getTxtProdNom() { return txtProdNom; }
    public ComboBox<Categoria> getCbProdCat() { return cbProdCat; }
    public TextField getTxtProdCont() { return txtProdCont; }
    public TextField getTxtProdCompra() { return txtProdCompra; }
    public TextField getTxtProdVenta() { return txtProdVenta; }
    public TextField getTxtProdStockAct() { return txtProdStockAct; }
    public TextField getTxtProdStockMin() { return txtProdStockMin; }
    public Button getBtnGuardarProd() { return btnGuardarProd; }
    public Button getBtnActualizarProd() { return btnActualizarProd; }
    public ImageView getImgCodigoQR() { return imgCodigoQR; }
    public Label getLblUrlCliente() { return lblUrlCliente; }
    public Button getBtnAbrirUrlCliente() { return btnAbrirUrlCliente; }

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
}
