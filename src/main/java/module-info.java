module org.example.flashcardsapp {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.desktop;
    requires java.sql;
    requires org.xerial.sqlitejdbc;

    opens org.example.flashcardsapp to javafx.fxml;
    exports org.example.flashcardsapp;
}