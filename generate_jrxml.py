import os

OUT_DIR = r"C:\Users\Usuario\.gemini\antigravity\scratch\TienditaPOS\src\application\reportes"
os.makedirs(OUT_DIR, exist_ok=True)

def make_jrxml(name, params_xml, query, fields_xml, col_headers_xml, detail_cells_xml, vars_xml="", summary_xml=""):
    return f"""<?xml version="1.0" encoding="UTF-8"?>
<jasperReport xmlns="http://jasperreports.sourceforge.net/jasperreports"
              xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
              xsi:schemaLocation="http://jasperreports.sourceforge.net/jasperreports http://jasperreports.sourceforge.net/xsd/jasperreport.xsd"
              name="{name}" pageWidth="595" pageHeight="842" columnWidth="555"
              leftMargin="20" rightMargin="20" topMargin="20" bottomMargin="20"
              whenNoDataType="AllSectionsNoDetail">
    <parameter name="P_TITULO" class="java.lang.String"/>
    <parameter name="P_EMPRESA" class="java.lang.String"/>
    <parameter name="P_FECHA_INICIO" class="java.sql.Date"/>
    <parameter name="P_FECHA_FIN" class="java.sql.Date"/>
    <parameter name="P_ID_CATEGORIA" class="java.lang.Integer"/>
    <parameter name="P_ID_SUBCATEGORIA" class="java.lang.Integer"/>
    <parameter name="P_FILTRO_DESC" class="java.lang.String"/>
    <parameter name="P_LOGO_PATH" class="java.lang.String"/>
{params_xml}
    <queryString><![CDATA[{query}]]></queryString>
{fields_xml}
{vars_xml}
    <title>
        <band height="86">
            <rectangle>
                <reportElement x="0" y="0" width="555" height="78" backcolor="#0F172A" mode="Opaque"/>
                <graphicElement><pen lineWidth="0"/></graphicElement>
            </rectangle>
            <image onErrorType="Blank" scaleImage="RetainShape">
                <reportElement x="10" y="9" width="60" height="60"/>
                <imageExpression><![CDATA[$P{{P_LOGO_PATH}}]]></imageExpression>
            </image>
            <textField>
                <reportElement x="80" y="10" width="350" height="16" forecolor="#34D399"/>
                <textElement><font size="10" isBold="true"/></textElement>
                <textFieldExpression><![CDATA[$P{{P_EMPRESA}}]]></textFieldExpression>
            </textField>
            <textField>
                <reportElement x="80" y="27" width="360" height="24" forecolor="#FFFFFF"/>
                <textElement><font size="15" isBold="true"/></textElement>
                <textFieldExpression><![CDATA[$P{{P_TITULO}}]]></textFieldExpression>
            </textField>
            <textField>
                <reportElement x="80" y="53" width="370" height="16" forecolor="#CBD5E1"/>
                <textElement><font size="8.5"/></textElement>
                <textFieldExpression><![CDATA[$P{{P_FILTRO_DESC}}]]></textFieldExpression>
            </textField>
            <staticText>
                <reportElement x="435" y="12" width="110" height="14" forecolor="#94A3B8"/>
                <textElement textAlignment="Right"><font size="7.5" isBold="true"/></textElement>
                <text><![CDATA[GENERADO EL:]]></text>
            </staticText>
            <textField pattern="dd/MM/yyyy HH:mm">
                <reportElement x="435" y="27" width="110" height="18" forecolor="#FFFFFF"/>
                <textElement textAlignment="Right"><font size="9" isBold="true"/></textElement>
                <textFieldExpression><![CDATA[new java.util.Date()]]></textFieldExpression>
            </textField>
        </band>
    </title>
    <columnHeader>
        <band height="24">
            <rectangle>
                <reportElement x="0" y="0" width="555" height="22" backcolor="#1E293B" mode="Opaque"/>
                <graphicElement><pen lineWidth="0"/></graphicElement>
            </rectangle>
{col_headers_xml}
        </band>
    </columnHeader>
    <detail>
        <band height="20">
            <line>
                <reportElement x="0" y="19" width="555" height="1" forecolor="#E2E8F0"/>
            </line>
{detail_cells_xml}
        </band>
    </detail>
    <pageFooter>
        <band height="22">
            <textField>
                <reportElement x="0" y="4" width="350" height="14" forecolor="#64748B"/>
                <textElement><font size="8"/></textElement>
                <textFieldExpression><![CDATA["TienditaPOS • Sistema de Punto de Venta e Inventario (JasperReports + SQL Server)"]]></textFieldExpression>
            </textField>
            <textField>
                <reportElement x="435" y="4" width="120" height="14" forecolor="#64748B"/>
                <textElement textAlignment="Right"><font size="8"/></textElement>
                <textFieldExpression><![CDATA["Página " + $V{{PAGE_NUMBER}}]]></textFieldExpression>
            </textField>
        </band>
    </pageFooter>
{summary_xml}
</jasperReport>
"""

def hdr(x, w, text, align="Left"):
    return f"""            <staticText>
                <reportElement x="{x}" y="3" width="{w}" height="16" forecolor="#FFFFFF"/>
                <textElement textAlignment="{align}"><font size="8.5" isBold="true"/></textElement>
                <text><![CDATA[{text}]]></text>
            </staticText>"""

