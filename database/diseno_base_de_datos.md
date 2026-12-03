# Diseño de Base de Datos - Punto de Venta "Tiendita de la Esquina"
**Materia:** Programación Avanzada y Fundamentos en BD  
**Motor de Base de Datos:** Microsoft SQL Server (T-SQL) - Gestionado en SQL Server Management Studio (SSMS)  
**Arquitectura de Consumo:** JavaFX (Patrón MVC Estilo FIT - UAT) + Módulo Web Ligero de Consulta QR para Clientes

---

## 1. Modelo Conceptual y Entidad-Relación (MER)

### 1.1 Entidades y Relaciones
- **Categorias (1:N) Productos**: Una categoría agrupa a muchos productos (ej. Refrescos, Botanas, Lácteos).
- **Productos (1:N) Detalle_Ventas**: Un producto puede ser vendido en múltiples ventas.
- **Ventas (1:N) Detalle_Ventas**: Una venta contiene uno o muchos productos vendidos.
- **Cortes_Caja (1:N) Ventas**: Un turno o corte de caja agrupa todas las ventas realizadas en ese lapso.
- **Productos (1:N) Movimientos_Inventario**: Cada entrada de proveedor, merma, daño o ajuste de inventario se audita en una bitácora para detectar faltantes o inconsistencias.
- **Ventas (1:N) Movimientos_Inventario**: Una venta puede asociarse opcionalmente a un movimiento de salida por venta.

```mermaid
erDiagram
    CATEGORIAS ||--o{ PRODUCTOS : "agrupa"
    PRODUCTOS ||--o{ DETALLE_VENTAS : "se incluye en"
    VENTAS ||--|{ DETALLE_VENTAS : "contiene"
    CORTES_CAJA ||--o{ VENTAS : "registra"
    PRODUCTOS ||--o{ MOVIMIENTOS_INVENTARIO : "trazabilidad"
    VENTAS ||--o{ MOVIMIENTOS_INVENTARIO : "genera salida"

    CATEGORIAS {
        int id_categoria PK
        varchar nombre
        varchar descripcion
    }

    PRODUCTOS {
        int id_producto PK
        varchar codigo_barras UK
        varchar codigo_qr UK
        varchar nombre
        varchar contenido_neto
        decimal precio_compra
        decimal precio_venta
        int stock_actual
        int stock_minimo
        bit estado
        int id_categoria FK
    }

    CORTES_CAJA {
        int id_corte PK
        datetime fecha_apertura
        datetime fecha_cierre
        decimal saldo_inicial
        decimal total_ventas_sistema
        decimal dinero_real_caja
        decimal diferencia
        varchar estado
        varchar observaciones
    }

    VENTAS {
        int folio PK
        datetime fecha_hora
        decimal total
        decimal monto_pagado
        decimal cambio
        varchar metodo_pago
        int id_corte FK
    }

    DETALLE_VENTAS {
        int id_detalle PK
        int folio_venta FK
        int id_producto FK
        int cantidad
        decimal precio_unitario
        decimal subtotal
    }

    MOVIMIENTOS_INVENTARIO {
        int id_movimiento PK
        int id_producto FK
        varchar tipo_movimiento
        int cantidad
        int stock_anterior
        int stock_nuevo
        datetime fecha_hora
        varchar motivo
        int folio_venta FK
    }
```

---

## 2. Diccionario de Datos

### Tabla: `Categorias`
| Campo | Tipo de Dato | Nulo | Clave | Restricción / Default | Descripción |
| :--- | :--- | :---: | :---: | :--- | :--- |
| `id_categoria` | `INT` | NO | **PK** | `IDENTITY(1,1)` | Identificador único autoincremental |
| `nombre` | `VARCHAR(50)` | NO | **UK** | `UNIQUE` | Nombre de la categoría (ej. Botanas) |
| `descripcion` | `VARCHAR(150)` | SÍ | | | Breve detalle opcional |

