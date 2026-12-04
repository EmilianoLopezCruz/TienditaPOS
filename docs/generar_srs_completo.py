import base64
import os
import shutil
import subprocess

ROOT = r"C:\Users\Usuario\.gemini\antigravity\scratch\TienditaPOS"
DOCS = os.path.join(ROOT, "docs")
IMGS_SCRATCH = r"C:\Users\Usuario\.gemini\antigravity\brain\dcad8f5d-90a6-4583-9706-04f35f1432b8\scratch\pdf_imgs"
EDGE_EXE = r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"


def b64_img(path):
    if not os.path.isfile(path):
        return ""
    ext = os.path.splitext(path)[1].lower().lstrip(".")
    if ext == "jpg":
        ext = "jpeg"
    with open(path, "rb") as f:
        data = base64.b64encode(f.read()).decode("ascii")
    return f"data:image/{ext};base64,{data}"


def img_tag(path, alt, max_w="100%", border=True):
    src = b64_img(path)
    if not src:
        return f"<p><em>[Imagen no encontrada: {alt}]</em></p>"
    b = "border:1px solid #cbd5e1; border-radius:6px;" if border else ""
    return f'<img src="{src}" alt="{alt}" style="max-width:{max_w}; height:auto; display:block; margin:6px auto; {b}">'


def filas_tabla(filas):
    html = []
    for f in filas:
        cols = "".join(f"<td>{c}</td>" for c in f)
        html.append(f"<tr>{cols}</tr>")
    return "\n".join(html)


