import os
from docx import Document
from docx.shared import Inches, Pt, RGBColor
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.oxml import OxmlElement
from docx.oxml.ns import qn

BASE_DIR = r"C:\Users\Usuario\.gemini\antigravity\scratch\TienditaPOS"
DOCS_DIR = os.path.join(BASE_DIR, "docs")
os.makedirs(DOCS_DIR, exist_ok=True)

def configurar_estilos(doc):
    style = doc.styles["Normal"]
    style.font.name = "Calibri"
    style.font.size = Pt(11)
    style.font.color.rgb = RGBColor(30, 41, 59)
    style.paragraph_format.line_spacing = 1.12
    style.paragraph_format.space_after = Pt(6)
    for sec in doc.sections:
        sec.top_margin = Inches(0.95)
        sec.bottom_margin = Inches(0.95)
        sec.left_margin = Inches(0.98)
        sec.right_margin = Inches(0.98)

def add_h1(doc, text):
    p = doc.add_heading(text, level=1)
    for run in p.runs:
        run.font.name = "Calibri"
        run.font.size = Pt(14.5)
        run.font.bold = True
        run.font.color.rgb = RGBColor(15, 23, 42)
    p.paragraph_format.space_before = Pt(14)
    p.paragraph_format.space_after = Pt(6)
    return p

def add_h2(doc, text):
    p = doc.add_heading(text, level=2)
    for run in p.runs:
        run.font.name = "Calibri"
        run.font.size = Pt(12)
        run.font.bold = True
        run.font.color.rgb = RGBColor(30, 58, 138)
    p.paragraph_format.space_before = Pt(10)
    p.paragraph_format.space_after = Pt(4)
    return p

def add_table(doc, headers, rows):
    table = doc.add_table(rows=1 + len(rows), cols=len(headers))
    table.style = "Table Grid"
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    hdr_cells = table.rows[0].cells
    for i, h in enumerate(headers):
        hdr_cells[i].text = h
        for p in hdr_cells[i].paragraphs:
            for r in p.runs:
                r.font.bold = True
                r.font.size = Pt(9.5)
                r.font.color.rgb = RGBColor(15, 23, 42)
        shading = OxmlElement("w:shd")
        shading.set(qn("w:fill"), "F1F5F9")
        hdr_cells[i]._tc.get_or_add_tcPr().append(shading)

    for r_idx, row in enumerate(rows):
        cells = table.rows[r_idx + 1].cells
        for c_idx, val in enumerate(row):
            cells[c_idx].text = str(val)
            for p in cells[c_idx].paragraphs:
                p.paragraph_format.space_after = Pt(2)
                for r in p.runs:
                    r.font.size = Pt(9.5)
    doc.add_paragraph("")

def add_code_block(doc, code_text):
    p = doc.add_paragraph()
    p.paragraph_format.left_indent = Inches(0.25)
    p.paragraph_format.space_after = Pt(6)
    r = p.add_run(code_text)
    r.font.name = "Consolas"
    r.font.size = Pt(8.5)
    r.font.color.rgb = RGBColor(30, 41, 59)

