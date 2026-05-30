package org.example.music_store;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class MusicStoreApp extends Application {

    //Является точкой входа для  приложения.
    public static void main(String[] args) {
        launch(); // Запуск JavaFX приложения
    }

    //Создает и отображает первое окно приложения (окно авторизации).
    @Override
    public void start(Stage stage) throws IOException {
        try {
            FXMLLoader fxmlLoader = new FXMLLoader(MusicStoreApp.class.getResource("login-view.fxml"));
            Scene scene = new Scene(fxmlLoader.load(), 800, 800);
            stage.setTitle("Music Store - Авторизация");
            stage.setScene(scene);
            stage.show();

        } catch (Exception e) {
            e.printStackTrace();
            // Вывод сообщения об ошибке в консоль ошибок
            System.err.println("Ошибка загрузки FXML: " + e.getMessage());
            throw new IOException("Не удалось загрузить login-view.fxml", e);
        }
    }
}