def cell(x, w, expr, align="Left", pattern=None):
    pat = f' pattern="{pattern}"' if pattern else ''
    return f"""            <textField isBlankWhenNull="true"{pat}>
                <reportElement x="{x}" y="2" width="{w}" height="16" forecolor="#0F172A"/>
                <textElement textAlignment="{align}"><font size="8"/></textElement>
                <textFieldExpression><![CDATA[{expr}]]></textFieldExpression>
            </textField>"""

reports = []

# 1. inv_general.jrxml
reports.append(("inv_general.jrxml", make_jrxml(
    "inv_general",
    '    <parameter name="P_INCLUIR_INACTIVOS" class="java.lang.Integer"/>',
    """SELECT codigo_barras, nombre_producto, categoria, subcategoria, precio_compra, precio_venta, stock_actual, stock_minimo,
       CASE WHEN estado = 1 THEN 'Activo' ELSE 'Inactivo' END AS est_txt
FROM VistaProductosPOS
WHERE ($P{P_INCLUIR_INACTIVOS} = 1 OR estado = 1)
ORDER BY id_producto""",
    """    <field name="codigo_barras" class="java.lang.String"/>
    <field name="nombre_producto" class="java.lang.String"/>
    <field name="categoria" class="java.lang.String"/>
    <field name="subcategoria" class="java.lang.String"/>
    <field name="precio_compra" class="java.math.BigDecimal"/>
    <field name="precio_venta" class="java.math.BigDecimal"/>
    <field name="stock_actual" class="java.lang.Integer"/>
    <field name="stock_minimo" class="java.lang.Integer"/>
    <field name="est_txt" class="java.lang.String"/>""",
    "\n".join([hdr(4, 76, "Código"), hdr(82, 165, "Producto"), hdr(249, 98, "Categoría"), hdr(349, 55, "Compra", "Right"), hdr(406, 55, "Venta", "Right"), hdr(463, 40, "Stock", "Center"), hdr(505, 48, "Estado", "Center")]),
    "\n".join([cell(4, 76, "$F{codigo_barras}"), cell(82, 165, "$F{nombre_producto}"), cell(249, 98, "$F{categoria}"), cell(349, 55, "$F{precio_compra}", "Right", "$#,##0.00"), cell(406, 55, "$F{precio_venta}", "Right", "$#,##0.00"), cell(463, 40, "$F{stock_actual}", "Center"), cell(505, 48, "$F{est_txt}", "Center")]),
    '    <variable name="V_TOTAL_PIEZAS" class="java.lang.Integer" calculation="Sum"><variableExpression><![CDATA[$F{stock_actual}]]></variableExpression></variable>',
    """    <summary><band height="32">
        <rectangle><reportElement x="0" y="4" width="555" height="24" backcolor="#F0FDF4" mode="Opaque"/></rectangle>
        <textField><reportElement x="10" y="8" width="260" height="16" forecolor="#166534"/><textElement><font size="9.5" isBold="true"/></textElement><textFieldExpression><![CDATA["Total productos listados: " + $V{REPORT_COUNT}]]></textFieldExpression></textField>
        <textField><reportElement x="290" y="8" width="255" height="16" forecolor="#166534"/><textElement textAlignment="Right"><font size="9.5" isBold="true"/></textElement><textFieldExpression><![CDATA["Existencia acumulada: " + ($V{V_TOTAL_PIEZAS} != null ? $V{V_TOTAL_PIEZAS} : 0) + " piezas"]]></textFieldExpression></textField>
    </band></summary>"""
)))

# 2. inv_por_categoria.jrxml
reports.append(("inv_por_categoria.jrxml", make_jrxml(
    "inv_por_categoria",
    '    <parameter name="P_INCLUIR_INACTIVOS" class="java.lang.Integer"/>',
    """SELECT codigo_barras, nombre_producto, categoria, subcategoria, precio_venta, stock_actual, (precio_venta * stock_actual) AS valor_inv
FROM VistaProductosPOS
WHERE estado = 1 AND ($P{P_ID_CATEGORIA} = 0 OR id_categoria = $P{P_ID_CATEGORIA})
ORDER BY categoria, nombre_producto""",
    """    <field name="codigo_barras" class="java.lang.String"/>
    <field name="nombre_producto" class="java.lang.String"/>
    <field name="categoria" class="java.lang.String"/>
    <field name="subcategoria" class="java.lang.String"/>
    <field name="precio_venta" class="java.math.BigDecimal"/>
    <field name="stock_actual" class="java.lang.Integer"/>
    <field name="valor_inv" class="java.math.BigDecimal"/>""",
    "\n".join([hdr(4, 76, "Código"), hdr(82, 165, "Producto"), hdr(249, 100, "Categoría"), hdr(351, 80, "Subcategoría"), hdr(433, 45, "P.Venta", "Right"), hdr(480, 32, "Stk", "Center"), hdr(514, 40, "Valor", "Right")]),
    "\n".join([cell(4, 76, "$F{codigo_barras}"), cell(82, 165, "$F{nombre_producto}"), cell(249, 100, "$F{categoria}"), cell(351, 80, "$F{subcategoria}"), cell(433, 45, "$F{precio_venta}", "Right", "$#,##0.00"), cell(480, 32, "$F{stock_actual}", "Center"), cell(514, 40, "$F{valor_inv}", "Right", "$#,##0")]),
    '    <variable name="V_VALOR" class="java.math.BigDecimal" calculation="Sum"><variableExpression><![CDATA[$F{valor_inv}]]></variableExpression></variable>',
    """    <summary><band height="32">
        <rectangle><reportElement x="0" y="4" width="555" height="24" backcolor="#EFF6FF" mode="Opaque"/></rectangle>
        <textField><reportElement x="10" y="8" width="250" height="16" forecolor="#1E3A8A"/><textElement><font size="9.5" isBold="true"/></textElement><textFieldExpression><![CDATA["Productos en categoría: " + $V{REPORT_COUNT}]]></textFieldExpression></textField>
        <textField pattern="$#,##0.00"><reportElement x="300" y="8" width="245" height="16" forecolor="#1E3A8A"/><textElement textAlignment="Right"><font size="9.5" isBold="true"/></textElement><textFieldExpression><![CDATA[$V{V_VALOR}]]></textFieldExpression></textField>
    </band></summary>"""
)))

