-- ========================================================
-- PROYECTO INTEGRADOR FINAL: PUNTO DE VENTA "TIENDITA DE LA ESQUINA"
-- MOTOR: Microsoft SQL Server (Transact-SQL)
-- CUMPLE: 20 Categorías, 40 Subcategorías, 400 Productos, IVA, Devoluciones y Vistas para JasperReports
-- ========================================================

IF NOT EXISTS (SELECT name FROM sys.databases WHERE name = N'TienditaPOS')
BEGIN
    CREATE DATABASE TienditaPOS;
END
GO

USE TienditaPOS;
GO

-- 1. Eliminar vistas previas si existen
IF OBJECT_ID('dbo.VistaResumenEjecutivo', 'V') IS NOT NULL DROP VIEW dbo.VistaResumenEjecutivo;
IF OBJECT_ID('dbo.VistaDevolucionesDetalladas', 'V') IS NOT NULL DROP VIEW dbo.VistaDevolucionesDetalladas;
IF OBJECT_ID('dbo.VistaResumenVentas', 'V') IS NOT NULL DROP VIEW dbo.VistaResumenVentas;
IF OBJECT_ID('dbo.VistaSubcategorias', 'V') IS NOT NULL DROP VIEW dbo.VistaSubcategorias;
IF OBJECT_ID('dbo.VistaResumenCortes', 'V') IS NOT NULL DROP VIEW dbo.VistaResumenCortes;
IF OBJECT_ID('dbo.VistaAuditoriaInventario', 'V') IS NOT NULL DROP VIEW dbo.VistaAuditoriaInventario;
IF OBJECT_ID('dbo.VistaVentasDetalladas', 'V') IS NOT NULL DROP VIEW dbo.VistaVentasDetalladas;
IF OBJECT_ID('dbo.VistaConsultaClienteQR', 'V') IS NOT NULL DROP VIEW dbo.VistaConsultaClienteQR;
IF OBJECT_ID('dbo.VistaProductosPOS', 'V') IS NOT NULL DROP VIEW dbo.VistaProductosPOS;
GO

-- 2. Eliminar tablas previas en orden inverso de dependencias
IF OBJECT_ID('dbo.Detalle_Devoluciones', 'U') IS NOT NULL DROP TABLE dbo.Detalle_Devoluciones;
IF OBJECT_ID('dbo.Devoluciones', 'U') IS NOT NULL DROP TABLE dbo.Devoluciones;
IF OBJECT_ID('dbo.Promociones_Productos', 'U') IS NOT NULL DROP TABLE dbo.Promociones_Productos;
IF OBJECT_ID('dbo.Promociones', 'U') IS NOT NULL DROP TABLE dbo.Promociones;
IF OBJECT_ID('dbo.Tienda_Catalogo', 'U') IS NOT NULL DROP TABLE dbo.Tienda_Catalogo;
IF OBJECT_ID('dbo.Cuentas_Tienda', 'U') IS NOT NULL DROP TABLE dbo.Cuentas_Tienda;
IF OBJECT_ID('dbo.Movimientos_Inventario', 'U') IS NOT NULL DROP TABLE dbo.Movimientos_Inventario;
IF OBJECT_ID('dbo.Detalle_Ventas', 'U') IS NOT NULL DROP TABLE dbo.Detalle_Ventas;
IF OBJECT_ID('dbo.Ventas', 'U') IS NOT NULL DROP TABLE dbo.Ventas;
IF OBJECT_ID('dbo.Cortes_Caja', 'U') IS NOT NULL DROP TABLE dbo.Cortes_Caja;
IF OBJECT_ID('dbo.Productos', 'U') IS NOT NULL DROP TABLE dbo.Productos;
IF OBJECT_ID('dbo.Subcategorias', 'U') IS NOT NULL DROP TABLE dbo.Subcategorias;
IF OBJECT_ID('dbo.Categorias', 'U') IS NOT NULL DROP TABLE dbo.Categorias;
GO

-- 3. Creación de Tablas Relacionales
CREATE TABLE Categorias (
    id_categoria INT IDENTITY(1,1) PRIMARY KEY,
    nombre VARCHAR(80) NOT NULL UNIQUE,
    descripcion VARCHAR(180) NULL,
    estado BIT NOT NULL DEFAULT 1
);
GO

CREATE TABLE Subcategorias (
    id_subcategoria INT IDENTITY(1,1) PRIMARY KEY,
    id_categoria INT NOT NULL,
    nombre VARCHAR(80) NOT NULL,
    descripcion VARCHAR(180) NULL,
    estado BIT NOT NULL DEFAULT 1,
    CONSTRAINT FK_Subcategorias_Categorias FOREIGN KEY (id_categoria)
        REFERENCES Categorias(id_categoria),
    CONSTRAINT UQ_Subcategoria_Nombre UNIQUE (id_categoria, nombre)
);
GO

CREATE TABLE Productos (
    id_producto INT IDENTITY(1,1) PRIMARY KEY,
    codigo_barras VARCHAR(30) NOT NULL UNIQUE,
    codigo_qr VARCHAR(100) NOT NULL UNIQUE,
    nombre VARCHAR(120) NOT NULL,
    descripcion VARCHAR(255) NULL,
    contenido_neto VARCHAR(50) NULL,
    precio_compra DECIMAL(10,2) NOT NULL CHECK (precio_compra >= 0),
    precio_venta DECIMAL(10,2) NOT NULL CHECK (precio_venta >= 0),
    stock_actual INT NOT NULL DEFAULT 0 CHECK (stock_actual >= 0),
    stock_minimo INT NOT NULL DEFAULT 5 CHECK (stock_minimo >= 0),
    estado BIT NOT NULL DEFAULT 1,
    imagen VARCHAR(200) NULL,
    id_categoria INT NOT NULL,
    id_subcategoria INT NULL,
    CONSTRAINT FK_Productos_Categorias FOREIGN KEY (id_categoria)
        REFERENCES Categorias(id_categoria),
    CONSTRAINT FK_Productos_Subcategorias FOREIGN KEY (id_subcategoria)
        REFERENCES Subcategorias(id_subcategoria)
);
GO

CREATE TABLE Cuentas_Tienda (
    id_cuenta INT IDENTITY(1,1) PRIMARY KEY,
    usuario VARCHAR(60) NOT NULL UNIQUE,
    correo VARCHAR(120) NULL,
    password_hash VARCHAR(128) NOT NULL,
    nombre_tienda VARCHAR(120) NOT NULL,
    slug_tienda VARCHAR(80) NOT NULL UNIQUE,
    slogan VARCHAR(180) NULL DEFAULT 'Precios Vigentes, Promociones y Lista Virtual',
    color_tema VARCHAR(20) NOT NULL DEFAULT '#10b981',
    rol VARCHAR(20) NOT NULL DEFAULT 'DUENO',
    estado BIT NOT NULL DEFAULT 1,
    fecha_creacion DATETIME NOT NULL DEFAULT GETDATE()
);
GO

CREATE TABLE Tienda_Catalogo (
    id_cuenta INT NOT NULL,
    id_producto INT NOT NULL,
    precio_venta DECIMAL(10,2) NOT NULL CHECK (precio_venta >= 0),
    stock_actual INT NOT NULL DEFAULT 0 CHECK (stock_actual >= 0),
    activo BIT NOT NULL DEFAULT 1,
    CONSTRAINT PK_Tienda_Catalogo PRIMARY KEY (id_cuenta, id_producto),
    CONSTRAINT FK_TC_Cuenta FOREIGN KEY (id_cuenta) REFERENCES Cuentas_Tienda(id_cuenta) ON DELETE CASCADE,
    CONSTRAINT FK_TC_Producto FOREIGN KEY (id_producto) REFERENCES Productos(id_producto) ON DELETE CASCADE
);
GO

CREATE TABLE Promociones (
    id_promocion INT IDENTITY(1,1) PRIMARY KEY,
    id_cuenta INT NOT NULL DEFAULT 1,
    titulo VARCHAR(120) NOT NULL,
    descripcion VARCHAR(255) NOT NULL,
    tipo VARCHAR(30) NOT NULL CHECK (tipo IN ('2X1', '3X2', 'DESCUENTO', 'COMBO', 'PRECIO ESPECIAL', 'PRECIO_ESPECIAL', 'LIQUIDACION', 'LIQUIDACIÓN')),
    descuento_porcentaje DECIMAL(5,2) NULL,
    precio_combo DECIMAL(10,2) NULL,
    fecha_inicio DATE NOT NULL,
    fecha_fin DATE NOT NULL,
    estado BIT NOT NULL DEFAULT 1,
    CONSTRAINT FK_Promo_Cuenta FOREIGN KEY (id_cuenta) REFERENCES Cuentas_Tienda(id_cuenta)
);
GO

CREATE TABLE Promociones_Productos (
    id_promocion INT NOT NULL,
    id_producto INT NOT NULL,
    CONSTRAINT PK_Promociones_Productos PRIMARY KEY (id_promocion, id_producto),
    CONSTRAINT FK_PP_Promocion FOREIGN KEY (id_promocion) REFERENCES Promociones(id_promocion) ON DELETE CASCADE,
    CONSTRAINT FK_PP_Producto FOREIGN KEY (id_producto) REFERENCES Productos(id_producto) ON DELETE CASCADE
);
GO

CREATE TABLE Cortes_Caja (
    id_corte INT IDENTITY(1,1) PRIMARY KEY,
    fecha_apertura DATETIME NOT NULL DEFAULT GETDATE(),
    fecha_cierre DATETIME NULL,
    saldo_inicial DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    total_ventas_sistema DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    dinero_real_caja DECIMAL(10,2) NULL,
    diferencia DECIMAL(10,2) NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'ABIERTO' CHECK (estado IN ('ABIERTO', 'CERRADO')),
    observaciones VARCHAR(255) NULL
);
GO

CREATE TABLE Ventas (
    folio INT IDENTITY(1,1) PRIMARY KEY,
    fecha_hora DATETIME NOT NULL DEFAULT GETDATE(),
    subtotal DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    iva DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    descuento DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    total DECIMAL(10,2) NOT NULL DEFAULT 0.00 CHECK (total >= 0),
    monto_pagado DECIMAL(10,2) NOT NULL,
    cambio DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    metodo_pago VARCHAR(20) NOT NULL DEFAULT 'EFECTIVO' CHECK (metodo_pago IN ('EFECTIVO', 'TRANSFERENCIA')),
    estado VARCHAR(25) NOT NULL DEFAULT 'COMPLETADA' CHECK (estado IN ('COMPLETADA', 'DEVUELTA_PARCIAL', 'DEVUELTA_TOTAL')),
    id_corte INT NOT NULL,
    CONSTRAINT FK_Ventas_Cortes FOREIGN KEY (id_corte)
        REFERENCES Cortes_Caja(id_corte),
    CONSTRAINT CHK_Ventas_Pago CHECK (monto_pagado >= total)
);
GO

CREATE TABLE Detalle_Ventas (
    id_detalle INT IDENTITY(1,1) PRIMARY KEY,
    folio_venta INT NOT NULL,
    id_producto INT NOT NULL,
    cantidad INT NOT NULL CHECK (cantidad > 0),
    cantidad_devuelta INT NOT NULL DEFAULT 0 CHECK (cantidad_devuelta >= 0),
    precio_unitario DECIMAL(10,2) NOT NULL CHECK (precio_unitario >= 0),
    subtotal DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    CONSTRAINT FK_Detalle_Venta FOREIGN KEY (folio_venta)
        REFERENCES Ventas(folio) ON DELETE CASCADE,
    CONSTRAINT FK_Detalle_Producto FOREIGN KEY (id_producto)
        REFERENCES Productos(id_producto)
);
GO

CREATE TABLE Devoluciones (
    id_devolucion INT IDENTITY(1,1) PRIMARY KEY,
    folio_venta INT NOT NULL,
    fecha_hora DATETIME NOT NULL DEFAULT GETDATE(),
    tipo_devolucion VARCHAR(20) NOT NULL CHECK (tipo_devolucion IN ('PARCIAL', 'TOTAL')),
    monto_reembolsado DECIMAL(10,2) NOT NULL CHECK (monto_reembolsado >= 0),
    motivo VARCHAR(255) NOT NULL,
    CONSTRAINT FK_Devoluciones_Ventas FOREIGN KEY (folio_venta)
        REFERENCES Ventas(folio)
);
GO

CREATE TABLE Detalle_Devoluciones (
    id_detalle_dev INT IDENTITY(1,1) PRIMARY KEY,
    id_devolucion INT NOT NULL,
    id_producto INT NOT NULL,
    cantidad INT NOT NULL CHECK (cantidad > 0),
    precio_unitario DECIMAL(10,2) NOT NULL,
    subtotal_reembolsado DECIMAL(10,2) NOT NULL,
    CONSTRAINT FK_DetDev_Devolucion FOREIGN KEY (id_devolucion)
        REFERENCES Devoluciones(id_devolucion) ON DELETE CASCADE,
    CONSTRAINT FK_DetDev_Producto FOREIGN KEY (id_producto)
        REFERENCES Productos(id_producto)
);
GO

CREATE TABLE Movimientos_Inventario (
    id_movimiento INT IDENTITY(1,1) PRIMARY KEY,
    id_producto INT NOT NULL,
    tipo_movimiento VARCHAR(25) NOT NULL CHECK (tipo_movimiento IN ('ENTRADA', 'SALIDA_VENTA', 'DEVOLUCION', 'MERMA_ROBO', 'AJUSTE_INVENTARIO')),
    cantidad INT NOT NULL CHECK (cantidad > 0),
    stock_anterior INT NOT NULL,
    stock_nuevo INT NOT NULL,
    fecha_hora DATETIME NOT NULL DEFAULT GETDATE(),
    motivo VARCHAR(255) NULL,
    folio_venta INT NULL,
    CONSTRAINT FK_Mov_Producto FOREIGN KEY (id_producto)
        REFERENCES Productos(id_producto),
    CONSTRAINT FK_Mov_Venta FOREIGN KEY (folio_venta)
        REFERENCES Ventas(folio)
);
GO

-- 4. Vistas SQL para el Coordinador y JasperReports
CREATE VIEW VistaProductosPOS AS
SELECT 
    p.id_producto,
    p.codigo_barras,
    p.codigo_qr,
    p.nombre AS nombre_producto,
    p.contenido_neto,
    c.nombre AS categoria,
    p.precio_compra,
    p.precio_venta,
    p.stock_actual,
    p.stock_minimo,
    p.estado,
    p.descripcion,
    ISNULL(s.nombre, 'General') AS subcategoria,
    ISNULL(p.imagen, '') AS imagen,
    p.id_categoria,
    ISNULL(p.id_subcategoria, 0) AS id_subcategoria
FROM Productos p
INNER JOIN Categorias c ON p.id_categoria = c.id_categoria
LEFT JOIN Subcategorias s ON p.id_subcategoria = s.id_subcategoria;
GO

CREATE VIEW VistaSubcategorias AS
SELECT
    s.id_subcategoria,
    s.id_categoria,
    c.nombre AS categoria,
    s.nombre AS subcategoria,
    s.descripcion,
    s.estado
FROM Subcategorias s
INNER JOIN Categorias c ON s.id_categoria = c.id_categoria;
GO

CREATE VIEW VistaConsultaClienteQR AS
SELECT 
    p.codigo_qr,
    p.codigo_barras,
    p.nombre,
    c.nombre AS categoria,
    p.contenido_neto,
    p.descripcion,
    p.precio_venta,
    CASE 
        WHEN p.stock_actual > 0 AND p.estado = 1 THEN 'DISPONIBLE'
        ELSE 'TEMPORALMENTE AGOTADO'
    END AS disponibilidad,
    ISNULL(pr.titulo, 'Sin promociones vigentes') AS titulo_promocion,
    ISNULL(pr.descripcion, 'Precio regular de venta') AS detalle_promocion,
    ISNULL(pr.tipo, 'NINGUNA') AS tipo_promocion
FROM Productos p
INNER JOIN Categorias c ON p.id_categoria = c.id_categoria
LEFT JOIN Promociones_Productos pp ON p.id_producto = pp.id_producto
LEFT JOIN Promociones pr ON pp.id_promocion = pr.id_promocion 
    AND pr.estado = 1 
    AND CAST(GETDATE() AS DATE) BETWEEN pr.fecha_inicio AND pr.fecha_fin;
GO

CREATE VIEW VistaVentasDetalladas AS
SELECT 
    v.folio,
    v.fecha_hora,
    v.metodo_pago,
    p.id_producto,
    p.codigo_barras,
    p.nombre AS producto,
    c.nombre AS categoria,
    ISNULL(s.nombre, 'General') AS subcategoria,
    d.cantidad,
    d.cantidad_devuelta,
    d.precio_unitario,
    d.subtotal,
    v.subtotal AS subtotal_ticket,
    v.iva,
    v.descuento,
    v.total AS total_ticket,
    v.estado AS estado_venta,
    v.id_corte
FROM Ventas v
INNER JOIN Detalle_Ventas d ON v.folio = d.folio_venta
INNER JOIN Productos p ON d.id_producto = p.id_producto
INNER JOIN Categorias c ON p.id_categoria = c.id_categoria
LEFT JOIN Subcategorias s ON p.id_subcategoria = s.id_subcategoria;
GO

CREATE VIEW VistaResumenVentas AS
SELECT
    v.folio,
    v.fecha_hora,
    v.subtotal,
    v.iva,
    v.descuento,
    v.total,
    v.monto_pagado,
    v.cambio,
    v.metodo_pago,
    v.estado,
    v.id_corte,
    ISNULL(SUM(d.cantidad), 0) AS total_piezas
FROM Ventas v
LEFT JOIN Detalle_Ventas d ON v.folio = d.folio_venta
GROUP BY
    v.folio, v.fecha_hora, v.subtotal, v.iva, v.descuento,
    v.total, v.monto_pagado, v.cambio, v.metodo_pago, v.estado, v.id_corte;
GO

CREATE VIEW VistaDevolucionesDetalladas AS
SELECT
    dev.id_devolucion,
    dev.folio_venta,
    dev.fecha_hora,
    dev.tipo_devolucion,
    dev.monto_reembolsado,
    dev.motivo,
    p.id_producto,
    p.codigo_barras,
    p.nombre AS producto,
    c.nombre AS categoria,
    dd.cantidad,
    dd.precio_unitario,
    dd.subtotal_reembolsado
FROM Devoluciones dev
INNER JOIN Detalle_Devoluciones dd ON dev.id_devolucion = dd.id_devolucion
INNER JOIN Productos p ON dd.id_producto = p.id_producto
INNER JOIN Categorias c ON p.id_categoria = c.id_categoria;
GO

CREATE VIEW VistaAuditoriaInventario AS
SELECT 
    m.id_movimiento,
    m.fecha_hora,
    p.codigo_barras,
    p.nombre AS producto,
    m.tipo_movimiento,
    m.cantidad,
    m.stock_anterior,
    m.stock_nuevo,
    CASE 
        WHEN m.tipo_movimiento IN ('MERMA_ROBO', 'AJUSTE_INVENTARIO') THEN (m.cantidad * p.precio_compra)
        ELSE 0.00
    END AS costo_perdida_estimada,
    m.motivo,
    m.folio_venta
FROM Movimientos_Inventario m
INNER JOIN Productos p ON m.id_producto = p.id_producto;
GO

CREATE VIEW VistaResumenCortes AS
SELECT 
    c.id_corte,
    c.fecha_apertura,
    c.fecha_cierre,
    c.saldo_inicial,
    c.total_ventas_sistema,
    ISNULL(c.dinero_real_caja, 0.00) AS dinero_real_caja,
    ISNULL(c.diferencia, 0.00) AS diferencia,
    c.estado,
    c.observaciones,
    COUNT(v.folio) AS total_tickets_cobrados
FROM Cortes_Caja c
LEFT JOIN Ventas v ON c.id_corte = v.id_corte
GROUP BY 
    c.id_corte, c.fecha_apertura, c.fecha_cierre, c.saldo_inicial, 
    c.total_ventas_sistema, c.dinero_real_caja, c.diferencia, c.estado, c.observaciones;
GO

CREATE VIEW VistaResumenEjecutivo AS
SELECT
    YEAR(v.fecha_hora) AS anio,
    MONTH(v.fecha_hora) AS mes,
    DATENAME(MONTH, v.fecha_hora) + ' ' + CAST(YEAR(v.fecha_hora) AS VARCHAR(4)) AS periodo_mensual,
    COUNT(v.folio) AS num_tickets,
    ISNULL(SUM(v.subtotal), 0.00) AS total_subtotal,
    ISNULL(SUM(v.iva), 0.00) AS total_iva,
    ISNULL(SUM(v.descuento), 0.00) AS total_descuentos,
    ISNULL(SUM(v.total), 0.00) AS total_ingresos
FROM Ventas v
GROUP BY YEAR(v.fecha_hora), MONTH(v.fecha_hora), DATENAME(MONTH, v.fecha_hora);
GO

