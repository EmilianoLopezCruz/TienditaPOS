package application;

import application.Librerias.ListCrud;
import application.controller.CPrincipal;
import application.controller.CVista;
import application.modelo.*;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.util.ArrayList;

public class CIndicadores extends Application {

    static ListCrud<Producto> listaproducto = new ListCrud<>();
    static ListCrud<Categoria> listacategoria = new ListCrud<>();
    static ListCrud<Subcategoria> listasubcategoria = new ListCrud<>();

    @Override
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/application/vista/VistaPOS.fxml"));
        Parent root = loader.load();

        CVista vista = loader.getController();
        System.out.println("Categorías cargadas: " + listacategoria.cantidad()
                + " | Subcategorías: " + listasubcategoria.cantidad()
                + " | Productos: " + listaproducto.cantidad());
        CPrincipal ctrl = new CPrincipal(vista, listaproducto, listacategoria, listasubcategoria);

        boolean autoExportar = getParameters() != null && getParameters().getRaw().contains("--exportar-reportes");
        if (autoExportar) {
            int n = ctrl.exportarTodosLosReportesPdf(false);
            System.out.println("AUTO_EXPORT_JASPER=" + n);
            ServidorQR.detener();
            javafx.application.Platform.exit();
            System.exit(n == 13 ? 0 : 1);
            return;
        }

        stage.setScene(new Scene(root));
        stage.setTitle("Sistema de Tienda - Tiendita de la Esquina (MVC + SQL Server + JasperReports)");
        try {
            java.io.InputStream iconIs = getClass().getResourceAsStream("/application/recursos/logo_tiendita.png");
            if (iconIs != null) {
                stage.getIcons().add(new javafx.scene.image.Image(iconIs));
            }
        } catch (Exception ignored) {}
        stage.setMaximized(true);
        stage.setOnCloseRequest(e -> {
            ServidorQR.detener();
            System.exit(0);
        });
        stage.show();
    }

    public static void cargadedatos() {
        Conexion_SQLServer.asegurarEntornoBDListo();
        ServidorQR.vincularCatalogo(listaproducto);
        ServidorQR.iniciar(8080);

        try (Conexion_SQLServer conexion = Conexion_SQLServer.conectarDefault()) {
            if (conexion.getConexion() != null) {
                BaseDatos bd = new BaseDatos(conexion.getConexion());

                // 1. Cargar Categorías directo desde SQL Server
                ArrayList<String[]> datosCat = bd.consultar("Categorias", "id_categoria, nombre, descripcion, estado", "");
                for (String[] d : datosCat) {
                    Categoria nodo = new Categoria(d[0], d[1], d[2], d.length > 3 ? d[3] : "1");
                    try {
                        listacategoria.agregar(nodo);
                    } catch (Exception ignored) {}
                }

                // 2. Cargar Subcategorías directo desde SQL Server
                ArrayList<String[]> datosSub = bd.consultar("VistaSubcategorias", "*", "");
                for (String[] d : datosSub) {
                    Subcategoria nodo = new Subcategoria(d[0], d[1], d[2], d[3], d[4], d.length > 5 ? d[5] : "1");
                    try {
                        listasubcategoria.agregar(nodo);
                    } catch (Exception ignored) {}
                }

                // 3. Cargar Productos directo desde SQL Server (VistaProductosPOS)
                ArrayList<String[]> datosProd = bd.consultar("VistaProductosPOS", "*", "");
                for (String[] d : datosProd) {
                    Producto nodo = new Producto(
                            d[0], d[1], d[2], d[3], d[4], d[5],
                            d[6], d[7], d[8], d[9], d[10], d[11],
                            d.length > 14 ? d[14] : "1",
                            d.length > 15 ? d[15] : "1",
                            d.length > 12 ? d[12] : "General",
                            d.length > 13 ? d[13] : ""
                    );
                    try {
                        listaproducto.agregar(nodo);
                    } catch (Exception ignored) {}
                }
            }
        } catch (Exception e) {
            System.err.println("⚠️ Nota de carga BD: " + e.getMessage());
        }

        if (listacategoria.cantidad() == 0 || listaproducto.cantidad() == 0) {
            System.out.println("ℹ️ Cargando catálogo maestro completo (20 categorías, 40 subcategorías, 400 productos)...");
            CatalogoDatosIniciales.cargarCategorias(listacategoria);
            CatalogoDatosIniciales.cargarSubcategorias(listasubcategoria);
            CatalogoDatosIniciales.cargarProductos(listaproducto);
        }

        ServidorQR.sincronizarCatalogoMemoria();
    }

    public static void main(String[] args) {
        cargadedatos();
        Application.launch(CIndicadores.class, args);
    }
}
