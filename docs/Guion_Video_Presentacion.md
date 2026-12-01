# Guion para Video de Presentación — TienditaPOS

**Duración objetivo:** 14 a 16 minutos (dentro del rango obligatorio de 10 a 20 minutos).  
**Equipo:** `[Nombre(s) del equipo / matrícula(s)]`  
**Materia / Institución:** `[Nombre de la materia]` — Facultad de Ingeniería Tampico (UAT)  

---

## Recomendaciones previas antes de grabar
1. Ejecute `activar_sql_tcpip.bat` **como Administrador** para asegurar que SQL Server acepte conexiones JDBC en `localhost:1433`.
2. Abra SQL Server Management Studio (SSMS) o tenga una terminal lista para mostrar las tablas y vistas reales.
3. Abra Eclipse con el proyecto `TienditaPOS` (JDK 21 + JavaFX 21 + librería JasperReports).
4. Tenga abiertos en el navegador el portal web desplegado (`web/` en `ship.place`) o la vista previa de `docs/Documento_Requerimientos_ISO29148_TienditaPOS.pdf` para mostrar evidencias rápidamente.

---

## Estructura por bloques (12 temas obligatorios)

### 1. Presentación del negocio (0:00 – 1:15)
- **En pantalla:** Diapositiva inicial o `Documento_Requerimientos_ISO29148_TienditaPOS.pdf` (Capítulo 2) + Vista inicial de `TienditaPOS`.
- **Qué explicar:**
  - El sistema **TienditaPOS** está diseñado para un negocio real de **abarrotes / tienda de conveniencia local** ("Tiendita de la Esquina").
  - Problemática identificada en la entrevista: control manual de inventario en libreta, desconocimiento del stock mínimo real, cálculo manual de promociones (combos, 2x1, 3x2), pérdida por mermas no registradas y falta de reportes confiables al cierre del día.
  - Objetivo: agilizar cobros con lector de código de barras/QR, garantizar trazabilidad directa en SQL Server y generar reportería ejecutiva en PDF.

### 2. Arquitectura MVC (1:15 – 2:30)
- **En pantalla:** Eclipse mostrando el árbol `src/application/` (`modelo`, `vista`, `controller`, `reportes`, `Librerias`) y apertura rápida de `CVista.java` y `CPrincipal.java`.
- **Qué explicar:**
  - Se aplica la arquitectura **MVC dual** de la materia:
    - **Vista:** `VistaPOS.fxml` y la clase pasiva `CVista.java` (solo inyecciones `@FXML` y getters, sin lógica de negocio).
    - **Controlador:** `CPrincipal.java`, que atiende los eventos del usuario y coordina las vistas y los listados `ListCrud<T>`.
    - **Modelo y Acceso a Datos:** `Conexion_SQLServer.java`, `ConexionBD.java`, `BaseDatos.java`, `ServicioConsultasBD.java` y las clases entidad (`Producto`, `Categoria`, `Subcategoria`, `Venta`, `Devolucion`).
    - **Jerarquía POO de Reportes:** interfaz `ExportablePDF`, clase abstracta `ReporteBase` y sus cuatro subclases (`ReporteInventario`, `ReporteVentas`, `ReporteDevoluciones`, `ReporteResumenEjecutivo`).

### 3. Uso de JavaFX y FXML (2:30 – 3:30)
- **En pantalla:** `VistaPOS.fxml` (o Scene Builder) y la aplicación ya abierta navegando entre sus 8 pestañas.
- **Qué explicar:**
  - Toda la interfaz gráfica está definida declarativamente en `VistaPOS.fxml` utilizando JavaFX 21 (`BorderPane`, `TabPane`, `TableView`, `ComboBox`, `DatePicker`, `ImageView`, `WebView` / vista previa y contenedores responsivos).
  - Ninguna pantalla usa Swing ni diseñadores prohibidos.

### 4. Gestión de productos (3:30 – 5:15)
- **En pantalla:** Pestañas **Catálogo e Impresión QR**, **Registrar Producto Nuevo** y **Categorías y Subcat.** en vivo.
- **Qué explicar y demostrar en vivo:**
  - Mostrar que el catálogo cargado desde SQL Server cuenta con **400 productos**, **20 categorías** y **40 subcategorías** (2 por categoría), todos con imagen real asociada.
  - Filtrar por categoría, subcategoría, estado (Activos/Inactivos) y búsqueda por texto directamente contra SQL Server.
  - Editar en vivo el precio o la existencia de un producto y confirmar con **Enter** (reflejo inmediato en BD).
  - Demostrar el cambio de imagen del producto y la **Baja lógica** (cambiando el estado a inactivo sin borrar el historial).
  - Mostrar el alta rápida en **Registrar Producto Nuevo** y la administración de categorías/subcategorías en **Categorías y Subcat.**