CREATE VIEW VistaPromocionesCuenta AS
SELECT
    pr.id_promocion,
    pr.id_cuenta,
    pr.tipo,
    pr.titulo,
    pr.descripcion,
    ISNULL(CAST(pr.precio_combo AS VARCHAR(20)), '0.00') AS precio_combo_str,
    ISNULL(STRING_AGG(p.codigo_qr, ','), '') AS productos_qr,
    CONVERT(VARCHAR(10), pr.fecha_inicio, 23) AS fecha_inicio_iso,
    CONVERT(VARCHAR(10), pr.fecha_fin, 23) AS fecha_fin_iso,
    pr.fecha_inicio,
    pr.fecha_fin,
    pr.estado
FROM Promociones pr
LEFT JOIN Promociones_Productos pp ON pr.id_promocion = pp.id_promocion
LEFT JOIN Productos p ON pp.id_producto = p.id_producto
GROUP BY pr.id_promocion, pr.id_cuenta, pr.tipo, pr.titulo, pr.descripcion,
         pr.precio_combo, pr.fecha_inicio, pr.fecha_fin, pr.estado;
GO

CREATE VIEW VistaTiendaCatalogoCuenta AS
SELECT
    tc.id_cuenta,
    p.id_producto,
    p.codigo_barras,
    p.codigo_qr,
    p.nombre,
    p.contenido_neto,
    c.nombre AS categoria,
    p.precio_compra,
    tc.precio_venta,
    tc.stock_actual,
    p.stock_minimo,
    tc.activo AS estado,
    p.descripcion,
    ISNULL(s.nombre, 'General') AS subcategoria,
    ISNULL(p.imagen, '') AS imagen,
    p.id_categoria,
    ISNULL(p.id_subcategoria, 0) AS id_subcategoria
FROM Tienda_Catalogo tc
INNER JOIN Productos p ON tc.id_producto = p.id_producto
INNER JOIN Categorias c ON p.id_categoria = c.id_categoria
LEFT JOIN Subcategorias s ON p.id_subcategoria = s.id_subcategoria;
GO

CREATE VIEW VistaVentasProductosIA AS
SELECT
    p.codigo_qr,
    SUM(dv.cantidad - dv.cantidad_devuelta) AS total_vendido
FROM Detalle_Ventas dv
INNER JOIN Ventas v ON dv.folio_venta = v.folio
INNER JOIN Productos p ON dv.id_producto = p.id_producto
WHERE v.estado <> 'DEVUELTA_TOTAL'
  AND v.fecha_hora >= DATEADD(DAY, -60, GETDATE())
GROUP BY p.codigo_qr;
GO

CREATE VIEW VistaParesFrecuentesIA AS
SELECT TOP 20
    p1.codigo_qr AS qr1,
    p2.codigo_qr AS qr2,
    COUNT(*) AS veces
FROM Detalle_Ventas d1
INNER JOIN Detalle_Ventas d2 ON d1.folio_venta = d2.folio_venta AND d1.id_producto < d2.id_producto
INNER JOIN Ventas v ON d1.folio_venta = v.folio
INNER JOIN Productos p1 ON d1.id_producto = p1.id_producto
INNER JOIN Productos p2 ON d2.id_producto = p2.id_producto
WHERE v.estado <> 'DEVUELTA_TOTAL'
  AND p1.estado = 1
  AND p2.estado = 1
GROUP BY p1.codigo_qr, p2.codigo_qr
ORDER BY veces DESC;
GO
-- 5. Inserción de 20 Categorías
INSERT INTO Categorias (nombre, descripcion, estado) VALUES
('Refrescos y Gaseosas', 'Bebidas carbonatadas y refrescos fríos', 1),
('Aguas y Bebidas Hidratantes', 'Agua purificada, mineral y bebidas isotónicas', 1),
('Jugos, Néctares y Tés', 'Jugos frutales, tés helados y bebidas energéticas', 1),
('Botanas Saladas y Frituras', 'Papas fritas, totopos y frituras empaquetadas', 1),
('Semillas, Nueces y Botanas Dulces', 'Cacahuates, semillas, palomitas y chicharrones', 1),
('Galletas', 'Galletas dulces, con chocolate, rellenas y saladas', 1),
('Pan Dulce y Panadería Empacada', 'Pastelitos individuales, pan de caja y bollería', 1),
('Lácteos y Refrigerados', 'Leches, yoghurts, quesos frescos y cremas', 1),
('Carnes Frías y Salchichonería', 'Jamones, salchichas, chorizo y quesos para sándwich', 1),
('Enlatados y Conservas', 'Atún, sardinas, frijoles, chiles y vegetales en lata/pouch', 1),
('Despensa Seca y Granos', 'Arroz, frijol en grano, pastas, aceites, azúcar y harinas', 1),
('Sopas Instantáneas y Comida Rápida', 'Sopas en vaso, sobres, purés y caldos concentrados', 1),
('Salsas, Aderezos y Condimentos', 'Mayonesas, cátsup, mostazas y salsas picantes', 1),
('Café, Té y Bebidas Calientes', 'Café soluble, crema para café, chocolate en polvo y tés', 1),
('Cereales y Avenas', 'Cereales de caja, hojuelas, avena y barras nutritivas', 1),
('Dulcería y Confitería', 'Chocolates, bombones, chicles, caramelos y dulces picosos', 1),
('Cuidado Personal e Higiene', 'Jabones de tocador, shampoo, desodorantes y cuidado bucal', 1),
('Limpieza del Hogar y Lavandería', 'Detergentes, suavizantes, cloro y limpiadores líquidos', 1),
('Papelería, Pilas y Hogar', 'Papel higiénico, servilletas, desechables, pilas y encendedores', 1),
('Bebés y Mascotas', 'Pañales, toallitas, papillas y alimento para perros y gatos', 1);
GO

-- 6. Inserción de 40 Subcategorías (2 mínimo por categoría)
INSERT INTO Subcategorias (id_categoria, nombre, descripcion, estado) VALUES
(1, 'Refrescos de Cola', 'Refrescos sabor cola en todas sus presentaciones', 1),
(1, 'Refrescos de Sabores', 'Refrescos frutales, lima-limón y manzana', 1),
(2, 'Agua Purificada y Mineral', 'Aguas naturales y minerales embotelladas', 1),
(2, 'Sueros e Isotónicos', 'Bebidas rehidratantes y deportivas', 1),
(3, 'Jugos y Néctares', 'Jugos y néctares en tetrapak o botella', 1),
(3, 'Tés Fríos y Energizantes', 'Tés listos para beber y bebidas energizantes', 1),
(4, 'Papas Fritas y Onduladas', 'Papas fritas clásicas, con limón y onduladas', 1),
(4, 'Totopos y Frituras de Maíz', 'Totopos enchilados, quesos y frituras de maíz', 1),
(5, 'Cacahuates y Semillas', 'Cacahuates japoneses, enchilados y mixtos', 1),
(5, 'Palomitas y Chicharrones', 'Palomitas para microondas y botanas crujientes', 1),
(6, 'Galletas con Chocolate y Rellenas', 'Galletas con chispas, crema y cubierta', 1),
(6, 'Galletas Tradicionales y Saladas', 'Galletas marías, canelitas, saladas y surtido', 1),
(7, 'Panecillos y Pastelitos', 'Pastelitos rellenos y pan dulce individual', 1),
(7, 'Pan de Caja, Bollería y Tostado', 'Pan blanco, integral, donas, mantecadas y tostado', 1),
(8, 'Leches Líquidas y Sabores', 'Leche entera, deslactosada, light y saborizadas', 1),
(8, 'Yoghurts, Cremas y Quesos', 'Yoghurt bebible, crema ácida y quesos frescos', 1),
(9, 'Jamones y Salchichas', 'Jamón de pierna/pavo y salchichas de pavo', 1),
(9, 'Chorizo, Tocino y Quesos Maduros', 'Embutidos para cocinar y rebanadas tipo americano', 1),
(10, 'Pescados y Mariscos Enlatados', 'Atún en agua, en aceite, ensaladas y sardinas', 1),
(10, 'Vegetales, Chiles y Frijoles', 'Frijoles refritos, chiles jalapeños y elotes', 1),
(11, 'Arroz, Frijol y Pastas', 'Granos básicos y sopas de pasta seca', 1),
(11, 'Harinas, Azúcar y Aceites', 'Aceites comestibles, harinas, sal y azúcar', 1),
(12, 'Vasos y Sobres Instantáneos', 'Sopas instantáneas listas con agua caliente', 1),
(12, 'Purés, Caldos y Sazonadores', 'Purés de tomate, cubos de caldo y sazonadores', 1),
(13, 'Mayonesas, Cátsup y Mostazas', 'Aderezos básicos para cocina y botanas', 1),
(13, 'Salsas Picantes y Botanas', 'Salsas picantes embotelladas y para taquear', 1),
(14, 'Café Soluble y Molido', 'Café instantáneo, descafeinado y sustituto de crema', 1),
(14, 'Chocolate en Polvo y Tés', 'Chocolates para leche y tés de hierbas en sobre', 1),
(15, 'Cereales de Caja', 'Cereales infantiles y clásicos para desayuno', 1),
(15, 'Avenas y Barras de Cereal', 'Avena en hojuelas, granolas y barras para llevar', 1),
(16, 'Chocolates y Bombones', 'Barras de chocolate, bombones cubiertos y paletas', 1),
(16, 'Caramelos, Gomas y Picosos', 'Mazapanes, tamarindos, chicles y gomitas', 1),
(17, 'Jabones, Shampoo y Desodorantes', 'Aseo corporal y capilar diario', 1),
(17, 'Cuidado Bucal y Afeitado', 'Pastas dentales, cepillos, rastrillos y pañuelos', 1),
(18, 'Detergentes y Suavizantes', 'Jabón de lavandería, detergentes en polvo y suavizantes', 1),
(18, 'Cloro, Desinfectantes y Trastes', 'Cloro, limpiadores multiusos y lavatrastes', 1),
(19, 'Papel Higiénico y Servilletas', 'Rollos de papel higiénico, servilletas y toallas', 1),
(19, 'Desechables, Pilas y Encendedores', 'Vasos, platos, papel aluminio, pilas y útiles', 1),
(20, 'Pañales y Toallitas para Bebé', 'Cuidado e higiene infantil y papillas Gerber', 1),
(20, 'Alimento para Mascotas', 'Croquetas y sobres para perro y gato', 1);
GO

-- 7. Inserción de 400 Productos del Catálogo
INSERT INTO Productos (codigo_barras, codigo_qr, nombre, descripcion, contenido_neto, precio_compra, precio_venta, stock_actual, stock_minimo, estado, imagen, id_categoria, id_subcategoria) VALUES
('7501031311644', 'PROD_PEPSI1L', 'Refresco Pepsi Cola 1L', 'Refresco Pepsi Cola 1L (1 L) - Refrescos de Cola', '1 L', 17.00, 23.00, 20, 5, 1, 'pepsi_1l.jpg', 1, 1),
('7501031310012', 'PROD_PEPSI600', 'Refresco Pepsi Cola 600ml', 'Refresco Pepsi Cola 600ml (600 ml) - Refrescos de Cola', '600 ml', 13.00, 18.00, 24, 6, 1, 'pepsi_600ml.jpg', 1, 1),
('7501031311682', 'PROD_PEPSI15L', 'Refresco Pepsi Cola 1.5L', 'Refresco Pepsi Cola 1.5L (1.5 L) - Refrescos de Cola', '1.5 L', 20.00, 27.00, 18, 5, 1, 'pepsi_15l.jpg', 1, 1),
('7501031310258', 'PROD_PEPSI25L', 'Refresco Pepsi Cola 2.5L', 'Refresco Pepsi Cola 2.5L (2.5 L) - Refrescos de Cola', '2.5 L', 26.00, 35.00, 15, 4, 1, 'pepsi_25l.jpg', 1, 1),
('7501031310098', 'PROD_PEPSI3L', 'Refresco Pepsi Cola 3L', 'Refresco Pepsi Cola 3L (3 L) - Refrescos de Cola', '3 L', 32.00, 43.00, 12, 4, 1, 'pepsi_3l.jpg', 1, 1),
('7501022013052', 'PROD_PEPSI_BLACK', 'Refresco Pepsi Black 600ml', 'Refresco Pepsi Black 600ml (600 ml) - Refrescos de Cola', '600 ml', 13.00, 18.00, 16, 5, 1, 'pepsi_black.jpg', 1, 1),
('7501055365440', 'PROD_COCA600', 'Coca Cola Original 600ml', 'Coca Cola Original 600ml (600 ml) - Refrescos de Cola', '600 ml', 14.50, 19.00, 28, 6, 1, 'coca_600ml.jpg', 1, 1),
('7501055310886', 'PROD_COCA15L', 'Coca Cola Original 1.5L', 'Coca Cola Original 1.5L (1.5 L) - Refrescos de Cola', '1.5 L', 22.00, 29.00, 16, 4, 1, 'coca_15l.jpg', 1, 1),
('7501055300078', 'PROD_COCA25L', 'Coca Cola Original 2.5L', 'Coca Cola Original 2.5L (2.5 L) - Refrescos de Cola', '2.5 L', 29.00, 38.00, 14, 4, 1, 'coca_25l.jpg', 1, 1),
('7501055300122', 'PROD_COCA_LATA', 'Coca Cola Lata 355ml', 'Coca Cola Lata 355ml (355 ml) - Refrescos de Cola', '355 ml', 11.50, 16.00, 30, 8, 1, 'prod_coca_lata.png', 1, 1),
('7501055304748', 'PROD_SPRITE600', 'Refresco Sprite Lima Limón 600ml', 'Refresco Sprite Lima Limón 600ml (600 ml) - Refrescos de Sabores', '600 ml', 13.50, 18.00, 15, 5, 1, 'sprite_600ml.jpg', 1, 2),
('7501055304724', 'PROD_FANTA600', 'Refresco Fanta Naranja 600ml', 'Refresco Fanta Naranja 600ml (600 ml) - Refrescos de Sabores', '600 ml', 13.50, 18.00, 14, 5, 1, 'fanta_600ml.jpg', 1, 2),
('7501031303031', 'PROD_MANZANITA600', 'Refresco Manzanita Sol 600ml', 'Refresco Manzanita Sol 600ml (600 ml) - Refrescos de Sabores', '600 ml', 13.00, 18.00, 16, 5, 1, 'manzanita_600ml.jpg', 1, 2),
('7501031302819', 'PROD_MIRINDA600', 'Refresco Mirinda Naranja 600ml', 'Refresco Mirinda Naranja 600ml (600 ml) - Refrescos de Sabores', '600 ml', 13.00, 18.00, 15, 5, 1, 'mirinda_600ml.jpg', 1, 2),
('7501055305202', 'PROD_SIDRAL_600', 'Sidral Mundet Manzana 600ml', 'Sidral Mundet Manzana 600ml (600 ml) - Refrescos de Sabores', '600 ml', 14.00, 19.00, 18, 5, 1, 'prod_sidral_600.png', 1, 2),
('7501031304106', 'PROD_SQUIRT_600', 'Refresco Squirt Toronja 600ml', 'Refresco Squirt Toronja 600ml (600 ml) - Refrescos de Sabores', '600 ml', 13.50, 18.00, 14, 4, 1, 'prod_squirt_600.png', 1, 2),
('7501055304908', 'PROD_FRESCA_600', 'Refresco Fresca Toronja 600ml', 'Refresco Fresca Toronja 600ml (600 ml) - Refrescos de Sabores', '600 ml', 13.50, 18.50, 12, 4, 1, 'prod_fresca_600.png', 1, 2),
('7501020601015', 'PROD_JARRITOS_TAM', 'Jarritos Tamarindo 600ml', 'Jarritos Tamarindo 600ml (600 ml) - Refrescos de Sabores', '600 ml', 11.00, 15.50, 16, 5, 1, 'prod_jarritos_tam.png', 1, 2),
('7501020601022', 'PROD_JARRITOS_PINA', 'Jarritos Piña 600ml', 'Jarritos Piña 600ml (600 ml) - Refrescos de Sabores', '600 ml', 11.00, 15.50, 14, 5, 1, 'prod_jarritos_pina.png', 1, 2),
('7501031305110', 'PROD_7UP_600', 'Refresco 7Up Lima Limón 600ml', 'Refresco 7Up Lima Limón 600ml (600 ml) - Refrescos de Sabores', '600 ml', 13.00, 18.00, 16, 5, 1, 'prod_7up_600.png', 1, 2),
('7501086801046', 'PROD_AGUA_EPURA', 'Agua Purificada E-Pura 1L', 'Agua Purificada E-Pura 1L (1 L) - Agua Purificada y Mineral', '1 L', 10.00, 15.00, 25, 6, 1, 'agua_epura.jpg', 2, 3),
('758104100422', 'PROD_BONAFONT', 'Agua Purificada Bonafont 1L', 'Agua Purificada Bonafont 1L (1 L) - Agua Purificada y Mineral', '1 L', 10.50, 15.50, 22, 6, 1, 'agua_bonafont.jpg', 2, 3),
('7501055310883', 'PROD_CIEL_1L', 'Agua Purificada Ciel 1L', 'Agua Purificada Ciel 1L (1 L) - Agua Purificada y Mineral', '1 L', 10.00, 14.50, 24, 6, 1, 'prod_ciel_1l.png', 2, 3),
('7501022100154', 'PROD_EPURA_15L', 'Agua Purificada E-Pura 1.5L', 'Agua Purificada E-Pura 1.5L (1.5 L) - Agua Purificada y Mineral', '1.5 L', 12.00, 17.50, 18, 5, 1, 'prod_epura_15l.png', 2, 3),
('7501017004483', 'PROD_BONAFONT_2L', 'Agua Purificada Bonafont 2L', 'Agua Purificada Bonafont 2L (2 L) - Agua Purificada y Mineral', '2 L', 15.00, 21.00, 14, 4, 1, 'prod_bonafont_2l.png', 2, 3),
('7501071120015', 'PROD_PENAFIEL_MIN', 'Agua Mineral Peñafiel 600ml', 'Agua Mineral Peñafiel 600ml (600 ml) - Agua Purificada y Mineral', '600 ml', 12.00, 17.00, 20, 5, 1, 'prod_penafiel_min.png', 2, 3),
('7501055304721', 'PROD_CIEL_15L', 'Agua Purificada Ciel 1.5L', 'Agua Purificada Ciel 1.5L (1.5 L) - Agua Purificada y Mineral', '1.5 L', 12.50, 18.00, 18, 5, 1, 'prod_ciel_15l.png', 2, 3),
('7501055359011', 'PROD_TOPOCHICO_600', 'Agua Mineral Topo Chico 600ml', 'Agua Mineral Topo Chico 600ml (600 ml) - Agua Purificada y Mineral', '600 ml', 13.50, 19.00, 15, 4, 1, 'prod_topochico_600.png', 2, 3),
('7501055307906', 'PROD_CIEL_600', 'Agua Purificada Ciel 600ml', 'Agua Purificada Ciel 600ml (600 ml) - Agua Purificada y Mineral', '600 ml', 8.00, 12.00, 30, 8, 1, 'prod_ciel_600.png', 2, 3),
('7501022100994', 'PROD_GARRAFON_EPURA', 'Garrafón Agua E-Pura 20L', 'Garrafón Agua E-Pura 20L (20 L) - Agua Purificada y Mineral', '20 L', 32.00, 45.00, 10, 3, 1, 'prod_garrafon_epura.png', 2, 3),
('7501125104411', 'PROD_ELECTROLIT_COCO', 'Electrolit Suero Coco 625ml', 'Electrolit Suero Coco 625ml (625 ml) - Sueros e Isotónicos', '625 ml', 18.00, 25.00, 18, 5, 1, 'prod_electrolit_coco.png', 2, 4),
('7501125104220', 'PROD_ELECTROLIT_FRESA', 'Electrolit Suero Fresa 625ml', 'Electrolit Suero Fresa 625ml (625 ml) - Sueros e Isotónicos', '625 ml', 18.00, 25.00, 18, 5, 1, 'prod_electrolit_fresa.png', 2, 4),
('7501125104237', 'PROD_ELECTROLIT_UVA', 'Electrolit Suero Uva 625ml', 'Electrolit Suero Uva 625ml (625 ml) - Sueros e Isotónicos', '625 ml', 18.00, 25.00, 15, 5, 1, 'prod_electrolit_uva.png', 2, 4),
('7506105608016', 'PROD_SUEROX_FRESA', 'Suero Oral Suerox Fresa-Kiwi 630ml', 'Suero Oral Suerox Fresa-Kiwi 630ml (630 ml) - Sueros e Isotónicos', '630 ml', 16.50, 23.00, 16, 5, 1, 'prod_suerox_fresa.png', 2, 4),
('7506105608023', 'PROD_SUEROX_MORA', 'Suero Oral Suerox Mora Azul 630ml', 'Suero Oral Suerox Mora Azul 630ml (630 ml) - Sueros e Isotónicos', '630 ml', 16.50, 23.00, 14, 4, 1, 'prod_suerox_mora.png', 2, 4),
('7501031340019', 'PROD_GATORADE_PONCHE', 'Gatorade Ponche de Frutas 600ml', 'Gatorade Ponche de Frutas 600ml (600 ml) - Sueros e Isotónicos', '600 ml', 17.00, 24.00, 20, 5, 1, 'prod_gatorade_ponche.png', 2, 4),
('7501031340026', 'PROD_GATORADE_NARANJA', 'Gatorade Naranja 600ml', 'Gatorade Naranja 600ml (600 ml) - Sueros e Isotónicos', '600 ml', 17.00, 24.00, 18, 5, 1, 'prod_gatorade_naranja.png', 2, 4),
('7501055320014', 'PROD_POWERADE_MORAS', 'Powerade Moras 600ml', 'Powerade Moras 600ml (600 ml) - Sueros e Isotónicos', '600 ml', 16.50, 23.00, 20, 5, 1, 'prod_powerade_moras.png', 2, 4),
('7501055320021', 'PROD_POWERADE_UVA', 'Powerade Uva 600ml', 'Powerade Uva 600ml (600 ml) - Sueros e Isotónicos', '600 ml', 16.50, 23.00, 16, 5, 1, 'prod_powerade_uva.png', 2, 4),
('7501031340101', 'PROD_GATORADE_1L', 'Gatorade Azul Berry 1L', 'Gatorade Azul Berry 1L (1 L) - Sueros e Isotónicos', '1 L', 24.00, 33.00, 12, 4, 1, 'prod_gatorade_1l.png', 2, 4),
('7501013100112', 'PROD_JUMEX_MANGO', 'Néctar Jumex Mango 450ml', 'Néctar Jumex Mango 450ml (450 ml) - Jugos y Néctares', '450 ml', 12.50, 18.00, 20, 5, 1, 'prod_jumex_mango.png', 3, 5),
('7501013100129', 'PROD_JUMEX_DURAZNO', 'Néctar Jumex Durazno 450ml', 'Néctar Jumex Durazno 450ml (450 ml) - Jugos y Néctares', '450 ml', 12.50, 18.00, 18, 5, 1, 'prod_jumex_durazno.png', 3, 5),
('7501013100136', 'PROD_JUMEX_MANZANA', 'Jugo Jumex Manzana 1L', 'Jugo Jumex Manzana 1L (1 L) - Jugos y Néctares', '1 L', 21.00, 29.00, 14, 4, 1, 'prod_jumex_manzana.png', 3, 5),
('7501014500110', 'PROD_BOING_MANGO', 'Bebida Boing Mango 500ml', 'Bebida Boing Mango 500ml (500 ml) - Jugos y Néctares', '500 ml', 12.00, 17.00, 22, 6, 1, 'prod_boing_mango.png', 3, 5),
('7501014500127', 'PROD_BOING_GUAYABA', 'Bebida Boing Guayaba 500ml', 'Bebida Boing Guayaba 500ml (500 ml) - Jugos y Néctares', '500 ml', 12.00, 17.00, 20, 6, 1, 'prod_boing_guayaba.png', 3, 5),
('7501014500134', 'PROD_BOING_FRESA', 'Bebida Boing Fresa 250ml', 'Bebida Boing Fresa 250ml (250 ml) - Jugos y Néctares', '250 ml', 8.00, 12.00, 26, 6, 1, 'prod_boing_fresa.png', 3, 5),
('7501055331010', 'PROD_DELVALLE_NAR', 'Jugo Del Valle Naranja 413ml', 'Jugo Del Valle Naranja 413ml (413 ml) - Jugos y Néctares', '413 ml', 13.00, 18.50, 16, 5, 1, 'prod_delvalle_nar.png', 3, 5),
('7501055331027', 'PROD_DELVALLE_MANGO', 'Néctar Del Valle Mango 1L', 'Néctar Del Valle Mango 1L (1 L) - Jugos y Néctares', '1 L', 22.00, 30.00, 12, 4, 1, 'prod_delvalle_mango.png', 3, 5),
('7501013105551', 'PROD_PAU_PAU_FRUT', 'Jugo Pau Pau Frutas 200ml', 'Jugo Pau Pau Frutas 200ml (200 ml) - Jugos y Néctares', '200 ml', 7.00, 10.50, 24, 6, 1, 'prod_pau_pau_frut.png', 3, 5),
('7501005110112', 'PROD_ADES_SOYA', 'Bebida AdeS Natural 946ml', 'Bebida AdeS Natural 946ml (946 ml) - Jugos y Néctares', '946 ml', 24.00, 33.00, 10, 3, 1, 'prod_ades_soya.png', 3, 5);
GO

