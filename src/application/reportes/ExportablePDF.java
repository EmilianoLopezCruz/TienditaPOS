package application.reportes;

import java.io.File;
import java.sql.Connection;

/**
 * Interfaz que define el contrato de exportación a PDF para los reportes del sistema.
 */
public interface ExportablePDF {
    boolean exportarPDF(Connection conexionBD, File archivoDestino);
    String getTitulo();
}
