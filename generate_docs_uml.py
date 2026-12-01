import os
import matplotlib.pyplot as plt
import matplotlib.patches as mpatches
from matplotlib.patches import FancyBboxPatch

DOCS_DIR = r"C:\Users\Usuario\.gemini\antigravity\scratch\TienditaPOS\docs"
os.makedirs(DOCS_DIR, exist_ok=True)

def draw_box(ax, x, y, w, h, title, lines=None, header_bg="#0f172a", body_bg="#ffffff", border="#334155", title_color="#ffffff", fs=8.5):
    box = FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.02,rounding_size=0.12", facecolor=body_bg, edgecolor=border, linewidth=1.4)
    ax.add_patch(box)
    hdr_h = min(0.45, h * 0.34) if lines else h
    hdr = FancyBboxPatch((x, y + h - hdr_h), w, hdr_h, boxstyle="round,pad=0.02,rounding_size=0.08", facecolor=header_bg, edgecolor=border, linewidth=1.2)
    ax.add_patch(hdr)
    ax.text(x + w/2, y + h - hdr_h/2, title, ha="center", va="center", fontsize=fs, fontweight="bold", color=title_color)
    if lines:
        txt = "\n".join(lines)
        ax.text(x + 0.14, y + h - hdr_h - 0.12, txt, ha="left", va="top", fontsize=fs - 1.1, color="#0f172a", linespacing=1.28)

def draw_arrow(ax, x1, y1, x2, y2, style="->", ls="-", label="", color="#334155"):
    ax.annotate("", xy=(x2, y2), xytext=(x1, y1),
                arrowprops=dict(arrowstyle=style, color=color, lw=1.3, linestyle=ls))
    if label:
        mx, my = (x1 + x2)/2, (y1 + y2)/2
        ax.text(mx, my + 0.12, label, ha="center", va="bottom", fontsize=7.5, color="#1e293b",
                bbox=dict(boxstyle="round,pad=0.15", facecolor="white", edgecolor="none", alpha=0.85))

# 1. UML CASOS DE USO
def generar_casos_uso():
    fig, ax = plt.subplots(figsize=(11, 7.2), dpi=180)
    ax.set_xlim(0, 14)
    ax.set_ylim(0, 9)
    ax.axis("off")

    ax.text(7, 8.6, "Diagrama de Casos de Uso — Sistema TienditaPOS", ha="center", fontsize=13, fontweight="bold", color="#0f172a")
    sys_box = FancyBboxPatch((3.2, 0.5), 7.6, 7.7, boxstyle="round,pad=0.05", facecolor="#f8fafc", edgecolor="#0f172a", linewidth=1.8)
    ax.add_patch(sys_box)
    ax.text(7, 7.95, "Sistema Punto de Venta Inteligente (TienditaPOS)", ha="center", fontsize=10, fontweight="bold", color="#0f172a")

    casos = [
        (7, 7.2, "UC-01 Registrar Venta (IVA + Promos + Ticket)"),
        (7, 6.3, "UC-02 Gestionar Catálogo (400 Prods / 20 Cat / 40 Sub)"),
        (7, 5.4, "UC-03 Controlar Inventario, Mermas y Alertas"),
        (7, 4.5, "UC-04 Gestionar Devoluciones (Parcial / Total)"),
        (7, 3.6, "UC-05 Generar 13 Reportes JasperReports PDF"),
        (7, 2.7, "UC-06 Ejecutar Motor de Promociones IA"),
        (7, 1.8, "UC-07 Realizar Corte y Arqueo de Caja"),
        (7, 0.95, "UC-08 Consultar Precios QR y Lista Virtual"),
    ]
    for cx, cy, lbl in casos:
        el = mpatches.Ellipse((cx, cy), 5.6, 0.62, facecolor="#ffffff", edgecolor="#0284c7", linewidth=1.4)
        ax.add_patch(el)
        ax.text(cx, cy, lbl, ha="center", va="center", fontsize=8.5, fontweight="bold", color="#0f172a")

    actores = [
        (1.2, 6.2, "Cajero /\nOperador"),
        (1.2, 3.5, "Administrador /\nDueño"),
        (12.8, 5.2, "SQL Server\n(JDBC)"),
        (12.8, 2.8, "Motor IA\n(Local)"),
        (12.8, 1.0, "Cliente\n(Móvil QR)"),
    ]
    for ax_x, ax_y, nom in actores:
        b = FancyBboxPatch((ax_x - 0.95, ax_y - 0.45), 1.9, 0.9, boxstyle="round,pad=0.05", facecolor="#e2e8f0", edgecolor="#0f172a", linewidth=1.4)
        ax.add_patch(b)
        ax.text(ax_x, ax_y, nom, ha="center", va="center", fontsize=8.5, fontweight="bold", color="#0f172a")

    for cy in [7.2, 4.5, 1.8]:
        draw_arrow(ax, 2.15, 6.2, 4.2, cy, style="-", color="#475569")
    for cy in [6.3, 5.4, 4.5, 3.6, 2.7, 1.8]:
        draw_arrow(ax, 2.15, 3.5, 4.2, cy, style="-", color="#475569")
    for cy in [7.2, 6.3, 5.4, 4.5, 3.6, 1.8]:
        draw_arrow(ax, 9.8, cy, 11.85, 5.2, style="-", color="#059669")
    draw_arrow(ax, 9.8, 2.7, 11.85, 2.8, style="-", color="#7c3aed")
    draw_arrow(ax, 9.8, 0.95, 11.85, 1.0, style="-", color="#0284c7")

    plt.tight_layout()
    plt.savefig(os.path.join(DOCS_DIR, "uml_casos_uso.png"))
    plt.close()