### Tabla: `Productos`
| Campo | Tipo de Dato | Nulo | Clave | Restricción / Default | Descripción |
| :--- | :--- | :---: | :---: | :--- | :--- |
| `id_producto` | `INT` | NO | **PK** | `IDENTITY(1,1)` | Identificador interno de producto |
| `codigo_barras` | `VARCHAR(30)` | NO | **UK** | `UNIQUE` | Código de barras físico (EAN-13 / UPC) |
| `codigo_qr` | `VARCHAR(100)` | NO | **UK** | `UNIQUE` | Clave o identificador escaneable por el cliente |
| `nombre` | `VARCHAR(100)` | NO | | | Nombre comercial del producto |
| `descripcion` | `VARCHAR(255)` | SÍ | | | Detalle o especificaciones visibles en QR |
| `contenido_neto`| `VARCHAR(50)` | SÍ | | | Ej. "600 ml", "45 g", "1 Kg" |
| `precio_compra` | `DECIMAL(10,2)`| NO | | `CHECK (precio_compra >= 0)` | Costo de adquisición con proveedor |
| `precio_venta`  | `DECIMAL(10,2)`| NO | | `CHECK (precio_venta >= 0)` | Precio al público |
| `stock_actual`  | `INT` | NO | | `DEFAULT 0, CHECK (stock_actual >= 0)` | Existencia física calculada en tienda |
| `stock_minimo`  | `INT` | NO | | `DEFAULT 5, CHECK (stock_minimo >= 0)` | Umbral de alerta de resurtido |
| `estado`        | `BIT` | NO | | `DEFAULT 1` | 1 = Activo para venta, 0 = Descontinuado |
| `id_categoria`  | `INT` | NO | **FK** | `REFERENCES Categorias(id_categoria)` | Relación con categoría |

> [!IMPORTANT]
> **Decisión de Privacidad en Stock**: El campo `stock_actual` **nunca se expone al cliente** en la página del QR. Al cliente únicamente se le muestra si el producto está `"Disponible"` o `"Temporalmente agotado"` para proteger al dueño ante posibles inconsistencias de merma o robo hormiga.

### Tabla: `Cortes_Caja`
| Campo | Tipo de Dato | Nulo | Clave | Restricción / Default | Descripción |
| :--- | :--- | :---: | :---: | :--- | :--- |
| `id_corte` | `INT` | NO | **PK** | `IDENTITY(1,1)` | Identificador del corte de turno/día |
| `fecha_apertura` | `DATETIME` | NO | | `DEFAULT GETDATE()` | Momento en que se abre la caja |
| `fecha_cierre` | `DATETIME` | SÍ | | | Momento en que se liquida el corte |
| `saldo_inicial` | `DECIMAL(10,2)` | NO | | `DEFAULT 0.00` | Fondo para cambio con el que se inicia |
| `total_ventas_sistema` | `DECIMAL(10,2)` | NO | | `DEFAULT 0.00` | Total sumado de las ventas del sistema |
| `dinero_real_caja` | `DECIMAL(10,2)` | SÍ | | | Efectivo real contado físicamente al cerrar |
| `diferencia` | `DECIMAL(10,2)` | SÍ | | | Dinero real vs (Saldo inicial + Ventas) |
| `estado` | `VARCHAR(20)` | NO | | `CHECK (estado IN ('ABIERTO', 'CERRADO'))` | Estado del corte |
| `observaciones` | `VARCHAR(255)` | SÍ | | | Notas del dueño o cajero |

### Tabla: `Ventas`
| Campo | Tipo de Dato | Nulo | Clave | Restricción / Default | Descripción |
| :--- | :--- | :---: | :---: | :--- | :--- |
| `folio` | `INT` | NO | **PK** | `IDENTITY(1,1)` | Número de ticket de venta |
| `fecha_hora` | `DATETIME` | NO | | `DEFAULT GETDATE()` | Fecha y hora de cobro |
| `total` | `DECIMAL(10,2)` | NO | | `CHECK (total >= 0)` | Monto final de la venta |
| `monto_pagado` | `DECIMAL(10,2)` | NO | | `CHECK (monto_pagado >= total)` | Monto recibido del cliente |
| `cambio` | `DECIMAL(10,2)` | NO | | `DEFAULT 0.00` | Dinero devuelto al cliente |
| `metodo_pago` | `VARCHAR(20)` | NO | | `CHECK IN ('EFECTIVO', 'TRANSFERENCIA')` | Forma de cobro |
| `id_corte` | `INT` | NO | **FK** | `REFERENCES Cortes_Caja(id_corte)` | Corte al que pertenece esta venta |

