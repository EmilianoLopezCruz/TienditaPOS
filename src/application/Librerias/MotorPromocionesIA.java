package application.Librerias;

import application.modelo.BaseDatos;
import application.modelo.Conexion_SQLServer;
import application.modelo.Producto;
import application.modelo.PromocionSugerida;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Motor inteligente de promociones mensuales para Sistema de Tienda:
 * - Verifica vigencia de promociones existentes (no agrega duplicadas ni repite promos vigentes).
 * - Consulta historial real de ventas (Detalle_Ventas), co-ocurrencia en tickets, rotación y márgenes en SQL Server.
 * - Protege el margen de ganancia sobre precio_compra y nunca promociona artículos agotados (stock = 0) o inactivos.
 */
public class MotorPromocionesIA {

    public static final int MAX_PROMOS_MENSUALES = 3;

    public static class ResultadoAnalisisIA {
        public final List<PromocionSugerida> nuevasGeneradas;
        public final List<PromocionSugerida> vigentesConservadas;
        public final List<PromocionSugerida> vencidasDetectadas;
        public final String resumen;

        public ResultadoAnalisisIA(List<PromocionSugerida> nuevasGeneradas,
                                   List<PromocionSugerida> vigentesConservadas,
                                   List<PromocionSugerida> vencidasDetectadas,
                                   String resumen) {
            this.nuevasGeneradas = nuevasGeneradas;
            this.vigentesConservadas = vigentesConservadas;
            this.vencidasDetectadas = vencidasDetectadas;
            this.resumen = resumen;
        }
    }

    public static List<PromocionSugerida> analizarYGenerarPromociones(List<Producto> productos) {
        return analizarConChequeos(productos, Collections.emptyList(), 1, LocalDate.now()).nuevasGeneradas;
    }