# 2. UML CLASES (MVC + POO Herencia/Interfaces/Reportes)
def generar_clases():
    fig, ax = plt.subplots(figsize=(13, 8.5), dpi=180)
    ax.set_xlim(0, 16)
    ax.set_ylim(0, 10)
    ax.axis("off")

    ax.text(8, 9.65, "Diagrama de Clases — Arquitectura MVC, JDBC y Jerarquía POO", ha="center", fontsize=13, fontweight="bold", color="#0f172a")

    draw_box(ax, 0.4, 7.4, 3.2, 1.8, "CIndicadores (Application)", [
        "- listaproducto: ListCrud<Producto>",
        "- listacategoria: ListCrud<Categoria>",
        "- listasubcategoria: ListCrud<Subcategoria>",
        "+ cargadedatos(): void",
        "+ start(stage: Stage): void"
    ], header_bg="#1e3a8a")

    draw_box(ax, 4.3, 7.6, 3.2, 1.6, "CVista (Vista Pasiva FXML)", [
        "- @FXML tabPrincipal, tProductos...",
        "- @FXML tVentasDev, cbReporteJasper...",
        "+ getters públicos (@FXML)"
    ], header_bg="#0f766e")

    draw_box(ax, 8.2, 7.1, 3.8, 2.1, "CPrincipal (Controlador MVC)", [
        "- vista: CVista",
        "+ realizarCobro(): void",
        "+ procesarDevolucion(total: boolean)",
        "+ generarVistaPreviaJasper(): void",
        "+ aplicarFiltrosCatalogo(): void"
    ], header_bg="#0f172a")

    draw_box(ax, 12.6, 7.4, 3.0, 1.8, "BaseDatos / ListCrud<T>", [
        "- conexion: Connection",
        "+ consultar(tabla, campos, cond)",
        "+ ejecutar(sql, params): boolean",
        "+ insertarYObtenerId(sql, params)",
        "+ ListCrud<T>: CRUD observable"
    ], header_bg="#334155")

    draw_box(ax, 0.4, 4.3, 3.4, 2.2, "<<abstract>> ConexionBD\n(implements AutoCloseable)", [
        "- conexion: Connection",
        "# construirURL(srv, bd): String",
        "+ getConexion(): Connection",
        "+ cerrarConexion(): void"
    ], header_bg="#7c2d12")

    draw_box(ax, 0.3, 1.5, 2.1, 1.5, "Conexion_SQLServer", [
        "+ SERVIDOR_DEFAULT",
        "+ conectarDefault()",
        "# construirURL()"
    ], header_bg="#9a3412")

    draw_box(ax, 2.6, 1.5, 2.0, 1.5, "Conexion_Access", [
        "# construirURL()"
    ], header_bg="#9a3412")

    draw_box(ax, 5.2, 4.3, 5.0, 2.2, "Entidades del Modelo (SQL Server)", [
        "• Categoria (id, nombre, estado)",
        "• Subcategoria (id, idCategoria, nombre, estado)",
        "• Producto (id, cb, qr, precioCompra/Venta, stock, imagen)",
        "• Venta / DetalleVenta (folio, subtotal, iva, descuento, total)",
        "• Devolucion / CorteCaja / MovimientoInventario"
    ], header_bg="#0369a1")

    draw_box(ax, 10.8, 4.4, 4.8, 2.1, "<<interface>> ExportablePDF\n+ <<abstract>> ReporteBase", [
        "# codigo, titulo, archivoJrxml: String",
        "+ generarJasperPrint(conn): JasperPrint",
        "+ exportarPDF(conn, destino): boolean",
        "# agregarParametrosEspecificos(map)"
    ], header_bg="#6d28d9")

    sub_reps = [
        (10.5, 1.5, "ReporteInventario"),
        (12.2, 1.5, "ReporteVentas"),
        (13.8, 1.5, "ReporteDevoluciones"),
        (10.5, 0.4, "ReporteResumenEjecutivo"),
    ]
    for rx, ry, rnom in sub_reps:
        w_b = 2.6 if "Ejecutivo" in rnom else 1.55
        draw_box(ax, rx, ry, w_b, 0.8, rnom, None, header_bg="#5b21b6", fs=7.5)

    draw_box(ax, 5.2, 1.4, 4.6, 1.7, "MotorPromocionesIA & Generadores PDF", [
        "+ MotorPromocionesIA.analizarYGenerarPromociones()",
        "+ GeneradorTicketsPDF.generarTicketVenta(...)",
        "+ GeneradorTicketsPDF.generarComprobanteDevolucion(...)",
        "+ GeneradorQR / ImpresorEtiquetasPDF / ServidorQR"
    ], header_bg="#047857")

    draw_arrow(ax, 3.6, 8.3, 4.3, 8.3, label="carga")
    draw_arrow(ax, 8.2, 8.3, 7.5, 8.3, label="usa")
    draw_arrow(ax, 12.0, 8.3, 12.6, 8.3, label="consulta JDBC")
    draw_arrow(ax, 1.35, 3.0, 1.8, 4.3, label="extends")
    draw_arrow(ax, 3.6, 3.0, 2.5, 4.3, label="extends")
    draw_arrow(ax, 10.0, 7.1, 7.7, 6.5, label="gestiona")
    draw_arrow(ax, 11.2, 7.1, 13.0, 6.5, label="genera")
    draw_arrow(ax, 11.2, 2.3, 12.5, 4.4, label="extends")
    draw_arrow(ax, 13.0, 2.3, 13.2, 4.4)
    draw_arrow(ax, 14.5, 2.3, 14.2, 4.4)

    plt.tight_layout()
    plt.savefig(os.path.join(DOCS_DIR, "uml_clases.png"))
    plt.close()