# 3. inv_por_subcategoria.jrxml
reports.append(("inv_por_subcategoria.jrxml", make_jrxml(
    "inv_por_subcategoria",
    '    <parameter name="P_INCLUIR_INACTIVOS" class="java.lang.Integer"/>',
    """SELECT codigo_barras, nombre_producto, categoria, subcategoria, precio_venta, stock_actual, stock_minimo
FROM VistaProductosPOS
WHERE estado = 1
  AND ($P{P_ID_CATEGORIA} = 0 OR id_categoria = $P{P_ID_CATEGORIA})
  AND ($P{P_ID_SUBCATEGORIA} = 0 OR id_subcategoria = $P{P_ID_SUBCATEGORIA})
ORDER BY categoria, subcategoria, nombre_producto""",
    """    <field name="codigo_barras" class="java.lang.String"/>
    <field name="nombre_producto" class="java.lang.String"/>
    <field name="categoria" class="java.lang.String"/>
    <field name="subcategoria" class="java.lang.String"/>
    <field name="precio_venta" class="java.math.BigDecimal"/>
    <field name="stock_actual" class="java.lang.Integer"/>
    <field name="stock_minimo" class="java.lang.Integer"/>""",
    "\n".join([hdr(4, 76, "Código"), hdr(82, 165, "Producto"), hdr(249, 95, "Categoría"), hdr(346, 100, "Subcategoría"), hdr(448, 45, "Precio", "Right"), hdr(495, 30, "Stk", "Center"), hdr(527, 26, "Mín", "Center")]),
    "\n".join([cell(4, 76, "$F{codigo_barras}"), cell(82, 165, "$F{nombre_producto}"), cell(249, 95, "$F{categoria}"), cell(346, 100, "$F{subcategoria}"), cell(448, 45, "$F{precio_venta}", "Right", "$#,##0.00"), cell(495, 30, "$F{stock_actual}", "Center"), cell(527, 26, "$F{stock_minimo}", "Center")]),
    "",
    """    <summary><band height="28">
        <textField><reportElement x="0" y="6" width="555" height="16" forecolor="#1E293B"/><textElement><font size="9.5" isBold="true"/></textElement><textFieldExpression><![CDATA["Total productos por subcategoría: " + $V{REPORT_COUNT}]]></textFieldExpression></textField>
    </band></summary>"""
)))

# 4. inv_bajo_stock.jrxml
reports.append(("inv_bajo_stock.jrxml", make_jrxml(
    "inv_bajo_stock",
    '    <parameter name="P_INCLUIR_INACTIVOS" class="java.lang.Integer"/>',
    """SELECT codigo_barras, nombre_producto, categoria, subcategoria, stock_actual, stock_minimo,
       (stock_minimo - stock_actual + 10) AS resurtido_sugerido
FROM VistaProductosPOS
WHERE estado = 1 AND stock_actual <= stock_minimo
ORDER BY stock_actual ASC, nombre_producto""",
    """    <field name="codigo_barras" class="java.lang.String"/>
    <field name="nombre_producto" class="java.lang.String"/>
    <field name="categoria" class="java.lang.String"/>
    <field name="subcategoria" class="java.lang.String"/>
    <field name="stock_actual" class="java.lang.Integer"/>
    <field name="stock_minimo" class="java.lang.Integer"/>
    <field name="resurtido_sugerido" class="java.lang.Integer"/>""",
    "\n".join([hdr(4, 76, "Código"), hdr(82, 175, "Producto en Alerta"), hdr(259, 105, "Categoría"), hdr(366, 75, "Subcat."), hdr(443, 36, "Actual", "Center"), hdr(481, 34, "Mín", "Center"), hdr(517, 36, "Pedir", "Center")]),
    "\n".join([cell(4, 76, "$F{codigo_barras}"), cell(82, 175, "$F{nombre_producto}"), cell(259, 105, "$F{categoria}"), cell(366, 75, "$F{subcategoria}"), cell(443, 36, "$F{stock_actual}", "Center"), cell(481, 34, "$F{stock_minimo}", "Center"), cell(517, 36, "$F{resurtido_sugerido}", "Center")]),
    "",
    """    <summary><band height="30">
        <rectangle><reportElement x="0" y="4" width="555" height="22" backcolor="#FEF2F2" mode="Opaque"/></rectangle>
        <textField><reportElement x="10" y="7" width="535" height="16" forecolor="#B91C1C"/><textElement><font size="9.5" isBold="true"/></textElement><textFieldExpression><![CDATA["Productos con alerta de inventario bajo / agotado: " + $V{REPORT_COUNT}]]></textFieldExpression></textField>
    </band></summary>"""
)))