### 5. Gestión de inventario (5:15 – 6:30)
- **En pantalla:** Botón de **Alertas de Bajo Stock** y pestaña **Mermas y Ajustes**.
- **Qué explicar y demostrar en vivo:**
  - Explicar el indicador de existencias vs. `stock_minimo` y abrir la consulta de **Alertas de inventario bajo** desde SQL Server.
  - Registrar un movimiento en **Mermas y Ajustes** (Entrada, Salida / Merma o Ajuste de inventario), mostrando la validación que impide salidas mayores al stock actual y la actualización en tiempo real de la tabla `Movimientos_Inventario` y `Productos`.

### 6. Simulación completa de venta (6:30 – 8:15)
- **En pantalla:** Pestaña **Punto de Venta**.
- **Qué explicar y demostrar en vivo:**
  - Agregar al carrito varios productos (por ejemplo, artículos con una promoción activa como combo "+$X" o 2x1).
  - Señalar en pantalla el **Subtotal**, los **Descuentos aplicados**, el desglose de **IVA (16%)** y el **Total a pagar**.
  - Capturar el monto recibido por el cliente, verificar el cálculo automático del cambio y hacer clic en **Finalizar Cobro** (validando que las existencias disminuyen en SQL Server).

### 7. Ticket de venta y Módulo de Devoluciones (8:15 – 9:45)
- **En pantalla:** El archivo PDF del **Ticket de Venta** recién generado y la pestaña **Devoluciones**.
- **Qué explicar y demostrar en vivo:**
  - Mostrar el **Ticket de Venta en PDF** con folio, desglose de artículos, subtotal, IVA 16%, descuentos y total.
  - Ir a la pestaña **Devoluciones**, buscar el folio de la venta recién cobrada en **Consultar Venta**, realizar una **devolución parcial** con motivo justificado, verificar la reintegración automática de existencias al inventario y mostrar el **Comprobante Oficial de Devolución en PDF**.

### 8. Generación de reportes JasperReports (9:45 – 11:15)
- **En pantalla:** Pestaña **Reportes Jasper** y archivos `.jrxml` en `src/application/reportes/`.
- **Qué explicar y demostrar en vivo:**
  - Mostrar la lista completa de los **13 reportes JasperReports** (4 de Inventario, 4 de Ventas, 2 de Devoluciones y 3 Ejecutivos).
  - Seleccionar al menos 2 reportes con filtros activos (por ejemplo, *Inventario por Categoría* y *Ventas por Periodo* usando `DatePicker` y `ComboBox`), presionar **Vista Previa** para observar el reporte compilado desde JDBC SQL Server con logotipo, parámetros y fecha/hora de generación.

### 9. Exportación de PDF (11:15 – 12:00)
- **En pantalla:** Botón **Exportar PDF** dentro de **Reportes Jasper** y el archivo PDF abierto en el visor del sistema.
- **Qué explicar y demostrar en vivo:**
  - Exportar un reporte a PDF mediante `ReporteBase.exportarPDF(...)` / `ServicioReportesJasper` y abrirlo para confirmar formato profesional, logotipo, encabezados y totales calculados directamente desde la consulta SQL Server.

### 10. Uso de Inteligencia Artificial (12:00 – 13:15)
- **En pantalla:** Pestaña **Promociones e IA**, archivo `MotorPromocionesIA.java` y Capítulo 7 del documento SRS.
- **Qué explicar y demostrar en vivo:**
  - Presionar **Generar Sugerencias IA** y explicar el motor de reglas (`MotorPromocionesIA`) que analiza inventario y baja rotación para proponer combos, 2x1 y descuentos de despensa.
  - Mostrar brevemente los prompts y correcciones manuales documentadas en el Documento de Requerimientos (Capítulo 7).

### 11. Conversión Java–Rust (13:15 – 14:15)
- **En pantalla:** `rust_modulo/src/main.rs` junto con `MotorPromocionesIA.java` y el Capítulo 8 del SRS.
- **Qué explicar:**
  - Mostrar el módulo de cálculo de promociones, IVA 16% y sugerencias IA convertido a Rust (`tiendita_pos_core`).
  - Explicar dos diferencias concretas: manejo de errores sin `null` mediante `Result`/`Option` y control de *ownership/borrowing* al evaluar combos sobre el carrito.

### 12. Explicación del código fuente y cierre (14:15 – 15:30)
- **En pantalla:** Eclipse (clases `BaseDatos.java`, `Conexion_SQLServer.java`, `ServicioConsultasBD.java`, `ReporteBase.java`) y terminal con `git log`.
- **Qué explicar:**
  - Mostrar cómo todas las consultas pasan obligatoriamente por `Conexion_SQLServer` + `BaseDatos` hacia SQL Server.
  - Enseñar el historial de commits en Git y el diagrama UML / documentación final en `docs/`.
  - Cerrar con conclusiones sobre el funcionamiento integral del sistema.