INSERT INTO Productos (codigo_barras, codigo_qr, nombre, descripcion, contenido_neto, precio_compra, precio_venta, stock_actual, stock_minimo, estado, imagen, id_categoria, id_subcategoria) VALUES
('7501055342016', 'PROD_FUZETEA_VERDE', 'Fuze Tea Té Verde Limón 600ml', 'Fuze Tea Té Verde Limón 600ml (600 ml) - Tés Fríos y Energizantes', '600 ml', 14.00, 20.00, 18, 5, 1, 'prod_fuzetea_verde.png', 3, 6),
('7501055342023', 'PROD_FUZETEA_NEGRO', 'Fuze Tea Té Negro Durazno 600ml', 'Fuze Tea Té Negro Durazno 600ml (600 ml) - Tés Fríos y Energizantes', '600 ml', 14.00, 20.00, 16, 5, 1, 'prod_fuzetea_negro.png', 3, 6),
('613008730112', 'PROD_ARIZONA_MANGO', 'Té Helado Arizona Mango 680ml', 'Té Helado Arizona Mango 680ml (680 ml) - Tés Fríos y Energizantes', '680 ml', 16.00, 23.00, 15, 4, 1, 'prod_arizona_mango.png', 3, 6),
('613008730129', 'PROD_ARIZONA_SANDIA', 'Té Helado Arizona Sandía 680ml', 'Té Helado Arizona Sandía 680ml (680 ml) - Tés Fríos y Energizantes', '680 ml', 16.00, 23.00, 14, 4, 1, 'prod_arizona_sandia.png', 3, 6),
('70847811169', 'PROD_MONSTER_ORIG', 'Bebida Energética Monster Verde 473ml', 'Bebida Energética Monster Verde 473ml (473 ml) - Tés Fríos y Energizantes', '473 ml', 28.00, 39.00, 16, 4, 1, 'prod_monster_orig.png', 3, 6),
('70847811206', 'PROD_MONSTER_ULTRA', 'Monster Energy Ultra Blanco 473ml', 'Monster Energy Ultra Blanco 473ml (473 ml) - Tés Fríos y Energizantes', '473 ml', 28.00, 39.00, 14, 4, 1, 'prod_monster_ultra.png', 3, 6),
('9002490100070', 'PROD_REDBULL_250', 'Red Bull Energy Drink 250ml', 'Red Bull Energy Drink 250ml (250 ml) - Tés Fríos y Energizantes', '250 ml', 31.00, 44.00, 12, 4, 1, 'prod_redbull_250.png', 3, 6),
('7702001051011', 'PROD_VIVE100_ORIG', 'Energizante Vive 100 Original 300ml', 'Energizante Vive 100 Original 300ml (300 ml) - Tés Fríos y Energizantes', '300 ml', 12.00, 17.00, 20, 6, 1, 'prod_vive100_orig.png', 3, 6),
('7503025511015', 'PROD_VOLT_BLUE', 'Bebida Energética Volt Blue 473ml', 'Bebida Energética Volt Blue 473ml (473 ml) - Tés Fríos y Energizantes', '473 ml', 16.00, 22.00, 18, 5, 1, 'prod_volt_blue.png', 3, 6),
('7501055388011', 'PROD_PREDATOR_473', 'Energizante Predator Gold 473ml', 'Energizante Predator Gold 473ml (473 ml) - Tés Fríos y Energizantes', '473 ml', 17.00, 24.00, 14, 4, 1, 'prod_predator_473.png', 3, 6),
('7501011101456', 'PROD_SABRITAS_SAL', 'Papas Sabritas Original Sal 45g', 'Papas Sabritas Original Sal 45g (45 g) - Papas Fritas y Onduladas', '45 g', 15.50, 21.00, 20, 5, 1, 'sabritas_sal.jpg', 4, 7),
('7501011115591', 'PROD_SABRITAS_LIMON', 'Papas Sabritas Limón 45g', 'Papas Sabritas Limón 45g (45 g) - Papas Fritas y Onduladas', '45 g', 15.50, 21.00, 18, 5, 1, 'sabritas_limon.jpg', 4, 7),
('7501011115614', 'PROD_SABRITAS_ADOBO', 'Papas Sabritas Adobadas 45g', 'Papas Sabritas Adobadas 45g (45 g) - Papas Fritas y Onduladas', '45 g', 15.50, 21.00, 16, 5, 1, 'prod_sabritas_adobo.png', 4, 7),
('7500478028504', 'PROD_SABRITAS_HAB', 'Papas Sabritas Receta Crujiente Sal 45g', 'Papas Sabritas Receta Crujiente Sal 45g (45 g) - Papas Fritas y Onduladas', '45 g', 16.00, 22.00, 14, 4, 1, 'prod_sabritas_hab.png', 4, 7),
('7501011104099', 'PROD_RUFFLES_QUESO', 'Ruffles Queso 50g', 'Ruffles Queso 50g (50 g) - Papas Fritas y Onduladas', '50 g', 15.00, 21.00, 19, 5, 1, 'ruffles_queso.jpg', 4, 7),
('7501011130997', 'PROD_RUFFLES_SAL', 'Ruffles Original Sal 50g', 'Ruffles Original Sal 50g (50 g) - Papas Fritas y Onduladas', '50 g', 15.00, 21.00, 15, 5, 1, 'prod_ruffles_sal.png', 4, 7),
('7501000266010', 'PROD_CHIPS_JALAPENO', 'Papas Chips Barcel Jalapeño 46g', 'Papas Chips Barcel Jalapeño 46g (46 g) - Papas Fritas y Onduladas', '46 g', 14.50, 20.00, 18, 5, 1, 'prod_chips_jalapeno.png', 4, 7),
('7501000266027', 'PROD_CHIPS_FUEGO', 'Papas Chips Barcel Fuego 46g', 'Papas Chips Barcel Fuego 46g (46 g) - Papas Fritas y Onduladas', '46 g', 14.50, 20.00, 17, 5, 1, 'prod_chips_fuego.png', 4, 7),
('7501000266034', 'PROD_CHIPS_SAL', 'Papas Chips Barcel Sal de Mar 46g', 'Papas Chips Barcel Sal de Mar 46g (46 g) - Papas Fritas y Onduladas', '46 g', 14.50, 20.00, 16, 5, 1, 'prod_chips_sal.png', 4, 7),
('38000138416', 'PROD_PRINGLES_ORIG', 'Pringles Original Lata 124g', 'Pringles Original Lata 124g (124 g) - Papas Fritas y Onduladas', '124 g', 36.00, 49.00, 10, 3, 1, 'prod_pringles_orig.png', 4, 7),
('7501011123588', 'PROD_DORITOS_NACHO', 'Doritos Nacho 58g', 'Doritos Nacho 58g (58 g) - Totopos y Frituras de Maíz', '58 g', 13.00, 18.00, 22, 5, 1, 'doritos_nacho.jpg', 4, 8),
('7501011134261', 'PROD_DORITOS_DINAMITA', 'Doritos Dinamita Chile Limón 65g', 'Doritos Dinamita Chile Limón 65g (65 g) - Totopos y Frituras de Maíz', '65 g', 14.00, 19.00, 17, 5, 1, 'doritos_dinamita.jpg', 4, 8),
('7501011131064', 'PROD_DORITOS_INCOG', 'Doritos Nacho Mediano 146g', 'Doritos Nacho Mediano 146g (146 g) - Totopos y Frituras de Maíz', '146 g', 24.00, 32.00, 16, 5, 1, 'prod_doritos_incog.png', 4, 8),
('7501011130975', 'PROD_CHEETOS_TORCIDITOS', 'Cheetos Torciditos 55g', 'Cheetos Torciditos 55g (55 g) - Totopos y Frituras de Maíz', '55 g', 11.00, 15.00, 24, 6, 1, 'cheetos_torciditos.jpg', 4, 8),
('7501011132642', 'PROD_CHEETOS_FLAMIN', 'Cheetos Flamin Hot 52g', 'Cheetos Flamin Hot 52g (52 g) - Totopos y Frituras de Maíz', '52 g', 11.50, 16.00, 20, 5, 1, 'cheetos_flamin.jpg', 4, 8),
('7501011130920', 'PROD_CHEETOS_POFFS', 'Cheetos Bolitas Queso 100g', 'Cheetos Bolitas Queso 100g (100 g) - Totopos y Frituras de Maíz', '100 g', 14.50, 20.00, 16, 5, 1, 'prod_cheetos_poffs.png', 4, 8),
('7500478006090', 'PROD_FRITOS_LIMON', 'Fritos Sal y Limón 57g', 'Fritos Sal y Limón 57g (57 g) - Totopos y Frituras de Maíz', '57 g', 11.50, 16.00, 16, 5, 1, 'fritos_limon.jpg', 4, 8),
('7501011124026', 'PROD_FRITOS_CHORIZO', 'Fritos Chorizo y Chipotle 57g', 'Fritos Chorizo y Chipotle 57g (57 g) - Totopos y Frituras de Maíz', '57 g', 11.50, 16.00, 14, 5, 1, 'prod_fritos_chorizo.png', 4, 8),
('7501011127027', 'PROD_TOSTITOS_VERDE', 'Tostitos Salsa Verde 65g', 'Tostitos Salsa Verde 65g (65 g) - Totopos y Frituras de Maíz', '65 g', 14.50, 20.00, 15, 5, 1, 'tostitos_verde.jpg', 4, 8),
('7500810046272', 'PROD_TAKIS_FUEGO', 'Takis Fuego Barcel 62g', 'Takis Fuego Barcel 62g (62 g) - Totopos y Frituras de Maíz', '62 g', 13.00, 18.00, 24, 6, 1, 'prod_takis_fuego.png', 4, 8),
('7501000140228', 'PROD_CACAHUATES_KARATE', 'Cacahuates Japoneses Karate 150g', 'Cacahuates Japoneses Karate 150g (150 g) - Cacahuates y Semillas', '150 g', 12.50, 17.50, 18, 5, 1, 'cacahuates_karate.jpg', 5, 9),
('7501000240119', 'PROD_HOTNUTS_ORIG', 'Hot Nuts Enchilados Barcel 90g', 'Hot Nuts Enchilados Barcel 90g (90 g) - Cacahuates y Semillas', '90 g', 13.00, 18.00, 20, 5, 1, 'prod_hotnuts_orig.png', 5, 9),
('7501011155015', 'PROD_KACANG_FLAMIN', 'Cacahuates Kacang Flamin Hot 70g', 'Cacahuates Kacang Flamin Hot 70g (70 g) - Cacahuates y Semillas', '70 g', 13.50, 19.00, 16, 5, 1, 'prod_kacang_flamin.png', 5, 9),
('7501011155022', 'PROD_KACANG_SAL', 'Cacahuates Kacang Salados 70g', 'Cacahuates Kacang Salados 70g (70 g) - Cacahuates y Semillas', '70 g', 13.00, 18.00, 15, 5, 1, 'prod_kacang_sal.png', 5, 9),
('7501011160019', 'PROD_MAFER_SURTIDO', 'Cacahuates Mafer Surtido 65g', 'Cacahuates Mafer Surtido 65g (65 g) - Cacahuates y Semillas', '65 g', 14.00, 19.50, 14, 4, 1, 'prod_mafer_surtido.png', 5, 9),
('7501011160026', 'PROD_MAFER_JAP', 'Cacahuates Mafer Japonés 65g', 'Cacahuates Mafer Japonés 65g (65 g) - Cacahuates y Semillas', '65 g', 13.50, 19.00, 14, 4, 1, 'prod_mafer_jap.png', 5, 9),
('014113910018', 'PROD_PISTACHES_WON', 'Pistaches Tostados Salados 42g', 'Pistaches Tostados Salados 42g (42 g) - Cacahuates y Semillas', '42 g', 22.00, 30.00, 10, 3, 1, 'prod_pistaches_won.png', 5, 9),
('7501000240225', 'PROD_PEPITAS_VERDE', 'Semillas de Calabaza Saladas 60g', 'Semillas de Calabaza Saladas 60g (60 g) - Cacahuates y Semillas', '60 g', 12.00, 17.00, 15, 4, 1, 'prod_pepitas_verde.png', 5, 9),
('7501020700117', 'PROD_GIRASOL_SOL', 'Semillas de Girasol Tostadas 70g', 'Semillas de Girasol Tostadas 70g (70 g) - Cacahuates y Semillas', '70 g', 10.00, 14.50, 16, 4, 1, 'prod_girasol_sol.png', 5, 9),
('7501011165014', 'PROD_NUECES_MIX', 'Mix de Nueces y Arándanos 50g', 'Mix de Nueces y Arándanos 50g (50 g) - Cacahuates y Semillas', '50 g', 18.00, 25.00, 12, 4, 1, 'prod_nueces_mix.png', 5, 9),
('7501006511011', 'PROD_ACTII_MANTEQ', 'Palomitas Act II Mantequilla 87g', 'Palomitas Act II Mantequilla 87g (87 g) - Palomitas y Chicharrones', '87 g', 13.00, 18.50, 22, 6, 1, 'prod_actii_manteq.png', 5, 10),
('7501006511028', 'PROD_ACTII_EXTRA', 'Palomitas Act II Extra Mantequilla 87g', 'Palomitas Act II Extra Mantequilla 87g (87 g) - Palomitas y Chicharrones', '87 g', 13.50, 19.00, 20, 6, 1, 'prod_actii_extra.png', 5, 10),
('7501006511035', 'PROD_ACTII_CHILE', 'Palomitas Act II Chile y Limón 87g', 'Palomitas Act II Chile y Limón 87g (87 g) - Palomitas y Chicharrones', '87 g', 13.50, 19.00, 16, 5, 1, 'prod_actii_chile.png', 5, 10),
('7501006511042', 'PROD_ACTII_BOLSA', 'Palomitas Act II Caramelo Listas 100g', 'Palomitas Act II Caramelo Listas 100g (100 g) - Palomitas y Chicharrones', '100 g', 16.00, 22.00, 14, 4, 1, 'prod_actii_bolsa.png', 5, 10),
('7501011120011', 'PROD_CHURRUMAIS', 'Churrumais Limoncito Sabritas 46g', 'Churrumais Limoncito Sabritas 46g (46 g) - Palomitas y Chicharrones', '46 g', 9.00, 13.00, 24, 6, 1, 'prod_churrumais.png', 5, 10),
('7501011122015', 'PROD_RANCHERITOS', 'Rancheritos Sabritas 56g', 'Rancheritos Sabritas 56g (56 g) - Palomitas y Chicharrones', '56 g', 12.00, 16.50, 18, 5, 1, 'prod_rancheritos.png', 5, 10),
('7501011123012', 'PROD_SABRITONES', 'Sabritones Chile y Limón 150g', 'Sabritones Chile y Limón 150g (150 g) - Palomitas y Chicharrones', '150 g', 26.00, 36.00, 10, 3, 1, 'prod_sabritones.png', 5, 10),
('7501000255014', 'PROD_CHICHARRON_BAR', 'Chicharrón de Cerdo Barcel 70g', 'Chicharrón de Cerdo Barcel 70g (70 g) - Palomitas y Chicharrones', '70 g', 22.00, 30.00, 12, 4, 1, 'prod_chicharron_bar.png', 5, 10),
('7501000277115', 'PROD_RUNNER_FUEGO', 'Runners Barcel Fuego 58g', 'Runners Barcel Fuego 58g (58 g) - Palomitas y Chicharrones', '58 g', 11.50, 16.00, 16, 5, 1, 'prod_runner_fuego.png', 5, 10),
('7501011125016', 'PROD_CRUJITOS_QUESO', 'Crujitos Queso y Chile 45g', 'Crujitos Queso y Chile 45g (45 g) - Palomitas y Chicharrones', '45 g', 10.00, 14.00, 20, 5, 1, 'prod_crujitos_queso.png', 5, 10);
GO