# 5. ventas_diarias.jrxml
reports.append(("ventas_diarias.jrxml", make_jrxml(
    "ventas_diarias",
    '    <parameter name="P_TOP" class="java.lang.Integer"/>',
    """SELECT folio, CONVERT(VARCHAR(16), fecha_hora, 120) AS fecha_str, metodo_pago, estado, total_piezas, subtotal, iva, descuento, total
FROM VistaResumenVentas
WHERE CAST(fecha_hora AS DATE) = CAST($P{P_FECHA_FIN} AS DATE)
ORDER BY folio DESC""",
    """    <field name="folio" class="java.lang.Integer"/>
    <field name="fecha_str" class="java.lang.String"/>
    <field name="metodo_pago" class="java.lang.String"/>
    <field name="estado" class="java.lang.String"/>
    <field name="total_piezas" class="java.lang.Integer"/>
    <field name="subtotal" class="java.math.BigDecimal"/>
    <field name="iva" class="java.math.BigDecimal"/>
    <field name="descuento" class="java.math.BigDecimal"/>
    <field name="total" class="java.math.BigDecimal"/>""",
    "\n".join([hdr(4, 38, "Folio", "Center"), hdr(44, 96, "Fecha/Hora"), hdr(142, 74, "Método"), hdr(218, 76, "Estado"), hdr(296, 36, "Pzas", "Center"), hdr(334, 54, "Subtotal", "Right"), hdr(390, 48, "IVA", "Right"), hdr(440, 50, "Desc.", "Right"), hdr(492, 60, "Total", "Right")]),
    "\n".join([cell(4, 38, "$F{folio}", "Center"), cell(44, 96, "$F{fecha_str}"), cell(142, 74, "$F{metodo_pago}"), cell(218, 76, "$F{estado}"), cell(296, 36, "$F{total_piezas}", "Center"), cell(334, 54, "$F{subtotal}", "Right", "$#,##0.00"), cell(390, 48, "$F{iva}", "Right", "$#,##0.00"), cell(440, 50, "$F{descuento}", "Right", "$#,##0.00"), cell(492, 60, "$F{total}", "Right", "$#,##0.00")]),
    '    <variable name="V_TOTAL_DIA" class="java.math.BigDecimal" calculation="Sum"><variableExpression><![CDATA[$F{total}]]></variableExpression></variable>',
    """    <summary><band height="32">
        <rectangle><reportElement x="0" y="4" width="555" height="24" backcolor="#F0FDF4" mode="Opaque"/></rectangle>
        <textField><reportElement x="10" y="8" width="260" height="16" forecolor="#166534"/><textElement><font size="9.5" isBold="true"/></textElement><textFieldExpression><![CDATA["Tickets del día: " + $V{REPORT_COUNT}]]></textFieldExpression></textField>
        <textField pattern="$#,##0.00"><reportElement x="300" y="8" width="245" height="16" forecolor="#166534"/><textElement textAlignment="Right"><font size="10" isBold="true"/></textElement><textFieldExpression><![CDATA[$V{V_TOTAL_DIA} != null ? $V{V_TOTAL_DIA} : java.math.BigDecimal.ZERO]]></textFieldExpression></textField>
    </band></summary>"""
)))