# 3. UML ACTIVIDADES (Venta + Devolución)
def generar_actividades():
    fig, ax = plt.subplots(figsize=(11, 7.5), dpi=180)
    ax.set_xlim(0, 14)
    ax.set_ylim(0, 9.5)
    ax.axis("off")

    ax.text(7, 9.1, "Diagrama de Actividades — Procesos de Venta y Devolución", ha="center", fontsize=13, fontweight="bold", color="#0f172a")

    # Rama izquierda: Venta
    ax.text(3.5, 8.5, "Flujo A: Proceso de Venta con Promos e IVA", ha="center", fontsize=10, fontweight="bold", color="#047857")
    pasos_v = [
        (3.5, 7.7, "Escanear código de barras / QR"),
        (3.5, 6.7, "Validar estado activo y stock en BD"),
        (3.5, 5.7, "Aplicar Promociones (Combo/2x1/Desc) y desglosar IVA 16%"),
        (3.5, 4.7, "Capturar monto recibido y calcular cambio"),
        (3.5, 3.7, "Transacción SQL Server: Ventas + Detalle + Stock + Mov"),
        (3.5, 2.7, "Actualizar Corte de Caja activo"),
        (3.5, 1.7, "Generar y abrir Ticket de Venta PDF"),
    ]
    for px, py, txt in pasos_v:
        draw_box(ax, px - 2.6, py - 0.35, 5.2, 0.68, txt, None, header_bg="#059669", fs=8.2)
    for i in range(len(pasos_v) - 1):
        draw_arrow(ax, 3.5, pasos_v[i][1] - 0.35, 3.5, pasos_v[i+1][1] + 0.33)

    # Rama derecha: Devolución
    ax.text(10.5, 8.5, "Flujo B: Proceso de Devolución Total/Parcial", ha="center", fontsize=10, fontweight="bold", color="#b91c1c")
    pasos_d = [
        (10.5, 7.7, "Buscar Ticket por Folio en VistaResumenVentas"),
        (10.5, 6.7, "Cargar partidas en VistaVentasDetalladas"),
        (10.5, 5.7, "Elegir Devolución Parcial (artículo) o Total (ticket)"),
        (10.5, 4.7, "Ingresar motivo y validar cantidad disponible"),
        (10.5, 3.7, "Transacción SQL: Devoluciones + Detalle_Devoluciones"),
        (10.5, 2.7, "Reintegrar stock en Productos + Movimiento DEVOLUCION"),
        (10.5, 1.7, "Emitir Comprobante Oficial de Devolución PDF"),
    ]
    for px, py, txt in pasos_d:
        draw_box(ax, px - 2.6, py - 0.35, 5.2, 0.68, txt, None, header_bg="#dc2626", fs=8.2)
    for i in range(len(pasos_d) - 1):
        draw_arrow(ax, 10.5, pasos_d[i][1] - 0.35, 10.5, pasos_d[i+1][1] + 0.33)

    plt.tight_layout()
    plt.savefig(os.path.join(DOCS_DIR, "uml_actividades.png"))
    plt.close()

