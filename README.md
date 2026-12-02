# TienditaPOS — Sistema Integral de Punto de Venta e Inventario

Sistema de Punto de Venta (POS) en **Java 21 + JavaFX 21 + FXML** bajo arquitectura **MVC dual (`CVista` / `CPrincipal`)**, con persistencia directa en **SQL Server vía JDBC (`Conexion_SQLServer` + `BaseDatos`)**, **13 reportes JasperReports (`.jrxml`)**, módulo de **Devoluciones**, motor local de **Inteligencia Artificial (`MotorPromocionesIA`)** y conversión de lógica crítica a **Rust (`rust_modulo`)**.

Desarrollado para el Proyecto Integrador Final — Facultad de Ingeniería "Arturo Narro Siller" (FIT - UAT).

---

## Características Principales

- **Catálogo masivo real en SQL Server**: **400 productos**, **20 categorías** y **40 subcategorías** (2 por categoría), con imágenes individuales para los 400 artículos, baja lógica, búsqueda en BD, alertas de bajo stock y administración directa de categorías/subcategorías.
- **Punto de Venta con flujo rápido `[ENTER]`**: Escaneo de código, carrito con cálculo automático de promociones (`COMBO`, `2X1`, `3X2`, descuento `%`), **desglose de Subtotal + IVA 16% + Descuentos + Total**, cobro en efectivo y emisión de **Ticket de Venta en PDF**.
- **Módulo de Inventario y Mermas**: Entradas, salidas/mermas y ajustes con actualización directa de existencias y bitácora auditable (`Movimientos_Inventario`), además de edición en vivo de precios/stock con confirmación por `[ENTER]`.
- **Módulo de Devoluciones**: Consulta de tickets por folio, devolución **parcial o total**, reintegración automática de stock en SQL Server y generación de **Comprobante Oficial de Devolución en PDF**.
- **JasperReports (13 reportes `.jrxml` vía JDBC)**: Vista previa interactiva, parámetros dinámicos (fechas, categoría, subcategoría, logotipo institucional y fecha/hora de generación) y exportación directa a **PDF** organizada bajo jerarquía POO (`ExportablePDF` -> `ReporteBase` -> 4 subclases).
- **Inteligencia Artificial y Rust**:
  - `MotorPromocionesIA.java`: análisis de canasta básica y detección de merma/baja rotación desde la pestaña *Promociones e IA*.
  - `rust_modulo/src/main.rs`: conversión a Rust del motor de cálculo de promociones + IVA 16% y sugerencias IA.
- **Portal Web Móvil y Lista Virtual**:
  - Sitio web público (400 productos + Lista Virtual + Promociones + Cuentas + Admin): [https://languid-vicuna-l8kq1.ship.place/](https://languid-vicuna-l8kq1.ship.place/)
  - Ficha QR de ejemplo (Pepsi 1L): [https://languid-vicuna-l8kq1.ship.place/?tienda=tiendita&codigo=PROD_PEPSI1L](https://languid-vicuna-l8kq1.ship.place/?tienda=tiendita&codigo=PROD_PEPSI1L)

---

## Documentación Entregable (`docs/`)

- `docs/Documento_Requerimientos_ISO29148_TienditaPOS.pdf` (y `.docx`): SRS conforme a ISO/IEC/IEEE 29148 e ISO/IEC 25010 (entrevista al negocio, UX con 3 usuarios, diagramas UML, evidencias de IA y comparación Java vs. Rust).
- `docs/Manual_Usuario_TienditaPOS.pdf` (y `.docx`): Guía operativa de instalación, configuración, SQL Server, catálogo, inventario, ventas, devoluciones y JasperReports.
- `docs/Guion_Video_Presentacion.md`: Guion estructurado en los 12 temas obligatorios (14–16 minutos).
- `docs/uml_casos_uso.png`, `docs/uml_clases.png`, `docs/uml_actividades.png`, `docs/uml_secuencia.png`.

---

## Ejecución y Base de Datos

1. **Crear e inicializar SQL Server**: Ejecute `database/TienditaPOS.sql` en SQL Server (crea BD `TienditaPOS`, 13 tablas incluyendo `Cuentas_Tienda` y `Tienda_Catalogo`, 9 vistas SQL y los 400 productos).
2. **Habilitar TCP/IP (1433) y Portal Web LAN (8080)**: Haga clic derecho en `activar_sql_tcpip.bat` -> **Ejecutar como administrador** (abre SQL Server 1433 y permite que otros dispositivos en Wi-Fi entren a `http://<IP-LOCAL>:8080`).
3. **Cuentas Iniciales para Probar**:
   - **Dueño Tienda 1**: usuario `tiendita` / clave `123456` (`Tiendita de la Esquina`)
   - **Dueño Tienda 2**: usuario `abarrotes` / clave `123456` (`Abarrotes La Guadalupe`)
   - **Administrador General (Ver Todo)**: usuario `admin` / clave `admin123`
4. **Compilar y ejecutar**:
   - Doble clic en `Ejecutar_TienditaPOS.bat`, o en Eclipse: clic derecho sobre `TienditaPOS.launch` -> **Run As -> TienditaPOS** (JDK 21 + JavaFX 21 SDK).
   - Por terminal: `py build.py`