# 6. ventas_por_periodo.jrxml
reports.append(("ventas_por_periodo.jrxml", make_jrxml(
    "ventas_por_periodo",
    '    <parameter name="P_TOP" class="java.lang.Integer"/>',
    """SELECT folio, CONVERT(VARCHAR(16), fecha_hora, 120) AS fecha_str, metodo_pago, estado, total_piezas, subtotal, iva, descuento, total
FROM VistaResumenVentas
WHERE CAST(fecha_hora AS DATE) BETWEEN $P{P_FECHA_INICIO} AND $P{P_FECHA_FIN}
ORDER BY fecha_hora DESC""",
    """    <field name="folio" class="java.lang.Integer"/>
    <field name="fecha_str" class="java.lang.String"/>
    <field name="metodo_pago" class="java.lang.String"/>
    <field name="estado" class="java.lang.String"/>
    <field name="total_piezas" class="java.lang.Integer"/>
    <field name="subtotal" class="java.math.BigDecimal"/>
    <field name="iva" class="java.math.BigDecimal"/>
    <field name="descuento" class="java.math.BigDecimal"/>
    <field name="total" class="java.math.BigDecimal"/>""",
    "\n".join([hdr(4, 38, "Folio", "Center"), hdr(44, 96, "Fecha/Hora"), hdr(142, 74, "Método"), hdr(218, 76, "Estado"), hdr(296, 36, "Pzas", "Center"), hdr(334, 54, "Subtotal", "Right"), hdr(390, 48, "IVA", "Right"), hdr(440, 50, "Desc.", "Right"), hdr(492, 60, "Total", "Right")]),
    "\n".join([cell(4, 38, "$F{folio}", "Center"), cell(44, 96, "$F{fecha_str}"), cell(142, 74, "$F{metodo_pago}"), cell(218, 76, "$F{estado}"), cell(296, 36, "$F{total_piezas}", "Center"), cell(334, 54, "$F{subtotal}", "Right", "$#,##0.00"), cell(390, 48, "$F{iva}", "Right", "$#,##0.00"), cell(440, 50, "$F{descuento}", "Right", "$#,##0.00"), cell(492, 60, "$F{total}", "Right", "$#,##0.00")]),
    '    <variable name="V_TOTAL_PER" class="java.math.BigDecimal" calculation="Sum"><variableExpression><![CDATA[$F{total}]]></variableExpression></variable>',
    """    <summary><band height="32">
        <rectangle><reportElement x="0" y="4" width="555" height="24" backcolor="#F0FDF4" mode="Opaque"/></rectangle>
        <textField><reportElement x="10" y="8" width="260" height="16" forecolor="#166534"/><textElement><font size="9.5" isBold="true"/></textElement><textFieldExpression><![CDATA["Ventas en el periodo: " + $V{REPORT_COUNT}]]></textFieldExpression></textField>
        <textField pattern="$#,##0.00"><reportElement x="300" y="8" width="245" height="16" forecolor="#166534"/><textElement textAlignment="Right"><font size="10" isBold="true"/></textElement><textFieldExpression><![CDATA[$V{V_TOTAL_PER} != null ? $V{V_TOTAL_PER} : java.math.BigDecimal.ZERO]]></textFieldExpression></textField>
    </band></summary>"""
)))

# 7. ventas_por_categoria.jrxml
reports.append(("ventas_por_categoria.jrxml", make_jrxml(
    "ventas_por_categoria",
    '    <parameter name="P_TOP" class="java.lang.Integer"/>',
    """SELECT categoria, COUNT(DISTINCT folio) AS tickets, SUM(cantidad - cantidad_devuelta) AS piezas_netas, SUM(subtotal) AS importe_total
FROM VistaVentasDetalladas
WHERE CAST(fecha_hora AS DATE) BETWEEN $P{P_FECHA_INICIO} AND $P{P_FECHA_FIN}
GROUP BY categoria
ORDER BY importe_total DESC""",
    """    <field name="categoria" class="java.lang.String"/>
    <field name="tickets" class="java.lang.Integer"/>
    <field name="piezas_netas" class="java.lang.Integer"/>
    <field name="importe_total" class="java.math.BigDecimal"/>""",
    "\n".join([hdr(6, 250, "Categoría"), hdr(260, 80, "Tickets", "Center"), hdr(345, 95, "Piezas Vendidas", "Center"), hdr(445, 105, "Importe Total", "Right")]),
    "\n".join([cell(6, 250, "$F{categoria}"), cell(260, 80, "$F{tickets}", "Center"), cell(345, 95, "$F{piezas_netas}", "Center"), cell(445, 105, "$F{importe_total}", "Right", "$#,##0.00")]),
    '    <variable name="V_SUM_CAT" class="java.math.BigDecimal" calculation="Sum"><variableExpression><![CDATA[$F{importe_total}]]></variableExpression></variable>',
    """    <summary><band height="32">
        <rectangle><reportElement x="0" y="4" width="555" height="24" backcolor="#EFF6FF" mode="Opaque"/></rectangle>
        <staticText><reportElement x="10" y="8" width="220" height="16" forecolor="#1E3A8A"/><textElement><font size="9.5" isBold="true"/></textElement><text><![CDATA[GRAN TOTAL POR CATEGORÍAS:]]></text></staticText>
        <textField pattern="$#,##0.00"><reportElement x="300" y="8" width="245" height="16" forecolor="#1E3A8A"/><textElement textAlignment="Right"><font size="10" isBold="true"/></textElement><textFieldExpression><![CDATA[$V{V_SUM_CAT} != null ? $V{V_SUM_CAT} : java.math.BigDecimal.ZERO]]></textFieldExpression></textField>
    </band></summary>"""
)))

