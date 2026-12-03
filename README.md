# TienditaPOS — Sistema Integral de Punto de Venta e Inventario

Sistema de Punto de Venta (POS) desarrollado en **Java 21+ / JavaFX / FXML** (100% libre de Swing) bajo arquitectura **MVC Dual (`CVista` / `CPrincipal`)**, con persistencia en **Microsoft SQL Server vía JDBC (`Conexion_SQLServer` + `BaseDatos`)**, **13 reportes JasperReports (`.jrxml`)**, módulo de **Devoluciones**, motor analítico de **Inteligencia Artificial (`MotorPromocionesIA`)** y **conversión 1:1 nativa en Rust (`rust_modulo`)**.

**Proyecto Integrador Final** — Facultad de Ingeniería Tampico (FIT - UAT) · Ingeniería en Sistemas Computacionales.  
**Equipo:** Emiliano López Cruz · Ricardo Daniel Sepúlveda Santibáñez.

---

## Características Principales

- **Catálogo masivo real en SQL Server**: **400 productos** con **400 fotografías reales**, **20 categorías** y **40 subcategorías** (2 por categoría), vista previa ampliada del producto, baja lógica, búsqueda en BD, alertas de bajo stock y administración CRUD de categorías/subcategorías.
- **Punto de Venta rápido `[ENTER]`**: Escaneo de código, carrito con promociones automáticas (`COMBO`, `2X1`, `3X2`, descuento `%`), **descuento manual porcentual (`DESC.%`)**, **desglose de Subtotal + IVA 16% + Total**, cobro en efectivo/transferencia y **Ticket de Venta en PDF**.
- **Gestión de Inventario y Mermas**: Entradas, salidas, mermas/robo y **ajuste físico bidireccional (`AJUSTE_INVENTARIO`)** con bitácora auditable (`Movimientos_Inventario`).
- **Gestión de Devoluciones**: Consulta por folio, devolución **parcial o total** (promoción automática a `DEVUELTA_TOTAL`), reintegro automático a inventario y **Comprobante Oficial de Devolución en PDF**.
- **JasperReports (13 reportes `.jrxml` vía JDBC)**: Vista previa nativa en **JavaFX puro** (sin Swing), parámetros dinámicos (fechas, categoría, subcategoría, logotipo institucional y marca de tiempo) y exportación directa a **PDF** bajo jerarquía POO (`ExportablePDF` -> `ReporteBase` -> 4 subclases).
- **Inteligencia Artificial (`MotorPromocionesIA.java`)**: Market Basket Analysis por co-ocurrencia en `Detalle_Ventas`, liquidación `3x2` por sobrestock/baja rotación, optimización de margen `15% OFF` y reabastecimiento sugerido.
- **Conversión 1:1 Nativa en Rust (`rust_modulo/`)**: Aplicación de escritorio completa en `eframe/egui` con los 9 módulos, conexión en vivo UTF-8 a SQL Server, 400 fotos reales, códigos QR, 13 reportes, IA y pruebas unitarias (`cargo test`).

---

## Documentación Entregable (`docs/`)

- `docs/Documento_Requerimientos_ISO29148_TienditaPOS.pdf`: SRS conforme a ISO/IEC/IEEE 29148 e ISO/IEC 25010 (glosario, funciones incluidas/excluidas, límites, RN, RS, CA, 4 diagramas UML, UX con 3 usuarios, capturas reales, evidencias de IA y comparativa Java vs. Rust).
- `docs/Manual_Usuario_TienditaPOS.pdf`: Guía operativa ilustrada de instalación, SQL Server, operación diaria, 13 reportes JasperReports y solución de errores frecuentes.
- `docs/Guion_Video_Presentacion.md`: Guion estructurado en los 12 puntos obligatorios (10–20 minutos).
- `docs/uml_casos_uso.png`, `docs/uml_clases.png`, `docs/uml_actividades.png`, `docs/uml_secuencia.png` y `docs/capturas/`.

---

## Cómo Compilar y Ejecutar en Cualquier PC (Windows)

### 1. Base de Datos (Microsoft SQL Server)
1. Ejecute `database/TienditaPOS.sql` en SQL Server Management Studio o vía `sqlcmd`:
   ```powershell
   sqlcmd -S "localhost,1433" -U sa -P 123456 -C -f 65001 -i database\TienditaPOS.sql
   ```
2. Si SQL Server tiene TCP/IP desactivado, ejecute `activar_sql_tcpip.bat` como Administrador.
3. `Conexion_SQLServer.java` conecta automáticamente con `localhost` (`sa`/`123456`) y, si falla, intenta respaldo automático por **Autenticación de Windows** (`integratedSecurity=true`) usando `lib/mssql-jdbc_auth-11.2.2.x64.dll`. También puede sobreescribir parámetros vía `-Dtiendita.db.server`, `-Dtiendita.db.user` y `-Dtiendita.db.password`.

### 2. Ejecutar Versión JavaFX (JDK 21+ y JavaFX SDK)
- **Opción A (Automática — recomendada):** doble clic en **`Ejecutar_TienditaPOS.bat`**. Detecta automáticamente su carpeta de JavaFX SDK (o usa `PATH_TO_FX`), compila `bin/` si no existe y abre la aplicación.
- **Opción B (Eclipse IDE):** *File → Import → Existing Projects into Workspace*, verifique que su User Library **`JavaFX`** apunte a su carpeta `javafx-sdk/lib`, y ejecute `src/application/Principal.java` (o `TienditaPOS.launch`).
- **Opción C (Terminal):**
  ```powershell
  python build.py
  .\Ejecutar_TienditaPOS.bat
  ```

### 3. Ejecutar Versión Nativa Rust 1:1
```powershell
cd rust_modulo
cargo test
cargo run
```