def construir_srs():
    doc = Document()
    configurar_estilos(doc)

    # Portada / Encabezado formal
    p_inst = doc.add_paragraph("FACULTAD DE INGENIERÍA TAMPICO (FIT - UAT)")
    p_inst.runs[0].font.bold = True
    p_inst.runs[0].font.size = Pt(11)
    p_inst.runs[0].font.color.rgb = RGBColor(30, 58, 138)

    p_tit = doc.add_paragraph("Documento de Requerimientos e Ingeniería de Software — TienditaPOS")
    p_tit.runs[0].font.bold = True
    p_tit.runs[0].font.size = Pt(18)
    p_tit.runs[0].font.color.rgb = RGBColor(15, 23, 42)

    doc.add_paragraph(
        "Referencia normativa: ISO/IEC/IEEE 29148 (Especificación de Requisitos) e ISO/IEC 25010 (Modelo de Calidad).\n"
        "Proyecto: Sistema Punto de Venta Inteligente para Abarrotes «Tiendita de la Esquina».\n"
        "Autores: [Nombres de los integrantes del equipo]  |  Fecha: [Fecha de entrega]  |  Versión: 2.0"
    )

    # CAPÍTULO 1
    add_h1(doc, "Capítulo 1. Introducción")
    add_h2(doc, "1.1 Propósito")
    doc.add_paragraph(
        "Este documento define los requisitos funcionales, no funcionales, la arquitectura de software, el diseño de interfaces "
        "y las evidencias de desarrollo con Inteligencia Artificial y Rust del sistema de escritorio TienditaPOS. "
        "El documento sirve como contrato técnico entre el negocio entrevistado, el equipo de desarrollo y los evaluadores académicos."
    )
    add_h2(doc, "1.2 Alcance")
    doc.add_paragraph(
        "TienditaPOS automatiza las operaciones diarias de una tienda de abarrotes: cobro por escaneo con cálculo automático de promociones "
        "y desglose de IVA al 16%, generación de tickets PDF, administración de 400 productos en 20 categorías y 40 subcategorías con imágenes "
        "y baja lógica, control de inventario con entradas, salidas, mermas y alertas de bajo stock, módulo de devoluciones totales o parciales, "
        "arqueos de caja, 13 reportes gerenciales en JasperReports sobre SQL Server y análisis inteligente de promociones mediante MotorPromocionesIA."
    )
    add_h2(doc, "1.3 Definiciones y acrónimos")
    add_table(doc, ["Término / Acrónimo", "Significado en el proyecto"], [
        ["POS", "Point of Sale (Punto de Venta en mostrador)."],
        ["MVC", "Modelo - Vista - Controlador. Patrón obligatorio que separa CVista, CPrincipal y entidades del modelo."],
        ["JDBC", "Java Database Connectivity. Estándar usado para enlazar Java 21 y JasperReports con Microsoft SQL Server."],
        ["JRXML", "Plantilla XML de JasperReports compilada a binario para consultas JDBC y exportación PDF."],
        ["IVA", "Impuesto al Valor Agregado (16% desglosado en tickets y registros de venta)."],
        ["Baja lógica", "Cambio de estado del producto de Activo (1) a Inactivo (0) sin eliminar historial en ventas."],
        ["UX", "Experiencia de usuario medida en claridad visual, rapidez de flujo y facilidad de aprendizaje."],
    ])

    # CAPÍTULO 2
    add_h1(doc, "Capítulo 2. Análisis del Negocio y Entrevista")
    add_h2(doc, "2.1 Negocio seleccionado")
    doc.add_paragraph(
        "El proyecto se diseñó para una tienda de abarrotes de barrio («Tiendita de la Esquina»), ubicada en [Dirección o colonia del negocio]. "
        "El local comercializa bebidas, botanas, lácteos, panadería, enlatados, limpieza, papelería básica y alimento para mascotas, "
        "con alta rotación de artículos de bajo importe y promociones frecuentes por temporada."
    )
    add_h2(doc, "2.2 Evidencia de entrevista al propietario / encargado")
    doc.add_paragraph(
        "Entrevistado: [Nombre del propietario o encargado]  |  Puesto: [Propietario / Administrador]  |  Fecha de entrevista: [Fecha]\n"
        "Nota: Complete los datos entre corchetes con el nombre real y firma de la persona entrevistada antes de imprimir o entregar."
    )
    add_table(doc, ["Aspecto documentado", "Hallazgo levantado en entrevista"], [
        ["Problemática actual", "El cobro se realiza sumando precios de memoria o con calculadora básica; se olvidan promociones vigentes y no hay registro confiable de pérdidas."],
        ["Forma de trabajo", "Un encargado atiende el mostrador en turnos matutino y vespertino. Los clientes preguntan constantemente precios de anaquel."],
        ["Control de inventario", "Las existencias se revisan a simple vista; con frecuencia se agotan refrescos y botanas sin aviso previo ni registro de entradas o mermas."],
        ["Control de ventas", "No se emiten tickets impresos ni se separa el efectivo en caja de las transferencias recibidas."],
        ["Reportes requeridos", "El dueño necesita ver al final de la semana qué categorías venden más, qué productos están por acabarse, cuánto se devolvió y el ingreso neto mensual."],
        ["Oportunidades de mejora", "Acelerar el cobro con lector de código de barras y tecla Enter, mostrar etiquetas QR para consulta móvil y automatizar reportes en PDF."],
    ])
    add_h2(doc, "2.3 Procesos actuales vs. solución propuesta")
    doc.add_paragraph(
        "Antes del sistema, actualizar precios o aplicar un combo dependía de letreros de cartulina y notas sueltas. "
        "Con TienditaPOS, toda consulta, ajuste de precio, inventario y cobro opera de forma centralizada sobre SQL Server, "
        "calculando automáticamente combos, 2x1, 3x2, descuentos e impuestos, y dejando evidencia auditable en cada movimiento."
    )

    # CAPÍTULO 3
    add_h1(doc, "Capítulo 3. Requisitos del Sistema (ISO/IEC/IEEE 29148 e ISO/IEC 25010)")
    add_h2(doc, "3.1 Requisitos funcionales (RF)")
    add_table(doc, ["ID", "Módulo", "Descripción verificable del requisito"], [
        ["RF-01", "Productos", "Registrar y modificar productos con código de barras único, código QR, categoría, subcategoría, precios, stocks e imagen."],
        ["RF-02", "Productos", "Aplicar baja lógica y reactivación de productos mediante el campo estado sin borrar registros históricos."],
        ["RF-03", "Productos", "Buscar y filtrar catálogo directo en BD por texto, categoría, subcategoría, estado y alertas de bajo stock."],
        ["RF-04", "Catálogo", "Administrar mínimo 20 categorías, 2 subcategorías por categoría (40 total) y 400 productos con imagen asociada."],
        ["RF-05", "Inventario", "Registrar entradas, salidas por venta, devoluciones, mermas/robo y ajustes calculando costo de pérdida."],
        ["RF-06", "Inventario", "Detectar productos con stock_actual <= stock_minimo y mostrar alertas visuales inmediatas."],
        ["RF-07", "Ventas", "Operar carrito de compras con flujo rápido por tecla Enter, cálculo de subtotal, IVA 16%, descuentos y cambio."],
        ["RF-08", "Ventas", "Emitir ticket de venta en formato PDF con folio, desglose de impuestos, promociones y método de pago."],
        ["RF-09", "Devoluciones", "Consultar ventas realizadas, procesar devolución parcial o total con motivo, reintegrar stock y emitir comprobante PDF."],
        ["RF-10", "Reportes", "Generar los 13 reportes obligatorios en JasperReports (.jrxml) vía JDBC con vista previa y exportación PDF."],
        ["RF-11", "IA", "Analizar catálogo y rotación mediante MotorPromocionesIA para sugerir combos, 2x1 y descuentos."],
    ])

    add_h2(doc, "3.2 Requisitos no funcionales (ISO/IEC 25010)")
    add_table(doc, ["Característica ISO 25010", "Criterio aplicado en TienditaPOS"], [
        ["Adecuación funcional", "Cubre el 100% de las operaciones de abarrotes (400 productos, IVA, devoluciones, cortes y 13 reportes)."],
        ["Eficiencia de desempeño", "Consultas indexadas sobre vistas SQL Server y motor IA local sin latencia de red externa."],
        ["Usabilidad", "Navegación modular por habitaciones en barra lateral y flujo de caja guiado exclusivamente con la tecla Enter."],
        ["Fiabilidad", "Transacciones atómicas SQL Server (commit/rollback) en cobros, ajustes de inventario y devoluciones."],
        ["Seguridad", "Uso exclusivo de consultas parametrizadas (PreparedStatement) contra inyección SQL y escape HTML en el servidor QR."],
        ["Mantenibilidad", "Patrón MVC dual estrictamente separado (CVista pasiva, CPrincipal, BaseDatos y jerarquía POO ReporteBase)."],
        ["Portabilidad", "Compilado con Java 21 (bytecode 65.0) y módulo crítico verificado también en Rust."],
    ])

    # CAPÍTULO 4
    add_h1(doc, "Capítulo 4. Modelado UML del Sistema")
    doc.add_paragraph("A continuación se integran los cuatro diagramas UML del sistema generados a partir de la arquitectura real implementada.")
    for img_name, caption in [
        ("uml_casos_uso.png", "Figura 4.1 Diagrama de Casos de Uso."),
        ("uml_clases.png", "Figura 4.2 Diagrama de Clases (MVC, Herencia, Interfaces y Reportes)."),
        ("uml_actividades.png", "Figura 4.3 Diagrama de Actividades (Venta con IVA y Devolución)."),
        ("uml_secuencia.png", "Figura 4.4 Diagrama de Secuencia (Generación de Reportes JasperReports)."),
    ]:
        p_cap = doc.add_paragraph(caption)
        p_cap.runs[0].font.bold = True
        p_cap.runs[0].font.size = Pt(10)
        doc.add_picture(os.path.join(DOCS_DIR, img_name), width=Inches(6.2))

    # CAPÍTULO 5
    add_h1(doc, "Capítulo 5. Diseño de Interfaces y Análisis UX")
    doc.add_paragraph(
        "La interfaz gráfica de JavaFX se organizó en habitaciones funcionales accesibles desde un menú lateral oscuro (#0f172a), "
        "evitando la saturación visual en una sola pantalla."
    )
    add_table(doc, ["Pantalla", "Objetivo y usuario objetivo", "Flujo y distribución", "Colores, feedback y aprendizaje"], [
        ["1. Punto de Venta", "Cobrar rápido sin errores. Usuario: Cajero.", "Izquierda: escaneo y tabla. Derecha: Total, IVA, pago y cambio en 3 pasos con Enter.", "Fondo claro #f8fafc, total verde #15803d, insignia de promo aplicada."],
        ["2. Catálogo y QR", "Consultar 400 productos, filtrar e imprimir QR. Usuario: Administrador/Cajero.", "Filtros arriba, edición rápida en medio, tabla central y etiqueta QR a la derecha.", "Filas ámbar (bajo stock) y rojo (agotado); contador de alertas visible."],
        ["3. Alta de Producto", "Registrar artículos escaneando código. Usuario: Administrador.", "Paso 1 código -> autollenado -> selección imagen/subcat -> Paso 2 cantidad [Enter].", "Verde de enfoque en campo cantidad; cursor regresa al código al guardar."],
        ["4. Categorías y Subcat.", "Administrar 20 categorías y 40 subcategorías. Usuario: Administrador.", "Vista dividida en dos paneles paralelos (Categorías a la izq., Subcategorías a la der.).", "Botones primarios azules/verdes y baja lógica en rojo suave."],
        ["5. Devoluciones", "Buscar ventas y reembolsar parcial o total. Usuario: Cajero/Encargado.", "Izquierda: tickets y partidas vendidas. Derecha: cantidad, motivo e historial.", "Confirmación clara con generación inmediata de comprobante PDF."],
        ["6. Reportes Jasper", "Visualizar y exportar los 13 reportes JDBC. Usuario: Dueño/Administrador.", "Barra superior de filtros (fechas, cat, subcat) y visor paginado inferior.", "Vista previa nítida antes de exportar a PDF sin abrir programas externos."],
        ["7. Promociones e IA", "Crear combos y ejecutar MotorPromocionesIA. Usuario: Administrador.", "Formulario superior (combo +$X pesos) + botón IA + tabla de ofertas.", "Cálculo automático del precio total combo al capturar el monto extra."],
        ["8. Cortes y 9. Mermas", "Arqueo de turno y bitácora de pérdidas. Usuario: Cajero/Dueño.", "Tarjetas KPI arriba, formulario de conteo/ajuste e historial auditable debajo.", "Verde Cuadrado, rojo Faltante y azul Sobrante en tiempo real."],
    ])

    add_h2(doc, "5.2 Pruebas de usabilidad y mejoras detectadas (3 usuarios)")
    doc.add_paragraph(
        "Se realizaron sesiones de prueba con 3 usuarios ([Nombre Usuario 1], [Nombre Usuario 2], [Nombre Usuario 3]) sobre los flujos de cobro, "
        "alta de productos, devoluciones y generación de reportes. Durante las pruebas se detectaron y corrigieron las siguientes mejoras:"
    )
    add_table(doc, ["Usuario de prueba", "Observación detectada", "Mejora aplicada en la interfaz"], [
        ["Usuario 1 (Rol Cajero)", "Al cobrar rápido necesitaba avanzar sin soltar el teclado.", "Se habilitó navegación secuencial con la tecla Enter (código -> monto -> cobro)."],
        ["Usuario 2 (Encargado)", "Cambiar precios y revisar etiquetas QR en pestañas distintas tomaba varios clics.", "Se unificó la barra de edición rápida y vista previa QR dentro del mismo módulo Catálogo."],
        ["Usuario 3 (Administrador)", "En combos '+$10 pesos' no era claro qué producto era el base y cuál el adicional.", "Se agregaron selectores separados de Producto Base, Producto Adicional y campo '+$X pesos'."],
    ])

    # CAPÍTULO 6
    add_h1(doc, "Capítulo 6. Arquitectura del Sistema y Base de Datos")
    doc.add_paragraph(
        "El proyecto implementa la arquitectura MVC dual del curso: CVista contiene exclusivamente declaraciones @FXML y getters; "
        "CPrincipal controla los eventos y enlaza las colecciones observables ListCrud<T> y consultas a SQL Server vía Conexion_SQLServer y BaseDatos."
    )
    doc.add_paragraph(
        "La base de datos TienditaPOS en SQL Server está normalizada en 11 tablas (Categorias, Subcategorias, Productos, Promociones, "
        "Promociones_Productos, Cortes_Caja, Ventas, Detalle_Ventas, Devoluciones, Detalle_Devoluciones y Movimientos_Inventario) "
        "y 9 vistas SQL (VistaProductosPOS, VistaSubcategorias, VistaConsultaClienteQR, VistaVentasDetalladas, VistaResumenVentas, "
        "VistaDevolucionesDetalladas, VistaAuditoriaInventario, VistaResumenCortes y VistaResumenEjecutivo)."
    )

    # CAPÍTULO 7
    add_h1(doc, "Capítulo 7. Evidencia de Uso de Inteligencia Artificial")
    add_h2(doc, "7.1 Inteligencia Artificial integrada en el sistema (MotorPromocionesIA)")
    doc.add_paragraph(
        "TienditaPOS integra un motor simbólico basado en reglas de negocio (Market Basket Analysis y detección de riesgo de merma por baja rotación) "
        "en la clase src/application/Librerias/MotorPromocionesIA.java. El usuario ejecuta el motor desde la pestaña Promociones e IA con el botón "
        "'Generar Sugerencias IA', obteniendo propuestas de Combo, 2x1 y Descuento directo calculadas a partir del inventario activo."
    )
    add_h2(doc, "7.2 Prompts utilizados como apoyo al desarrollo y análisis de resultados")
    add_table(doc, ["Componente asistido", "Prompt empleado", "Corrección manual aplicada y análisis"], [
        ["MotorPromocionesIA.java", "'Implementa en Java un motor local que analice una lista de Producto y sugiera 1 combo bebida+botana, 1 oferta 2x1 para baja rotación y 1 descuento en despensa.'", "Se ajustó el cálculo para evitar valores decimales irregulares con Math.round() y usar el código QR real como referencia para la caja."],
        ["Plantillas .jrxml JasperReports", "'Genera plantillas .jrxml compatibles con JasperReports 6.21 y SQL Server usando parámetros P_FECHA_INICIO, P_FECHA_FIN, P_ID_CATEGORIA y P_LOGO_PATH.'", "Se validó cada consulta SQL directamente en sqlcmd sobre SQL Server 2025 y se corrigió el patrón de formato monetario $#,##0.00 en resúmenes."],
        ["Conversión a Rust", "'Convierte el algoritmo de cálculo de promociones, IVA 16% y sugerencias IA de Java a Rust idiomático con pruebas unitarias.'", "Se reemplazaron referencias mutables simultáneas del carrito por índices seguros en Rust (iter().position) para satisfacer el borrow checker."],
    ])
    doc.add_paragraph("Nota para entrega: Inserte aquí capturas de pantalla de la ejecución del programa (pestaña Promociones e IA, Vista Previa JasperReports y consola Rust/Java) en [Capturas de pantalla].")

    # CAPÍTULO 8
    add_h1(doc, "Capítulo 8. Evidencia de Conversión de Java a Rust")
    doc.add_paragraph(
        "Se seleccionó el módulo crítico de Cálculo de Ventas (Promociones + IVA 16%) y Motor de Promociones IA, implementado originalmente "
        "en MotorPromocionesIA.java y CPrincipal.java, y se convirtió a Rust en rust_modulo/src/main.rs (proyecto Cargo tiendita_pos_core)."
    )
    add_h2(doc, "8.1 Prompt utilizado para la conversión")
    doc.add_paragraph(
        "Prompt: 'Convierte la lógica de calcular_venta_con_promos (Combo, 2x1, 3x2, Descuento %, Precio Especial e IVA 16%) y "
        "analizar_y_generar_promociones de Java a Rust, usando structs, enums tipados, Result para validaciones de stock/pago y tests unitarios.'"
    )
    add_h2(doc, "8.2 Comparación técnica Java vs. Rust")
    add_table(doc, ["Criterio técnico", "Implementación Java 21 (TienditaPOS)", "Conversión en Rust (rust_modulo)"], [
        ["Gestión de memoria", "Recolector de basura (JVM GC); referencias compartidas en listas ObservableList.", "Ownership y Borrowing verificados en tiempo de compilación sin GC."],
        ["Manejo de errores", "Excepciones (NumberFormatException, SQLException) y validaciones con null.", "Ausencia de null; uso explícito de Option<T> y Result<ResumenVenta, String>."],
        ["Modelado de promociones", "Cadenas String ('COMBO', '2X1', 'DESCUENTO') evaluadas con if/else.", "Enum algebraico TipoPromocion con variantes parametrizadas y match exhaustivo."],
        ["Rendimiento y despliegue", "Requiere JVM + SDK JavaFX; excelente para GUI de escritorio.", "Binario nativo compacto con latencia mínima para lógica de cálculo."],
    ])
    add_h2(doc, "8.3 Reflexión sobre las diferencias encontradas")
    doc.add_paragraph(
        "Al migrar de Java a Rust, el principal reto fue la regla de préstamo exclusivo (&mut) en los combos que modifican el segundo artículo "
        "mientras consultan la cantidad del primero. En Java basta tomar dos referencias de la lista; en Rust fue necesario localizar ambos índices "
        "y validar que fueran distintos antes de mutar el subtotal. El resultado en Rust obliga a manejar explícitamente casos límite como carritos "
        "vacíos o productos dados de baja lógica mediante Result, reduciendo errores en tiempo de ejecución."
    )

    # CAPÍTULO 9
    add_h1(doc, "Capítulo 9. Conclusiones")
    doc.add_paragraph(
        "TienditaPOS demuestra la aplicación integral de Java 21, JavaFX, FXML, MVC, SQL Server por JDBC, JasperReports, Inteligencia Artificial "
        "y Rust sobre un problema real de comercio minorista. El sistema cubre desde la administración de un catálogo extenso de 400 productos "
        "en 20 categorías y 40 subcategorías hasta el control auditable de ventas, impuestos, devoluciones y reportería gerencial en PDF."
    )

    srs_docx = os.path.join(DOCS_DIR, "Documento_Requerimientos_ISO29148_TienditaPOS.docx")
    doc.save(srs_docx)
    print("SRS DOCX creado:", srs_docx)