# 8. ventas_mas_vendidos.jrxml
reports.append(("ventas_mas_vendidos.jrxml", make_jrxml(
    "ventas_mas_vendidos",
    '    <parameter name="P_TOP" class="java.lang.Integer"/>',
    """SELECT TOP 25 codigo_barras, producto, categoria, SUM(cantidad) AS unidades_vendidas, SUM(subtotal) AS ingresos
FROM VistaVentasDetalladas
WHERE CAST(fecha_hora AS DATE) BETWEEN $P{P_FECHA_INICIO} AND $P{P_FECHA_FIN}
GROUP BY codigo_barras, producto, categoria
ORDER BY unidades_vendidas DESC, ingresos DESC""",
    """    <field name="codigo_barras" class="java.lang.String"/>
    <field name="producto" class="java.lang.String"/>
    <field name="categoria" class="java.lang.String"/>
    <field name="unidades_vendidas" class="java.lang.Integer"/>
    <field name="ingresos" class="java.math.BigDecimal"/>""",
    "\n".join([hdr(6, 90, "Cód. Barras"), hdr(98, 195, "Producto"), hdr(295, 115, "Categoría"), hdr(412, 65, "Unidades", "Center"), hdr(479, 72, "Ingresos", "Right")]),
    "\n".join([cell(6, 90, "$F{codigo_barras}"), cell(98, 195, "$F{producto}"), cell(295, 115, "$F{categoria}"), cell(412, 65, "$F{unidades_vendidas}", "Center"), cell(479, 72, "$F{ingresos}", "Right", "$#,##0.00")]),
    "",
    """    <summary><band height="28">
        <textField><reportElement x="0" y="6" width="555" height="16" forecolor="#1E293B"/><textElement><font size="9.5" isBold="true"/></textElement><textFieldExpression><![CDATA["Top productos más vendidos mostrados: " + $V{REPORT_COUNT}]]></textFieldExpression></textField>
    </band></summary>"""
)))

# 9. devoluciones_periodo.jrxml
reports.append(("devoluciones_periodo.jrxml", make_jrxml(
    "devoluciones_periodo",
    '    <parameter name="P_MODULO" class="java.lang.String"/>',
    """SELECT id_devolucion, folio_venta, CONVERT(VARCHAR(16), fecha_hora, 120) AS fecha_str, tipo_devolucion, monto_reembolsado, motivo
FROM Devoluciones
WHERE CAST(fecha_hora AS DATE) BETWEEN $P{P_FECHA_INICIO} AND $P{P_FECHA_FIN}
ORDER BY fecha_hora DESC""",
    """    <field name="id_devolucion" class="java.lang.Integer"/>
    <field name="folio_venta" class="java.lang.Integer"/>
    <field name="fecha_str" class="java.lang.String"/>
    <field name="tipo_devolucion" class="java.lang.String"/>
    <field name="monto_reembolsado" class="java.math.BigDecimal"/>
    <field name="motivo" class="java.lang.String"/>""",
    "\n".join([hdr(4, 42, "ID Dev", "Center"), hdr(48, 46, "Folio", "Center"), hdr(96, 95, "Fecha/Hora"), hdr(193, 62, "Tipo", "Center"), hdr(257, 220, "Motivo"), hdr(479, 72, "Reembolso", "Right")]),
    "\n".join([cell(4, 42, "$F{id_devolucion}", "Center"), cell(48, 46, "$F{folio_venta}", "Center"), cell(96, 95, "$F{fecha_str}"), cell(193, 62, "$F{tipo_devolucion}", "Center"), cell(257, 220, "$F{motivo}"), cell(479, 72, "$F{monto_reembolsado}", "Right", "$#,##0.00")]),
    '    <variable name="V_REEMBOLSO" class="java.math.BigDecimal" calculation="Sum"><variableExpression><![CDATA[$F{monto_reembolsado}]]></variableExpression></variable>',
    """    <summary><band height="32">
        <rectangle><reportElement x="0" y="4" width="555" height="24" backcolor="#FFF7ED" mode="Opaque"/></rectangle>
        <textField><reportElement x="10" y="8" width="260" height="16" forecolor="#9A3412"/><textElement><font size="9.5" isBold="true"/></textElement><textFieldExpression><![CDATA["Devoluciones registradas: " + $V{REPORT_COUNT}]]></textFieldExpression></textField>
        <textField pattern="$#,##0.00"><reportElement x="300" y="8" width="245" height="16" forecolor="#9A3412"/><textElement textAlignment="Right"><font size="10" isBold="true"/></textElement><textFieldExpression><![CDATA[$V{V_REEMBOLSO} != null ? $V{V_REEMBOLSO} : java.math.BigDecimal.ZERO]]></textFieldExpression></textField>
    </band></summary>"""
)))