INSERT INTO Productos (codigo_barras, codigo_qr, nombre, descripcion, contenido_neto, precio_compra, precio_venta, stock_actual, stock_minimo, estado, imagen, id_categoria, id_subcategoria) VALUES
('7500478014569', 'PROD_CHOKIS', 'Galletas Chokis Chocolate 76g', 'Galletas Chokis Chocolate 76g (76 g) - Galletas con Chocolate y Rellenas', '76 g', 14.50, 20.00, 16, 5, 1, 'chokis.jpg', 6, 11),
('7500478014019', 'PROD_EMPERADOR_CHOC', 'Galletas Emperador Chocolate 101g', 'Galletas Emperador Chocolate 101g (101 g) - Galletas con Chocolate y Rellenas', '101 g', 15.00, 21.00, 18, 5, 1, 'emperador_choc.jpg', 6, 11),
('7500478015121', 'PROD_EMPERADOR_COMB', 'Galletas Emperador Combinado 101g', 'Galletas Emperador Combinado 101g (101 g) - Galletas con Chocolate y Rellenas', '101 g', 15.00, 21.00, 16, 5, 1, 'prod_emperador_comb.png', 6, 11),
('7500478002894', 'PROD_EMPERADOR_LIM', 'Galletas Emperador Bolita/Limón 171g', 'Galletas Emperador Bolita/Limón 171g (171 g) - Galletas con Chocolate y Rellenas', '171 g', 20.00, 27.00, 14, 4, 1, 'prod_emperador_lim.png', 6, 11),
('7622210827845', 'PROD_OREO', 'Galletas Oreo Clásica 114g', 'Galletas Oreo Clásica 114g (114 g) - Galletas con Chocolate y Rellenas', '114 g', 15.50, 21.50, 17, 5, 1, 'oreo.jpg', 6, 11),
('7501000128167', 'PROD_PRINCIPE', 'Galletas Príncipe Chocolate 106g', 'Galletas Príncipe Chocolate 106g (106 g) - Galletas con Chocolate y Rellenas', '106 g', 16.00, 22.00, 15, 5, 1, 'principe_marinela.jpg', 6, 11),
('7501000153204', 'PROD_ARCOIRIS', 'Galletas Arcoíris Bombón 75g', 'Galletas Arcoíris Bombón 75g (75 g) - Galletas con Chocolate y Rellenas', '75 g', 14.00, 19.50, 16, 5, 1, 'prod_arcoiris.png', 6, 11),
('7501030467055', 'PROD_TRIKITRAKES', 'Galletas Triki Trakes 85g', 'Galletas Triki Trakes 85g (85 g) - Galletas con Chocolate y Rellenas', '85 g', 14.50, 20.00, 15, 4, 1, 'prod_trikitrakes.png', 6, 11),
('7501030467086', 'PROD_SPONCH', 'Galletas Sponch Marinela 90g', 'Galletas Sponch Marinela 90g (90 g) - Galletas con Chocolate y Rellenas', '90 g', 14.50, 20.00, 16, 4, 1, 'prod_sponch.png', 6, 11),
('7501000153082', 'PROD_CHOKIS_CHOCOB', 'Galletas Chokis Chocobase 84g', 'Galletas Chokis Chocobase 84g (84 g) - Galletas con Chocolate y Rellenas', '84 g', 15.50, 21.50, 14, 4, 1, 'prod_chokis_chocob.png', 6, 11),
('7500478010592', 'PROD_MARIAS_GAMESA', 'Galletas Marías Gamesa 170g', 'Galletas Marías Gamesa 170g (170 g) - Galletas Tradicionales y Saladas', '170 g', 14.00, 19.00, 20, 6, 1, 'marias_gamesa.jpg', 6, 12),
('7501030497981', 'PROD_CANELITAS', 'Galletas Canelitas Marinela 120g', 'Galletas Canelitas Marinela 120g (120 g) - Galletas Tradicionales y Saladas', '120 g', 15.00, 21.00, 18, 5, 1, 'prod_canelitas.png', 6, 12),
('7501030467123', 'PROD_POLVORONES', 'Polvorones Marinela 104g', 'Polvorones Marinela 104g (104 g) - Galletas Tradicionales y Saladas', '104 g', 14.50, 20.00, 16, 5, 1, 'prod_polvorones.png', 6, 12),
('7501000133055', 'PROD_BARRITAS_FRESA', 'Barritas Fresa Marinela 67g', 'Barritas Fresa Marinela 67g (67 g) - Galletas Tradicionales y Saladas', '67 g', 12.00, 17.00, 20, 5, 1, 'prod_barritas_fresa.png', 6, 12),
('7501030427209', 'PROD_BARRITAS_PINA', 'Barritas Piña Marinela 67g', 'Barritas Piña Marinela 67g (67 g) - Galletas Tradicionales y Saladas', '67 g', 12.00, 17.00, 16, 5, 1, 'prod_barritas_pina.png', 6, 12),
('7501000111600', 'PROD_SALADITAS_GAM', 'Galletas Saladitas Gamesa 137g', 'Galletas Saladitas Gamesa 137g (137 g) - Galletas Tradicionales y Saladas', '137 g', 14.00, 19.50, 20, 6, 1, 'prod_saladitas_gam.png', 6, 12),
('7501000111655', 'PROD_CRACKETS', 'Galletas Crackets Gamesa 130g', 'Galletas Crackets Gamesa 130g (130 g) - Galletas Tradicionales y Saladas', '130 g', 14.00, 19.50, 16, 5, 1, 'prod_crackets.png', 6, 12),
('7501000111709', 'PROD_HABANERAS_INT', 'Galletas Habaneras Integrales 117g', 'Galletas Habaneras Integrales 117g (117 g) - Galletas Tradicionales y Saladas', '117 g', 15.00, 21.00, 12, 4, 1, 'prod_habaneras_int.png', 6, 12),
('7501000111808', 'PROD_ANIMALITOS_GAM', 'Galletas Animalitos Gamesa 200g', 'Galletas Animalitos Gamesa 200g (200 g) - Galletas Tradicionales y Saladas', '200 g', 12.00, 17.00, 18, 5, 1, 'prod_animalitos_gam.png', 6, 12),
('7501000111907', 'PROD_FLORENTINAS', 'Galletas Florentinas Cajeta 84g', 'Galletas Florentinas Cajeta 84g (84 g) - Galletas Tradicionales y Saladas', '84 g', 15.00, 21.00, 14, 4, 1, 'prod_florentinas.png', 6, 12),
('7501000153107', 'PROD_GANSITO', 'Pastelito Gansito Marinela 50g', 'Pastelito Gansito Marinela 50g (50 g) - Panecillos y Pastelitos', '50 g', 12.00, 17.00, 25, 6, 1, 'gansito.jpg', 7, 13),
('7501000153800', 'PROD_PINGUINOS', 'Pastelitos Pingüinos Marinela 80g', 'Pastelitos Pingüinos Marinela 80g (80 g) - Panecillos y Pastelitos', '80 g', 16.00, 23.00, 20, 5, 1, 'pinguinos.jpg', 7, 13),
('7503030199254', 'PROD_CHOCORROLES', 'Chocorroles Marinela 80g', 'Chocorroles Marinela 80g (80 g) - Panecillos y Pastelitos', '80 g', 16.00, 23.00, 18, 5, 1, 'prod_chocorroles.png', 7, 13),
('7501030470021', 'PROD_SUBMARINOS_CHOC', 'Submarinos Chocolate Marinela 105g', 'Submarinos Chocolate Marinela 105g (105 g) - Panecillos y Pastelitos', '105 g', 17.00, 24.00, 14, 4, 1, 'prod_submarinos_choc.png', 7, 13),
('7501030470038', 'PROD_SUBMARINOS_FRESA', 'Submarinos Fresa Marinela 105g', 'Submarinos Fresa Marinela 105g (105 g) - Panecillos y Pastelitos', '105 g', 17.00, 24.00, 14, 4, 1, 'prod_submarinos_fresa.png', 7, 13),
('7501030470045', 'PROD_NAPOLITANO', 'Panqué Napolitano Marinela 70g', 'Panqué Napolitano Marinela 70g (70 g) - Panecillos y Pastelitos', '70 g', 14.00, 20.00, 16, 4, 1, 'prod_napolitano.png', 7, 13),
('7501000112010', 'PROD_NITO_BIMBO', 'Panecillo Nito Bimbo 62g', 'Panecillo Nito Bimbo 62g (62 g) - Panecillos y Pastelitos', '62 g', 13.00, 18.00, 20, 5, 1, 'prod_nito_bimbo.png', 7, 13),
('7501000112027', 'PROD_ROLES_GLASEADOS', 'Roles de Canela Glaseados 135g', 'Roles de Canela Glaseados 135g (135 g) - Panecillos y Pastelitos', '135 g', 18.00, 25.00, 14, 4, 1, 'prod_roles_glaseados.png', 7, 13),
('7501000112034', 'PROD_CONCHAS_BIMBO', 'Conchas Vainilla Bimbo 2 pzas', 'Conchas Vainilla Bimbo 2 pzas (120 g) - Panecillos y Pastelitos', '120 g', 17.00, 24.00, 16, 5, 1, 'prod_conchas_bimbo.png', 7, 13),
('7501000112041', 'PROD_BIGOTES_CHOC', 'Bigotes Chocolate Tía Rosa 60g', 'Bigotes Chocolate Tía Rosa 60g (60 g) - Panecillos y Pastelitos', '60 g', 13.50, 19.00, 18, 5, 1, 'prod_bigotes_choc.png', 7, 13),
('7501000112425', 'PROD_DONAS_BIMBO', 'Donas Azucaradas Bimbo 105g', 'Donas Azucaradas Bimbo 105g (105 g) - Pan de Caja, Bollería y Tostado', '105 g', 17.50, 24.00, 15, 5, 1, 'donas_bimbo.jpg', 7, 14),
('7501000112401', 'PROD_MANTECADAS_VAIN', 'Mantecadas Vainilla Bimbo 125g', 'Mantecadas Vainilla Bimbo 125g (125 g) - Pan de Caja, Bollería y Tostado', '125 g', 19.00, 26.00, 16, 5, 1, 'prod_mantecadas_vain.png', 7, 14),
('7501000112201', 'PROD_PAN_BLANCO_BIMBO', 'Pan Blanco Grande Bimbo 680g', 'Pan Blanco Grande Bimbo 680g (680 g) - Pan de Caja, Bollería y Tostado', '680 g', 36.00, 48.00, 14, 4, 1, 'prod_pan_blanco_bimbo.png', 7, 14),
('7501000112218', 'PROD_PAN_INTEGRAL_BIM', 'Pan Integral Grande Bimbo 680g', 'Pan Integral Grande Bimbo 680g (680 g) - Pan de Caja, Bollería y Tostado', '680 g', 39.00, 52.00, 12, 4, 1, 'prod_pan_integral_bim.png', 7, 14),
('7501000112225', 'PROD_MEDIAS_NOCHES', 'Medias Noches Bimbo 8 pzas', 'Medias Noches Bimbo 8 pzas (340 g) - Pan de Caja, Bollería y Tostado', '340 g', 29.00, 40.00, 12, 4, 1, 'prod_medias_noches.png', 7, 14),
('7501000112232', 'PROD_BIMBOLLOS', 'Bimbollos Clásicos 8 pzas', 'Bimbollos Clásicos 8 pzas (450 g) - Pan de Caja, Bollería y Tostado', '450 g', 34.00, 46.00, 12, 4, 1, 'prod_bimbollos.png', 7, 14),
('7501000112249', 'PROD_PAN_TOSTADO', 'Pan Tostado Clásico Bimbo 210g', 'Pan Tostado Clásico Bimbo 210g (210 g) - Pan de Caja, Bollería y Tostado', '210 g', 25.00, 34.00, 15, 4, 1, 'prod_pan_tostado.png', 7, 14),
('7501000112300', 'PROD_DORADITAS_TR', 'Doraditas Tía Rosa 110g', 'Doraditas Tía Rosa 110g (110 g) - Pan de Caja, Bollería y Tostado', '110 g', 16.00, 22.00, 16, 5, 1, 'prod_doraditas_tr.png', 7, 14),
('7501000112409', 'PROD_TORTILLINAS_12', 'Tortillinas Tía Rosa 12 pzas', 'Tortillinas Tía Rosa 12 pzas (306 g) - Pan de Caja, Bollería y Tostado', '306 g', 20.00, 28.00, 18, 5, 1, 'prod_tortillinas_12.png', 7, 14),
('7501000112508', 'PROD_REBANADAS_BIMBO', 'Rebanadas Bimbo Mantequilla 55g', 'Rebanadas Bimbo Mantequilla 55g (55 g) - Pan de Caja, Bollería y Tostado', '55 g', 11.00, 15.50, 20, 5, 1, 'prod_rebanadas_bimbo.png', 7, 14),
('7501020515343', 'PROD_LECHE_LALA_ENT', 'Leche Lala Entera 1L', 'Leche Lala Entera 1L (1 L) - Leches Líquidas y Sabores', '1 L', 21.00, 27.50, 18, 6, 1, 'leche_lala_entera.jpg', 8, 15),
('7501020512352', 'PROD_LECHE_LALA_DES', 'Leche Lala Deslactosada 1L', 'Leche Lala Deslactosada 1L (1 L) - Leches Líquidas y Sabores', '1 L', 22.00, 29.00, 15, 5, 1, 'leche_lala_deslac.jpg', 8, 15),
('7501020512369', 'PROD_LECHE_LALA_LIG', 'Leche Lala Light 1L', 'Leche Lala Light 1L (1 L) - Leches Líquidas y Sabores', '1 L', 21.50, 28.00, 14, 5, 1, 'prod_leche_lala_lig.png', 8, 15),
('7501020521019', 'PROD_LECHE_NUTRI', 'Nutri Clásica Pasteurizada 1L', 'Nutri Clásica Pasteurizada 1L (1 L) - Leches Líquidas y Sabores', '1 L', 17.00, 22.50, 20, 5, 1, 'leche_nutri.jpg', 8, 15),
('7501055900015', 'PROD_ALPURA_CLASICA', 'Leche Alpura Clásica 1L', 'Leche Alpura Clásica 1L (1 L) - Leches Líquidas y Sabores', '1 L', 21.00, 27.50, 16, 5, 1, 'prod_alpura_clasica.png', 8, 15),
('7501055900022', 'PROD_ALPURA_DESLAC', 'Leche Alpura Deslactosada 1L', 'Leche Alpura Deslactosada 1L (1 L) - Leches Líquidas y Sabores', '1 L', 22.50, 29.50, 14, 5, 1, 'prod_alpura_deslac.png', 8, 15),
('7501055350018', 'PROD_SANTACLARA_ENT', 'Leche Santa Clara Entera 1L', 'Leche Santa Clara Entera 1L (1 L) - Leches Líquidas y Sabores', '1 L', 24.00, 32.00, 12, 4, 1, 'prod_santaclara_ent.png', 8, 15),
('7501024501116', 'PROD_HERSHEY_CHOC_200', 'Leche Hershey''s Chocolate 200ml', 'Leche Hershey''s Chocolate 200ml (200 ml) - Leches Líquidas y Sabores', '200 ml', 11.00, 15.50, 24, 6, 1, 'prod_hershey_choc_200.png', 8, 15),
('7501020515551', 'PROD_YOMI_LALA_CHOC', 'Yomi Lala Chocolate 190ml', 'Yomi Lala Chocolate 190ml (190 ml) - Leches Líquidas y Sabores', '190 ml', 10.00, 14.00, 22, 6, 1, 'prod_yomi_lala_choc.png', 8, 15),
('7501058610010', 'PROD_CLAVEL_EVAP', 'Leche Evaporada Carnation Clavel 360g', 'Leche Evaporada Carnation Clavel 360g (360 g) - Leches Líquidas y Sabores', '360 g', 19.00, 26.00, 18, 5, 1, 'prod_clavel_evap.png', 8, 15);
GO