### Tabla: `Detalle_Ventas`
| Campo | Tipo de Dato | Nulo | Clave | Restricción / Default | Descripción |
| :--- | :--- | :---: | :---: | :--- | :--- |
| `id_detalle` | `INT` | NO | **PK** | `IDENTITY(1,1)` | Identificador del renglón de venta |
| `folio_venta` | `INT` | NO | **FK** | `REFERENCES Ventas(folio) ON DELETE CASCADE`| Ticket asociado |
| `id_producto` | `INT` | NO | **FK** | `REFERENCES Productos(id_producto)` | Producto vendido |
| `cantidad` | `INT` | NO | | `CHECK (cantidad > 0)` | Unidades vendidas |
| `precio_unitario` | `DECIMAL(10,2)` | NO | | `CHECK (precio_unitario >= 0)` | Precio al que se vendió en ese momento |
| `subtotal` | `DECIMAL(10,2)` | NO | | Columna calculada: `(cantidad * precio_unitario)` | Importe por renglón |

### Tabla: `Movimientos_Inventario`
| Campo | Tipo de Dato | Nulo | Clave | Restricción / Default | Descripción |
| :--- | :--- | :---: | :---: | :--- | :--- |
| `id_movimiento` | `INT` | NO | **PK** | `IDENTITY(1,1)` | Identificador del movimiento de stock |
| `id_producto` | `INT` | NO | **FK** | `REFERENCES Productos(id_producto)` | Producto afectado |
| `tipo_movimiento` | `VARCHAR(20)` | NO | | `CHECK IN ('ENTRADA', 'SALIDA_VENTA', 'MERMA_ROBO', 'AJUSTE_INVENTARIO')` | Naturaleza del movimiento |
| `cantidad` | `INT` | NO | | `CHECK (cantidad > 0)` | Piezas que entran o salen |
| `stock_anterior` | `INT` | NO | | | Existencia previa al movimiento |
| `stock_nuevo` | `INT` | NO | | | Existencia posterior al movimiento |
| `fecha_hora` | `DATETIME` | NO | | `DEFAULT GETDATE()` | Momento del movimiento |
| `motivo` | `VARCHAR(255)` | SÍ | | | Razón (ej. "Caducado", "Recepción Bimbo") |
| `folio_venta` | `INT` | SÍ | **FK** | `REFERENCES Ventas(folio)` | Opcional, si derivó de una venta |

---

## 3. Script SQL Completo para SQL Server (SSMS)

