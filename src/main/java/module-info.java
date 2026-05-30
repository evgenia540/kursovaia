module org.example.music_store {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires org.postgresql.jdbc;

    opens org.example.music_store to javafx.fxml;
    exports org.example.music_store;
}