INSERT INTO Productos (codigo_barras, codigo_qr, nombre, descripcion, contenido_neto, precio_compra, precio_venta, stock_actual, stock_minimo, estado, imagen, id_categoria, id_subcategoria) VALUES
('7501032398517', 'PROD_DANONE_FRESA', 'Yoghurt Danone Bebible Fresa 220g', 'Yoghurt Danone Bebible Fresa 220g (220 g) - Yoghurts, Cremas y Quesos', '220 g', 10.50, 14.50, 16, 5, 1, 'danone_fresa.jpg', 8, 16),
('7501032398524', 'PROD_DANONE_MANZANA', 'Yoghurt Danone Bebible Manzana 220g', 'Yoghurt Danone Bebible Manzana 220g (220 g) - Yoghurts, Cremas y Quesos', '220 g', 10.50, 14.50, 14, 4, 1, 'prod_danone_manzana.png', 8, 16),
('7501040080015', 'PROD_YOPLAIT_FRESA', 'Yoghurt Yoplait Bebible Fresa 242g', 'Yoghurt Yoplait Bebible Fresa 242g (242 g) - Yoghurts, Cremas y Quesos', '242 g', 11.50, 16.00, 15, 5, 1, 'prod_yoplait_fresa.png', 8, 16),
('7501032399019', 'PROD_ACTIVIA_CIRUELA', 'Yoghurt Activia Ciruela Pasa 225g', 'Yoghurt Activia Ciruela Pasa 225g (225 g) - Yoghurts, Cremas y Quesos', '225 g', 13.00, 18.00, 12, 4, 1, 'prod_activia_ciruela.png', 8, 16),
('7501020531513', 'PROD_QUESO_PANELA', 'Queso Panela Nochebuena 400g', 'Queso Panela Nochebuena 400g (400 g) - Yoghurts, Cremas y Quesos', '400 g', 54.00, 68.00, 10, 3, 1, 'queso_panela.jpg', 8, 16),
('7501020531520', 'PROD_QUESO_OAXACA', 'Queso Oaxaca Lala 200g', 'Queso Oaxaca Lala 200g (200 g) - Yoghurts, Cremas y Quesos', '200 g', 34.00, 46.00, 12, 4, 1, 'prod_queso_oaxaca.png', 8, 16),
('7501020540018', 'PROD_CREMA_LALA_200', 'Crema Lala Acidificada 200ml', 'Crema Lala Acidificada 200ml (200 ml) - Yoghurts, Cremas y Quesos', '200 ml', 15.00, 21.00, 18, 5, 1, 'prod_crema_lala_200.png', 8, 16),
('7501055940011', 'PROD_CREMA_ALPURA_450', 'Crema Alpura Clásica 426ml', 'Crema Alpura Clásica 426ml (426 ml) - Yoghurts, Cremas y Quesos', '426 ml', 28.00, 38.00, 12, 4, 1, 'prod_crema_alpura_450.png', 8, 16),
('7622210100115', 'PROD_PHILADELPHIA_180', 'Queso Crema Philadelphia 180g', 'Queso Crema Philadelphia 180g (180 g) - Yoghurts, Cremas y Quesos', '180 g', 32.00, 44.00, 10, 3, 1, 'prod_philadelphia_180.png', 8, 16),
('7501020550017', 'PROD_MANTEQUILLA_GLORIA', 'Mantequilla Sin Sal Gloria 90g', 'Mantequilla Sin Sal Gloria 90g (90 g) - Yoghurts, Cremas y Quesos', '90 g', 21.00, 29.00, 14, 4, 1, 'prod_mantequilla_gloria.png', 8, 16),
('7501040001010', 'PROD_JAMON_FUD_290', 'Jamón de Pavo Virginia FUD 290g', 'Jamón de Pavo Virginia FUD 290g (290 g) - Jamones y Salchichas', '290 g', 34.00, 46.00, 14, 4, 1, 'prod_jamon_fud_290.png', 9, 17),
('7501040001027', 'PROD_JAMON_FUD_450', 'Jamón de Pierna FUD 450g', 'Jamón de Pierna FUD 450g (450 g) - Jamones y Salchichas', '450 g', 52.00, 69.00, 10, 3, 1, 'prod_jamon_fud_450.png', 9, 17),
('7501040002017', 'PROD_JAMON_SANRAFAEL', 'Jamón Real de Pavo San Rafael 250g', 'Jamón Real de Pavo San Rafael 250g (250 g) - Jamones y Salchichas', '250 g', 38.00, 51.00, 10, 3, 1, 'prod_jamon_sanrafael.png', 9, 17),
('7501040003014', 'PROD_JAMON_KIR_250', 'Jamón Clásico Kir 250g', 'Jamón Clásico Kir 250g (250 g) - Jamones y Salchichas', '250 g', 24.00, 33.00, 14, 4, 1, 'prod_jamon_kir_250.png', 9, 17),
('7501040004011', 'PROD_SALCHICHA_FUD', 'Salchicha de Pavo FUD 500g', 'Salchicha de Pavo FUD 500g (500 g) - Jamones y Salchichas', '500 g', 33.00, 45.00, 16, 5, 1, 'prod_salchicha_fud.png', 9, 17),
('7501040004028', 'PROD_SALCHICHA_VIENA', 'Salchicha Viena San Rafael 500g', 'Salchicha Viena San Rafael 500g (500 g) - Jamones y Salchichas', '500 g', 38.00, 52.00, 12, 4, 1, 'prod_salchicha_viena.png', 9, 17),
('7501057701017', 'PROD_SALCHICHA_ZWAN', 'Salchicha de Pavo Zwan 500g', 'Salchicha de Pavo Zwan 500g (500 g) - Jamones y Salchichas', '500 g', 35.00, 48.00, 12, 4, 1, 'prod_salchicha_zwan.png', 9, 17),
('7501040001058', 'PROD_PECHUGA_FUD', 'Pechuga de Pavo FUD Cuida-t 250g', 'Pechuga de Pavo FUD Cuida-t 250g (250 g) - Jamones y Salchichas', '250 g', 42.00, 56.00, 10, 3, 1, 'prod_pechuga_fud.png', 9, 17),
('7501040005018', 'PROD_MORTADELA_FUD', 'Mortadela Clásica FUD 250g', 'Mortadela Clásica FUD 250g (250 g) - Jamones y Salchichas', '250 g', 20.00, 28.00, 12, 4, 1, 'prod_mortadela_fud.png', 9, 17),
('7501040006015', 'PROD_SALCHICHA_ASAR', 'Salchicha para Asar Bafar 800g', 'Salchicha para Asar Bafar 800g (800 g) - Jamones y Salchichas', '800 g', 46.00, 62.00, 10, 3, 1, 'prod_salchicha_asar.png', 9, 17),
('7501040007012', 'PROD_CHORIZO_FUD', 'Chorizo de Cerdo FUD 200g', 'Chorizo de Cerdo FUD 200g (200 g) - Chorizo, Tocino y Quesos Maduros', '200 g', 24.00, 33.00, 14, 4, 1, 'prod_chorizo_fud.png', 9, 18),
('7501039100014', 'PROD_CHORIZO_CHATA', 'Chorizo de Puerco Chata 250g', 'Chorizo de Puerco Chata 250g (250 g) - Chorizo, Tocino y Quesos Maduros', '250 g', 28.00, 38.00, 12, 4, 1, 'prod_chorizo_chata.png', 9, 18),
('7501040008019', 'PROD_TOCINO_FUD', 'Tocino Ahumado FUD 250g', 'Tocino Ahumado FUD 250g (250 g) - Chorizo, Tocino y Quesos Maduros', '250 g', 45.00, 60.00, 10, 3, 1, 'prod_tocino_fud.png', 9, 18),
('7501020532015', 'PROD_QUESO_AMER_LALA', 'Queso Tipo Americano Lala 144g', 'Queso Tipo Americano Lala 144g (144 g) - Chorizo, Tocino y Quesos Maduros', '144 g', 22.00, 30.00, 16, 5, 1, 'prod_queso_amer_lala.png', 9, 18),
('7501006701016', 'PROD_QUESO_AMER_KRAFT', 'Queso Singles Kraft 144g', 'Queso Singles Kraft 144g (144 g) - Chorizo, Tocino y Quesos Maduros', '144 g', 26.00, 35.00, 14, 4, 1, 'prod_queso_amer_kraft.png', 9, 18),
('7501020532053', 'PROD_QUESO_MANCHEGO', 'Queso Manchego Rebanado Lala 200g', 'Queso Manchego Rebanado Lala 200g (200 g) - Chorizo, Tocino y Quesos Maduros', '200 g', 42.00, 56.00, 10, 3, 1, 'prod_queso_manchego.png', 9, 18),
('7501040009016', 'PROD_PEPPERONI_FUD', 'Pepperoni Rebanado FUD 100g', 'Pepperoni Rebanado FUD 100g (100 g) - Chorizo, Tocino y Quesos Maduros', '100 g', 26.00, 35.00, 10, 3, 1, 'prod_pepperoni_fud.png', 9, 18),
('7501057709013', 'PROD_JAMON_SERRANO', 'Jamón Serrano Zwan 100g', 'Jamón Serrano Zwan 100g (100 g) - Chorizo, Tocino y Quesos Maduros', '100 g', 48.00, 65.00, 8, 2, 1, 'prod_jamon_serrano.png', 9, 18),
('7501040009511', 'PROD_QUESO_PUERCO', 'Queso de Puerco FUD 250g', 'Queso de Puerco FUD 250g (250 g) - Chorizo, Tocino y Quesos Maduros', '250 g', 24.00, 33.00, 10, 3, 1, 'prod_queso_puerco.png', 9, 18),
('7501057703011', 'PROD_CHORIZO_PAVO', 'Chorizo de Pavo Zwan 200g', 'Chorizo de Pavo Zwan 200g (200 g) - Chorizo, Tocino y Quesos Maduros', '200 g', 25.00, 34.00, 12, 4, 1, 'prod_chorizo_pavo.png', 9, 18),
('7501045401234', 'PROD_ATUN_DOLORES', 'Atún Dolores en Agua 140g', 'Atún Dolores en Agua 140g (140 g) - Pescados y Mariscos Enlatados', '140 g', 16.50, 22.00, 24, 6, 1, 'atun_dolores_agua.jpg', 10, 19),
('7501045401241', 'PROD_ATUN_DOL_ACEITE', 'Atún Dolores en Aceite 140g', 'Atún Dolores en Aceite 140g (140 g) - Pescados y Mariscos Enlatados', '140 g', 16.50, 22.00, 20, 6, 1, 'atun_dolores_aceite.jpg', 10, 19),
('7501045402019', 'PROD_ATUN_TUNY_AGUA', 'Atún Tuny Clásico en Agua 140g', 'Atún Tuny Clásico en Agua 140g (140 g) - Pescados y Mariscos Enlatados', '140 g', 15.50, 21.00, 22, 6, 1, 'prod_atun_tuny_agua.png', 10, 19),
('7501045402026', 'PROD_ATUN_TUNY_ACEITE', 'Atún Tuny Clásico en Aceite 140g', 'Atún Tuny Clásico en Aceite 140g (140 g) - Pescados y Mariscos Enlatados', '140 g', 15.50, 21.00, 20, 6, 1, 'prod_atun_tuny_aceite.png', 10, 19),
('7501045403016', 'PROD_ATUN_MAZATUN', 'Atún Mazatún en Agua 130g', 'Atún Mazatún en Agua 130g (130 g) - Pescados y Mariscos Enlatados', '130 g', 14.00, 19.00, 18, 5, 1, 'prod_atun_mazatun.png', 10, 19),
('7501045404013', 'PROD_ATUN_POUCH_CHIP', 'Atún Dolores Pouch Chipotle 74g', 'Atún Dolores Pouch Chipotle 74g (74 g) - Pescados y Mariscos Enlatados', '74 g', 14.50, 20.00, 15, 4, 1, 'prod_atun_pouch_chip.png', 10, 19),
('7501045405010', 'PROD_ENSALADA_ATUN', 'Ensalada de Atún con Elote Dolores 135g', 'Ensalada de Atún con Elote Dolores 135g (135 g) - Pescados y Mariscos Enlatados', '135 g', 19.00, 26.00, 14, 4, 1, 'prod_ensalada_atun.png', 10, 19),
('7501045406017', 'PROD_SARDINA_GUAYMEX', 'Sardinas en Tomate Guaymex 425g', 'Sardinas en Tomate Guaymex 425g (425 g) - Pescados y Mariscos Enlatados', '425 g', 24.00, 33.00, 16, 4, 1, 'prod_sardina_guaymex.png', 10, 19),
('7501045407014', 'PROD_ATUN_EL_DORADO', 'Atún El Dorado en Agua 130g', 'Atún El Dorado en Agua 130g (130 g) - Pescados y Mariscos Enlatados', '130 g', 12.50, 17.50, 20, 5, 1, 'prod_atun_el_dorado.png', 10, 19),
('7501045408011', 'PROD_CHIPOTLE_ATUN', 'Atún Tuny con Chipotle 135g', 'Atún Tuny con Chipotle 135g (135 g) - Pescados y Mariscos Enlatados', '135 g', 18.00, 24.50, 15, 4, 1, 'prod_chipotle_atun.png', 10, 19),
('7501017005114', 'PROD_FRIJOLES_COSTENA', 'Frijoles Bayos La Costeña 430g', 'Frijoles Bayos La Costeña 430g (430 g) - Vegetales, Chiles y Frijoles', '430 g', 14.00, 19.50, 22, 6, 1, 'frijoles_costena.jpg', 10, 20),
('7501017005121', 'PROD_FRIJOLES_NEGROS', 'Frijoles Negros Refritos La Costeña 430g', 'Frijoles Negros Refritos La Costeña 430g (430 g) - Vegetales, Chiles y Frijoles', '430 g', 14.00, 19.50, 20, 6, 1, 'prod_frijoles_negros.png', 10, 20),
('7501039105019', 'PROD_FRIJOLES_ISADORA', 'Frijoles Refritos Isadora Pouch 430g', 'Frijoles Refritos Isadora Pouch 430g (430 g) - Vegetales, Chiles y Frijoles', '430 g', 15.00, 21.00, 18, 5, 1, 'prod_frijoles_isadora.png', 10, 20),
('7501017006012', 'PROD_JALAPENOS_COSTENA', 'Chiles Jalapeños en Raja La Costeña 220g', 'Chiles Jalapeños en Raja La Costeña 220g (220 g) - Vegetales, Chiles y Frijoles', '220 g', 12.00, 17.00, 22, 6, 1, 'prod_jalapenos_costena.png', 10, 20),
('7501017006029', 'PROD_CHIPOTLES_COSTENA', 'Chiles Chipotles Adobados La Costeña 220g', 'Chiles Chipotles Adobados La Costeña 220g (220 g) - Vegetales, Chiles y Frijoles', '220 g', 16.00, 22.00, 18, 5, 1, 'prod_chipotles_costena.png', 10, 20),
('7501003110013', 'PROD_ELOTE_HERDEZ_220', 'Elote Dorado Herdez 220g', 'Elote Dorado Herdez 220g (220 g) - Vegetales, Chiles y Frijoles', '220 g', 13.50, 18.50, 20, 5, 1, 'prod_elote_herdez_220.png', 10, 20),
('7501003110020', 'PROD_ENSALADA_VERD_HER', 'Ensalada de Verduras Herdez 220g', 'Ensalada de Verduras Herdez 220g (220 g) - Vegetales, Chiles y Frijoles', '220 g', 13.00, 18.00, 18, 5, 1, 'prod_ensalada_verd_her.png', 10, 20),
('7501003110037', 'PROD_CHICHAROS_HERDEZ', 'Chícharos con Zanahoria Herdez 220g', 'Chícharos con Zanahoria Herdez 220g (220 g) - Vegetales, Chiles y Frijoles', '220 g', 13.00, 18.00, 16, 5, 1, 'prod_chicharos_herdez.png', 10, 20),
('7501003110044', 'PROD_CHAMPI_HERDEZ', 'Champiñones Rebanados Herdez 186g', 'Champiñones Rebanados Herdez 186g (186 g) - Vegetales, Chiles y Frijoles', '186 g', 20.00, 28.00, 14, 4, 1, 'prod_champi_herdez.png', 10, 20),
('7501017007019', 'PROD_DURAZNOS_ALMIBAR', 'Duraznos en Almíbar La Costeña 800g', 'Duraznos en Almíbar La Costeña 800g (800 g) - Vegetales, Chiles y Frijoles', '800 g', 44.00, 59.00, 10, 3, 1, 'prod_duraznos_almibar.png', 10, 20);
GO

INSERT INTO Productos (codigo_barras, codigo_qr, nombre, descripcion, contenido_neto, precio_compra, precio_venta, stock_actual, stock_minimo, estado, imagen, id_categoria, id_subcategoria) VALUES
('7501071301018', 'PROD_ARROZ_VERDEVALLE', 'Arroz Súper Extra Verde Valle 900g', 'Arroz Súper Extra Verde Valle 900g (900 g) - Arroz, Frijol y Pastas', '900 g', 26.00, 35.00, 20, 5, 1, 'prod_arroz_verdevalle.png', 11, 21),
('7501071301025', 'PROD_FRIJOL_VERDEVALLE', 'Frijol Negro Verde Valle 900g', 'Frijol Negro Verde Valle 900g (900 g) - Arroz, Frijol y Pastas', '900 g', 34.00, 46.00, 18, 5, 1, 'prod_frijol_verdevalle.png', 11, 21),
('7501071301032', 'PROD_LENTEJAS_VV', 'Lentejas Seleccionadas Verde Valle 500g', 'Lentejas Seleccionadas Verde Valle 500g (500 g) - Arroz, Frijol y Pastas', '500 g', 22.00, 30.00, 15, 4, 1, 'prod_lentejas_vv.png', 11, 21),
('7501018310011', 'PROD_SOPA_FIDEOS_MOD', 'Pasta Fideo Mediano La Moderna 200g', 'Pasta Fideo Mediano La Moderna 200g (200 g) - Arroz, Frijol y Pastas', '200 g', 7.50, 11.00, 35, 10, 1, 'prod_sopa_fideos_mod.png', 11, 21),
('7501018310028', 'PROD_SOPA_LETRAS_MOD', 'Pasta Letras La Moderna 200g', 'Pasta Letras La Moderna 200g (200 g) - Arroz, Frijol y Pastas', '200 g', 7.50, 11.00, 30, 8, 1, 'prod_sopa_letras_mod.png', 11, 21),
('7501018310035', 'PROD_SOPA_CODO_MOD', 'Pasta Codo No.2 La Moderna 200g', 'Pasta Codo No.2 La Moderna 200g (200 g) - Arroz, Frijol y Pastas', '200 g', 7.50, 11.00, 32, 8, 1, 'prod_sopa_codo_mod.png', 11, 21),
('7501018310042', 'PROD_SPAGHETTI_MOD', 'Spaghetti La Moderna 200g', 'Spaghetti La Moderna 200g (200 g) - Arroz, Frijol y Pastas', '200 g', 8.00, 11.50, 28, 8, 1, 'prod_spaghetti_mod.png', 11, 21),
('7501018320010', 'PROD_SPAGHETTI_BARILLA', 'Spaghetti Barilla No.5 500g', 'Spaghetti Barilla No.5 500g (500 g) - Arroz, Frijol y Pastas', '500 g', 21.00, 29.00, 14, 4, 1, 'prod_spaghetti_barilla.png', 11, 21),
('7501071302015', 'PROD_ARROZ_SOS_1KG', 'Arroz SOS Grueso 1kg', 'Arroz SOS Grueso 1kg (1 kg) - Arroz, Frijol y Pastas', '1 kg', 24.00, 33.00, 18, 5, 1, 'prod_arroz_sos_1kg.png', 11, 21),
('021000658831', 'PROD_MACARRON_KRAFT', 'Macarrones con Queso Kraft 206g', 'Macarrones con Queso Kraft 206g (206 g) - Arroz, Frijol y Pastas', '206 g', 22.00, 30.00, 15, 4, 1, 'prod_macarron_kraft.png', 11, 21),
('7501039121545', 'PROD_ACEITE_NUTRIOLI', 'Aceite Vegetal Nutrioli 946ml', 'Aceite Vegetal Nutrioli 946ml (946 ml) - Harinas, Azúcar y Aceites', '946 ml', 38.00, 49.00, 18, 5, 1, 'aceite_nutrioli.jpg', 11, 22),
('7501026001011', 'PROD_ACEITE_123_1L', 'Aceite Vegetal 1-2-3 1L', 'Aceite Vegetal 1-2-3 1L (1 L) - Harinas, Azúcar y Aceites', '1 L', 34.00, 45.00, 20, 5, 1, 'prod_aceite_123_1l.png', 11, 22),
('7501005110518', 'PROD_ACEITE_CAPULLO', 'Aceite Canola Capullo 845ml', 'Aceite Canola Capullo 845ml (845 ml) - Harinas, Azúcar y Aceites', '845 ml', 40.00, 53.00, 14, 4, 1, 'prod_aceite_capullo.png', 11, 22),
('7501079000012', 'PROD_AZUCAR_ZULKA_1KG', 'Azúcar Estándar Zulka 1kg', 'Azúcar Estándar Zulka 1kg (1 kg) - Harinas, Azúcar y Aceites', '1 kg', 25.00, 34.00, 22, 6, 1, 'prod_azucar_zulka_1kg.png', 11, 22),
('7501032900017', 'PROD_SAL_LAFINA_1KG', 'Sal Refinada La Fina 1kg', 'Sal Refinada La Fina 1kg (1 kg) - Harinas, Azúcar y Aceites', '1 kg', 14.00, 20.00, 20, 5, 1, 'prod_sal_lafina_1kg.png', 11, 22),
('7501057000011', 'PROD_HARINA_MASECA_1KG', 'Harina de Maíz Maseca 1kg', 'Harina de Maíz Maseca 1kg (1 kg) - Harinas, Azúcar y Aceites', '1 kg', 18.00, 24.50, 20, 6, 1, 'prod_harina_maseca_1kg.png', 11, 22),
('7501018350017', 'PROD_HARINA_SELECTA_1KG', 'Harina de Trigo Selecta 1kg', 'Harina de Trigo Selecta 1kg (1 kg) - Harinas, Azúcar y Aceites', '1 kg', 19.00, 26.00, 16, 5, 1, 'prod_harina_selecta_1kg.png', 11, 22),
('7501005111010', 'PROD_HOTCAKES_PRONTO', 'Harina Hot Cakes Pronto 800g', 'Harina Hot Cakes Pronto 800g (800 g) - Harinas, Azúcar y Aceites', '800 g', 30.00, 41.00, 14, 4, 1, 'prod_hotcakes_pronto.png', 11, 22),
('7501003310017', 'PROD_REXAL_POLVO', 'Polvo para Hornear Rexal 100g', 'Polvo para Hornear Rexal 100g (100 g) - Harinas, Azúcar y Aceites', '100 g', 12.00, 17.00, 15, 4, 1, 'prod_rexal_polvo.png', 11, 22),
('7501000610018', 'PROD_AVENA_3MIN_500G', 'Maizena Fécula de Maíz Natural 160g', 'Maizena Fécula de Maíz Natural 160g (160 g) - Harinas, Azúcar y Aceites', '160 g', 13.00, 18.50, 18, 5, 1, 'prod_avena_3min_500g.png', 11, 22),
('0041789001918', 'PROD_MARUCHAN_POLLO', 'Sopa Instantánea Maruchan Pollo 64g', 'Sopa Instantánea Maruchan Pollo 64g (64 g) - Vasos y Sobres Instantáneos', '64 g', 11.50, 16.00, 30, 8, 1, 'maruchan_pollo.jpg', 12, 23),
('041789002120', 'PROD_MARUCHAN_CAMARON', 'Sopa Instantánea Maruchan Camarón 64g', 'Sopa Instantánea Maruchan Camarón 64g (64 g) - Vasos y Sobres Instantáneos', '64 g', 11.50, 16.00, 28, 8, 1, 'maruchan_camaron.jpg', 12, 23),
('041789002137', 'PROD_MARUCHAN_HAB', 'Sopa Maruchan Camarón Limón Habanero 64g', 'Sopa Maruchan Camarón Limón Habanero 64g (64 g) - Vasos y Sobres Instantáneos', '64 g', 12.00, 17.00, 24, 6, 1, 'prod_maruchan_hab.png', 12, 23),
('041789002144', 'PROD_MARUCHAN_RES', 'Sopa Instantánea Maruchan Res 64g', 'Sopa Instantánea Maruchan Res 64g (64 g) - Vasos y Sobres Instantáneos', '64 g', 11.50, 16.00, 22, 6, 1, 'prod_maruchan_res.png', 12, 23),
('7501077400012', 'PROD_NISSIN_POLLO', 'Sopa Nissin Cup Noodles Pollo 64g', 'Sopa Nissin Cup Noodles Pollo 64g (64 g) - Vasos y Sobres Instantáneos', '64 g', 11.00, 15.50, 20, 5, 1, 'prod_nissin_pollo.png', 12, 23),
('7501077400029', 'PROD_NISSIN_CAMARON', 'Sopa Nissin Cup Noodles Camarón 64g', 'Sopa Nissin Cup Noodles Camarón 64g (64 g) - Vasos y Sobres Instantáneos', '64 g', 11.00, 15.50, 20, 5, 1, 'prod_nissin_camaron.png', 12, 23),
('7501005112017', 'PROD_KNORR_SOPA_FIDEOS', 'Sopa Knorr Fideos con Pollo 95g', 'Sopa Knorr Fideos con Pollo 95g (95 g) - Vasos y Sobres Instantáneos', '95 g', 12.00, 17.00, 18, 5, 1, 'prod_knorr_sopa_fideos.png', 12, 23),
('7501005112024', 'PROD_KNORR_CREMA_ELOTE', 'Crema de Elote Knorr 65g', 'Crema de Elote Knorr 65g (65 g) - Vasos y Sobres Instantáneos', '65 g', 14.00, 19.50, 15, 4, 1, 'prod_knorr_crema_elote.png', 12, 23),
('7501077405017', 'PROD_YATEKOMO_ORIG', 'Fideos Orientales Ramen Pollo 85g', 'Fideos Orientales Ramen Pollo 85g (85 g) - Vasos y Sobres Instantáneos', '85 g', 16.00, 22.00, 14, 4, 1, 'prod_yatekomo_orig.png', 12, 23),
('029700001014', 'PROD_PURE_PAPA_IDAHO', 'Puré de Papa Instantáneo 113g', 'Puré de Papa Instantáneo 113g (113 g) - Vasos y Sobres Instantáneos', '113 g', 22.00, 30.00, 12, 3, 1, 'prod_pure_papa_idaho.png', 12, 23),
('7501003120012', 'PROD_PURE_DELFUERTE_210', 'Puré de Tomate Del Fuerte 210g', 'Puré de Tomate Del Fuerte 210g (210 g) - Purés, Caldos y Sazonadores', '210 g', 8.00, 11.50, 28, 8, 1, 'prod_pure_delfuerte_210.png', 12, 24),
('7501003120029', 'PROD_PURE_DELFUERTE_1KG', 'Puré de Tomate Del Fuerte 1kg', 'Puré de Tomate Del Fuerte 1kg (1 kg) - Purés, Caldos y Sazonadores', '1 kg', 23.00, 31.00, 14, 4, 1, 'prod_pure_delfuerte_1kg.png', 12, 24),
('7501005113014', 'PROD_KNORR_SUIZA_8', 'Caldo de Pollo Knorr Suiza 8 cubos', 'Caldo de Pollo Knorr Suiza 8 cubos (88 g) - Purés, Caldos y Sazonadores', '88 g', 15.00, 21.00, 24, 6, 1, 'prod_knorr_suiza_8.png', 12, 24),
('7501005113021', 'PROD_KNORR_TOMATE_8', 'Tomate con Pollo Knorr 8 cubos', 'Tomate con Pollo Knorr 8 cubos (88 g) - Purés, Caldos y Sazonadores', '88 g', 15.00, 21.00, 20, 6, 1, 'prod_knorr_tomate_8.png', 12, 24),
('7501059210018', 'PROD_RICO_POLLO_8', 'Caldo Rico Pollo 8 cubos', 'Caldo Rico Pollo 8 cubos (88 g) - Purés, Caldos y Sazonadores', '88 g', 13.00, 18.00, 18, 5, 1, 'prod_rico_pollo_8.png', 12, 24),
('7501058620019', 'PROD_MAGGI_JUGO_100', 'Jugo Sazonador Maggi 100ml', 'Jugo Sazonador Maggi 100ml (100 ml) - Purés, Caldos y Sazonadores', '100 ml', 26.00, 35.00, 14, 4, 1, 'prod_maggi_jugo_100.png', 12, 24),
('7501058620026', 'PROD_SALSA_INGLESA_CB', 'Salsa Inglesa Crosse & Blackwell 145ml', 'Salsa Inglesa Crosse & Blackwell 145ml (145 ml) - Purés, Caldos y Sazonadores', '145 ml', 25.00, 34.00, 14, 4, 1, 'prod_salsa_inglesa_cb.png', 12, 24),
('7501003130011', 'PROD_MOLE_DONAMARIA', 'Mole Rojo Doña María Vaso 235g', 'Mole Rojo Doña María Vaso 235g (235 g) - Purés, Caldos y Sazonadores', '235 g', 30.00, 41.00, 16, 4, 1, 'prod_mole_donamaria.png', 12, 24),
('7501005113038', 'PROD_CALDO_RES_KNORR', 'Caldo de Res Knorr 8 cubos', 'Caldo de Res Knorr 8 cubos (88 g) - Purés, Caldos y Sazonadores', '88 g', 15.00, 21.00, 14, 4, 1, 'prod_caldo_res_knorr.png', 12, 24),
('7501058630018', 'PROD_CONSOMATE_8', 'Consomate Maggi 8 cubos', 'Consomate Maggi 8 cubos (88 g) - Purés, Caldos y Sazonadores', '88 g', 14.00, 19.50, 18, 5, 1, 'prod_consomate_8.png', 12, 24),
('7501003331234', 'PROD_MAYONESA_MCCORMICK', 'Mayonesa McCormick con Limón 390g', 'Mayonesa McCormick con Limón 390g (390 g) - Mayonesas, Cátsup y Mostazas', '390 g', 36.00, 46.00, 14, 4, 1, 'mayonesa_mccormick.jpg', 13, 25),
('7501003331241', 'PROD_MAYONESA_MC_190', 'Mayonesa McCormick con Limón 190g', 'Mayonesa McCormick con Limón 190g (190 g) - Mayonesas, Cátsup y Mostazas', '190 g', 22.00, 29.00, 18, 5, 1, 'prod_mayonesa_mc_190.png', 13, 25),
('7501005114011', 'PROD_MAYONESA_HELLMANN', 'Mayonesa Hellmann''s Clásica 390g', 'Mayonesa Hellmann''s Clásica 390g (390 g) - Mayonesas, Cátsup y Mostazas', '390 g', 38.00, 49.00, 12, 4, 1, 'prod_mayonesa_hellmann.png', 13, 25),
('013000001052', 'PROD_CATSUP_HEINZ_397', 'Salsa Cátsup Heinz 397g', 'Salsa Cátsup Heinz 397g (397 g) - Mayonesas, Cátsup y Mostazas', '397 g', 26.00, 35.00, 18, 5, 1, 'prod_catsup_heinz_397.png', 13, 25),
('7501052410018', 'PROD_CATSUP_CLEMENTE', 'Salsa Cátsup Clemente Jacques 340g', 'Salsa Cátsup Clemente Jacques 340g (340 g) - Mayonesas, Cátsup y Mostazas', '340 g', 18.00, 25.00, 20, 5, 1, 'prod_catsup_clemente.png', 13, 25),
('7501017008016', 'PROD_CATSUP_COSTENA', 'Salsa Cátsup La Costeña 320g', 'Salsa Cátsup La Costeña 320g (320 g) - Mayonesas, Cátsup y Mostazas', '320 g', 17.00, 24.00, 18, 5, 1, 'prod_catsup_costena.png', 13, 25),
('7501003332019', 'PROD_MOSTAZA_MCCORMICK', 'Mostaza McCormick 210g', 'Mostaza McCormick 210g (210 g) - Mayonesas, Cátsup y Mostazas', '210 g', 16.00, 22.00, 16, 4, 1, 'prod_mostaza_mccormick.png', 13, 25),
('7501003333016', 'PROD_ADEREZO_RANCH', 'Aderezo Ranch McCormick 250ml', 'Aderezo Ranch McCormick 250ml (250 ml) - Mayonesas, Cátsup y Mostazas', '250 ml', 28.00, 38.00, 10, 3, 1, 'prod_aderezo_ranch.png', 13, 25),
('7501052420017', 'PROD_VINAGRE_CLEMENTE', 'Vinagre Blanco Clemente Jacques 500ml', 'Vinagre Blanco Clemente Jacques 500ml (500 ml) - Mayonesas, Cátsup y Mostazas', '500 ml', 14.00, 20.00, 14, 4, 1, 'prod_vinagre_clemente.png', 13, 25),
('7501003334013', 'PROD_MERMELADA_MC_FRES', 'Mermelada de Fresa McCormick 270g', 'Mermelada de Fresa McCormick 270g (270 g) - Mayonesas, Cátsup y Mostazas', '270 g', 29.00, 39.00, 12, 4, 1, 'prod_mermelada_mc_fres.png', 13, 25);
GO

