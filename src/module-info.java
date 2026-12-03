module TienditaPOS {
    requires transitive javafx.controls;
    requires transitive javafx.fxml;
    requires transitive javafx.graphics;
    requires transitive javafx.base;
    requires java.sql;
    requires java.desktop;
    requires jdk.httpserver;
    requires com.google.zxing;
    requires com.github.librepdf.openpdf;
    requires jasperreports;

    exports application;
    exports application.controller;
    exports application.modelo;
    exports application.Librerias;
    exports application.reportes;

    opens application to javafx.graphics, javafx.fxml;
    opens application.controller to javafx.graphics, javafx.fxml;
    opens application.modelo to javafx.base;
    opens application.reportes to javafx.base;
}