def construir_srs_html():
    logo = b64_img(os.path.join(ROOT, "src", "application", "recursos", "logo_tiendita.png"))
    uml_uc = os.path.join(DOCS, "uml_casos_uso.png")
    uml_cl = os.path.join(DOCS, "uml_clases.png")
    uml_ac = os.path.join(DOCS, "uml_actividades.png")
    uml_sq = os.path.join(DOCS, "uml_secuencia.png")

    sc_pos = os.path.join(IMGS_SCRATCH, "p12_img1_img5.png")
    sc_cat = os.path.join(IMGS_SCRATCH, "p12_img0_img6.png")
    sc_alta = os.path.join(IMGS_SCRATCH, "p13_img2_img7.png")
    sc_cats = os.path.join(IMGS_SCRATCH, "p13_img1_img8.png")
    sc_dev = os.path.join(IMGS_SCRATCH, "p13_img0_img9.png")
    sc_rep = os.path.join(IMGS_SCRATCH, "p13_img5_img10.png")
    sc_cort = os.path.join(IMGS_SCRATCH, "p13_img3_img11.png")
    sc_merm = os.path.join(IMGS_SCRATCH, "p13_img4_img12.png")
    sc_ia = os.path.join(IMGS_SCRATCH, "p16_img0_img13.png")
    sc_err = os.path.join(IMGS_SCRATCH, "p21_img4_img14.png")
    sc_ok = os.path.join(IMGS_SCRATCH, "p21_img2_img15.png")
    sc_pos_jf = os.path.join(IMGS_SCRATCH, "p21_img3_img16.png")
    sc_pos_rs = os.path.join(IMGS_SCRATCH, "p21_img0_img17.png")
    sc_cat_rs = os.path.join(IMGS_SCRATCH, "p21_img1_img18.png")

    rf_rows = [
        ("RF-01", "Productos", "Registrar y editar productos con código de barras único, código QR, categoría, subcategoría, precios de compra/venta, existencias y foto."),
        ("RF-02", "Productos", "Aplicar baja lógica y reactivación (estado 0/1) sin borrar historial de ventas ni auditoría."),
        ("RF-03", "Catálogo", "Administrar 400 productos, 20 categorías y 40 subcategorías con filtros directos en SQL Server y detección de bajo stock."),
        ("RF-04", "Catálogo QR y En Línea", "Generar QR por producto, permitir edición rápida de precio/stock con auto-guardado (650 ms), abrir el enlace con un clic y sincronizar la página móvil en tiempo real (4G/5G y Wi-Fi)."),
        ("RF-05", "Cuentas Multi-Tienda", "Iniciar sesión y crear cuentas nuevas de tienda (@tiendita, @abarrotes, @admin) generando su lote de QRs ligados a SQL Server."),
        ("RF-06", "Inventario", "Registrar entradas, salidas por venta, mermas/robo y ajustes físicos bidireccionales calculando el costo de pérdida."),
        ("RF-07", "Alertas", "Detectar artículos con stock_actual menor o igual al mínimo, resaltarlos en tabla y actualizar el contador en la barra superior."),
        ("RF-08", "Ventas POS", "Operar carrito por escáner y tecla Enter con aplicación automática de combos, 2x1, 3x2, descuento manual %, IVA 16% y ticket PDF."),
        ("RF-09", "Devoluciones", "Buscar tickets por folio, devolver parcial o totalmente, reponer inventario en SQL Server y emitir comprobante PDF."),
        ("RF-10", "Reportes PDF", "Generar los 13 reportes gerenciales (JasperReports .jrxml vía JDBC en Java y printpdf nativo en TienditaPOS_Rust.exe)."),
        ("RF-11", "IA Mensual", "Ejecutar MotorPromocionesIA sobre vistas SQL con chequeo mensual: no duplica ofertas si ya hay 3 vigentes, detecta vencimientos al terminar el mes y recalcula promociones si cambia el precio del producto."),
        ("RF-12", "Cortes de Caja", "Abrir y cerrar turnos con fondo inicial, separación entre efectivo y transferencias, cálculo de diferencia y registro histórico."),
        ("RF-13", "Binario Nativo Rust", "Ejecutar los 9 módulos en rust/target/release/TienditaPOS_Rust.exe (eframe/egui, axum, tiberius SQL Server, qrcode, printpdf y túnel en línea)."),
    ]

    rnf_rows = [
        ("Adecuación funcional", "Cubre la operación completa de abarrotes: 400 productos con foto, IVA 16%, devoluciones, 13 reportes, IA mensual y portal web en línea."),
        ("Desempeño", "Consultas mediante 13 vistas indexadas en SQL Server; caché de catálogo JSON por versión en memoria y refresco /api/live de 500 ms (o SSE ntfy.sh en redes con bloqueo)."),
        ("Compatibilidad", "Java 21 + JavaFX 21 con JDBC 11.2.2 y JasperReports 6.21.3; binario Rust compilado para Windows x86_64 conectado a la misma BD TienditaPOS."),
        ("Usabilidad", "Navegación lateral oscura de 9 módulos, textos sin emojis rotos ni botones recortados, flujos guiados con Enter y acceso al QR en un clic."),
        ("Confiabilidad", "Transacciones consistentes al cobrar, devolver y ajustar stock; validación de no-negatividad y exportación automatizada verificada de los 13 PDFs."),
        ("Seguridad", "PreparedStatement en Java y consultas parametrizadas (@P1..@Pn) en tiberius Rust; contraseñas con hash SHA-256 y escape HTML/JSON."),
        ("Mantenibilidad", "Patrón MVC Dual estricto sin JOINs inline en el código de aplicación (consultas a vistas SQL con BaseDatos y entidades con equals/hashCode/toString)."),
        ("Portabilidad", "Compilación reproducible con py build.py / Ejecutar_TienditaPOS.bat en Java y cargo build --release / Ejecutar_TienditaPOS_Rust.bat en Rust."),
    ]

    rn_rows = [
        ("RN-01", "Todo producto debe estar asignado a una categoría y subcategoría válidas en SQL Server."),
        ("RN-02", "No se permiten códigos de barras ni códigos QR duplicados."),
        ("RN-03", "Los precios y existencias nunca pueden ser negativos; el precio de venta debe ser mayor que cero."),
        ("RN-04", "Ninguna venta, devolución ni ajuste admite cantidades menores o iguales a cero."),
        ("RN-05", "Solo pueden venderse artículos activos cuya existencia cubra la cantidad acumulada en el carrito."),
        ("RN-06", "Cada cobro desglosa IVA del 16%, descuenta stock y registra SALIDA_VENTA en auditoría."),
        ("RN-07", "Toda devolución valida cantidad pendiente del folio, repone stock y marca DEVUELTA_TOTAL al completarse."),
        ("RN-08", "En cortes de caja el efectivo esperado suma fondo inicial más ventas en efectivo (sin transferencias)."),
        ("RN-09", "En ajustes físicos bidireccionales solo se calcula costo de pérdida cuando disminuye la existencia."),
        ("RN-10", "El portal QR público muestra disponibilidad general y precio vigente, sin exponer inventario interno de compra."),
        ("RN-11", "MotorPromocionesIA protege un margen mínimo sobre compra, evita duplicar si ya existen 3 ofertas vigentes y renueva al vencer el mes."),
        ("RN-12", "Al modificar el precio de un producto en catálogo, las promociones vinculadas y la web en línea se actualizan automáticamente."),
    ]

    html = f"""<!DOCTYPE html>
<html lang="es">
<head>
<meta charset="UTF-8">
<title>Documento de Requerimientos TienditaPOS</title>
<style>
  @page {{
    size: letter;
    margin: 14mm 14mm 15mm 14mm;
    @bottom-left {{
      content: "TienditaPOS - Sistema POS En Linea (JavaFX + Rust + SQL Server + IA)";
      font-family: 'Segoe UI', Arial, sans-serif;
      font-size: 8.5pt;
      color: #64748b;
    }}
    @bottom-right {{
      content: "Pagina " counter(page) " de " counter(pages);
      font-family: 'Segoe UI', Arial, sans-serif;
      font-size: 8.5pt;
      color: #334155;
      font-weight: 600;
    }}
  }}
  * {{ box-sizing: border-box; }}
  body {{
    font-family: 'Segoe UI', Calibri, Arial, sans-serif;
    font-size: 9.8pt;
    line-height: 1.42;
    color: #1e293b;
    margin: 0;
  }}
  .hero {{
    background: linear-gradient(135deg, #064e3b, #0f172a);
    color: #fff;
    border-radius: 10px;
    padding: 18px 20px;
    display: flex;
    align-items: center;
    gap: 16px;
    margin-bottom: 14px;
  }}
  .hero img {{ width: 64px; height: 64px; border-radius: 10px; background: #fff; padding: 4px; }}
  .hero-kicker {{ font-size: 8pt; letter-spacing: 0.8px; color: #6ee7b7; font-weight: 700; text-transform: uppercase; }}
  .hero h1 {{ margin: 4px 0; font-size: 17pt; line-height: 1.18; }}
  .hero p {{ margin: 0; font-size: 9.5pt; color: #cbd5e1; }}
  .meta-table {{ width: 100%; border-collapse: collapse; margin-bottom: 14px; font-size: 9pt; }}
  .meta-table td {{ border: 1px solid #cbd5e1; padding: 6px 9px; }}
  .meta-k {{ background: #f1f5f9; font-weight: 700; color: #0f172a; width: 18%; }}
  .callout {{
    background: #ecfdf5;
    border-left: 4px solid #10b981;
    border-radius: 6px;
    padding: 10px 14px;
    margin-bottom: 14px;
  }}
  .callout h3 {{ margin: 0 0 4px 0; color: #065f46; font-size: 10.5pt; }}
  h2.cap {{
    background: #0f172a;
    color: #fff;
    padding: 6px 12px;
    border-left: 5px solid #10b981;
    border-radius: 4px;
    font-size: 12pt;
    margin: 16px 0 8px 0;
    page-break-after: avoid;
  }}
  h3.sub {{ color: #1e3a8a; font-size: 10.5pt; margin: 12px 0 5px 0; page-break-after: avoid; }}
  p {{ margin: 0 0 8px 0; text-align: left; }}
  table.data {{ width: 100%; border-collapse: collapse; margin: 6px 0 12px 0; font-size: 8.8pt; }}
  table.data th {{
    background: #0f172a;
    color: #fff;
    text-align: left;
    padding: 6px 8px;
    border: 1px solid #0f172a;
  }}
  table.data td {{ border: 1px solid #cbd5e1; padding: 5px 8px; vertical-align: top; }}
  table.data tr:nth-child(even) td {{ background: #f8fafc; }}
  .grid2 {{ display: grid; grid-template-columns: 1fr 1fr; gap: 10px; margin: 8px 0; }}
  .fig {{ page-break-inside: avoid; margin-bottom: 10px; }}
  .cap-txt {{ text-align: center; font-size: 8.3pt; font-style: italic; color: #475569; margin-top: 2px; }}
  pre.code {{
    background: #f8fafc;
    border: 1px solid #cbd5e1;
    border-left: 4px solid #0f172a;
    padding: 8px 10px;
    font-family: Consolas, monospace;
    font-size: 8pt;
    white-space: pre-wrap;
    border-radius: 4px;
  }}
  .page-break {{ page-break-before: always; }}
</style>
</head>
<body>

<div class="hero">
  <img src="{logo}" alt="Logo TienditaPOS">
  <div>
    <div class="hero-kicker">Facultad de Ingenieria Tampico (FIT - UAT) - Proyecto Integrador Final</div>
    <h1>Documento de Requerimientos e Ingenieria de Software (SRS)</h1>
    <p>Sistema Punto de Venta «Tiendita de la Esquina» (JavaFX + Rust Nativo + SQL Server + Portal En Linea) - Ref. ISO/IEC/IEEE 29148 &amp; ISO/IEC 25010</p>
  </div>
</div>

<table class="meta-table">
  <tr>
    <td class="meta-k">Integrantes</td><td>Emiliano Lopez Cruz<br>Ricardo Daniel Sepulveda Santibanez</td>
    <td class="meta-k">Institucion</td><td>FIT - UAT - Ing. en Sistemas Computacionales</td>
  </tr>
  <tr>
    <td class="meta-k">Asignatura</td><td>Programacion Avanzada y Bases de Datos</td>
    <td class="meta-k">Arquitectura Dual</td><td>Java 21 (JavaFX + FXML + MVC) y Rust 1.100 (eframe + axum + tiberius)</td>
  </tr>
  <tr>
    <td class="meta-k">Base de Datos</td><td>SQL Server (13 tablas, 13 vistas SQL sin JOINs inline)</td>
    <td class="meta-k">Reporteria e IA</td><td>13 JasperReports (.jrxml) / 13 PDFs printpdf + IA Mensual</td>
  </tr>
  <tr>
    <td class="meta-k">Portal En Linea</td><td>Cloudflare Quick Tunnel + Respaldo SSE (ntfy.sh / ship.page)</td>
    <td class="meta-k">Version / Fecha</td><td>v3.0 Final - 4 de diciembre de 2026</td>
  </tr>
</table>

<div class="callout">
  <h3>Resumen del Entregable Actualizado</h3>
  <p style="margin:0;">TienditaPOS opera sobre la misma base de datos SQL Server desde dos clientes de escritorio completos: la aplicacion original en JavaFX 21 (cumpliendo el patron MVC del coordinador y 13 vistas SQL sin JOINs inline) y la version compilada en Rust (<code>rust/target/release/TienditaPOS_Rust.exe</code>). Ambos clientes cobran con IVA 16%, generan 13 reportes PDF, ejecutan chequeos mensuales de promociones con IA y publican precios y promociones en tiempo real hacia celulares con datos moviles 4G/5G o Wi-Fi.</p>
</div>

<h2 class="cap">Capitulo 1. Introduccion y Alcance del Sistema</h2>
<h3 class="sub">1.1 Proposito</h3>
<p>Este documento especifica los requisitos funcionales, criterios de calidad, reglas de negocio, estructura de base de datos, arquitectura MVC y paridad completa en Rust de TienditaPOS. Sirve como referencia tecnica para evaluacion academica y operacion directa en tienda de abarrotes.</p>

<h3 class="sub">1.2 Alcance Operativo</h3>
<p>El sistema cubre las nueve areas operativas de mostrador y administracion: Punto de Venta con calculo de promociones e IVA; Catalogo de 400 productos con 400 fotografias, edicion rapida auto-guardada y codigos QR en linea; Alta de producto por escaner; Administracion de 20 categorias y 40 subcategorías; Devoluciones parciales y totales con ticket de respaldo; 13 Reportes PDF (JasperReports en Java y printpdf en Rust); Promociones IA con vigencia mensual; Cortes de caja por turno; y Auditoria de mermas e inconsistencias.</p>
<p>Quedan fuera de alcance el timbrado fiscal CFDI ante el SAT, cobro fisico con terminales bancarias, basculas conectadas por puerto serie y envio automatizado de mensajes por WhatsApp o SMS.</p>

<h3 class="sub">1.3 Glosario Basico</h3>
<table class="data">
  <tr><th>Termino</th><th>Uso practico en TienditaPOS</th></tr>
  {filas_tabla([
      ("MVC Coordinador", "Separacion estricta: CVista solo expone controles @FXML, CPrincipal orquesta logica, ListCrud gestiona listas y BaseDatos consulta vistas SQL sin JOINs en codigo."),
      ("13 Vistas SQL", "Incluyen VistaProductosPOS, VistaSubcategorias, VistaTiendaCatalogoCuenta, VistaPromocionesCuenta, VistaVentasProductosIA y VistaParesFrecuentesIA, creadas automaticamente al arrancar si faltan."),
      ("Portal En Linea", "Servidor HTTP local (8080) expuesto por TunelEnLinea mediante Cloudflare Quick Tunnel (trycloudflare.com) o respaldo automatico ship.page + canal SSE ntfy.sh cuando la red devuelve error 429."),
      ("Tiempo Real (500 ms)", "La pagina del cliente consulta /api/live cada 500 ms (o recibe eventos SSE) para reflejar cambios de precio, stock o promocion sin recargar ni cambiar de liga."),
      ("IA Mensual", "MotorPromocionesIA revisa vigencia por fecha, evita agregar duplicados cuando ya hay 3 ofertas activas y recalcula precios de combos/descuentos al editar un producto."),
      ("TienditaPOS_Rust.exe", "Binario nativo Windows x86_64 construido en Rust con eframe/egui, axum, tiberius (TDS SQL Server), qrcode y printpdf con los 9 modulos y los 13 PDFs."),
  ])}
</table>

<div class="page-break"></div>
<h2 class="cap">Capitulo 2. Analisis del Negocio y Actores</h2>
<h3 class="sub">2.1 Contexto del Negocio</h3>
<p>El sistema se planteo para la tienda «Tiendita de la Esquina» en Tampico, Tamaulipas. Antes del proyecto, el cobro dependia de calculadora manual, las promociones de mes se olvidaban o se dejaban pegadas tras vencer, y responder precios de anaquel interrumpia constantemente al cajero.</p>

<h3 class="sub">2.2 Actores Involucrados</h3>
<table class="data">
  <tr><th>Actor</th><th>Responsabilidades dentro del sistema</th></tr>
  {filas_tabla([
      ("Dueno / Administrador", "Controla cuentas de tienda, 400 productos, 20 categorias, 40 subcategorias, edicion rapida de precios, promociones IA mensuales, mermas, cortes y los 13 reportes PDF."),
      ("Cajero / Operador", "Escanea articulos en caja, cobra en efectivo o transferencia, genera tickets PDF, procesa devoluciones y realiza el arqueo de turno."),
      ("Cliente (Datos 4G/5G o Wi-Fi)", "Escanea el QR del anaquel o producto para consultar precio vigente, disponibilidad general, ofertas del mes y armar su lista virtual sin instalar aplicaciones."),
      ("Servidor SQL Server", "Aloja 13 tablas normalizadas y 13 vistas SQL que abastecen tanto al cliente JavaFX/JasperReports como al binario Rust."),
  ])}
</table>

<h2 class="cap">Capitulo 3. Requisitos, Reglas y Criterios de Aceptacion</h2>
<h3 class="sub">3.1 Requisitos Funcionales (RF-01 a RF-13)</h3>
<table class="data">
  <tr><th style="width:9%;">ID</th><th style="width:18%;">Modulo</th><th>Especificacion verificable</th></tr>
  {filas_tabla(rf_rows)}
</table>

<h3 class="sub">3.2 Requisitos No Funcionales (ISO/IEC 25010)</h3>
<table class="data">
  <tr><th style="width:24%;">Atributo de calidad</th><th>Implementacion verificada</th></tr>
  {filas_tabla(rnf_rows)}
</table>

<h3 class="sub">3.3 Reglas de Negocio (RN-01 a RN-12)</h3>
<table class="data">
  <tr><th style="width:10%;">ID</th><th>Regla obligatoria</th></tr>
  {filas_tabla(rn_rows)}
</table>

<div class="page-break"></div>
<h2 class="cap">Capitulo 4. Modelado UML Actualizado</h2>
<p>Los cuatro diagramas siguientes documentan la arquitectura tras incorporar las 13 vistas SQL en SQL Server, el servicio de cuentas multi-tienda, el tunel en linea de tiempo real y el bot mensual de promociones IA.</p>
<div class="fig">
  {img_tag(uml_uc, "Casos de uso", "92%")}
  <div class="cap-txt">Figura 4.1 Diagrama de Casos de Uso actualizado con consulta QR en linea desde datos moviles y Wi-Fi.</div>
</div>
<div class="fig">
  {img_tag(uml_cl, "Diagrama de clases", "96%")}
  <div class="cap-txt">Figura 4.2 Diagrama de Clases MVC Dual, 13 Vistas SQL, TunelEnLinea y jerarquia de ReporteBase.</div>
</div>
<div class="grid2">
  <div class="fig">
    {img_tag(uml_ac, "Diagrama de actividades", "100%")}
    <div class="cap-txt">Figura 4.3 Flujos de Venta con IVA 16% y Devolucion con reintegro de stock.</div>
  </div>
  <div class="fig">
    {img_tag(uml_sq, "Diagrama de secuencia", "100%")}
    <div class="cap-txt">Figura 4.4 Secuencia JDBC hacia JasperReports y exportacion PDF.</div>
  </div>
</div>

<div class="page-break"></div>
<h2 class="cap">Capitulo 5. Interfaces de Escritorio y Evidencia Operativa</h2>
<p>En la interfaz JavaFX se corrigieron textos recortados y simbolos sin soporte tipografico, se automatizo el guardado rapido en tiempo real al modificar precios o existencias, y se habilito la apertura directa del portal de cliente al hacer clic sobre el QR.</p>

<div class="grid2">
  <div class="fig">{img_tag(sc_pos, "Punto de Venta")}<div class="cap-txt">Figura 5.1 Modulo 1: Punto de Venta con calculo automatico de combos, IVA 16% y cambio.</div></div>
  <div class="fig">{img_tag(sc_cat, "Catalogo y QR")}<div class="cap-txt">Figura 5.2 Modulo 2: Catalogo de 400 productos, edicion rapida en vivo y codigo QR en linea.</div></div>
  <div class="fig">{img_tag(sc_alta, "Producto Nuevo")}<div class="cap-txt">Figura 5.3 Modulo 3: Alta de producto con lector GS1 MX y vista previa.</div></div>
  <div class="fig">{img_tag(sc_cats, "Categorias y Subcategorias")}<div class="cap-txt">Figura 5.4 Modulo 4: Administracion de 20 categorias y 40 subcategorias.</div></div>
  <div class="fig">{img_tag(sc_dev, "Devoluciones")}<div class="cap-txt">Figura 5.5 Modulo 5: Devoluciones parciales/totales e historial por folio.</div></div>
  <div class="fig">{img_tag(sc_rep, "Reportes Jasper")}<div class="cap-txt">Figura 5.6 Modulo 6: Visor nativo JavaFX para los 13 reportes JasperReports PDF.</div></div>
  <div class="fig">{img_tag(sc_cort, "Cortes de Caja")}<div class="cap-txt">Figura 5.7 Modulo 8: Cortes de caja con separacion efectivo/transferencia.</div></div>
  <div class="fig">{img_tag(sc_merm, "Mermas y Ajustes")}<div class="cap-txt">Figura 5.8 Modulo 9: Bitacora auditable de mermas, entradas y ajustes fisicos.</div></div>
</div>

<div class="page-break"></div>
<h2 class="cap">Capitulo 6. Base de Datos y Limpieza MVC (Coordinador FIT)</h2>
<p>Para cumplir estrictamente las reglas de estructura MVC del curso, se eliminaron clases obsoletas (<code>PublicadorNube.java</code>, <code>TiendaCatalogo.java</code>) y scripts auxiliares fuera de sitio, y se movieron todas las consultas multitabla a 4 nuevas vistas en SQL Server (completando 13 vistas totales).</p>

<table class="data">
  <tr><th style="width:28%;">Vista / Tabla SQL</th><th>Proposito dentro de Java y Rust</th></tr>
  {filas_tabla([
      ("VistaProductosPOS / VistaSubcategorias", "Carga principal del catalogo maestro y jerarquia de 20 categorias / 40 subcategorias."),
      ("VistaTiendaCatalogoCuenta", "Consulta catalogo personalizado (precio y stock) por cuenta activa sin JOINs en Java ni Rust."),
      ("VistaPromocionesCuenta", "Agrupa promociones con STRING_AGG de codigo_qr y fechas ISO para validar vigencia mensual."),
      ("VistaVentasProductosIA / VistaParesFrecuentesIA", "Alimenta el analisis de rotacion de 60 dias y co-ocurrencia en tickets para combos IA."),
      ("VistaVentasDetalladas / VistaResumenVentas", "Fuente directa JDBC para reportes diarios, por periodo y consultas de devoluciones."),
      ("VistaDevolucionesDetalladas / VistaAuditoriaInventario", "Trazabilidad de reembolsos, mermas y ajustes con costo de perdida calculado en SQL."),
      ("VistaResumenCortes / VistaResumenEjecutivo / VistaConsultaClienteQR", "Arqueos por turno, totales mensuales e informacion publica sin inventario de compra."),
  ])}
</table>

<h2 class="cap">Capitulo 7. Motor IA Mensual y Sincronizacion En Linea</h2>
<p>El modulo <code>MotorPromocionesIA</code> ejecuta chequeos reales cada vez que arranca el sistema, al pulsar analizar manualmente y mediante revision programada periodica cuando termina el mes:</p>
<p>Si la cuenta ya tiene 3 promociones vigentes para el mes actual, el motor conserva las ofertas existentes y no agrega duplicados. Cuando una o mas promociones superan su <code>fecha_fin</code>, las detecta como vencidas y genera unicamente los reemplazos necesarios usando pares frecuentes y stock disponible. Ademas, si el vendedor cambia el precio de un producto ligado a una promocion, el sistema recalcula el precio promocional, guarda en SQL Server y empuja el cambio al portal web.</p>

<div class="fig">
  {img_tag(sc_ia, "Promociones e IA", "84%")}
  <div class="cap-txt">Figura 7.1 Modulo de Promociones e IA con vigencia mensual y vinculo automatico al portal movil.</div>
</div>

<h3 class="sub">7.1 Arquitectura del Portal Web En Linea (Sin Restriccion de Wi-Fi Local)</h3>
<p>En redes abiertas y datos moviles, <code>TunelEnLinea</code> inicia <code>cloudflared.exe</code> para exponer el servidor integrado (puerto 8080) bajo un enlace <code>https://*.trycloudflare.com</code> con verificacion de propagacion DNS en 1.1.1.1 sin cache negativa. Cuando el usuario opera desde una red institucional o CGNAT que responde HTTP 429 en Quick Tunnel, el sistema despliega automaticamente el portal en <code>ship.page</code> conectado a un canal en vivo SSE (<code>ntfy.sh</code>), enviando deltas de precios, existencias y ofertas sin cambiar la URL escaneada por los clientes.</p>

<div class="page-break"></div>
<h2 class="cap">Capitulo 8. Aplicacion Completa en Rust (TienditaPOS_Rust.exe)</h2>
<p>Ademas de la entrega principal en JavaFX, se construyo e integro el proyecto completo en <code>rust/</code> generando el binario nativo <code>rust/target/release/TienditaPOS_Rust.exe</code> (lanzador <code>Ejecutar_TienditaPOS_Rust.bat</code>). La aplicacion implementa las mismas nueve pantallas, conexion asincrona directa a SQL Server mediante <code>tiberius</code> sobre TCP/IP, servidor HTTP con <code>axum</code>, tunel en linea con respaldo SSE, motor de promociones IA mensual, generacion de QR con <code>qrcode</code> y exportacion de tickets y los 13 reportes PDF con <code>printpdf</code>.</p>

<table class="data">
  <tr><th>Archivo en rust/src/</th><th>Responsabilidad equivalente en la arquitectura MVC</th></tr>
  {filas_tabla([
      ("modelo/mod.rs y modelo/bd.rs", "Entidades tipadas (Producto, PromocionSugerida, CorteCaja, VentaResumen, CuentaTienda) y consultas TDS parametrizadas sobre las 13 vistas SQL."),
      ("librerias/ia_promociones.rs", "Chequeo mensual sin duplicados, deteccion de vencimientos y recalculo al cambiar precios."),
      ("librerias/servidor_web.rs y tunel_en_linea.rs", "Servidor axum (/api/live, /productos.json, /api/auth/*) y tunel HTTPS Cloudflare + respaldo ship.page/ntfy.sh."),
      ("librerias/qr_pdf.rs", "Generacion de QR PNG, etiquetas, planilla carta, tickets de venta y los 13 reportes PDF."),
      ("controlador/mod.rs, vista/mod.rs y main.rs", "Interfaz nativa eframe/egui de 9 pestanas, edicion rapida en vivo, QR clickable y soporte CLI --exportar-reportes."),
  ])}
</table>

<div class="grid2">
  <div class="fig">{img_tag(sc_err, "Error compilador Rust corregido")}<div class="cap-txt">Figura 8.1 Deteccion y correccion de reglas de borrowing del compilador Rust.</div></div>
  <div class="fig">{img_tag(sc_ok, "Pruebas Rust aprobadas")}<div class="cap-txt">Figura 8.2 Verificacion en consola Rust con pruebas unitarias y conexion SQL Server.</div></div>
  <div class="fig">{img_tag(sc_pos_jf, "POS JavaFX")}<div class="cap-txt">Figura 8.3 Cobro en JavaFX (Total $58.00 / IVA $8.00 / Cambio $42.00).</div></div>
  <div class="fig">{img_tag(sc_pos_rs, "POS Rust")}<div class="cap-txt">Figura 8.4 Paridad funcional en Rust (mismo carrito, mismo total e IVA).</div></div>
</div>
<div class="fig">
  {img_tag(sc_cat_rs, "Catalogo Rust", "82%")}
  <div class="cap-txt">Figura 8.5 Modulo de Catalogo y QR en la aplicacion nativa Rust conectado a SQL Server.</div>
</div>

<h2 class="cap">Capitulo 9. Validacion y Resultados Verificados</h2>
<table class="data">
  <tr><th>Prueba realizada</th><th>Resultado observado despues del ultimo cambio</th></tr>
  {filas_tabla([
      ("Compilacion Java (py build.py)", "37 archivos Java compilados con 0 errores y recursos copiados a bin/."),
      ("Exportacion JasperReports (--exportar-reportes)", "20 categorias, 40 subcategorias, 400 productos cargados; AUTO_EXPORT_JASPER=13; codigo de salida 0."),
      ("Compilacion Rust Release (cargo build --release)", "Binario rust/target/release/TienditaPOS_Rust.exe compilado sin errores."),
      ("Exportacion PDF en Rust (TienditaPOS_Rust.exe --exportar-reportes)", "20 categorias, 40 subcategorias, 400 productos desde SQL Server; AUTO_EXPORT_RUST_PDF=13; codigo de salida 0."),
      ("Portal En Linea HTTP/HTTPS", "Verificacion en vivo con respuesta HTTP 200 en HTML cliente (14,338 bytes) y /api/live / live_config.json operando en tiempo real."),
  ])}
</table>

</body>
</html>
"""
    html_path = os.path.join(DOCS, "_srs_tmp.html")
    with open(html_path, "w", encoding="utf-8") as f:
        f.write(html)
    return html_path