INSERT INTO Productos (codigo_barras, codigo_qr, nombre, descripcion, contenido_neto, precio_compra, precio_venta, stock_actual, stock_minimo, estado, imagen, id_categoria, id_subcategoria) VALUES
('7501029000012', 'PROD_VALENTINA_AMAR', 'Salsa Picante Valentina Amarilla 370ml', 'Salsa Picante Valentina Amarilla 370ml (370 ml) - Salsas Picantes y Botanas', '370 ml', 15.00, 21.00, 24, 6, 1, 'prod_valentina_amar.png', 13, 26),
('7501029000029', 'PROD_VALENTINA_NEGRA', 'Salsa Picante Valentina Negra 370ml', 'Salsa Picante Valentina Negra 370ml (370 ml) - Salsas Picantes y Botanas', '370 ml', 17.00, 24.00, 18, 5, 1, 'prod_valentina_negra.png', 13, 26),
('7501003140010', 'PROD_SALSA_BUFALO', 'Salsa Clásica Búfalo 380g', 'Salsa Clásica Búfalo 380g (380 g) - Salsas Picantes y Botanas', '380 g', 18.00, 25.00, 16, 5, 1, 'prod_salsa_bufalo.png', 13, 26),
('7501017009013', 'PROD_SALSA_BOTANERA', 'Salsa Botanera Clásica 354ml', 'Salsa Botanera Clásica 354ml (354 ml) - Salsas Picantes y Botanas', '354 ml', 14.00, 20.00, 20, 5, 1, 'prod_salsa_botanera.png', 13, 26),
('7501003141017', 'PROD_SALSA_VERDE_HER', 'Salsa Verde Herdez 210g', 'Salsa Verde Herdez 210g (210 g) - Salsas Picantes y Botanas', '210 g', 14.00, 19.50, 22, 6, 1, 'prod_salsa_verde_her.png', 13, 26),
('7501003141024', 'PROD_SALSA_ROJA_HER', 'Salsa Casera Herdez 210g', 'Salsa Casera Herdez 210g (210 g) - Salsas Picantes y Botanas', '210 g', 14.00, 19.50, 20, 6, 1, 'prod_salsa_roja_her.png', 13, 26),
('7501003141031', 'PROD_SALSA_GUACAMOLE', 'Salsa Guacamole Herdez 240g', 'Salsa Guacamole Herdez 240g (240 g) - Salsas Picantes y Botanas', '240 g', 22.00, 30.00, 14, 4, 1, 'prod_salsa_guacamole.png', 13, 26),
('7501092400019', 'PROD_TAJIN_CLASICO', 'Chile en Polvo Tajín Clásico 142g', 'Chile en Polvo Tajín Clásico 142g (142 g) - Salsas Picantes y Botanas', '142 g', 26.00, 36.00, 18, 5, 1, 'prod_tajin_clasico.png', 13, 26),
('7501035600011', 'PROD_MIGUELITO_100', 'Polvo Miguelito Original 100g', 'Polvo Miguelito Original 100g (100 g) - Salsas Picantes y Botanas', '100 g', 12.00, 17.00, 18, 5, 1, 'prod_miguelito_100.png', 13, 26),
('7501029001019', 'PROD_CHAMOY_MEGA', 'Chamoy Líquido Mega 370ml', 'Chamoy Líquido Mega 370ml (370 ml) - Salsas Picantes y Botanas', '370 ml', 16.00, 22.50, 16, 4, 1, 'prod_chamoy_mega.png', 13, 26),
('7501058617453', 'PROD_NESCAFE_CLASICO', 'Café Nescafé Clásico Frasco 120g', 'Café Nescafé Clásico Frasco 120g (120 g) - Café Soluble y Molido', '120 g', 68.00, 86.00, 12, 3, 1, 'cafe_nescafe.jpg', 14, 27),
('7501058617460', 'PROD_NESCAFE_42G', 'Café Nescafé Clásico Frasco 42g', 'Café Nescafé Clásico Frasco 42g (42 g) - Café Soluble y Molido', '42 g', 29.00, 39.00, 18, 5, 1, 'prod_nescafe_42g.png', 14, 27),
('7501058617477', 'PROD_NESCAFE_DECAF', 'Café Nescafé Descafeinado 120g', 'Café Nescafé Descafeinado 120g (120 g) - Café Soluble y Molido', '120 g', 74.00, 94.00, 10, 3, 1, 'prod_nescafe_decaf.png', 14, 27),
('7501058617484', 'PROD_NESCAFE_DOLCA', 'Café Nescafé Dolca 170g', 'Café Nescafé Dolca 170g (170 g) - Café Soluble y Molido', '170 g', 66.00, 84.00, 12, 4, 1, 'prod_nescafe_dolca.png', 14, 27),
('7501022000014', 'PROD_CAFE_LEGAL_180', 'Café Legal Mezclado 180g', 'Café Legal Mezclado 180g (180 g) - Café Soluble y Molido', '180 g', 42.00, 56.00, 14, 4, 1, 'prod_cafe_legal_180.png', 14, 27),
('7501000400018', 'PROD_CAFE_ORO_170', 'Café Oro Soluble 170g', 'Café Oro Soluble 170g (170 g) - Café Soluble y Molido', '170 g', 58.00, 75.00, 12, 4, 1, 'prod_cafe_oro_170.png', 14, 27),
('7501058640017', 'PROD_COFFEEMATE_400', 'Coffee Mate Clásico Polvo 400g', 'Coffee Mate Clásico Polvo 400g (400 g) - Café Soluble y Molido', '400 g', 52.00, 68.00, 14, 4, 1, 'prod_coffeemate_400.png', 14, 27),
('7501058640024', 'PROD_COFFEEMATE_SOBRE', 'Coffee Mate Caja 10 Sobres', 'Coffee Mate Caja 10 Sobres (50 g) - Café Soluble y Molido', '50 g', 18.00, 25.00, 16, 5, 1, 'prod_coffeemate_sobre.png', 14, 27),
('7501058617507', 'PROD_NESCAFE_SOBRE_10', 'Nescafé Stick Caja 10 Sobres', 'Nescafé Stick Caja 10 Sobres (20 g) - Café Soluble y Molido', '20 g', 22.00, 30.00, 20, 5, 1, 'prod_nescafe_sobre_10.png', 14, 27),
('7501058641014', 'PROD_CAPPUCCINO_NES', 'Nescafé Cappuccino Vainilla Sobre 20g', 'Nescafé Cappuccino Vainilla Sobre 20g (20 g) - Café Soluble y Molido', '20 g', 9.00, 13.00, 24, 6, 1, 'prod_cappuccino_nes.png', 14, 27),
('7501024505015', 'PROD_CHOCOMILK_350', 'Choco Milk Clásico Lata 350g', 'Choco Milk Clásico Lata 350g (350 g) - Chocolate en Polvo y Tés', '350 g', 44.00, 58.00, 14, 4, 1, 'prod_chocomilk_350.png', 14, 28),
('7501058650016', 'PROD_NESQUIK_357', 'Nesquik Chocolate Polvo 357g', 'Nesquik Chocolate Polvo 357g (357 g) - Chocolate en Polvo y Tés', '357 g', 45.00, 59.00, 14, 4, 1, 'prod_nesquik_357.png', 14, 28),
('7501024506012', 'PROD_CALCTOSE_400', 'Calc-T-ose Chocolate 400g', 'Calc-T-ose Chocolate 400g (400 g) - Chocolate en Polvo y Tés', '400 g', 46.00, 60.00, 12, 4, 1, 'prod_calctose_400.png', 14, 28),
('7501058660015', 'PROD_ABUELITA_6TAB', 'Chocolate Abuelita 6 Tablillas 540g', 'Chocolate Abuelita 6 Tablillas 540g (540 g) - Chocolate en Polvo y Tés', '540 g', 64.00, 84.00, 12, 4, 1, 'prod_abuelita_6tab.png', 14, 28),
('7501003500012', 'PROD_IBARRA_6TAB', 'Chocolate Ibarra 6 Tablillas 540g', 'Chocolate Ibarra 6 Tablillas 540g (540 g) - Chocolate en Polvo y Tés', '540 g', 58.00, 76.00, 10, 3, 1, 'prod_ibarra_6tab.png', 14, 28),
('7501003340016', 'PROD_TE_MANZANILLA_MC', 'Té de Manzanilla McCormick 25 sobres', 'Té de Manzanilla McCormick 25 sobres (25 g) - Chocolate en Polvo y Tés', '25 g', 24.00, 33.00, 16, 4, 1, 'prod_te_manzanilla_mc.png', 14, 28),
('7501003340023', 'PROD_TE_LIMON_MC', 'Té de Limón McCormick 25 sobres', 'Té de Limón McCormick 25 sobres (25 g) - Chocolate en Polvo y Tés', '25 g', 24.00, 33.00, 14, 4, 1, 'prod_te_limon_mc.png', 14, 28),
('7501003340030', 'PROD_TE_HIERBABUENA', 'Té de Hierbabuena McCormick 25 sobres', 'Té de Hierbabuena McCormick 25 sobres (25 g) - Chocolate en Polvo y Tés', '25 g', 24.00, 33.00, 12, 4, 1, 'prod_te_hierbabuena.png', 14, 28),
('7501005115018', 'PROD_ATOLE_MAIZENA_CHOC', 'Atole Maizena Chocolate 47g', 'Atole Maizena Chocolate 47g (47 g) - Chocolate en Polvo y Tés', '47 g', 10.00, 14.50, 24, 6, 1, 'prod_atole_maizena_choc.png', 14, 28),
('7501005115025', 'PROD_ATOLE_MAIZENA_VAIN', 'Atole Maizena Vainilla 47g', 'Atole Maizena Vainilla 47g (47 g) - Chocolate en Polvo y Tés', '47 g', 10.00, 14.50, 24, 6, 1, 'prod_atole_maizena_vain.png', 14, 28),
('7501008001011', 'PROD_ZUCARITAS_490', 'Cereal Zucaritas Kellogg''s 490g', 'Cereal Zucaritas Kellogg''s 490g (490 g) - Cereales de Caja', '490 g', 46.00, 61.00, 14, 4, 1, 'prod_zucaritas_490.png', 15, 29),
('7501008001028', 'PROD_CORNFLAKES_500', 'Cereal Corn Flakes Kellogg''s 500g', 'Cereal Corn Flakes Kellogg''s 500g (500 g) - Cereales de Caja', '500 g', 42.00, 56.00, 14, 4, 1, 'prod_cornflakes_500.png', 15, 29),
('7501008001035', 'PROD_CHOCOKRISPIS_530', 'Cereal Choco Krispis 530g', 'Cereal Choco Krispis 530g (530 g) - Cereales de Caja', '530 g', 48.00, 64.00, 12, 4, 1, 'prod_chocokrispis_530.png', 15, 29),
('7501008001042', 'PROD_FROOTLOOPS_370', 'Cereal Froot Loops 370g', 'Cereal Froot Loops 370g (370 g) - Cereales de Caja', '370 g', 47.00, 62.00, 12, 4, 1, 'prod_frootloops_370.png', 15, 29),
('7501058670014', 'PROD_NESQUIK_CER_490', 'Cereal Nesquik Nestlé 490g', 'Cereal Nesquik Nestlé 490g (490 g) - Cereales de Caja', '490 g', 46.00, 61.00, 12, 4, 1, 'prod_nesquik_cer_490.png', 15, 29),
('7501058670021', 'PROD_TRIX_420', 'Cereal Trix Frutas Nestlé 420g', 'Cereal Trix Frutas Nestlé 420g (420 g) - Cereales de Caja', '420 g', 46.00, 61.00, 10, 3, 1, 'prod_trix_420.png', 15, 29),
('7501008001059', 'PROD_ALLBRAN_410', 'Cereal All-Bran Flakes 410g', 'Cereal All-Bran Flakes 410g (410 g) - Cereales de Caja', '410 g', 48.00, 64.00, 10, 3, 1, 'prod_allbran_410.png', 15, 29),
('7501008001066', 'PROD_SPECIALK_410', 'Cereal Special K Original 410g', 'Cereal Special K Original 410g (410 g) - Cereales de Caja', '410 g', 50.00, 66.00, 10, 3, 1, 'prod_specialk_410.png', 15, 29),
('7501008001509', 'PROD_ZUCARITAS_IND', 'Cereal Zucaritas Vaso Individual 35g', 'Cereal Zucaritas Vaso Individual 35g (35 g) - Cereales de Caja', '35 g', 11.00, 16.00, 20, 5, 1, 'prod_zucaritas_ind.png', 15, 29),
('7501008001516', 'PROD_CHOCOKRISPIS_IND', 'Cereal Choco Krispis Vaso 35g', 'Cereal Choco Krispis Vaso 35g (35 g) - Cereales de Caja', '35 g', 11.00, 16.00, 20, 5, 1, 'prod_chocokrispis_ind.png', 15, 29),
('7501761800015', 'PROD_AVENA_QUAKER_475', 'Avena en Hojuelas Quaker 475g', 'Avena en Hojuelas Quaker 475g (475 g) - Avenas y Barras de Cereal', '475 g', 24.00, 33.00, 16, 4, 1, 'prod_avena_quaker_475.png', 15, 30),
('7501761800022', 'PROD_AVENA_QUAKER_MANZ', 'Avena Instantánea Manzana Canela 310g', 'Avena Instantánea Manzana Canela 310g (310 g) - Avenas y Barras de Cereal', '310 g', 28.00, 38.00, 14, 4, 1, 'prod_avena_quaker_manz.png', 15, 30),
('7501761800039', 'PROD_GRANOLA_QUAKER', 'Granola Quaker Miel y Almendras 360g', 'Granola Quaker Miel y Almendras 360g (360 g) - Avenas y Barras de Cereal', '360 g', 38.00, 50.00, 12, 4, 1, 'prod_granola_quaker.png', 15, 30),
('7501030480016', 'PROD_BARRA_BRANFRUT', 'Barra Bran Frut Fresa Bimbo 40g', 'Barra Bran Frut Fresa Bimbo 40g (40 g) - Avenas y Barras de Cereal', '40 g', 9.00, 13.00, 24, 6, 1, 'prod_barra_branfrut.png', 15, 30),
('7501030480023', 'PROD_BARRA_BRAN_PINA', 'Barra Bran Frut Piña Bimbo 40g', 'Barra Bran Frut Piña Bimbo 40g (40 g) - Avenas y Barras de Cereal', '40 g', 9.00, 13.00, 20, 6, 1, 'prod_barra_bran_pina.png', 15, 30),
('7501008002018', 'PROD_BARRA_SPECIALK', 'Barra Special K Frutos Rojos 23g', 'Barra Special K Frutos Rojos 23g (23 g) - Avenas y Barras de Cereal', '23 g', 10.00, 14.50, 20, 5, 1, 'prod_barra_specialk.png', 15, 30),
('7501761801012', 'PROD_BARRA_QUAKER_CHOC', 'Barra Stila Quaker Chocolate 34g', 'Barra Stila Quaker Chocolate 34g (34 g) - Avenas y Barras de Cereal', '34 g', 10.50, 15.00, 20, 5, 1, 'prod_barra_quaker_choc.png', 15, 30),
('016000264694', 'PROD_BARRA_NATURE_VAL', 'Barra Nature Valley Avena y Miel 42g', 'Barra Nature Valley Avena y Miel 42g (42 g) - Avenas y Barras de Cereal', '42 g', 12.00, 17.00, 18, 5, 1, 'prod_barra_nature_val.png', 15, 30),
('7501071305016', 'PROD_AVENA_3MIN_BOLSA', 'Avena Integral Verde Valle 400g', 'Avena Integral Verde Valle 400g (400 g) - Avenas y Barras de Cereal', '400 g', 18.00, 25.00, 15, 4, 1, 'prod_avena_3min_bolsa.png', 15, 30),
('7501008002025', 'PROD_BARRA_ALLBRAN', 'Barra All-Bran Chocolate Pasas 40g', 'Barra All-Bran Chocolate Pasas 40g (40 g) - Avenas y Barras de Cereal', '40 g', 10.00, 14.50, 18, 5, 1, 'prod_barra_allbran.png', 15, 30);
GO