# 10. devoluciones_productos.jrxml
reports.append(("devoluciones_productos.jrxml", make_jrxml(
    "devoluciones_productos",
    '    <parameter name="P_MODULO" class="java.lang.String"/>',
    """SELECT id_devolucion, folio_venta, CONVERT(VARCHAR(16), fecha_hora, 120) AS fecha_str, producto, categoria, cantidad, precio_unitario, subtotal_reembolsado
FROM VistaDevolucionesDetalladas
WHERE CAST(fecha_hora AS DATE) BETWEEN $P{P_FECHA_INICIO} AND $P{P_FECHA_FIN}
ORDER BY fecha_hora DESC""",
    """    <field name="id_devolucion" class="java.lang.Integer"/>
    <field name="folio_venta" class="java.lang.Integer"/>
    <field name="fecha_str" class="java.lang.String"/>
    <field name="producto" class="java.lang.String"/>
    <field name="categoria" class="java.lang.String"/>
    <field name="cantidad" class="java.lang.Integer"/>
    <field name="precio_unitario" class="java.math.BigDecimal"/>
    <field name="subtotal_reembolsado" class="java.math.BigDecimal"/>""",
    "\n".join([hdr(4, 38, "Dev#", "Center"), hdr(44, 40, "Ticket", "Center"), hdr(86, 92, "Fecha"), hdr(180, 155, "Producto Devuelto"), hdr(337, 92, "Categoría"), hdr(431, 35, "Cant", "Center"), hdr(468, 84, "Reembolso", "Right")]),
    "\n".join([cell(4, 38, "$F{id_devolucion}", "Center"), cell(44, 40, "$F{folio_venta}", "Center"), cell(86, 92, "$F{fecha_str}"), cell(180, 155, "$F{producto}"), cell(337, 92, "$F{categoria}"), cell(431, 35, "$F{cantidad}", "Center"), cell(468, 84, "$F{subtotal_reembolsado}", "Right", "$#,##0.00")]),
    '    <variable name="V_PROD_DEV" class="java.math.BigDecimal" calculation="Sum"><variableExpression><![CDATA[$F{subtotal_reembolsado}]]></variableExpression></variable>',
    """    <summary><band height="32">
        <rectangle><reportElement x="0" y="4" width="555" height="24" backcolor="#FFF7ED" mode="Opaque"/></rectangle>
        <textField><reportElement x="10" y="8" width="260" height="16" forecolor="#9A3412"/><textElement><font size="9.5" isBold="true"/></textElement><textFieldExpression><![CDATA["Partidas devueltas: " + $V{REPORT_COUNT}]]></textFieldExpression></textField>
        <textField pattern="$#,##0.00"><reportElement x="300" y="8" width="245" height="16" forecolor="#9A3412"/><textElement textAlignment="Right"><font size="10" isBold="true"/></textElement><textFieldExpression><![CDATA[$V{V_PROD_DEV} != null ? $V{V_PROD_DEV} : java.math.BigDecimal.ZERO]]></textFieldExpression></textField>
    </band></summary>"""
)))

# 11. resumen_ingresos_periodo.jrxml
reports.append(("resumen_ingresos_periodo.jrxml", make_jrxml(
    "resumen_ingresos_periodo",
    '    <parameter name="P_NIVEL_GERENCIAL" class="java.lang.String"/>',
    """SELECT CONVERT(VARCHAR(10), fecha_hora, 120) AS dia, COUNT(folio) AS tickets,
       SUM(subtotal) AS subtotal, SUM(iva) AS iva, SUM(descuento) AS descuentos, SUM(total) AS ingresos_netos
FROM Ventas
WHERE CAST(fecha_hora AS DATE) BETWEEN $P{P_FECHA_INICIO} AND $P{P_FECHA_FIN}
GROUP BY CONVERT(VARCHAR(10), fecha_hora, 120)
ORDER BY dia DESC""",
    """    <field name="dia" class="java.lang.String"/>
    <field name="tickets" class="java.lang.Integer"/>
    <field name="subtotal" class="java.math.BigDecimal"/>
    <field name="iva" class="java.math.BigDecimal"/>
    <field name="descuentos" class="java.math.BigDecimal"/>
    <field name="ingresos_netos" class="java.math.BigDecimal"/>""",
    "\n".join([hdr(6, 95, "Fecha"), hdr(105, 60, "Tickets", "Center"), hdr(170, 90, "Subtotal", "Right"), hdr(265, 85, "IVA (16%)", "Right"), hdr(355, 90, "Descuentos", "Right"), hdr(450, 100, "Ingresos", "Right")]),
    "\n".join([cell(6, 95, "$F{dia}"), cell(105, 60, "$F{tickets}", "Center"), cell(170, 90, "$F{subtotal}", "Right", "$#,##0.00"), cell(265, 85, "$F{iva}", "Right", "$#,##0.00"), cell(355, 90, "$F{descuentos}", "Right", "$#,##0.00"), cell(450, 100, "$F{ingresos_netos}", "Right", "$#,##0.00")]),
    '    <variable name="V_INGRESOS" class="java.math.BigDecimal" calculation="Sum"><variableExpression><![CDATA[$F{ingresos_netos}]]></variableExpression></variable>',
    """    <summary><band height="32">
        <rectangle><reportElement x="0" y="4" width="555" height="24" backcolor="#F0FDF4" mode="Opaque"/></rectangle>
        <staticText><reportElement x="10" y="8" width="240" height="16" forecolor="#166534"/><textElement><font size="9.5" isBold="true"/></textElement><text><![CDATA[INGRESO ACUMULADO DEL PERIODO:]]></text></staticText>
        <textField pattern="$#,##0.00"><reportElement x="300" y="8" width="245" height="16" forecolor="#166534"/><textElement textAlignment="Right"><font size="10.5" isBold="true"/></textElement><textFieldExpression><![CDATA[$V{V_INGRESOS} != null ? $V{V_INGRESOS} : java.math.BigDecimal.ZERO]]></textFieldExpression></textField>
    </band></summary>"""
)))