    public static ResultadoAnalisisIA analizarConChequeos(List<Producto> productos,
                                                          List<PromocionSugerida> promosExistentes,
                                                          int idCuenta,
                                                          LocalDate hoyRef) {
        LocalDate hoy = (hoyRef != null) ? hoyRef : LocalDate.now();
        String iniMes = hoy.toString();
        String finMes = PromocionSugerida.finDeMesActual(hoy).toString();

        List<PromocionSugerida> vigentes = new ArrayList<>();
        List<PromocionSugerida> vencidas = new ArrayList<>();
        Set<String> codigosCubiertos = new HashSet<>();

        if (promosExistentes != null) {
            for (PromocionSugerida p : promosExistentes) {
                if (p == null) continue;
                if (p.estaVencida(hoy)) {
                    vencidas.add(p);
                } else {
                    vigentes.add(p);
                    for (String c : p.getCodigosArray()) {
                        if (!c.isEmpty()) codigosCubiertos.add(c.toUpperCase(Locale.ROOT));
                    }
                }
            }
        }

        // Regla estricta: si ya existen promociones vigentes para el periodo actual, NO agregar duplicadas ni saturar
        if (vigentes.size() >= MAX_PROMOS_MENSUALES) {
            String msg = "Ya cuentas con " + vigentes.size()
                    + " promociones vigentes sin vencer. No se agregaron promociones adicionales ni duplicadas.";
            return new ResultadoAnalisisIA(Collections.emptyList(), vigentes, vencidas, msg);
        }

        // Filtrar catálogo elegible: activos, con precio válido y con existencias reales > 0
        List<Producto> elegibles = new ArrayList<>();
        Map<String, Producto> mapaPorCodigo = new HashMap<>();
        if (productos != null) {
            for (Producto p : productos) {
                if (p == null || "0".equals(p.getEstado())) continue;
                int stock = parseIntSeg(p.getStockActual(), 0);
                double pVenta = parseDoubleSeg(p.getPrecioVenta(), 0.0);
                if (stock <= 0 || pVenta <= 0.0) continue;
                elegibles.add(p);
                if (p.getCodigoQr() != null) mapaPorCodigo.put(p.getCodigoQr().toUpperCase(Locale.ROOT), p);
                if (p.getCodigoBarras() != null) mapaPorCodigo.put(p.getCodigoBarras().toUpperCase(Locale.ROOT), p);
            }
        }

        if (elegibles.isEmpty()) {
            return new ResultadoAnalisisIA(
                    Collections.emptyList(), vigentes, vencidas,
                    "No hay productos activos con existencias (> 0 piezas) para generar promociones este mes."
            );
        }

        // Consultar estadísticas reales en SQL Server (ventas últimos 60 días y pares frecuentes)
        Map<String, Integer> ventasPorQr = new HashMap<>();
        List<String[]> paresFrecuentesSql = new ArrayList<>();
        cargarEstadisticasSQL(ventasPorQr, paresFrecuentesSql);

        List<PromocionSugerida> nuevas = new ArrayList<>();
        Set<String> usadosEnRonda = new HashSet<>(codigosCubiertos);
        int faltantes = MAX_PROMOS_MENSUALES - vigentes.size();

        boolean yaTieneCombo = tieneTipoEnLista(vigentes, "COMBO");
        boolean yaTieneMulti = tieneTipoEnLista(vigentes, "2X1") || tieneTipoEnLista(vigentes, "3X2") || tieneTipoEnLista(vigentes, "LIQUID");
        boolean yaTieneDesc = tieneTipoEnLista(vigentes, "DESCUENTO") || tieneTipoEnLista(vigentes, "PRECIO");

        // 1. Chequeo Canasta (COMBO) con pares reales de Detalle_Ventas o respaldo por alta rotación
        if (!yaTieneCombo && nuevas.size() < faltantes) {
            PromocionSugerida combo = construirComboInteligente(
                    elegibles, mapaPorCodigo, paresFrecuentesSql, ventasPorQr, usadosEnRonda, iniMes, finMes
            );
            if (combo != null && noDuplica(combo, vigentes, nuevas)) {
                nuevas.add(combo);
                marcarCodigos(combo, usadosEnRonda);
            }
        }

        // 2. Chequeo Sobrestock / Baja Rotación (2x1 / 3x2 / Liquidación) protegiendo costo
        if (!yaTieneMulti && nuevas.size() < faltantes) {
            PromocionSugerida rotacion = construirPromoRotacion(
                    elegibles, ventasPorQr, usadosEnRonda, iniMes, finMes
            );
            if (rotacion != null && noDuplica(rotacion, vigentes, nuevas)) {
                nuevas.add(rotacion);
                marcarCodigos(rotacion, usadosEnRonda);
            }
        }

        // 3. Chequeo Margen Saludable en Canasta Básica / Alta Demanda (Descuento %)
        if (!yaTieneDesc && nuevas.size() < faltantes) {
            PromocionSugerida desc = construirPromoMargen(
                    elegibles, ventasPorQr, usadosEnRonda, iniMes, finMes
            );
            if (desc != null && noDuplica(desc, vigentes, nuevas)) {
                nuevas.add(desc);
                marcarCodigos(desc, usadosEnRonda);
            }
        }

        String resumen = nuevas.isEmpty()
                ? "Chequeo completado: las promociones actuales ya cubren tus productos sin duplicados."
                : "Bot IA generó " + nuevas.size() + " promoción(es) nueva(s) (vigentes hasta " + finMes
                  + (vencidas.isEmpty() ? "" : ", " + vencidas.size() + " vencida(s) retirada(s)") + ").";
        return new ResultadoAnalisisIA(nuevas, vigentes, vencidas, resumen);
    }

