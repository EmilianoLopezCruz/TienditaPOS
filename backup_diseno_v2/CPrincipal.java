package application.controller;

import application.Librerias.GeneradorQR;
import application.Librerias.ListCrud;
import application.modelo.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.WritableImage;

import java.awt.Desktop;
import java.net.URI;
import java.sql.Connection;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;

public class CPrincipal {

    private CVista vista;
    private static ListCrud<Producto> listaproducto;
    private static ListCrud<Categoria> listacategoria;
    private static ListCrud<DetalleVenta> listacarrito = new ListCrud<>();
    private static ListCrud<MovimientoInventario> listaauditoria = new ListCrud<>();
    private static ListCrud<CorteCaja> listacortes = new ListCrud<>();

    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DecimalFormat df = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));

    private static double totalVentaActual = 0.0;
    private static int idCorteActivo = 1;
    private static double saldoInicialActivo = 350.00;
    private static double ventasSistemaActivo = 0.00;
    private static double ventasEfectivoActivo = 0.00;
    private static int ticketsTurnoActivo = 0;
    private static String fechaAperturaActiva = fechaHoraActual();

    public CPrincipal(CVista vista2, ListCrud<Producto> listaproducto, ListCrud<Categoria> listacategoria) {
        this.vista = vista2;
        CPrincipal.listaproducto = listaproducto;
        CPrincipal.listacategoria = listacategoria;

        inicializarComponentes();
        configurarTablas();
        configurarEventos();
        cargarAuditoria();
        cargarCortes();
        actualizarResumenCorte();
        actualizarEtiquetasTiles();

        // Mostrar URL base del servidor móvil QR
        this.vista.getLblServidorInfo().setText("● Servidor Móvil: " + ServidorQR.obtenerUrlBase());

        // Proyectar QR del primer producto ya que los listeners están registrados
        if (listaproducto.cantidad() > 0) {
            this.vista.getTProductos().getSelectionModel().selectFirst();
        }
    }

    private static String fechaHoraActual() {
        return LocalDateTime.now().format(FMT_FECHA);
    }

    private void inicializarComponentes() {
        // Métodos de pago
        ObservableList<String> metodos = FXCollections.observableArrayList("EFECTIVO", "TRANSFERENCIA");
        this.vista.getCbMetodoPago().setItems(metodos);
        this.vista.getCbMetodoPago().getSelectionModel().selectFirst();

        // Categorías en Tab Productos
        this.vista.getCbProdCat().setItems(listacategoria.obtenerTodos());

        // ComboBox de auditoría
        this.vista.getCbAuditoriaProducto().setItems(listaproducto.obtenerTodos());
        ObservableList<String> tiposMov = FXCollections.observableArrayList(
                "MERMA_ROBO", "AJUSTE_INVENTARIO", "ENTRADA"
        );
        this.vista.getCbAuditoriaTipo().setItems(tiposMov);
        this.vista.getCbAuditoriaTipo().getSelectionModel().selectFirst();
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

        // 2. Tabla Productos (con alerta visual para stock bajo o agotado)
        this.vista.getTcProdCodigo().setCellValueFactory(new PropertyValueFactory<>("codigoBarras"));
        this.vista.getTcProdQR().setCellValueFactory(new PropertyValueFactory<>("codigoQr"));
        this.vista.getTcProdNombre().setCellValueFactory(new PropertyValueFactory<>("nombre"));
        this.vista.getTcProdContenido().setCellValueFactory(new PropertyValueFactory<>("contenidoNeto"));
        this.vista.getTcProdCategoria().setCellValueFactory(new PropertyValueFactory<>("categoria"));
        this.vista.getTcProdPrecioCompra().setCellValueFactory(new PropertyValueFactory<>("precioCompra"));
        this.vista.getTcProdPrecioVenta().setCellValueFactory(new PropertyValueFactory<>("precioVenta"));
        this.vista.getTcProdStockActual().setCellValueFactory(new PropertyValueFactory<>("stockActual"));
        this.vista.getTcProdStockMinimo().setCellValueFactory(new PropertyValueFactory<>("stockMinimo"));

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
    }

    private void configurarEventos() {
        // Enter en código de venta o clic en Agregar
        this.vista.getTxtCodigoVenta().setOnAction(e -> agregarProductoAlCarrito());
        this.vista.getBtnAgregarCarrito().setOnAction(e -> agregarProductoAlCarrito());

        // Botonera de Productos Populares (1 Clic y listo, sin escanear)
        this.vista.getBtnTileCoca().setOnAction(e -> agregarPorCodigo("PROD_COCA600"));
        this.vista.getBtnTileSabritas().setOnAction(e -> agregarPorCodigo("PROD_SABRITAS_SAL"));
        this.vista.getBtnTileDoritos().setOnAction(e -> agregarPorCodigo("PROD_DORITOS_NACHO"));
        this.vista.getBtnTileChokis().setOnAction(e -> agregarPorCodigo("PROD_CHOKIS"));
        this.vista.getBtnTileLeche().setOnAction(e -> agregarPorCodigo("PROD_LECHE_LALA_ENT"));
        this.vista.getBtnTileAtun().setOnAction(e -> agregarPorCodigo("PROD_ATUN_DOLORES"));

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

        // Seleccionar categoría correspondiente en el ComboBox
        for (Categoria c : listacategoria.obtenerTodos()) {
            if (c.getNombre() != null && c.getNombre().equalsIgnoreCase(fila.getCategoria())) {
                this.vista.getCbProdCat().setValue(c);
                break;
            }
        }

        actualizarVistaQR(fila.getCodigoQr());
    }

    private void actualizarVistaQR(String codigoQr) {
        String urlQR = ServidorQR.obtenerUrlProducto(codigoQr);
        this.vista.getLblUrlCliente().setText(urlQR);
        WritableImage qrImg = GeneradorQR.generarCodigoQR(urlQR, 180, 180);
        this.vista.getImgCodigoQR().setImage(qrImg);
    }

    private void actualizarEtiquetasTiles() {
        actualizarTextoTile(this.vista.getBtnTileCoca(), "PROD_COCA600", "Coca Cola 600ml");
        actualizarTextoTile(this.vista.getBtnTileSabritas(), "PROD_SABRITAS_SAL", "Sabritas Sal 45g");
        actualizarTextoTile(this.vista.getBtnTileDoritos(), "PROD_DORITOS_NACHO", "Doritos Nacho 58g");
        actualizarTextoTile(this.vista.getBtnTileChokis(), "PROD_CHOKIS", "Galletas Chokis 76g");
        actualizarTextoTile(this.vista.getBtnTileLeche(), "PROD_LECHE_LALA_ENT", "Leche Lala 1L");
        actualizarTextoTile(this.vista.getBtnTileAtun(), "PROD_ATUN_DOLORES", "Atún Dolores 140g");
    }

    private void actualizarTextoTile(javafx.scene.control.Button boton, String codigoQr, String etiquetaBase) {
        for (Producto p : listaproducto.obtenerTodos()) {
            if (codigoQr.equalsIgnoreCase(p.getCodigoQr())) {
                boton.setText(etiquetaBase + "  —  " + formatearMonedaTexto(p.getPrecioVenta()));
                return;
            }
        }
    }

    public void agregarPorCodigo(String codigo) {
        this.vista.getTxtCodigoVenta().setText(codigo);
        agregarProductoAlCarrito();
    }

    private void agregarProductoAlCarrito() {
        String codigo = this.vista.getTxtCodigoVenta().getText().trim();
        if (codigo.isEmpty()) return;

        Producto encontrado = null;
        for (Producto p : listaproducto.obtenerTodos()) {
            if ((p.getCodigoBarras() != null && p.getCodigoBarras().equalsIgnoreCase(codigo))
                    || (p.getCodigoQr() != null && p.getCodigoQr().equalsIgnoreCase(codigo))) {
                encontrado = p;
                break;
            }
        }

        if (encontrado == null) {
            mostrarAlerta("Producto No Encontrado", "El código '" + codigo + "' no está registrado.");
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
        totalVentaActual = 0.0;
        for (DetalleVenta item : listacarrito.obtenerTodos()) {
            totalVentaActual += item.getSubtotal();
        }
        this.vista.getLblTotalCobro().setText("$" + df.format(totalVentaActual));
        actualizarCambioEnVivo();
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
                            "INSERT INTO Ventas (total, monto_pagado, cambio, metodo_pago, id_corte) VALUES (?, ?, ?, ?, ?)",
                            totalVentaActual, montoRecibido, cambio, metodo, idCorteActivo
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
                                "INSERT INTO Detalle_Ventas (folio_venta, id_producto, cantidad, precio_unitario) VALUES (?, ?, ?, ?)",
                                folioGenerado, idProdInt, item.getCantidad(), item.getPrecioUnitario()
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

        ventasSistemaActivo += totalVentaActual;
        if ("EFECTIVO".equalsIgnoreCase(metodo)) {
            ventasEfectivoActivo += totalVentaActual;
        }
        ticketsTurnoActivo++;

        mostrarAlerta(
                "Cobro Exitoso",
                "✅ Ticket #" + folioGenerado + " Cobrado con Éxito (" + metodo + ")\n\n"
                        + "Total: $" + df.format(totalVentaActual)
                        + "\nRecibido: $" + df.format(montoRecibido)
                        + "\nCambio: $" + df.format(cambio)
        );

        listacarrito.obtenerTodos().clear();
        this.vista.getTxtMontoRecibido().clear();
        this.vista.getLblCambioCalculado().setText("$0.00");
        recalcularTotalCarrito();
        actualizarResumenCorte();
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

        if (codigo.isEmpty() || nombre.isEmpty() || cat == null || ventaStr.isEmpty()) {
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

        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            if (conexion.getConexion() != null) {
                BaseDatos bd = new BaseDatos(conexion.getConexion());
                int idBd = bd.insertarYObtenerId(
                        "INSERT INTO Productos (codigo_barras, codigo_qr, nombre, descripcion, contenido_neto, precio_compra, precio_venta, stock_actual, stock_minimo, estado, id_categoria) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 1, ?)",
                        codigo, qr, nombre, nombre, cont, precioCompra, precioVenta, stockActual, stockMinimo, parseEnteroSeguro(cat.getIdCategoria(), 1)
                );
                if (idBd > 0) {
                    idNuevo = idBd;
                }
            }
        }

        Producto nuevo = new Producto(
                String.valueOf(idNuevo), codigo, qr, nombre, cont, cat.getNombre(),
                pCompraFmt, pVentaFmt, String.valueOf(stockActual), String.valueOf(stockMinimo), "1", nombre
        );
        listaproducto.agregar(nuevo);
        ServidorQR.sincronizarCatalogoMemoria();
        this.vista.getTProductos().getSelectionModel().select(nuevo);
        actualizarEtiquetasTiles();
        mostrarAlerta("Éxito", "Producto registrado correctamente.");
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

        objetivo.setCodigoQr(nuevoQr);
        objetivo.setNombre(nombre);
        objetivo.setContenidoNeto(cont);
        if (cat != null) {
            objetivo.setCategoria(cat.getNombre());
        }
        objetivo.setPrecioCompra(pCompraFmt);
        objetivo.setPrecioVenta(pVentaFmt);
        objetivo.setStockActual(String.valueOf(stockActual));
        objetivo.setStockMinimo(String.valueOf(stockMinimo));
        this.vista.getTProductos().refresh();
        ServidorQR.sincronizarCatalogoMemoria();
        actualizarVistaQR(nuevoQr);
        actualizarEtiquetasTiles();

        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            if (conexion.getConexion() != null) {
                BaseDatos bd = new BaseDatos(conexion.getConexion());
                if (cat != null) {
                    bd.ejecutar(
                            "UPDATE Productos SET codigo_qr = ?, nombre = ?, contenido_neto = ?, precio_compra = ?, precio_venta = ?, stock_actual = ?, stock_minimo = ?, id_categoria = ? WHERE codigo_barras = ?",
                            nuevoQr, nombre, cont, precioCompra, precioVenta, stockActual, stockMinimo, parseEnteroSeguro(cat.getIdCategoria(), 1), codigo
                    );
                } else {
                    bd.ejecutar(
                            "UPDATE Productos SET codigo_qr = ?, nombre = ?, contenido_neto = ?, precio_compra = ?, precio_venta = ?, stock_actual = ?, stock_minimo = ? WHERE codigo_barras = ?",
                            nuevoQr, nombre, cont, precioCompra, precioVenta, stockActual, stockMinimo, codigo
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
        actualizarDiferenciaCorteEnVivo();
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
}