def construir_reporte_cambios_html():
    logo = b64_img(os.path.join(ROOT, "src", "application", "recursos", "logo_tiendita.png"))
    html = f"""<!DOCTYPE html>
<html lang="es">
<head>
<meta charset="UTF-8">
<title>Reporte de Cambios TienditaPOS</title>
<style>
  @page {{ size: letter; margin: 16mm; }}
  body {{ font-family: 'Segoe UI', Calibri, Arial, sans-serif; font-size: 10pt; color: #1e293b; line-height: 1.45; }}
  .hdr {{ display:flex; align-items:center; gap:14px; border-bottom:3px solid #064e3b; padding-bottom:10px; margin-bottom:14px; }}
  .hdr img {{ width:52px; height:52px; }}
  h1 {{ font-size:16pt; margin:0; color:#0f172a; }}
  h2 {{ font-size:11.5pt; color:#065f46; margin:14px 0 6px 0; border-left:4px solid #10b981; padding-left:8px; }}
  table {{ width:100%; border-collapse:collapse; margin:8px 0 12px 0; font-size:9pt; }}
  th {{ background:#0f172a; color:#fff; padding:6px 8px; text-align:left; }}
  td {{ border:1px solid #cbd5e1; padding:6px 8px; vertical-align:top; }}
  tr:nth-child(even) td {{ background:#f8fafc; }}
</style>
</head>
<body>
  <div class="hdr">
    <img src="{logo}" alt="Logo">
    <div>
      <h1>Reporte de Actualizaciones - TienditaPOS (Java + Rust)</h1>
      <div>FIT - UAT | Emiliano Lopez Cruz, Ricardo Daniel Sepulveda Santibanez | 4 de diciembre de 2026</div>
    </div>
  </div>

  <h2>1. Lo que cambio respecto a la version anterior</h2>
  <p>Se estabilizo la conexion publica en tiempo real para que los clientes consulten precios y promociones desde datos moviles (4G/5G) o cualquier Wi-Fi, se limpio la estructura MVC con vistas SQL, se ajusto el motor de promociones mensuales IA y se completo el ejecutable nativo en Rust.</p>

  <table>
    <tr><th style="width:24%;">Area</th><th>Cambio implementado</th><th style="width:28%;">Archivos clave</th></tr>
    {filas_tabla([
        ("Portal En Linea 4G/5G y Respaldo", "Tunel Cloudflare HTTPS con espera de propagacion DNS y filtro contra api.trycloudflare.com. Si la red devuelve 429, publica en ship.page vinculado a eventos SSE en ntfy.sh.", "TunelEnLinea.java, ServidorQR.java, web/app.js"),
        ("Sincronizacion y QR Clickable", "Auto-guardado con debounce (650 ms) al editar precios/stock, refresco de 500 ms en movil y clic directo sobre el QR o URL para abrir en el navegador.", "CPrincipal.java"),
        ("Bot IA Mensual sin Duplicados", "Chequeo al arrancar y fin de mes: no duplica ofertas si ya hay 3 vigentes, reemplaza las vencidas y recalcula promociones ligadas cuando cambia un precio.", "MotorPromocionesIA.java, PromocionSugerida.java"),
        ("Limpieza MVC Navarro", "Eliminacion de JOINs inline en Java usando 4 nuevas vistas SQL (13 vistas totales), hashCode/equals en CuentaTienda y borrado de archivos residuales.", "TienditaPOS.sql, ServicioCuentasBD.java, Conexion_SQLServer.java"),
        ("App Completa en Rust", "Binario nativo TienditaPOS_Rust.exe (eframe + axum + tiberius + qrcode + printpdf) con los 9 modulos, 13 PDFs y enlace publico en linea.", "rust/src/**, Ejecutar_TienditaPOS_Rust.bat"),
    ])}
  </table>

  <h2>2. Comprobaciones realizadas</h2>
  <ul>
    <li><strong>Java (py build.py + --exportar-reportes):</strong> 37 archivos compilados con 0 errores; 13 reportes JasperReports exportados (codigo 0).</li>
    <li><strong>Rust (cargo build --release + --exportar-reportes):</strong> binario generado en <code>rust/target/release/TienditaPOS_Rust.exe</code>; 13 reportes PDF exportados desde SQL Server (codigo 0).</li>
    <li><strong>Web En Linea:</strong> respuesta HTTP 200 verificada en la ficha movil y endpoints en vivo.</li>
  </ul>
</body>
</html>
"""
    html_path = os.path.join(DOCS, "_cambios_tmp.html")
    with open(html_path, "w", encoding="utf-8") as f:
        f.write(html)
    return html_path