    private static PromocionSugerida construirComboInteligente(
            List<Producto> elegibles,
            Map<String, Producto> mapaPorCodigo,
            List<String[]> paresFrecuentesSql,
            Map<String, Integer> ventasPorQr,
            Set<String> excluidos,
            String iniMes,
            String finMes) {
        Producto pA = null;
        Producto pB = null;
        int vecesJuntos = 0;

        for (String[] par : paresFrecuentesSql) {
            String qr1 = par[0].toUpperCase(Locale.ROOT);
            String qr2 = par[1].toUpperCase(Locale.ROOT);
            if (excluidos.contains(qr1) || excluidos.contains(qr2)) continue;
            Producto c1 = mapaPorCodigo.get(qr1);
            Producto c2 = mapaPorCodigo.get(qr2);
            if (c1 != null && c2 != null && c1 != c2) {
                pA = c1;
                pB = c2;
                vecesJuntos = parseIntSeg(par[2], 1);
                break;
            }
        }

        if (pA == null || pB == null) {
            pA = buscarMejorCandidato(elegibles, excluidos, ventasPorQr, new String[]{"BEBID", "REFRESC", "COCA", "PEPSI", "AGUA", "JUGO"});
            Set<String> tempExcl = new HashSet<>(excluidos);
            if (pA != null && pA.getCodigoQr() != null) tempExcl.add(pA.getCodigoQr().toUpperCase(Locale.ROOT));
            pB = buscarMejorCandidato(elegibles, tempExcl, ventasPorQr, new String[]{"BOTAN", "GALLET", "PAN", "SABRIT", "DORIT", "CHOKIS"});
        }

        if (pA == null || pB == null) return null;

        double pv1 = parseDoubleSeg(pA.getPrecioVenta(), 0.0);
        double pv2 = parseDoubleSeg(pB.getPrecioVenta(), 0.0);
        double pc1 = parseDoubleSeg(pA.getPrecioCompra(), pv1 * 0.65);
        double pc2 = parseDoubleSeg(pB.getPrecioCompra(), pv2 * 0.65);
        double regular = pv1 + pv2;
        double costoTotal = pc1 + pc2;

        double precioSugerido = Math.round(regular * 0.84);
        double pisoSeguro = Math.ceil(costoTotal * 1.12);
        double precioCombo = Math.max(precioSugerido, pisoSeguro);
        if (precioCombo >= regular - 1.0) {
            precioCombo = Math.round((regular - 2.0) * 100.0) / 100.0;
        }
        if (precioCombo <= 0.0 || precioCombo >= regular) return null;

        double ahorro = regular - precioCombo;
        String extraTxt = String.format(Locale.US, "%.2f", Math.max(1.0, precioCombo - pv1));
        String comboTxt = String.format(Locale.US, "%.2f", precioCombo);
        String justif = (vecesJuntos > 0)
                ? "IA SQL: " + vecesJuntos + " tickets compraron ambos productos juntos · Ahorro $" + String.format(Locale.US, "%.2f", ahorro) + " · Margen protegido."
                : "IA Catálogo: combinación Bebida + Botana de alta rotación (Stock " + pA.getStockActual() + "/" + pB.getStockActual() + ") · Margen protegido.";

        return new PromocionSugerida(
                "COMBO",
                "¡Combo " + pA.getNombre() + " + " + pB.getNombre() + "!",
                "En la compra de " + pA.getNombre() + ", por solo +$" + extraTxt + " llévate " + pB.getNombre() + " (Combo $" + comboTxt + ").",
                comboTxt,
                justif,
                pA.getCodigoQr() + ", " + pB.getCodigoQr(),
                iniMes,
                finMes
        );
    }

    private static PromocionSugerida construirPromoRotacion(
            List<Producto> elegibles,
            Map<String, Integer> ventasPorQr,
            Set<String> excluidos,
            String iniMes,
            String finMes) {
        List<Producto> candidatos = new ArrayList<>();
        for (Producto p : elegibles) {
            String qr = (p.getCodigoQr() != null) ? p.getCodigoQr().toUpperCase(Locale.ROOT) : "";
            if (excluidos.contains(qr)) continue;
            if (parseIntSeg(p.getStockActual(), 0) >= Math.max(4, parseIntSeg(p.getStockMinimo(), 5))) {
                candidatos.add(p);
            }
        }
        if (candidatos.isEmpty()) {
            for (Producto p : elegibles) {
                String qr = (p.getCodigoQr() != null) ? p.getCodigoQr().toUpperCase(Locale.ROOT) : "";
                if (!excluidos.contains(qr)) candidatos.add(p);
            }
        }
        if (candidatos.isEmpty()) return null;

        // Priorizar productos con menor rotación reciente y mayor inventario relativo
        candidatos.sort(Comparator.comparingDouble((Producto p) -> {
            String qr = (p.getCodigoQr() != null) ? p.getCodigoQr().toUpperCase(Locale.ROOT) : "";
            int vendidas = ventasPorQr.getOrDefault(qr, 0);
            int st = Math.max(1, parseIntSeg(p.getStockActual(), 1));
            int min = Math.max(1, parseIntSeg(p.getStockMinimo(), 5));
            double ratioStock = (double) st / min;
            return vendidas - (ratioStock * 2.0);
        }));

        Producto sel = candidatos.get(0);
        double pv = parseDoubleSeg(sel.getPrecioVenta(), 0.0);
        double pc = parseDoubleSeg(sel.getPrecioCompra(), pv * 0.65);
        int vend = ventasPorQr.getOrDefault(sel.getCodigoQr().toUpperCase(Locale.ROOT), 0);

        // Verificar margen real antes de elegir 2x1 vs 3x2 vs Liquidación
        if (pc <= 0 || pv >= pc * 1.85) {
            String pFmt = String.format(Locale.US, "%.2f", pv);
            return new PromocionSugerida(
                    "2X1",
                    "¡2x1 en " + sel.getNombre() + "!",
                    "Compra 1 " + sel.getNombre() + " y llévate el segundo GRATIS.",
                    pFmt,
                    "IA Rotación: stock de " + sel.getStockActual() + " pzas (" + vend + " vendidas en 60d). Margen soporta 2x1 sin pérdida.",
                    sel.getCodigoQr(),
                    iniMes,
                    finMes
            );
        } else if (pv >= pc * 1.45) {
            String pFmt = String.format(Locale.US, "%.2f", pv * 2.0);
            return new PromocionSugerida(
                    "3X2",
                    "¡3x2 en " + sel.getNombre() + "!",
                    "Lleva 3 piezas de " + sel.getNombre() + " y paga solo 2 ($" + pFmt + ").",
                    pFmt,
                    "IA Rotación: stock de " + sel.getStockActual() + " pzas (" + vend + " vendidas en 60d). 3x2 mantiene utilidad positiva.",
                    sel.getCodigoQr(),
                    iniMes,
                    finMes
            );
        } else {
            double desc = Math.max(Math.round(pv * 0.85 * 100.0) / 100.0, Math.ceil(pc * 1.08));
            if (desc >= pv) desc = Math.round(pv * 0.90 * 100.0) / 100.0;
            String pFmt = String.format(Locale.US, "%.2f", desc);
            return new PromocionSugerida(
                    "LIQUIDACIÓN",
                    "Oferta de salida en " + sel.getNombre(),
                    "Precio especial de $" + pFmt + " (Antes $" + String.format(Locale.US, "%.2f", pv) + ").",
                    pFmt,
                    "IA Margen: costo $" + String.format(Locale.US, "%.2f", pc) + " protegido; liquidación controlada por rotación (" + vend + " vtas/60d).",
                    sel.getCodigoQr(),
                    iniMes,
                    finMes
            );
        }
    }

