module org.example.kyrcah {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.graphics;
    requires java.sql;
    requires java.desktop;
    requires jdk.compiler;
    opens org.example.kyrcah to javafx.fxml;
    exports org.example.kyrcah;
}