package org.example.music_store;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
public class LoginController {

    @FXML
    private TextField loginField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Button loginButton;

    @FXML
    private Button registerButton;

    @FXML
    private Button dbSettingsButton;

    @FXML
    private Label statusLabel;

    private DbConnection db = new DbConnection();

    @FXML
    private void initialize() {
        loginButton.setOnAction(e -> handleLogin());
        registerButton.setOnAction(e -> openRegistrationWindow());
        dbSettingsButton.setOnAction(e -> openDatabaseSettings());
        loginField.setOnAction(e -> handleLogin());
        passwordField.setOnAction(e -> handleLogin());
    }

    //Открывает окно настроек базы данных.
    private void openDatabaseSettings() {
        try {
            DatabaseSettingsController.openDatabaseSettings();
        } catch (Exception e) {
            System.err.println("Ошибка при открытии настроек БД: " + e.getMessage());

            // Показываем предупреждение, если не удалось открыть настройки
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Внимание");
            alert.setHeaderText("Окно настроек БД недоступно");
            alert.setContentText("Файл database-settings-view.fxml не найден.\n" +
                    "Убедитесь, что файл находится в папке resources.");
            alert.showAndWait();
        }
    }

    //Открывает окно регистрации нового пользователя.
    private void openRegistrationWindow() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("register-view.fxml"));
            Parent root = loader.load();
            // Создаем новое окно для регистрации
            Stage registerStage = new Stage();
            registerStage.setTitle("Music Store - Регистрация");
            registerStage.setScene(new Scene(root, 500, 700));
            registerStage.setResizable(false);
            // Устанавливаем родительское окно
            Stage currentStage = (Stage) registerButton.getScene().getWindow();
            registerStage.initOwner(currentStage);
            registerStage.showAndWait();

        } catch (IOException e) {
            showAlert("Ошибка", "Не удалось открыть окно регистрации: " + e.getMessage());
            e.printStackTrace();
        }
    }

    //Обрабатывает попытку входа пользователя в систему.
     //Проверяет введенные учетные данные и выполняет аутентификацию.

    private void handleLogin() {
        String username = loginField.getText().trim();
        String password = passwordField.getText().trim();

        // Проверка на пустые поля
        if (username.isEmpty() || password.isEmpty()) {
            statusLabel.setText("Заполните все поля!");
            statusLabel.setStyle("-fx-text-fill: red;"); 
            return;
        }

        // Сброс статуса и установка сообщения о проверке
        statusLabel.setText("Проверка...");
        statusLabel.setStyle("-fx-text-fill: black;");

        try {
            System.out.println("Попытка входа пользователя: " + username);
            // Аутентификация пользователя через базу данных
            int roleId = db.authenticateUser(username, password);
            // Обработка результата аутентификации
            switch (roleId) {
                case 1: // ADMIN
                    statusLabel.setText("Успешный вход как Администратор!");
                    statusLabel.setStyle("-fx-text-fill: green;");
                    loadAdminPanel(username);
                    break;

                case 2: // CLIENT
                    statusLabel.setText("Успешный вход как Клиент!");
                    statusLabel.setStyle("-fx-text-fill: green;");
                    loadClientPanel(username);
                    break;

                case -1: // BLOCKED
                    statusLabel.setText("Пользователь заблокирован!");
                    statusLabel.setStyle("-fx-text-fill: red;");
                    showAlert("Доступ запрещен",
                            "Ваша учетная запись заблокирована после 3 неудачных попыток входа.\nОбратитесь к администратору.");
                    break;

                case 0: // INVALID CREDENTIALS
                    statusLabel.setText("Неверный логин или пароль!");
                    statusLabel.setStyle("-fx-text-fill: red;");
                    break;

                default: // Неизвестный результат аутентификации
                    statusLabel.setText("Неизвестная ошибка!");
                    statusLabel.setStyle("-fx-text-fill: red;");
                    break;
            }

        } catch (ClassNotFoundException e) {
            // Ошибка загрузки драйвера PostgreSQL
            statusLabel.setText("Ошибка: Драйвер БД не найден!");
            statusLabel.setStyle("-fx-text-fill: red;");
            showAlert("Ошибка конфигурации",
                    " ");
            e.printStackTrace();

        } catch (Exception e) {
            // Ошибка подключения к базе данных
            statusLabel.setText("Ошибка подключения к БД!");
            statusLabel.setStyle("-fx-text-fill: red;");
            showAlert("Ошибка базы данных",
                    " " + e.getMessage());
            e.printStackTrace();
        }
    }

    //Загружает и отображает панель клиента после успешного входа.
    private void loadClientPanel(String username) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("client-view.fxml"));
            Parent root = loader.load();
            // Получаем контроллер и передаем имя пользователя
            ClientController controller = loader.getController();
            controller.setUsername(username);
            // Заменяем текущую сцену на клиентскую панель
            Stage stage = (Stage) loginButton.getScene().getWindow();
            stage.setScene(new Scene(root, 1000, 700));
            stage.setTitle("Music Store - Панель клиента");
            stage.centerOnScreen(); // Центрируем окно на экране

        } catch (IOException e) {
            showAlert("Ошибка загрузки",
                    "Не удалось загрузить панель клиента.\n\n" +
                            "Убедитесь, что файл client-view.fxml находится в правильной папке resources.");
            e.printStackTrace();
        }
    }

    //Загружает и отображает панель администратора после успешного входа.
    private void loadAdminPanel(String username) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("admin-view.fxml"));
            Parent root = loader.load();
            // Получаем контроллер и передаем имя пользователя
            AdminController controller = loader.getController();
            controller.setUsername(username);
            // Заменяем текущую сцену на панель администратора
            Stage stage = (Stage) loginButton.getScene().getWindow();
            stage.setScene(new Scene(root, 1100, 800));
            stage.setTitle("Music Store - Панель администратора");
            stage.centerOnScreen(); // Центрируем окно на экране

        } catch (IOException e) {
            showAlert("Ошибка загрузки",
                    "Не удалось загрузить панель администратора.\n\n" +
                            "Убедитесь, что файл admin-view.fxml находится в правильной папке resources.");
            e.printStackTrace();
        }
    }

    //Показывает информационное диалоговое окно с заданным заголовком и сообщением.

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}