```sql
-- ========================================================
-- PROYECTO INTEGRADOR: PUNTO DE VENTA "TIENDITA DE LA ESQUINA"
-- MOTOR: Microsoft SQL Server (Transact-SQL)
-- ========================================================

-- 1. Crear Base de Datos
IF NOT EXISTS (SELECT name FROM sys.databases WHERE name = N'TienditaPOS')
BEGIN
    CREATE DATABASE TienditaPOS;
END
GO

USE TienditaPOS;
GO

-- 2. Eliminar tablas previas en orden inverso de dependencias si existen
IF OBJECT_ID('dbo.Movimientos_Inventario', 'U') IS NOT NULL DROP TABLE dbo.Movimientos_Inventario;
IF OBJECT_ID('dbo.Detalle_Ventas', 'U') IS NOT NULL DROP TABLE dbo.Detalle_Ventas;
IF OBJECT_ID('dbo.Ventas', 'U') IS NOT NULL DROP TABLE dbo.Ventas;
IF OBJECT_ID('dbo.Cortes_Caja', 'U') IS NOT NULL DROP TABLE dbo.Cortes_Caja;
IF OBJECT_ID('dbo.Productos', 'U') IS NOT NULL DROP TABLE dbo.Productos;
IF OBJECT_ID('dbo.Categorias', 'U') IS NOT NULL DROP TABLE dbo.Categorias;
GO

-- 3. Creación de Tablas Principales

CREATE TABLE Categorias (
    id_categoria INT IDENTITY(1,1) PRIMARY KEY,
    nombre VARCHAR(50) NOT NULL UNIQUE,
    descripcion VARCHAR(150) NULL
);
GO

CREATE TABLE Productos (
    id_producto INT IDENTITY(1,1) PRIMARY KEY,
    codigo_barras VARCHAR(30) NOT NULL UNIQUE,
    codigo_qr VARCHAR(100) NOT NULL UNIQUE,
    nombre VARCHAR(100) NOT NULL,
    descripcion VARCHAR(255) NULL,
    contenido_neto VARCHAR(50) NULL,
    precio_compra DECIMAL(10,2) NOT NULL CHECK (precio_compra >= 0),
    precio_venta DECIMAL(10,2) NOT NULL CHECK (precio_venta >= 0),
    stock_actual INT NOT NULL DEFAULT 0 CHECK (stock_actual >= 0),
    stock_minimo INT NOT NULL DEFAULT 5 CHECK (stock_minimo >= 0),
    estado BIT NOT NULL DEFAULT 1,
    id_categoria INT NOT NULL,
    CONSTRAINT FK_Productos_Categorias FOREIGN KEY (id_categoria) 
        REFERENCES Categorias(id_categoria)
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
    total DECIMAL(10,2) NOT NULL DEFAULT 0.00 CHECK (total >= 0),
    monto_pagado DECIMAL(10,2) NOT NULL,
    cambio DECIMAL(10,2) NOT NULL DEFAULT 0.00,
    metodo_pago VARCHAR(20) NOT NULL DEFAULT 'EFECTIVO' CHECK (metodo_pago IN ('EFECTIVO', 'TRANSFERENCIA')),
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
    precio_unitario DECIMAL(10,2) NOT NULL CHECK (precio_unitario >= 0),
    subtotal AS (cantidad * precio_unitario) PERSISTED,
    CONSTRAINT FK_Detalle_Venta FOREIGN KEY (folio_venta) 
        REFERENCES Ventas(folio) ON DELETE CASCADE,
    CONSTRAINT FK_Detalle_Producto FOREIGN KEY (id_producto) 
        REFERENCES Productos(id_producto)
);
GO

CREATE TABLE Movimientos_Inventario (
    id_movimiento INT IDENTITY(1,1) PRIMARY KEY,
    id_producto INT NOT NULL,
    tipo_movimiento VARCHAR(20) NOT NULL CHECK (tipo_movimiento IN ('ENTRADA', 'SALIDA_VENTA', 'MERMA_ROBO', 'AJUSTE_INVENTARIO')),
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
```

---

## 4. Vistas SQL (Views) Adaptadas al Estilo del Coordinador

El coordinador exige no colocar sentencias `JOIN` complejas dentro de Java, sino invocar consultas preparadas en la base de datos con `bd.consultar("NombreVista", "*", "Condicion")`. 

Creamos las 5 Vistas clave:

```sql
-- 4.1 Vista de Productos para el Punto de Venta del Dueño
IF OBJECT_ID('dbo.VistaProductosPOS', 'V') IS NOT NULL DROP VIEW dbo.VistaProductosPOS;
GO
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
    p.descripcion
FROM Productos p
INNER JOIN Categorias c ON p.id_categoria = c.id_categoria;
GO

-- 4.2 Vista Pública para el Cliente (Escaneo del Código QR)
-- NOTA: No muestra el número de stock_actual, solo un estado amigable.
IF OBJECT_ID('dbo.VistaConsultaClienteQR', 'V') IS NOT NULL DROP VIEW dbo.VistaConsultaClienteQR;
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
    END AS disponibilidad
FROM Productos p
INNER JOIN Categorias c ON p.id_categoria = c.id_categoria;
GO

-- 4.3 Vista de Ventas Detalladas
IF OBJECT_ID('dbo.VistaVentasDetalladas', 'V') IS NOT NULL DROP VIEW dbo.VistaVentasDetalladas;
GO
CREATE VIEW VistaVentasDetalladas AS
SELECT 
    v.folio,
    v.fecha_hora,
    v.metodo_pago,
    p.nombre AS producto,
    c.nombre AS categoria,
    d.cantidad,
    d.precio_unitario,
    d.subtotal,
    v.total AS total_ticket,
    v.id_corte
FROM Ventas v
INNER JOIN Detalle_Ventas d ON v.folio = d.folio_venta
INNER JOIN Productos p ON d.id_producto = p.id_producto
INNER JOIN Categorias c ON p.id_categoria = c.id_categoria;
GO

-- 4.4 Vista de Auditoría de Inconsistencias y Mermas (Para el Dueño)
IF OBJECT_ID('dbo.VistaAuditoriaInventario', 'V') IS NOT NULL DROP VIEW dbo.VistaAuditoriaInventario;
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
    (m.cantidad * p.precio_compra) AS costo_perdida_estimada,
    m.motivo,
    m.folio_venta
FROM Movimientos_Inventario m
INNER JOIN Productos p ON m.id_producto = p.id_producto;
GO

-- 4.5 Vista de Resumen del Corte de Caja
IF OBJECT_ID('dbo.VistaResumenCortes', 'V') IS NOT NULL DROP VIEW dbo.VistaResumenCortes;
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
```

---

## 5. Inserción de Datos Muestra para Pruebas

```sql
USE TienditaPOS;
GO

-- Insertar Categorías
INSERT INTO Categorias (nombre, descripcion) VALUES 
('Refrescos y Bebidas', 'Aguas, jugos, sodas frías y embotellados'),
('Botanas y Frituras', 'Papas, cacahuates, frituras de maíz y totopos'),
('Galletas y Pan Dulce', 'Empaquetados Bimbo, Gamesa, Marinela'),
('Lácteos y Derivados', 'Leche, crema, queso fresco, mantequilla'),
('Enlatados y Despensa', 'Atún, frijoles refritos, sopas instantáneas');
GO

-- Insertar Productos Muestra con Códigos de Barras y QR
INSERT INTO Productos 
(codigo_barras, codigo_qr, nombre, descripcion, contenido_neto, precio_compra, precio_venta, stock_actual, stock_minimo, estado, id_categoria)
VALUES
('7501055365440', 'PROD_COCA600', 'Coca Cola Original', 'Refresco de cola regular bien frío', '600 ml', 14.50, 19.00, 24, 6, 1, 1),
('7501000111204', 'PROD_SABRITAS_SAL', 'Papas Sabritas Original con Sal', 'Papas fritas clásicas en bolsa amarilla', '45 g', 15.00, 21.00, 15, 5, 1, 2),
('7501011115680', 'PROD_DORITOS_NACHO', 'Doritos Nacho', 'Totopos de maíz sabor queso nacho y chile', '58 g', 14.00, 20.00, 18, 5, 1, 2),
('7501000153105', 'PROD_CHOKIS', 'Galletas Chokis con Chispas', 'Galletas crujientes con chispas de chocolate', '76 g', 13.50, 18.50, 10, 4, 1, 3),
('7501020511527', 'PROD_LECHE_LALA_ENT', 'Leche Lala Entera UHT', 'Leche ultrapasteurizada 100% pura de vaca', '1 Litro', 23.00, 28.50, 8, 3, 1, 4),
('7501045401318', 'PROD_ATUN_DOLORES', 'Atún Dolores en Agua', 'Lomo de atún aleta amarilla en lata abre fácil', '140 g', 17.00, 23.00, 20, 6, 1, 5);
GO

-- Apertura del Primer Corte de Caja de Prueba
INSERT INTO Cortes_Caja (saldo_inicial, total_ventas_sistema, estado, observaciones)
VALUES (350.00, 0.00, 'ABIERTO', 'Fondo de apertura para cambio turno matutino');
GO

-- Registrar Entrada de Inventario Inicial
INSERT INTO Movimientos_Inventario (id_producto, tipo_movimiento, cantidad, stock_anterior, stock_nuevo, motivo)
VALUES 
(1, 'ENTRADA', 24, 0, 24, 'Inventario inicial apertura'),
(2, 'ENTRADA', 15, 0, 15, 'Inventario inicial apertura'),
(3, 'ENTRADA', 18, 0, 18, 'Inventario inicial apertura');
GO
```