def html_a_pdf(html_path, pdf_out):
    uri = "file:///" + html_path.replace("\\", "/")
    cmd = [
        EDGE_EXE,
        "--headless=new",
        "--disable-gpu",
        "--no-pdf-header-footer",
        f"--print-to-pdf={pdf_out}",
        uri,
    ]
    subprocess.run(cmd, check=True)


if __name__ == "__main__":
    srs_html = construir_srs_html()
    srs_doc_pdf = os.path.join(DOCS, "Documento_Requerimientos_ISO29148_TienditaPOS.pdf")
    srs_root_pdf = os.path.join(ROOT, "SRS_TienditaPOS.pdf")
    html_a_pdf(srs_html, srs_doc_pdf)
    shutil.copy2(srs_doc_pdf, srs_root_pdf)

    camb_html = construir_reporte_cambios_html()
    camb_pdf = os.path.join(ROOT, "Reporte_Cambios_TienditaPOS.pdf")
    html_a_pdf(camb_html, camb_pdf)

    for p in (srs_html, camb_html):
        if os.path.exists(p):
            os.remove(p)

    print("SRS_PDF_OK:", os.path.getsize(srs_doc_pdf), srs_doc_pdf)
    print("ROOT_SRS_OK:", os.path.getsize(srs_root_pdf), srs_root_pdf)
    print("CAMBIOS_PDF_OK:", os.path.getsize(camb_pdf), camb_pdf)