# 4. UML SECUENCIA (JasperReports + JDBC)
def generar_secuencia():
    fig, ax = plt.subplots(figsize=(12, 7.2), dpi=180)
    ax.set_xlim(0, 14)
    ax.set_ylim(0, 9)
    ax.axis("off")

    ax.text(7, 8.6, "Diagrama de Secuencia — Generación de Reportes JasperReports (.jrxml)", ha="center", fontsize=12.5, fontweight="bold", color="#0f172a")

    lifelines = [
        (1.4, "Administrador\n(Usuario)"),
        (4.1, "CPrincipal\n(Controlador)"),
        (7.0, "ReporteBase\n(POO Reportes)"),
        (9.9, "Conexion_SQLServer\n(JDBC)"),
        (12.6, "JasperReports\n(.jrxml / PDF)"),
    ]
    for lx, lnom in lifelines:
        draw_box(ax, lx - 1.05, 7.5, 2.1, 0.72, lnom, None, header_bg="#0f172a", fs=8)
        ax.plot([lx, lx], [0.8, 7.5], linestyle="--", color="#94a3b8", linewidth=1.2)

    msgs = [
        (1.4, 4.1, 6.8, "1. Selecciona reporte, fechas y categoría"),
        (4.1, 7.0, 6.0, "2. setFiltros(fechaIni, fechaFin, idCat, idSub)"),
        (4.1, 9.9, 5.2, "3. conectarDefault() -> Connection"),
        (4.1, 7.0, 4.4, "4. generarJasperPrint(conn)"),
        (7.0, 12.6, 3.6, "5. JasperCompileManager.compileReport(.jrxml)"),
        (12.6, 9.9, 2.9, "6. Ejecuta <queryString> sobre Vistas SQL"),
        (12.6, 7.0, 2.2, "7. Retorna JasperPrint relleno"),
        (7.0, 4.1, 1.5, "8. renderizarPaginaPreview() / exportarPDF()"),
    ]
    for x1, x2, y, txt in msgs:
        draw_arrow(ax, x1, y, x2, y, label=txt, color="#1e3a8a")

    plt.tight_layout()
    plt.savefig(os.path.join(DOCS_DIR, "uml_secuencia.png"))
    plt.close()

generar_casos_uso()
generar_clases()
generar_actividades()
generar_secuencia()
print("4 Diagramas UML generados correctamente en docs/!")