---

## 6. Procedimientos Almacenados / Lógica Transaccional

Para garantizar que cada venta descuente automáticamente el stock y registre la salida en la bitácora sin dejar cabos sueltos, se define el procedimiento de registro de ticket:

```sql
IF OBJECT_ID('dbo.sp_RegistrarVenta', 'P') IS NOT NULL DROP PROCEDURE dbo.sp_RegistrarVenta;
GO
CREATE PROCEDURE sp_RegistrarVenta
    @monto_pagado DECIMAL(10,2),
    @metodo_pago VARCHAR(20),
    @id_corte INT,
    @folio_generado INT OUTPUT
AS
BEGIN
    SET NOCOUNT ON;
    BEGIN TRANSACTION;
    BEGIN TRY
        -- Insertar encabezado de venta con total temporal en 0
        INSERT INTO Ventas (total, monto_pagado, cambio, metodo_pago, id_corte)
        VALUES (0.00, @monto_pagado, 0.00, @metodo_pago, @id_corte);
        
        SET @folio_generado = SCOPE_IDENTITY();
        COMMIT TRANSACTION;
    END TRY
    BEGIN CATCH
        ROLLBACK TRANSACTION;
        THROW;
    END CATCH
END;
GO

-- Procedimiento para agregar renglón de detalle y descontar inventario
IF OBJECT_ID('dbo.sp_AgregarDetalleVenta', 'P') IS NOT NULL DROP PROCEDURE dbo.sp_AgregarDetalleVenta;
GO
CREATE PROCEDURE sp_AgregarDetalleVenta
    @folio_venta INT,
    @id_producto INT,
    @cantidad INT
AS
BEGIN
    SET NOCOUNT ON;
    BEGIN TRANSACTION;
    BEGIN TRY
        DECLARE @precio_unitario DECIMAL(10,2);
        DECLARE @stock_actual INT;

        SELECT @precio_unitario = precio_venta, @stock_actual = stock_actual 
        FROM Productos WHERE id_producto = @id_producto;

        IF @stock_actual < @cantidad
        BEGIN
            RAISERROR('Stock insuficiente para realizar la venta.', 16, 1);
            ROLLBACK TRANSACTION;
            RETURN;
        END

        -- Insertar renglón
        INSERT INTO Detalle_Ventas (folio_venta, id_producto, cantidad, precio_unitario)
        VALUES (@folio_venta, @id_producto, @cantidad, @precio_unitario);

        -- Descontar stock del producto
        UPDATE Productos 
        SET stock_actual = stock_actual - @cantidad
        WHERE id_producto = @id_producto;

        -- Registrar en bitácora de movimientos
        INSERT INTO Movimientos_Inventario (id_producto, tipo_movimiento, cantidad, stock_anterior, stock_nuevo, motivo, folio_venta)
        VALUES (@id_producto, 'SALIDA_VENTA', @cantidad, @stock_actual, (@stock_actual - @cantidad), 'Salida por ticket de venta', @folio_venta);

        -- Recalcular total del ticket y cambio
        DECLARE @nuevo_total DECIMAL(10,2);
        SELECT @nuevo_total = SUM(subtotal) FROM Detalle_Ventas WHERE folio_venta = @folio_venta;

        UPDATE Ventas 
        SET total = @nuevo_total,
            cambio = (monto_pagado - @nuevo_total)
        WHERE folio = @folio_venta;

        -- Actualizar acumulado en el corte de caja
        DECLARE @id_corte INT;
        SELECT @id_corte = id_corte FROM Ventas WHERE folio = @folio_venta;

        UPDATE Cortes_Caja
        SET total_ventas_sistema = (SELECT SUM(total) FROM Ventas WHERE id_corte = @id_corte)
        WHERE id_corte = @id_corte;

        COMMIT TRANSACTION;
    END TRY
    BEGIN CATCH
        ROLLBACK TRANSACTION;
        THROW;
    END CATCH
END;
GO
```
