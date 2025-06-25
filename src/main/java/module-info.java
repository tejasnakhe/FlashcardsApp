module org.example.flashcardsapp {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.desktop;
    requires java.sql;
    requires org.xerial.sqlitejdbc;
    requires com.google.gson;

    opens org.example.flashcardsapp to javafx.fxml, com.google.gson;
    exports org.example.flashcardsapp;
}