# 12. resumen_comparativo_mensual.jrxml
reports.append(("resumen_comparativo_mensual.jrxml", make_jrxml(
    "resumen_comparativo_mensual",
    '    <parameter name="P_NIVEL_GERENCIAL" class="java.lang.String"/>',
    """SELECT anio, mes, periodo_mensual, num_tickets, total_subtotal, total_iva, total_descuentos, total_ingresos
FROM VistaResumenEjecutivo
ORDER BY anio DESC, mes DESC""",
    """    <field name="anio" class="java.lang.Integer"/>
    <field name="mes" class="java.lang.Integer"/>
    <field name="periodo_mensual" class="java.lang.String"/>
    <field name="num_tickets" class="java.lang.Integer"/>
    <field name="total_subtotal" class="java.math.BigDecimal"/>
    <field name="total_iva" class="java.math.BigDecimal"/>
    <field name="total_descuentos" class="java.math.BigDecimal"/>
    <field name="total_ingresos" class="java.math.BigDecimal"/>""",
    "\n".join([hdr(6, 130, "Mes / Año"), hdr(140, 60, "Tickets", "Center"), hdr(205, 85, "Subtotal", "Right"), hdr(295, 80, "IVA", "Right"), hdr(380, 80, "Descuentos", "Right"), hdr(465, 85, "Ingresos", "Right")]),
    "\n".join([cell(6, 130, "$F{periodo_mensual}"), cell(140, 60, "$F{num_tickets}", "Center"), cell(205, 85, "$F{total_subtotal}", "Right", "$#,##0.00"), cell(295, 80, "$F{total_iva}", "Right", "$#,##0.00"), cell(380, 80, "$F{total_descuentos}", "Right", "$#,##0.00"), cell(465, 85, "$F{total_ingresos}", "Right", "$#,##0.00")]),
    '    <variable name="V_MENSUAL" class="java.math.BigDecimal" calculation="Sum"><variableExpression><![CDATA[$F{total_ingresos}]]></variableExpression></variable>',
    """    <summary><band height="32">
        <rectangle><reportElement x="0" y="4" width="555" height="24" backcolor="#EFF6FF" mode="Opaque"/></rectangle>
        <staticText><reportElement x="10" y="8" width="240" height="16" forecolor="#1E3A8A"/><textElement><font size="9.5" isBold="true"/></textElement><text><![CDATA[TOTAL COMPARATIVO HISTÓRICO:]]></text></staticText>
        <textField pattern="$#,##0.00"><reportElement x="300" y="8" width="245" height="16" forecolor="#1E3A8A"/><textElement textAlignment="Right"><font size="10" isBold="true"/></textElement><textFieldExpression><![CDATA[$V{V_MENSUAL} != null ? $V{V_MENSUAL} : java.math.BigDecimal.ZERO]]></textFieldExpression></textField>
    </band></summary>"""
)))

# 13. resumen_estadisticas.jrxml
reports.append(("resumen_estadisticas.jrxml", make_jrxml(
    "resumen_estadisticas",
    '    <parameter name="P_NIVEL_GERENCIAL" class="java.lang.String"/>',
    """SELECT 'Total de Productos Activos' AS indicador, CAST((SELECT COUNT(*) FROM Productos WHERE estado = 1) AS VARCHAR(50)) AS valor
UNION ALL
SELECT 'Categorías Registradas', CAST((SELECT COUNT(*) FROM Categorias WHERE estado = 1) AS VARCHAR(50))
UNION ALL
SELECT 'Subcategorías Registradas', CAST((SELECT COUNT(*) FROM Subcategorias WHERE estado = 1) AS VARCHAR(50))
UNION ALL
SELECT 'Productos con Bajo Stock', CAST((SELECT COUNT(*) FROM Productos WHERE estado = 1 AND stock_actual <= stock_minimo) AS VARCHAR(50))
UNION ALL
SELECT 'Total de Tickets de Venta', CAST((SELECT COUNT(*) FROM Ventas) AS VARCHAR(50))
UNION ALL
SELECT 'Ingresos Totales Históricos (MXN)', '$' + CONVERT(VARCHAR(30), CAST(ISNULL((SELECT SUM(total) FROM Ventas), 0) AS MONEY), 1)
UNION ALL
SELECT 'Ticket Promedio de Venta (MXN)', '$' + CONVERT(VARCHAR(30), CAST(ISNULL((SELECT AVG(total) FROM Ventas), 0) AS MONEY), 1)
UNION ALL
SELECT 'Total Devoluciones Registradas', CAST((SELECT COUNT(*) FROM Devoluciones) AS VARCHAR(50))
UNION ALL
SELECT 'Promociones Activas', CAST((SELECT COUNT(*) FROM Promociones WHERE estado = 1) AS VARCHAR(50))""",
    """    <field name="indicador" class="java.lang.String"/>
    <field name="valor" class="java.lang.String"/>""",
    "\n".join([hdr(10, 360, "Indicador Ejecutivo / KPI"), hdr(375, 170, "Valor Actual", "Right")]),
    "\n".join([cell(10, 360, "$F{indicador}"), cell(375, 170, "$F{valor}", "Right")]),
    "",
    """    <summary><band height="28">
        <staticText><reportElement x="0" y="6" width="555" height="16" forecolor="#166534"/><textElement textAlignment="Center"><font size="9" isBold="true"/></textElement><text><![CDATA[Estadísticas calculadas en tiempo real directamente desde SQL Server (TienditaPOS)]]></text></staticText>
    </band></summary>"""
)))

for fname, content in reports:
    fpath = os.path.join(OUT_DIR, fname)
    with open(fpath, "w", encoding="utf-8") as f:
        f.write(content)
    print("JRXML creado:", fname)
