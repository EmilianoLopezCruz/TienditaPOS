# 🏪 TienditaPOS — Sistema de Punto de Venta Profesional y Portal Web Inteligente

**TienditaPOS** es un prototipo de grado producción diseñado para tiendas de abarrotes de la esquina, desarrollado bajo los estándares de arquitectura de software de la **Facultad de Ingeniería "Arturo Narro Siller" (FIT - UAT)**.

---

## 🚀 Nuevas Capacidades y Mejoras Implementadas

### 1. ⚡ Flujo de Venta Ágil en 3 Fases por [ENTER] (Sin Distracciones)
- **Pantalla Limpia**: Se eliminaron los mosaicos de distracción para evitar que el cajero se confunda o cometa errores.
- **Fase 1 (Escaneo/Código)**: El cursor se coloca en el campo de código. Al escanear con el lector o celular + `[ENTER]`, el producto se agrega en automático al carrito (cantidad 1).
- **Fase 2 (Paso a Cobro)**: Si el campo de código está vacío y se presiona `[ENTER]`, el sistema avanza al campo de *Monto Recibido*.
- **Fase 3 (Cambio y Finalización)**: Al teclear la cantidad recibida + `[ENTER]`, se calcula el cambio con tipografía grande y se enfoca el botón de cobrar; presionar `[ENTER]` finaliza la compra, limpia el ticket y devuelve el cursor listo para el siguiente cliente.

### 2. 🏠 Organización Modular en Habitaciones (Menús Claros)
- Interfaz rediseñada bajo el concepto de habitaciones separadas, sin tener todo revuelto en una sola vista:
  - 🛒 **Punto de Venta**: Cobro directo, ticket y cálculo de cambio.
  - 📦 **Catálogo de Productos**: Búsqueda en tiempo real por nombre/categoría e inventario disponible.
  - 🏷️ **Alta de Producto y QR**: Registro rápido donde al escanear o escribir un código se autollena todo (nombre, categoría, slug QR, precios) **excepto la cantidad**, dejando el cursor parpadeando listo para ingresar las piezas.
  - 🎁 **Promociones Vigentes**: Gestión y publicación directa de ofertas, combos y descuentos sin etiquetas de IA.
  - 💰 **Cortes de Caja**: Arqueos de turno por cajero.
  - 📉 **Mermas y Ajustes**: Registro de inconsistencias y auditoría.

### 3. 📄 Generación e Impresión Física de Códigos QR (PDF Único y Térmico)
- **Apertura Limpia**: Al presionar imprimir, se genera el PDF y se abre exactamente **una sola vez**, sin cuadros de diálogo bloqueantes de Eclipse/Java.
- **Planilla Carta Completa (PDF)**: Documento optimizado para tijera en hoja tamaño Carta (cuadrícula de 3 columnas), con borde punteado, nombre de tienda, precio grande, código de barras y QR de alta resolución.
- **Etiqueta Individual de Anaquel**: Para imprimir únicamente el producto recién llegado.
- **Rollo Térmico Continuo para Tickets**: Formato estándar de 80mm para impresoras térmicas de tickets.
- **Ticket Térmico Individual**: Impresión inmediata en papel térmico del producto y código QR seleccionado.

### 4. 🌐 Portal Web Móvil en Línea (Zero Cuentas para Clientes)
- **Sitio Web Público Activo (Catálogo + Lista Virtual con Promos)**: [https://nettle-care-wm1ni.ship.place/](https://nettle-care-wm1ni.ship.place/)
- **Ficha QR de Ejemplo (Pepsi 1L)**: [https://nettle-care-wm1ni.ship.place/?codigo=PROD_PEPSI1L](https://nettle-care-wm1ni.ship.place/?codigo=PROD_PEPSI1L)
- Los clientes **NO necesitan registrarse ni crear cuentas**. Cualquier teléfono con datos móviles o Wi-Fi puede escanear los QR impresos y ver los precios vigentes.

---

## 📱 ¿Cómo Escanear Códigos Sin Gastar en un Lector Físico?

1. **Opción A (Recomendada): Usar el Teléfono como Lector USB/Wi-Fi**:
   - Descarga en tu celular la app gratuita **"Barcode to PC: Wi-Fi Scanner"** (Android e iOS).
   - Instala el pequeño servidor gratuito en tu computadora Windows (barcodetopc.com).
   - Al escanear cualquier código con la cámara de tu teléfono, se teclea automáticamente en el campo de cobro de TienditaPOS y presiona *Enter* al instante.
2. **Opción B: Botones de Acceso Rápido (Los 6 Más Vendidos)**:
   - La pantalla de cobro incluye tarjetas táctiles de 1 clic para Coca Cola, Sabritas, Doritos, Chokis, Leche Lala y Atún Dolores.
3. **Opción C: Cámara Web con DroidCam / Iriun**:
   - Conecta tu celular a la PC por USB o Wi-Fi con DroidCam y úsalo como cámara fija de escaneo sobre el mostrador.

---

## 🛠️ Requisitos y Ejecución en Eclipse / Terminal

- **Java**: JDK 21 o superior.
- **JavaFX**: JavaFX 21 SDK (`javafx.controls`, `javafx.fxml`, `javafx.graphics`).
- **Librerías incluidas en `/lib`**:
  - `core-3.5.3.jar` (ZXing QR)
  - `javase-3.5.3.jar` (ZXing JavaSE)
  - `openpdf-1.3.39.jar` (Generación de PDF)
  - `mssql-jdbc-12.8.1.jre11.jar` (Driver SQL Server)
- **Ejecución en Eclipse**:
  - Importar proyecto -> Clic derecho en `TienditaPOS.launch` -> **Run As -> TienditaPOS**.
- **Ejecución por Terminal**:
  ```bash
  python build.py
  java --module-path "bin;lib/*;C:\ruta\javafx-sdk-21\lib" --add-modules javafx.controls,javafx.fxml,javafx.graphics,com.google.zxing,com.github.librepdf.openpdf -m TienditaPOS/application.Principal
  ```