INSERT INTO Productos (codigo_barras, codigo_qr, nombre, descripcion, contenido_neto, precio_compra, precio_venta, stock_actual, stock_minimo, estado, imagen, id_categoria, id_subcategoria) VALUES
('7501058680013', 'PROD_CARLOSV_ORIG', 'Chocolate Carlos V Stick 18g', 'Chocolate Carlos V Stick 18g (18 g) - Chocolates y Bombones', '18 g', 8.00, 12.00, 36, 10, 1, 'prod_carlosv_orig.png', 16, 31),
('7501000280016', 'PROD_BUBULUBU', 'Bubulubu Ricolino 35g', 'Bubulubu Ricolino 35g (35 g) - Chocolates y Bombones', '35 g', 9.50, 14.00, 30, 8, 1, 'prod_bubulubu.png', 16, 31),
('7501000280023', 'PROD_PALETA_PAYASO', 'Paleta Payaso Ricolino 45g', 'Paleta Payaso Ricolino 45g (45 g) - Chocolates y Bombones', '45 g', 14.00, 20.00, 24, 6, 1, 'prod_paleta_payaso.png', 16, 31),
('7501000280030', 'PROD_KRANKY', 'Kranky Chocolate Ricolino 35g', 'Kranky Chocolate Ricolino 35g (35 g) - Chocolates y Bombones', '35 g', 10.00, 14.50, 24, 6, 1, 'prod_kranky.png', 16, 31),
('7501024501017', 'PROD_HERSHEY_LECHE', 'Chocolate Hershey''s con Leche 40g', 'Chocolate Hershey''s con Leche 40g (40 g) - Chocolates y Bombones', '40 g', 15.00, 21.00, 22, 6, 1, 'prod_hershey_leche.png', 16, 31),
('7506174500018', 'PROD_SNICKERS_52', 'Chocolate Snickers Barra 52g', 'Chocolate Snickers Barra 52g (52 g) - Chocolates y Bombones', '52 g', 17.00, 24.00, 24, 6, 1, 'prod_snickers_52.png', 16, 31),
('7506174500025', 'PROD_MILKYWAY_52', 'Chocolate Milky Way 52g', 'Chocolate Milky Way 52g (52 g) - Chocolates y Bombones', '52 g', 17.00, 24.00, 20, 5, 1, 'prod_milkyway_52.png', 16, 31),
('7506174500032', 'PROD_MYMS_CHOC', 'Chocolates M&M''s Chocolate 47g', 'Chocolates M&M''s Chocolate 47g (47 g) - Chocolates y Bombones', '47 g', 18.00, 25.00, 20, 5, 1, 'prod_myms_choc.png', 16, 31),
('7506174500049', 'PROD_MYMS_CACA', 'Chocolates M&M''s Cacahuate 49g', 'Chocolates M&M''s Cacahuate 49g (49 g) - Chocolates y Bombones', '49 g', 18.00, 25.00, 18, 5, 1, 'prod_myms_caca.png', 16, 31),
('8000500033715', 'PROD_KINDER_DELICE', 'Kinder Délice Pastelito Chocolate 39g', 'Kinder Délice Pastelito Chocolate 39g (39 g) - Chocolates y Bombones', '39 g', 16.00, 22.50, 22, 6, 1, 'prod_kinder_delice.png', 16, 31),
('724869000017', 'PROD_MAZAPAN_DELAROSA', 'Mazapán De la Rosa Gigante 50g', 'Mazapán De la Rosa Gigante 50g (50 g) - Caramelos, Gomas y Picosos', '50 g', 7.00, 11.00, 36, 10, 1, 'prod_mazapan_delarosa.png', 16, 32),
('724869000109', 'PROD_PULPARINDO_ORIG', 'Pulparindo Tamarindo Clásico 14g', 'Pulparindo Tamarindo Clásico 14g (14 g) - Caramelos, Gomas y Picosos', '14 g', 5.00, 8.00, 40, 10, 1, 'prod_pulparindo_orig.png', 16, 32),
('7501024509015', 'PROD_PELON_PELORICO', 'Pelón Pelo Rico Tamarindo 35g', 'Pelón Pelo Rico Tamarindo 35g (35 g) - Caramelos, Gomas y Picosos', '35 g', 10.00, 14.50, 28, 8, 1, 'prod_pelon_pelorico.png', 16, 32),
('7506174505013', 'PROD_LUCAS_MUECAS', 'Lucas Muecas Chamoy 25g', 'Lucas Muecas Chamoy 25g (25 g) - Caramelos, Gomas y Picosos', '25 g', 9.00, 13.50, 24, 6, 1, 'prod_lucas_muecas.png', 16, 32),
('7506174505020', 'PROD_SKWINKLES_CHAMO', 'Skwinkles Rellenos Chamoy 26g', 'Skwinkles Rellenos Chamoy 26g (26 g) - Caramelos, Gomas y Picosos', '26 g', 9.00, 13.50, 24, 6, 1, 'prod_skwinkles_chamo.png', 16, 32),
('7501000281013', 'PROD_PANDITAS_CLAS', 'Gomitas Panditas Clásicos 65g', 'Gomitas Panditas Clásicos 65g (65 g) - Caramelos, Gomas y Picosos', '65 g', 12.00, 17.00, 22, 6, 1, 'prod_panditas_clas.png', 16, 32),
('7622210200013', 'PROD_TRIDENT_YERBA', 'Chicles Trident Yerbabuena 18s', 'Chicles Trident Yerbabuena 18s (25 g) - Caramelos, Gomas y Picosos', '25 g', 12.00, 17.00, 30, 8, 1, 'prod_trident_yerba.png', 16, 32),
('7622210200020', 'PROD_TRIDENT_MENTA', 'Chicles Trident Menta 18s', 'Chicles Trident Menta 18s (25 g) - Caramelos, Gomas y Picosos', '25 g', 12.00, 17.00, 28, 8, 1, 'prod_trident_menta.png', 16, 32),
('7622210300010', 'PROD_HALLS_MENTA', 'Pastillas Halls Menta 9s', 'Pastillas Halls Menta 9s (25 g) - Caramelos, Gomas y Picosos', '25 g', 9.00, 13.50, 32, 8, 1, 'prod_halls_menta.png', 16, 32),
('7622210300027', 'PROD_HALLS_MIEL', 'Pastillas Halls Miel Limón 9s', 'Pastillas Halls Miel Limón 9s (25 g) - Caramelos, Gomas y Picosos', '25 g', 9.00, 13.50, 28, 8, 1, 'prod_halls_miel.png', 16, 32),
('7501026004623', 'PROD_ROSA_VENUS', 'Jabón de Tocador Rosa Venus 100g', 'Jabón de Tocador Rosa Venus 100g (100 g) - Jabones, Shampoo y Desodorantes', '100 g', 10.00, 14.00, 30, 8, 1, 'jabon_rosa_venus.jpg', 17, 33),
('7501025400019', 'PROD_JABON_ZEST_135', 'Jabón Corporal Zest Aqua 135g', 'Jabón Corporal Zest Aqua 135g (135 g) - Jabones, Shampoo y Desodorantes', '135 g', 16.00, 22.00, 20, 5, 1, 'prod_jabon_zest_135.png', 17, 33),
('7501005116015', 'PROD_JABON_DOVE_135', 'Jabón Humectante Dove Original 135g', 'Jabón Humectante Dove Original 135g (135 g) - Jabones, Shampoo y Desodorantes', '135 g', 24.00, 33.00, 16, 4, 1, 'prod_jabon_dove_135.png', 17, 33),
('7509546000015', 'PROD_JABON_PALMOLIVE', 'Jabón Palmolive Naturals Avena 120g', 'Jabón Palmolive Naturals Avena 120g (120 g) - Jabones, Shampoo y Desodorantes', '120 g', 15.00, 21.00, 18, 5, 1, 'prod_jabon_palmolive.png', 17, 33),
('7500435019507', 'PROD_SHAMPOO_HS_375', 'Shampoo Head & Shoulders Limpieza 375ml', 'Shampoo Head & Shoulders Limpieza 375ml (375 ml) - Jabones, Shampoo y Desodorantes', '375 ml', 58.00, 76.00, 12, 3, 1, 'prod_shampoo_hs_375.png', 17, 33),
('7501005116503', 'PROD_SHAMPOO_SEDAL_340', 'Shampoo Sedal Rizos Definidos 340ml', 'Shampoo Sedal Rizos Definidos 340ml (340 ml) - Jabones, Shampoo y Desodorantes', '340 ml', 42.00, 56.00, 14, 4, 1, 'prod_shampoo_sedal_340.png', 17, 33),
('7509546010014', 'PROD_SHAMPOO_CAPRICE', 'Shampoo Caprice Naturals Manzana 750ml', 'Shampoo Caprice Naturals Manzana 750ml (750 ml) - Jabones, Shampoo y Desodorantes', '750 ml', 44.00, 59.00, 12, 4, 1, 'prod_shampoo_caprice.png', 17, 33),
('7501005117012', 'PROD_DESOD_REXONA_MEN', 'Desodorante Rexona Men Aerosol 150ml', 'Desodorante Rexona Men Aerosol 150ml (150 ml) - Jabones, Shampoo y Desodorantes', '150 ml', 46.00, 62.00, 14, 4, 1, 'prod_desod_rexona_men.png', 17, 33),
('7501005117029', 'PROD_DESOD_DOVE_FEM', 'Desodorante Dove Roll-On Original 50ml', 'Desodorante Dove Roll-On Original 50ml (50 ml) - Jabones, Shampoo y Desodorantes', '50 ml', 38.00, 51.00, 14, 4, 1, 'prod_desod_dove_fem.png', 17, 33),
('7501026005019', 'PROD_DESOD_OBO_BARRA', 'Desodorante Stefano Black Barra 55g', 'Desodorante Stefano Black Barra 55g (55 g) - Jabones, Shampoo y Desodorantes', '55 g', 34.00, 46.00, 12, 4, 1, 'prod_desod_obo_barra.png', 17, 33),
('7509546051239', 'PROD_COLGATE', 'Crema Dental Colgate Triple Acción 75ml', 'Crema Dental Colgate Triple Acción 75ml (75 ml) - Cuidado Bucal y Afeitado', '75 ml', 17.50, 24.00, 18, 5, 1, 'colgate_triple.jpg', 17, 34),
('7509546051246', 'PROD_COLGATE_MAX_100', 'Crema Dental Colgate Máxima Protección 100ml', 'Crema Dental Colgate Máxima Protección 100ml (100 ml) - Cuidado Bucal y Afeitado', '100 ml', 24.00, 33.00, 16, 4, 1, 'prod_colgate_max_100.png', 17, 34),
('7500435100014', 'PROD_CREST_COMPLETA', 'Pasta Dental Crest Complete 100ml', 'Pasta Dental Crest Complete 100ml (100 ml) - Cuidado Bucal y Afeitado', '100 ml', 25.00, 34.00, 14, 4, 1, 'prod_crest_completa.png', 17, 34),
('7509546055015', 'PROD_CEPILLO_COLGATE', 'Cepillo Dental Colgate Premier Clean', 'Cepillo Dental Colgate Premier Clean (1 pza) - Cuidado Bucal y Afeitado', '1 pza', 14.00, 20.00, 24, 6, 1, 'prod_cepillo_colgate.png', 17, 34),
('7500435105019', 'PROD_CEPILLO_ORALB', 'Cepillo Dental Oral-B Indicator 35', 'Cepillo Dental Oral-B Indicator 35 (1 pza) - Cuidado Bucal y Afeitado', '1 pza', 22.00, 30.00, 18, 5, 1, 'prod_cepillo_oralb.png', 17, 34),
('7501009001012', 'PROD_ENJUAGUE_LISTERINE', 'Enjuague Bucal Listerine Cool Mint 250ml', 'Enjuague Bucal Listerine Cool Mint 250ml (250 ml) - Cuidado Bucal y Afeitado', '250 ml', 48.00, 64.00, 10, 3, 1, 'prod_enjuague_listerine.png', 17, 34),
('7500435110013', 'PROD_RASTRILLO_GILLETTE', 'Rastrillo Gillette Prestobarba 3 (2 pzas)', 'Rastrillo Gillette Prestobarba 3 (2 pzas) (2 pzas) - Cuidado Bucal y Afeitado', '2 pzas', 38.00, 52.00, 14, 4, 1, 'prod_rastrillo_gillette.png', 17, 34),
('7501014000016', 'PROD_RASTRILLO_BIC_1', 'Rastrillo Bic Confort 2 Hojas', 'Rastrillo Bic Confort 2 Hojas (1 pza) - Cuidado Bucal y Afeitado', '1 pza', 10.00, 14.50, 30, 8, 1, 'prod_rastrillo_bic_1.png', 17, 34),
('7501017300011', 'PROD_KLEENEX_BOLSILLO', 'Pañuelos Kleenex Bolsillo 10 pzas', 'Pañuelos Kleenex Bolsillo 10 pzas (1 paq) - Cuidado Bucal y Afeitado', '1 paq', 6.00, 9.50, 30, 8, 1, 'prod_kleenex_bolsillo.png', 17, 34),
('7501017310010', 'PROD_TOALLAS_SABA_10', 'Toallas Femeninas Saba Buenas Noches 10 pzas', 'Toallas Femeninas Saba Buenas Noches 10 pzas (10 pzas) - Cuidado Bucal y Afeitado', '10 pzas', 28.00, 38.00, 16, 4, 1, 'prod_toallas_saba_10.png', 17, 34),
('7501026000014', 'PROD_JABON_ZOTE', 'Jabón de Lavandería Zote Rosa 400g', 'Jabón de Lavandería Zote Rosa 400g (400 g) - Detergentes y Suavizantes', '400 g', 18.00, 24.00, 20, 6, 1, 'jabon_zote.jpg', 18, 35),
('7501026000021', 'PROD_JABON_ZOTE_BLA', 'Jabón de Lavandería Zote Blanco 400g', 'Jabón de Lavandería Zote Blanco 400g (400 g) - Detergentes y Suavizantes', '400 g', 18.00, 24.00, 16, 5, 1, 'prod_jabon_zote_bla.png', 18, 35),
('7501026001516', 'PROD_DET_ROMA_1KG', 'Detergente en Polvo Roma 1kg', 'Detergente en Polvo Roma 1kg (1 kg) - Detergentes y Suavizantes', '1 kg', 32.00, 42.00, 18, 5, 1, 'prod_det_roma_1kg.png', 18, 35),
('7501026001523', 'PROD_DET_FOCA_1KG', 'Detergente Biodegradable Foca 1kg', 'Detergente Biodegradable Foca 1kg (1 kg) - Detergentes y Suavizantes', '1 kg', 34.00, 45.00, 16, 5, 1, 'prod_det_foca_1kg.png', 18, 35),
('7500435120012', 'PROD_DET_ARIEL_800', 'Detergente Ariel Doble Poder 800g', 'Detergente Ariel Doble Poder 800g (800 g) - Detergentes y Suavizantes', '800 g', 36.00, 48.00, 14, 4, 1, 'prod_det_ariel_800.png', 18, 35),
('7500435120029', 'PROD_DET_ACE_800', 'Detergente Ace Limpieza 800g', 'Detergente Ace Limpieza 800g (800 g) - Detergentes y Suavizantes', '800 g', 34.00, 45.00, 14, 4, 1, 'prod_det_ace_800.png', 18, 35),
('7501007500012', 'PROD_DET_MAS_COLOR', 'Detergente Líquido Más Color 1L', 'Detergente Líquido Más Color 1L (1 L) - Detergentes y Suavizantes', '1 L', 44.00, 58.00, 12, 4, 1, 'prod_det_mas_color.png', 18, 35),
('7509546020013', 'PROD_SUAVITEL_850', 'Suavizante Suavitel Fresca Primavera 850ml', 'Suavizante Suavitel Fresca Primavera 850ml (850 ml) - Detergentes y Suavizantes', '850 ml', 26.00, 35.00, 16, 5, 1, 'prod_suavitel_850.png', 18, 35),
('7500435125017', 'PROD_DOWNY_750', 'Suavizante Downy Libre Enjuague 750ml', 'Suavizante Downy Libre Enjuague 750ml (750 ml) - Detergentes y Suavizantes', '750 ml', 38.00, 50.00, 12, 4, 1, 'prod_downy_750.png', 18, 35),
('7501026001530', 'PROD_BLANCA_NIEVES', 'Detergente Blanca Nieves 500g', 'Detergente Blanca Nieves 500g (500 g) - Detergentes y Suavizantes', '500 g', 17.00, 23.00, 18, 5, 1, 'prod_blanca_nieves.png', 18, 35);
GO