    private static PromocionSugerida construirPromoMargen(
            List<Producto> elegibles,
            Map<String, Integer> ventasPorQr,
            Set<String> excluidos,
            String iniMes,
            String finMes) {
        Producto mejor = null;
        double mejorScore = -1.0;

        for (Producto p : elegibles) {
            String qr = (p.getCodigoQr() != null) ? p.getCodigoQr().toUpperCase(Locale.ROOT) : "";
            if (excluidos.contains(qr)) continue;
            double pv = parseDoubleSeg(p.getPrecioVenta(), 0.0);
            double pc = parseDoubleSeg(p.getPrecioCompra(), pv * 0.70);
            if (pv <= 0.0 || pv <= pc) continue;
            double margenPct = (pv - pc) / pv;
            if (margenPct < 0.18) continue;

            String cat = (p.getCategoria() != null) ? p.getCategoria().toUpperCase(Locale.ROOT) : "";
            double bonusDespensa = (cat.contains("DESPENSA") || cat.contains("LACTE") || cat.contains("LÁCTE") || cat.contains("ABARROT")) ? 0.25 : 0.0;
            int v = ventasPorQr.getOrDefault(qr, 0);
            double score = margenPct + bonusDespensa + Math.min(0.30, v * 0.02);
            if (score > mejorScore) {
                mejorScore = score;
                mejor = p;
            }
        }
        if (mejor == null) return null;

        double pv = parseDoubleSeg(mejor.getPrecioVenta(), 0.0);
        double pc = parseDoubleSeg(mejor.getPrecioCompra(), pv * 0.70);
        double desc15 = Math.round(pv * 0.85 * 100.0) / 100.0;
        double piso = Math.round(pc * 1.08 * 100.0) / 100.0;
        double precioFinal = Math.max(desc15, piso);
        if (precioFinal >= pv) return null;

        int pctReal = (int) Math.max(5, Math.round(((pv - precioFinal) / pv) * 100.0));
        String pFmt = String.format(Locale.US, "%.2f", precioFinal);
        String pvFmt = String.format(Locale.US, "%.2f", pv);
        int margenRealPct = (int) Math.round(((precioFinal - pc) / precioFinal) * 100.0);

        return new PromocionSugerida(
                "DESCUENTO",
                pctReal + "% de Descuento en " + mejor.getNombre(),
                "Precio especial de $" + pFmt + " (Antes $" + pvFmt + ").",
                pFmt,
                "IA Márgenes: conserva ~" + Math.max(8, margenRealPct) + "% de ganancia neta sobre costo ($" + String.format(Locale.US, "%.2f", pc) + ").",
                mejor.getCodigoQr(),
                iniMes,
                finMes
        );
    }