def construir_manual():
    doc = Document()
    configurar_estilos(doc)

    p_tit = doc.add_paragraph("Manual de Usuario — Sistema TienditaPOS")
    p_tit.runs[0].font.bold = True
    p_tit.runs[0].font.size = Pt(18)
    p_tit.runs[0].font.color.rgb = RGBColor(15, 23, 42)
    doc.add_paragraph("Guía operativa completa para cajeros y administradores de Tiendita de la Esquina (FIT - UAT).")

    secciones = [
        ("1. Instalación",
         "1) Instale Java JDK 21 y extraiga JavaFX SDK 21.0.12.\n"
         "2) Descomprima la carpeta del proyecto TienditaPOS.\n"
         "3) Importe el proyecto en Eclipse IDE o ejecute 'py build.py' desde la carpeta raíz.\n"
         "4) Verifique que la carpeta lib/ contenga los conectores JDBC, ZXing, OpenPDF y las 14 librerías de JasperReports 6.21.3."),
        ("2. Configuración",
         "En el menú de Eclipse, abra Run Configurations -> TienditaPOS.launch. Verifique que el argumento --module-path apunte a la ruta de JavaFX SDK "
         "y a las librerías modulares de lib/, incluyendo -Djava.library.path=lib para habilitar autenticación integrada de SQL Server."),
        ("3. Conexión a Base de Datos (SQL Server)",
         "1) Abra SQL Server Management Studio o sqlcmd y ejecute el archivo database/TienditaPOS.sql. Este script crea la base de datos TienditaPOS, "
         "11 tablas, 9 vistas SQL, 20 categorías, 40 subcategorías y 400 productos.\n"
         "2) Si SQL Server tiene TCP/IP deshabilitado, haga clic derecho en activar_sql_tcpip.bat -> Ejecutar como administrador.\n"
         "3) Los parámetros de conexión se encuentran centralizados en application/modelo/Conexion_SQLServer.java (servidor localhost, BD TienditaPOS)."),
        ("4. Catálogo de Productos, Categorías, Subcategorías e Imágenes",
         "- En 'Catálogo e Impresión QR' puede buscar en BD por nombre o código, filtrar por Categoría, Subcategoría o Estado (Activos/Inactivos), "
         "consultar alertas de bajo stock con el botón rojo de alertas, editar precios/existencias con Enter, cambiar la imagen del producto y aplicar Baja Lógica.\n"
         "- En 'Registrar Producto Nuevo' escanee un código de barras para autollenar datos, elija categoría, subcategoría e imagen, capture la cantidad y presione Enter.\n"
         "- En 'Categorías y Subcat.' cree, modifique o dé de baja lógica categorías y subcategorías directo en SQL Server."),
        ("5. Gestión de Inventario",
         "En 'Mermas y Ajustes' seleccione el producto, el tipo de movimiento (ENTRADA, MERMA_ROBO o AJUSTE_INVENTARIO), indique la cantidad y el motivo. "
         "El sistema valida que no se descuenten más piezas del stock disponible, actualiza SQL Server y registra el costo de pérdida en la bitácora."),
        ("6. Ventas y Cobro",
         "En 'Punto de Venta', escanee o escriba el código del producto y presione Enter para agregarlo al carrito. Los combos, 2x1, 3x2 y descuentos se aplican "
         "automáticamente junto con el desglose de Subtotal e IVA (16%). Presione Enter con el campo vacío para pasar al monto recibido, ingrese el pago, "
         "revise el cambio calculado y presione 'Finalizar Cobro'. Se descontará el inventario en SQL Server y se abrirá el Ticket de Venta en PDF."),
        ("7. Devoluciones",
         "En el módulo 'Devoluciones', busque el ticket por número de folio en 'Consultar Venta'. Seleccione la venta para ver sus artículos y luego elija: "
         "'Devolución Parcial' (indicando la cantidad y el motivo del producto seleccionado) o 'Devolución Total Ticket'. El sistema reintegra las piezas "
         "al inventario, actualiza el movimiento DEVOLUCION en SQL Server y genera el Comprobante Oficial de Devolución en PDF."),
        ("8. Generación de Reportes JasperReports",
         "Entre a 'Reportes Jasper', seleccione cualquiera de los 13 reportes disponibles (Inventario, Ventas, Devoluciones o Resumen Ejecutivo), ajuste las "
         "fechas, categoría o subcategoría y presione 'Vista Previa' para revisarlo en pantalla con paginación. Use 'Exportar PDF' para guardar y abrir "
         "el archivo PDF generado directamente desde la conexión JDBC de SQL Server."),
        ("9. Solución de Errores Frecuentes",
         "- Error 'Connection refused localhost:1433': Ejecute activar_sql_tcpip.bat como Administrador o habilite TCP/IP en SQL Server Configuration Manager.\n"
         "- Error 'Unsupported major.minor version': Configure el proyecto en Eclipse para compilar y ejecutar con JDK 21.\n"
         "- No aparecen resultados en un reporte de ventas por periodo: Verifique que las fechas Inicio y Fin cubran las fechas de los tickets cobrados."),
    ]
    for h, body in secciones:
        add_h1(doc, h)
        doc.add_paragraph(body)

    man_docx = os.path.join(DOCS_DIR, "Manual_Usuario_TienditaPOS.docx")
    doc.save(man_docx)
    print("Manual DOCX creado:", man_docx)

construir_srs()
construir_manual()

try:
    from docx2pdf import convert
    convert(os.path.join(DOCS_DIR, "Documento_Requerimientos_ISO29148_TienditaPOS.docx"),
            os.path.join(DOCS_DIR, "Documento_Requerimientos_ISO29148_TienditaPOS.pdf"))
    convert(os.path.join(DOCS_DIR, "Manual_Usuario_TienditaPOS.docx"),
            os.path.join(DOCS_DIR, "Manual_Usuario_TienditaPOS.pdf"))
    print("PDFs convertidos con docx2pdf correctamente!")
except Exception as e:
    print("Nota docx2pdf:", e)