INSERT INTO Productos (codigo_barras, codigo_qr, nombre, descripcion, contenido_neto, precio_compra, precio_venta, stock_actual, stock_minimo, estado, imagen, id_categoria, id_subcategoria) VALUES
('7501025405113', 'PROD_CLORALEX', 'Blanqueador Cloralex El Rendidor 1L', 'Blanqueador Cloralex El Rendidor 1L (1 L) - Cloro, Desinfectantes y Trastes', '1 L', 17.00, 23.00, 16, 5, 1, 'cloralex.jpg', 18, 36),
('7501025405205', 'PROD_PINOL_1L', 'Limpiador Desinfectante Pinol Original 1L', 'Limpiador Desinfectante Pinol Original 1L (1 L) - Cloro, Desinfectantes y Trastes', '1 L', 26.00, 35.00, 16, 5, 1, 'prod_pinol_1l.png', 18, 36),
('7509546030012', 'PROD_FABULOSO_LAV', 'Limpiador Fabuloso Lavanda 1L', 'Limpiador Fabuloso Lavanda 1L (1 L) - Cloro, Desinfectantes y Trastes', '1 L', 24.00, 33.00, 18, 5, 1, 'prod_fabuloso_lav.png', 18, 36),
('7509546030029', 'PROD_FABULOSO_MAR', 'Limpiador Fabuloso Frescura Mar 1L', 'Limpiador Fabuloso Frescura Mar 1L (1 L) - Cloro, Desinfectantes y Trastes', '1 L', 24.00, 33.00, 16, 5, 1, 'prod_fabuloso_mar.png', 18, 36),
('7509546040011', 'PROD_AXION_LIMON_750', 'Lavatrastes Líquido Axion Limón 750ml', 'Lavatrastes Líquido Axion Limón 750ml (750 ml) - Cloro, Desinfectantes y Trastes', '750 ml', 32.00, 43.00, 14, 4, 1, 'prod_axion_limon_750.png', 18, 36),
('7500435130011', 'PROD_SALVO_LIMON_900', 'Lavatrastes Líquido Salvo Limón 900ml', 'Lavatrastes Líquido Salvo Limón 900ml (900 ml) - Cloro, Desinfectantes y Trastes', '900 ml', 38.00, 50.00, 14, 4, 1, 'prod_salvo_limon_900.png', 18, 36),
('7509546040028', 'PROD_AXION_PASTA', 'Lavatrastes Pasta Axion Limón 400g', 'Lavatrastes Pasta Axion Limón 400g (400 g) - Cloro, Desinfectantes y Trastes', '400 g', 22.00, 30.00, 16, 4, 1, 'prod_axion_pasta.png', 18, 36),
('051141335018', 'PROD_FIBRA_SCOTCH', 'Fibra Esponja Scotch-Brite Cero Rayas', 'Fibra Esponja Scotch-Brite Cero Rayas (1 pza) - Cloro, Desinfectantes y Trastes', '1 pza', 16.00, 22.00, 22, 6, 1, 'prod_fibra_scotch.png', 18, 36),
('7501032910016', 'PROD_PATO_PURIFIC', 'Limpiador Sanitario Pato Purific 500ml', 'Limpiador Sanitario Pato Purific 500ml (500 ml) - Cloro, Desinfectantes y Trastes', '500 ml', 28.00, 38.00, 12, 4, 1, 'prod_pato_purific.png', 18, 36),
('7501032920015', 'PROD_RAID_CASA_JARDIN', 'Insecticida Raid Casa y Jardín 400ml', 'Insecticida Raid Casa y Jardín 400ml (400 ml) - Cloro, Desinfectantes y Trastes', '400 ml', 62.00, 82.00, 10, 3, 1, 'prod_raid_casa_jardin.png', 18, 36),
('7501017320019', 'PROD_PETALO_4R', 'Papel Higiénico Pétalo Rendimax 4 Rollos', 'Papel Higiénico Pétalo Rendimax 4 Rollos (4 rollos) - Papel Higiénico y Servilletas', '4 rollos', 26.00, 35.00, 20, 6, 1, 'prod_petalo_4r.png', 19, 37),
('7501035900012', 'PROD_REGIO_4R', 'Papel Higiénico Regio Luxury 4 Rollos', 'Papel Higiénico Regio Luxury 4 Rollos (4 rollos) - Papel Higiénico y Servilletas', '4 rollos', 32.00, 43.00, 16, 5, 1, 'prod_regio_4r.png', 19, 37),
('7501017320026', 'PROD_SUAVEL_4R', 'Papel Higiénico Suavel Manzanilla 4 Rollos', 'Papel Higiénico Suavel Manzanilla 4 Rollos (4 rollos) - Papel Higiénico y Servilletas', '4 rollos', 22.00, 30.00, 22, 6, 1, 'prod_suavel_4r.png', 19, 37),
('7501035900029', 'PROD_ELITE_4R', 'Papel Higiénico Elite Ultra Suave 4 Rollos', 'Papel Higiénico Elite Ultra Suave 4 Rollos (4 rollos) - Papel Higiénico y Servilletas', '4 rollos', 29.00, 39.00, 16, 5, 1, 'prod_elite_4r.png', 19, 37),
('7501943400018', 'PROD_VOGUE_4R', 'Papel Higiénico Vogue Aroma 4 Rollos', 'Papel Higiénico Vogue Aroma 4 Rollos (4 rollos) - Papel Higiénico y Servilletas', '4 rollos', 24.00, 33.00, 18, 5, 1, 'prod_vogue_4r.png', 19, 37),
('7501035910011', 'PROD_SERVILLETAS_ELITE', 'Servilletas Elite 200 Hojas', 'Servilletas Elite 200 Hojas (200 pzas) - Papel Higiénico y Servilletas', '200 pzas', 19.00, 26.00, 20, 6, 1, 'prod_servilletas_elite.png', 19, 37),
('7501017330018', 'PROD_SERVILLETAS_PET', 'Servilletas Pétalo Clásicas 180 Hojas', 'Servilletas Pétalo Clásicas 180 Hojas (180 pzas) - Papel Higiénico y Servilletas', '180 pzas', 18.00, 25.00, 18, 5, 1, 'prod_servilletas_pet.png', 19, 37),
('7501017340017', 'PROD_TOALLAS_PETALO', 'Servo Toallas Cocina Pétalo 1 Rollo', 'Servo Toallas Cocina Pétalo 1 Rollo (1 rollo) - Papel Higiénico y Servilletas', '1 rollo', 22.00, 30.00, 16, 4, 1, 'prod_toallas_petalo.png', 19, 37),
('7501017350016', 'PROD_KLEENEX_CAJA', 'Pañuelos Faciales Kleenex Caja 90 Hojas', 'Pañuelos Faciales Kleenex Caja 90 Hojas (90 hojas) - Papel Higiénico y Servilletas', '90 hojas', 25.00, 34.00, 14, 4, 1, 'prod_kleenex_caja.png', 19, 37),
('7501017320095', 'PROD_PAPEL_INDIVIDUAL', 'Papel Higiénico Individual Suavel', 'Papel Higiénico Individual Suavel (1 rollo) - Papel Higiénico y Servilletas', '1 rollo', 6.50, 10.00, 36, 10, 1, 'prod_papel_individual.png', 19, 37),
('7501234100011', 'PROD_VASOS_REYMA_25', 'Vasos Desechables Reyma #8 (25 pzas)', 'Vasos Desechables Reyma #8 (25 pzas) (25 pzas) - Desechables, Pilas y Encendedores', '25 pzas', 18.00, 25.00, 18, 5, 1, 'prod_vasos_reyma_25.png', 19, 38),
('7501234100028', 'PROD_PLATOS_REYMA_20', 'Platos Desechables Reyma #8 (20 pzas)', 'Platos Desechables Reyma #8 (20 pzas) (20 pzas) - Desechables, Pilas y Encendedores', '20 pzas', 20.00, 28.00, 16, 5, 1, 'prod_platos_reyma_20.png', 19, 38),
('010900001015', 'PROD_ALUMINIO_REYNOLDS', 'Papel Aluminio Reynolds 7.6m', 'Papel Aluminio Reynolds 7.6m (7.6 m) - Desechables, Pilas y Encendedores', '7.6 m', 32.00, 44.00, 12, 4, 1, 'prod_aluminio_reynolds.png', 19, 38),
('7501234200018', 'PROD_BOLSAS_BASURA', 'Bolsas para Basura Grandes 10 pzas', 'Bolsas para Basura Grandes 10 pzas (10 pzas) - Desechables, Pilas y Encendedores', '10 pzas', 22.00, 30.00, 16, 5, 1, 'prod_bolsas_basura.png', 19, 38),
('041333001012', 'PROD_PILAS_DURACELL_AA', 'Pilas Duracell Alcalinas AA (2 pzas)', 'Pilas Duracell Alcalinas AA (2 pzas) (2 pzas) - Desechables, Pilas y Encendedores', '2 pzas', 38.00, 52.00, 15, 4, 1, 'prod_pilas_duracell_aa.png', 19, 38),
('041333001029', 'PROD_PILAS_DURACELL_AAA', 'Pilas Duracell Alcalinas AAA (2 pzas)', 'Pilas Duracell Alcalinas AAA (2 pzas) (2 pzas) - Desechables, Pilas y Encendedores', '2 pzas', 38.00, 52.00, 14, 4, 1, 'prod_pilas_duracell_aaa.png', 19, 38),
('039800010018', 'PROD_PILAS_ENERGIZER_AA', 'Pilas Energizer Max AA (2 pzas)', 'Pilas Energizer Max AA (2 pzas) (2 pzas) - Desechables, Pilas y Encendedores', '2 pzas', 34.00, 46.00, 14, 4, 1, 'prod_pilas_energizer_aa.png', 19, 38),
('070330600010', 'PROD_ENCENDEDOR_BIC', 'Encendedor Bic Clásico Grande', 'Encendedor Bic Clásico Grande (1 pza) - Desechables, Pilas y Encendedores', '1 pza', 14.00, 20.00, 30, 8, 1, 'prod_encendedor_bic.png', 19, 38),
('7501034500011', 'PROD_CERILLOS_TALISMAN', 'Cerillos Talismán Caja 50 Luces', 'Cerillos Talismán Caja 50 Luces (1 caja) - Desechables, Pilas y Encendedores', '1 caja', 4.00, 7.00, 40, 10, 1, 'prod_cerillos_talisman.png', 19, 38),
('7501014510010', 'PROD_PLUMA_BIC_AZUL', 'Bolígrafo Bic Punto Mediano Azul', 'Bolígrafo Bic Punto Mediano Azul (1 pza) - Desechables, Pilas y Encendedores', '1 pza', 6.00, 10.00, 30, 8, 1, 'prod_pluma_bic_azul.png', 19, 38),
('7501943410017', 'PROD_HUGGIES_CH_14', 'Pañales Huggies Ultraconfort Et.3 (14s)', 'Pañales Huggies Ultraconfort Et.3 (14s) (14 pzas) - Pañales y Toallitas para Bebé', '14 pzas', 64.00, 85.00, 10, 3, 1, 'prod_huggies_ch_14.png', 20, 39),
('7501017360015', 'PROD_KLEENBEBE_G_14', 'Pañales KleenBebé Suavelastic Et.4 (14s)', 'Pañales KleenBebé Suavelastic Et.4 (14s) (14 pzas) - Pañales y Toallitas para Bebé', '14 pzas', 58.00, 78.00, 12, 3, 1, 'prod_kleenbebe_g_14.png', 20, 39),
('7501017360022', 'PROD_CHICOLASTIC_14', 'Pañales Chicolastic Classic Et.3 (14s)', 'Pañales Chicolastic Classic Et.3 (14s) (14 pzas) - Pañales y Toallitas para Bebé', '14 pzas', 48.00, 65.00, 12, 3, 1, 'prod_chicolastic_14.png', 20, 39),
('7501943420016', 'PROD_TOALLITAS_HUGGIES', 'Toallitas Húmedas Huggies Supreme 80s', 'Toallitas Húmedas Huggies Supreme 80s (80 pzas) - Pañales y Toallitas para Bebé', '80 pzas', 32.00, 44.00, 14, 4, 1, 'prod_toallitas_huggies.png', 20, 39),
('7501017370014', 'PROD_TOALLITAS_KLEENB', 'Toallitas Húmedas KleenBebé 80s', 'Toallitas Húmedas KleenBebé 80s (80 pzas) - Pañales y Toallitas para Bebé', '80 pzas', 28.00, 38.00, 14, 4, 1, 'prod_toallitas_kleenb.png', 20, 39),
('7501058690012', 'PROD_GERBER_MANZANA', 'Papilla Gerber Etapa 2 Manzana 113g', 'Papilla Gerber Etapa 2 Manzana 113g (113 g) - Pañales y Toallitas para Bebé', '113 g', 14.00, 19.50, 20, 5, 1, 'prod_gerber_manzana.png', 20, 39),
('7501058690029', 'PROD_GERBER_PERA', 'Papilla Gerber Etapa 2 Pera 113g', 'Papilla Gerber Etapa 2 Pera 113g (113 g) - Pañales y Toallitas para Bebé', '113 g', 14.00, 19.50, 18, 5, 1, 'prod_gerber_pera.png', 20, 39),
('7501058690036', 'PROD_GERBER_PLATANO', 'Papilla Gerber Etapa 2 Plátano 113g', 'Papilla Gerber Etapa 2 Plátano 113g (113 g) - Pañales y Toallitas para Bebé', '113 g', 14.00, 19.50, 18, 5, 1, 'prod_gerber_platano.png', 20, 39),
('7509546060019', 'PROD_TALCO_MENNEN_100', 'Talco para Bebé Mennen Clásico 100g', 'Talco para Bebé Mennen Clásico 100g (100 g) - Pañales y Toallitas para Bebé', '100 g', 28.00, 38.00, 10, 3, 1, 'prod_talco_mennen_100.png', 20, 39),
('7501009010014', 'PROD_ACEITE_JOHNSON', 'Aceite para Bebé Johnson''s 100ml', 'Aceite para Bebé Johnson''s 100ml (100 ml) - Pañales y Toallitas para Bebé', '100 ml', 34.00, 46.00, 10, 3, 1, 'prod_aceite_johnson.png', 20, 39),
('7506174510017', 'PROD_PEDIGREE_SOBRE_RES', 'Sobre Pedigree Carne de Res 100g', 'Sobre Pedigree Carne de Res 100g (100 g) - Alimento para Mascotas', '100 g', 11.00, 15.50, 28, 8, 1, 'prod_pedigree_sobre_res.png', 20, 40),
('7506174510024', 'PROD_PEDIGREE_SOBRE_POL', 'Sobre Pedigree Pollo Adulto 100g', 'Sobre Pedigree Pollo Adulto 100g (100 g) - Alimento para Mascotas', '100 g', 11.00, 15.50, 26, 8, 1, 'prod_pedigree_sobre_pol.png', 20, 40),
('7506174510031', 'PROD_PEDIGREE_CACHORRO', 'Sobre Pedigree Cachorro Res 100g', 'Sobre Pedigree Cachorro Res 100g (100 g) - Alimento para Mascotas', '100 g', 11.50, 16.00, 20, 6, 1, 'prod_pedigree_cachorro.png', 20, 40),
('7506174511014', 'PROD_PEDIGREE_2KG', 'Croquetas Pedigree Adulto Carne 2kg', 'Croquetas Pedigree Adulto Carne 2kg (2 kg) - Alimento para Mascotas', '2 kg', 108.00, 142.00, 8, 2, 1, 'prod_pedigree_2kg.png', 20, 40),
('7501072200013', 'PROD_DOGCHOW_2KG', 'Croquetas Purina Dog Chow Adulto 2kg', 'Croquetas Purina Dog Chow Adulto 2kg (2 kg) - Alimento para Mascotas', '2 kg', 115.00, 150.00, 8, 2, 1, 'prod_dogchow_2kg.png', 20, 40),
('7506174520016', 'PROD_WHISKAS_SOBRE_SAL', 'Sobre Whiskas Salmón Gato 85g', 'Sobre Whiskas Salmón Gato 85g (85 g) - Alimento para Mascotas', '85 g', 11.00, 15.50, 24, 6, 1, 'prod_whiskas_sobre_sal.png', 20, 40),
('7506174520023', 'PROD_WHISKAS_SOBRE_POL', 'Sobre Whiskas Pollo en Salsa 85g', 'Sobre Whiskas Pollo en Salsa 85g (85 g) - Alimento para Mascotas', '85 g', 11.00, 15.50, 22, 6, 1, 'prod_whiskas_sobre_pol.png', 20, 40),
('7506174521013', 'PROD_WHISKAS_15KG', 'Croquetas Whiskas Carne y Leche 1.5kg', 'Croquetas Whiskas Carne y Leche 1.5kg (1.5 kg) - Alimento para Mascotas', '1.5 kg', 96.00, 128.00, 8, 2, 1, 'prod_whiskas_15kg.png', 20, 40),
('7501072210012', 'PROD_CATCHOW_15KG', 'Croquetas Purina Cat Chow 1.5kg', 'Croquetas Purina Cat Chow 1.5kg (1.5 kg) - Alimento para Mascotas', '1.5 kg', 102.00, 135.00, 8, 2, 1, 'prod_catchow_15kg.png', 20, 40),
('7501072220011', 'PROD_CAMPEON_2KG', 'Croquetas Campeón Perro Adulto 2kg', 'Croquetas Campeón Perro Adulto 2kg (2 kg) - Alimento para Mascotas', '2 kg', 84.00, 112.00, 10, 3, 1, 'prod_campeon_2kg.png', 20, 40);
GO

-- Productos de muestra en nivel de alerta (bajo stock) para reportes e indicadores
UPDATE Productos SET stock_actual = 2 WHERE id_producto IN (5, 29, 77, 155, 244, 319);
UPDATE Productos SET stock_actual = 0 WHERE id_producto IN (118, 388);
GO

-- 7b. Cuentas de Tienda por defecto (clave dueños: 123456 | admin: admin123)
INSERT INTO Cuentas_Tienda (usuario, correo, password_hash, nombre_tienda, slug_tienda, slogan, color_tema, rol, estado) VALUES
('tiendita', 'dueno@tiendita.mx', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 'Tiendita de la Esquina', 'tiendita', 'Verificador Oficial de Precios, Promociones y Lista Virtual', '#10b981', 'DUENO', 1),
('abarrotes', 'ventas@laguadalupe.mx', '8d969eef6ecad3c29a3a629280e686cf0c3f5d5a86aff3ca12020c923adc6c92', 'Abarrotes La Guadalupe', 'abarrotes-la-guadalupe', 'Abarrotes, Lácteos y Ofertas de Tu Colonia', '#0284c7', 'DUENO', 1),
('admin', 'admin@tienditapos.mx', '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 'Tiendita de la Esquina', 'admin-general', 'Administrador General — Acceso a Todas las Tiendas', '#7c3aed', 'ADMIN', 1);
GO

INSERT INTO Tienda_Catalogo (id_cuenta, id_producto, precio_venta, stock_actual, activo)
SELECT 1, id_producto, precio_venta, stock_actual, estado FROM Productos;
INSERT INTO Tienda_Catalogo (id_cuenta, id_producto, precio_venta, stock_actual, activo)
SELECT 2, id_producto, ROUND(precio_venta + 1.00, 2), stock_actual, estado FROM Productos WHERE id_producto <= 120;
INSERT INTO Tienda_Catalogo (id_cuenta, id_producto, precio_venta, stock_actual, activo)
SELECT 3, id_producto, precio_venta, stock_actual, estado FROM Productos;
GO

-- 8. Promociones Activas del Mes
INSERT INTO Promociones (id_cuenta, titulo, descripcion, tipo, descuento_porcentaje, precio_combo, fecha_inicio, fecha_fin, estado) VALUES
(1, '¡Combo Botana + Refresco!', 'Por solo $10 pesos más llévate unas Sabritas Original 45g al comprar tu Coca Cola 600ml', 'COMBO', NULL, 29.00, DATEFROMPARTS(YEAR(GETDATE()), MONTH(GETDATE()), 1), EOMONTH(GETDATE()), 1),
(1, '¡2x1 en Doritos Nacho!', 'Lleva 2 paquetes de Doritos Nacho 58g por el precio de 1', '2X1', 50.00, 18.00, DATEFROMPARTS(YEAR(GETDATE()), MONTH(GETDATE()), 1), EOMONTH(GETDATE()), 1),
(1, '15% de Descuento en Despensa', '15% de descuento directo en Atún Dolores en Agua 140g', 'DESCUENTO', 15.00, 18.70, DATEFROMPARTS(YEAR(GETDATE()), MONTH(GETDATE()), 1), EOMONTH(GETDATE()), 1),
(2, '¡2x1 en Pepsi 1L Guadalupe!', 'Llévate 2 refrescos Pepsi 1L al precio de 1 en Abarrotes La Guadalupe', '2X1', 50.00, 24.00, DATEFROMPARTS(YEAR(GETDATE()), MONTH(GETDATE()), 1), EOMONTH(GETDATE()), 1);
GO

INSERT INTO Promociones_Productos (id_promocion, id_producto)
SELECT 1, id_producto FROM Productos WHERE codigo_qr IN ('PROD_COCA600', 'PROD_SABRITAS_SAL');
INSERT INTO Promociones_Productos (id_promocion, id_producto)
SELECT 2, id_producto FROM Productos WHERE codigo_qr = 'PROD_DORITOS_NACHO';
INSERT INTO Promociones_Productos (id_promocion, id_producto)
SELECT 3, id_producto FROM Productos WHERE codigo_qr = 'PROD_ATUN_DOLORES';
INSERT INTO Promociones_Productos (id_promocion, id_producto)
SELECT 4, id_producto FROM Productos WHERE codigo_qr = 'PROD_PEPSI1L';
GO

-- 9. Cortes de Caja, Ventas Históricas y Devolución de Muestra (para JasperReports)
INSERT INTO Cortes_Caja (fecha_apertura, fecha_cierre, saldo_inicial, total_ventas_sistema, dinero_real_caja, diferencia, estado, observaciones) VALUES
(DATEADD(DAY, -35, GETDATE()), DATEADD(DAY, -35, DATEADD(HOUR, 8, GETDATE())), 350.00, 186.00, 536.00, 0.00, 'CERRADO', 'Turno mes anterior cuadrado'),
(DATEADD(DAY, -2, GETDATE()), DATEADD(DAY, -2, DATEADD(HOUR, 8, GETDATE())), 350.00, 145.50, 495.50, 0.00, 'CERRADO', 'Turno previo cerrado correctamente'),
(GETDATE(), NULL, 350.00, 102.00, NULL, NULL, 'ABIERTO', 'Turno activo del día');
GO

-- Ventas históricas (mes pasado, hace 2 días y hoy)
INSERT INTO Ventas (fecha_hora, subtotal, iva, descuento, total, monto_pagado, cambio, metodo_pago, estado, id_corte) VALUES
(DATEADD(DAY, -35, GETDATE()), 160.34, 25.66, 0.00, 186.00, 200.00, 14.00, 'EFECTIVO', 'COMPLETADA', 1),
(DATEADD(DAY, -2, GETDATE()), 125.43, 20.07, 11.00, 145.50, 150.00, 4.50, 'EFECTIVO', 'DEVUELTA_PARCIAL', 2),
(GETDATE(), 87.93, 14.07, 0.00, 102.00, 102.00, 0.00, 'TRANSFERENCIA', 'COMPLETADA', 3);
GO

INSERT INTO Detalle_Ventas (folio_venta, id_producto, cantidad, cantidad_devuelta, precio_unitario, subtotal) VALUES
(1, 1, 2, 0, 23.00, 46.00),
(1, 7, 4, 0, 19.00, 76.00),
(1, 61, 2, 0, 21.00, 42.00),
(1, 181, 1, 0, 22.00, 22.00),
(2, 7, 2, 0, 19.00, 38.00),
(2, 61, 2, 1, 21.00, 31.00),
(2, 141, 2, 0, 27.50, 55.00),
(2, 101, 1, 0, 21.50, 21.50),
(3, 1, 2, 0, 23.00, 46.00),
(3, 71, 2, 0, 18.00, 36.00),
(3, 101, 1, 0, 20.00, 20.00);
GO

INSERT INTO Devoluciones (folio_venta, fecha_hora, tipo_devolucion, monto_reembolsado, motivo) VALUES
(2, DATEADD(DAY, -2, DATEADD(HOUR, 1, GETDATE())), 'PARCIAL', 21.00, 'Cliente cambió paquete de Sabritas por otro sabor');
GO

INSERT INTO Detalle_Devoluciones (id_devolucion, id_producto, cantidad, precio_unitario, subtotal_reembolsado) VALUES
(1, 61, 1, 21.00, 21.00);
GO

INSERT INTO Movimientos_Inventario (id_producto, tipo_movimiento, cantidad, stock_anterior, stock_nuevo, motivo, folio_venta) VALUES
(1, 'ENTRADA', 22, 0, 22, 'Resurtido inicial Pepsi 1L', NULL),
(1, 'SALIDA_VENTA', 2, 22, 20, 'Venta Ticket #3', 3),
(61, 'DEVOLUCION', 1, 19, 20, 'Devolución parcial Ticket #2', 2);
GO