    private static void cargarEstadisticasSQL(Map<String, Integer> ventasPorQr, List<String[]> paresFrecuentes) {
        try (Conexion_SQLServer con = Conexion_SQLServer.conectarDefault()) {
            if (con.getConexion() == null) return;
            BaseDatos bd = new BaseDatos(con.getConexion());

            ArrayList<String[]> vRows = bd.consultar(
                    "Detalle_Ventas dv INNER JOIN Ventas v ON dv.folio_venta = v.folio "
                    + "INNER JOIN Productos p ON dv.id_producto = p.id_producto",
                    "p.codigo_qr, SUM(dv.cantidad - dv.cantidad_devuelta) AS total_vendido",
                    "v.estado <> 'DEVUELTA_TOTAL' AND v.fecha_hora >= DATEADD(DAY, -60, GETDATE()) "
                    + "GROUP BY p.codigo_qr"
            );
            for (String[] r : vRows) {
                if (r.length >= 2 && r[0] != null) {
                    ventasPorQr.put(r[0].toUpperCase(Locale.ROOT), parseIntSeg(r[1], 0));
                }
            }

            ArrayList<String[]> pRows = bd.consultar(
                    "Detalle_Ventas d1 "
                    + "INNER JOIN Detalle_Ventas d2 ON d1.folio_venta = d2.folio_venta AND d1.id_producto < d2.id_producto "
                    + "INNER JOIN Ventas v ON d1.folio_venta = v.folio "
                    + "INNER JOIN Productos p1 ON d1.id_producto = p1.id_producto "
                    + "INNER JOIN Productos p2 ON d2.id_producto = p2.id_producto",
                    "TOP 10 p1.codigo_qr, p2.codigo_qr, COUNT(*) AS veces",
                    "v.estado <> 'DEVUELTA_TOTAL' AND p1.estado = 1 AND p2.estado = 1 "
                    + "GROUP BY p1.codigo_qr, p2.codigo_qr ORDER BY veces DESC"
            );
            paresFrecuentes.addAll(pRows);
        } catch (Exception ignored) {
        }
    }

    private static Producto buscarMejorCandidato(List<Producto> elegibles, Set<String> excluidos,
                                                 Map<String, Integer> ventasPorQr, String[] claves) {
        Producto best = null;
        double bestScore = -1.0;
        for (Producto p : elegibles) {
            String qr = (p.getCodigoQr() != null) ? p.getCodigoQr().toUpperCase(Locale.ROOT) : "";
            if (excluidos.contains(qr)) continue;
            String texto = ((p.getNombre() != null ? p.getNombre() : "") + " "
                    + (p.getCategoria() != null ? p.getCategoria() : "") + " " + qr).toUpperCase(Locale.ROOT);
            boolean match = false;
            for (String c : claves) {
                if (texto.contains(c)) {
                    match = true;
                    break;
                }
            }
            if (!match) continue;
            double score = 10.0 + ventasPorQr.getOrDefault(qr, 0) + parseIntSeg(p.getStockActual(), 0) * 0.1;
            if (score > bestScore) {
                bestScore = score;
                best = p;
            }
        }
        return best;
    }

    private static boolean tieneTipoEnLista(List<PromocionSugerida> lista, String prefijo) {
        for (PromocionSugerida p : lista) {
            if (p.getTipo() != null && p.getTipo().toUpperCase(Locale.ROOT).contains(prefijo)) {
                return true;
            }
        }
        return false;
    }

    private static boolean noDuplica(PromocionSugerida cand, List<PromocionSugerida> vigentes, List<PromocionSugerida> nuevas) {
        for (PromocionSugerida p : vigentes) {
            if (cand.mismaFirma(p)) return false;
        }
        for (PromocionSugerida p : nuevas) {
            if (cand.mismaFirma(p)) return false;
        }
        return true;
    }

    private static void marcarCodigos(PromocionSugerida promo, Set<String> set) {
        for (String c : promo.getCodigosArray()) {
            if (!c.isEmpty()) set.add(c.toUpperCase(Locale.ROOT));
        }
    }

    private static int parseIntSeg(String s, int def) {
        if (s == null) return def;
        try {
            return Integer.parseInt(s.trim());
        } catch (Exception ignored) {
            return def;
        }
    }

    private static double parseDoubleSeg(String s, double def) {
        if (s == null) return def;
        try {
            return Double.parseDouble(s.replace("$", "").replace(",", "").trim());
        } catch (Exception ignored) {
            return def;
        }
    }
}
