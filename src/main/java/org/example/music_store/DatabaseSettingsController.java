package org.example.music_store;

import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import javafx.stage.Modality;
import javafx.scene.layout.*;
import java.io.*;
import java.util.Properties;

public class DatabaseSettingsController {

    @FXML private TextField hostField;
    @FXML private TextField portField;
    @FXML private TextField dbNameField;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;

    @FXML private Label statusLabel;
    @FXML private ProgressBar progressBar;

    @FXML private Button testButton;
    @FXML private Button saveButton;
    @FXML private Button cancelButton;

    private static final String CONFIG_FILE = "database.properties";
    private DatabaseConfig currentConfig;

    @FXML
    private void initialize() {
        loadCurrentSettings();
        setupEventHandlers();
    }
    //Загружает текущие настройки подключения из файла конфигурации
    private void loadCurrentSettings() {
        try {
            Properties props = new Properties();
            File configFile = new File(CONFIG_FILE);

            if (configFile.exists()) {
                try (FileInputStream fis = new FileInputStream(configFile)) {
                    props.load(fis);
                }

                // Создаем объект конфигурации из загруженных свойств
                currentConfig = new DatabaseConfig(
                        props.getProperty("host", "localhost"),
                        props.getProperty("port", "5434"),
                        props.getProperty("dbName", "music_store"),
                        props.getProperty("username", "postgres"),
                        props.getProperty("password", "")
                );

                hostField.setText(currentConfig.getHost());
                portField.setText(currentConfig.getPort());
                dbNameField.setText(currentConfig.getDbName());
                usernameField.setText(currentConfig.getUsername());
                passwordField.setText(currentConfig.getPassword());
                statusLabel.setText("Текущие настройки загружены");
                statusLabel.setStyle("-fx-text-fill: #27ae60;");
            } else {
                currentConfig = new DatabaseConfig();
                statusLabel.setText("Используются настройки по умолчанию");
                statusLabel.setStyle("-fx-text-fill: #f39c12;");
            }

        } catch (IOException e) {
            showAlert("Ошибка", "Не удалось загрузить настройки: " + e.getMessage());
        }
    }

    //Настраивает обработчики событий для всех элементов управления
    private void setupEventHandlers() {
        testButton.setOnAction(e -> testConnection());
        saveButton.setOnAction(e -> saveSettings());
        cancelButton.setOnAction(e -> closeWindow());

        // Проверка ввода номера порта
        portField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue.matches("\\d*")) { // Если введены не цифры
                portField.setText(oldValue); // Восстанавливаем старое значение
            }
        });
    }

    //Тестирует подключение к базе данных с текущими параметрами
    private void testConnection() {
        // Получаем конфигурацию из полей формы
        DatabaseConfig testConfig = getCurrentFormConfig();

        // Валидация введенных данных
        if (!validateInput(testConfig)) {
            return; // Прерываем тестирование при ошибках валидации
        }

        // Показываем индикатор прогресса и блокируем кнопки
        progressBar.setVisible(true);
        testButton.setDisable(true);
        saveButton.setDisable(true);
        statusLabel.setText("Подключение к базе данных...");
        statusLabel.setStyle("-fx-text-fill: #3498db;");

        new Thread(() -> {
            try {
                DbConnection db = new DbConnection();
                boolean success = db.testConnection(testConfig);
                // Обновляем интерфейс в зависимости от результата
                if (success) {
                    javafx.application.Platform.runLater(() -> {
                        statusLabel.setText("✅ Подключение успешно!");
                        statusLabel.setStyle("-fx-text-fill: #27ae60;");
                        saveButton.setDisable(false);
                    });
                } else {
                    javafx.application.Platform.runLater(() -> {
                        statusLabel.setText("❌ Ошибка подключения. Проверьте параметры.");
                        statusLabel.setStyle("-fx-text-fill: #e74c3c;");
                    });
                }

            } catch (Exception e) {
                // Обработка исключений при тестировании
                javafx.application.Platform.runLater(() -> {
                    statusLabel.setText("❌ Ошибка: " + e.getMessage());
                    statusLabel.setStyle("-fx-text-fill: #e74c3c;");
                });

            } finally {
                // Восстанавливаем состояние интерфейса
                javafx.application.Platform.runLater(() -> {
                    progressBar.setVisible(false);
                    testButton.setDisable(false);
                });
            }
        }).start();
    }

    //Проверяет корректность введенных параметров подключения
    private boolean validateInput(DatabaseConfig config) {
        // Проверка хоста
        if (config.getHost().trim().isEmpty()) {
            showAlert("Ошибка", "Введите хост сервера");
            hostField.requestFocus(); // Устанавливаем фокус на поле с ошибкой
            return false;
        }

        // Проверка порта
        if (config.getPort().trim().isEmpty()) {
            showAlert("Ошибка", "Введите порт сервера");
            portField.requestFocus();
            return false;
        }

        // Проверка имени базы данных
        if (config.getDbName().trim().isEmpty()) {
            showAlert("Ошибка", "Введите имя базы данных");
            dbNameField.requestFocus();
            return false;
        }

        // Проверка логина
        if (config.getUsername().trim().isEmpty()) {
            showAlert("Ошибка", "Введите логин");
            usernameField.requestFocus();
            return false;
        }

        return true; // Все проверки пройдены
    }

    //Сохраняет настройки подключения в файл конфигурации
     //Обновляет конфигурацию в DbConnection
    private void saveSettings() {
        DatabaseConfig newConfig = getCurrentFormConfig();
        if (!validateInput(newConfig)) {
            return;
        }

        try {
            // Обновляем настройки в DbConnection
            DbConnection db = new DbConnection();
            db.updateConfig(newConfig);

            // Сохраняем настройки в файл конфигурации
            Properties props = new Properties();
            props.setProperty("host", newConfig.getHost());
            props.setProperty("port", newConfig.getPort());
            props.setProperty("dbName", newConfig.getDbName());
            props.setProperty("username", newConfig.getUsername());
            props.setProperty("password", newConfig.getPassword());

            try (FileOutputStream fos = new FileOutputStream("database.properties")) {
                props.store(fos, "Database Configuration for Music Store");
            }

            statusLabel.setText("✅ Настройки сохранены успешно!");
            statusLabel.setStyle("-fx-text-fill: #27ae60;");

            new Thread(() -> {
                try {
                    Thread.sleep(1000);
                    javafx.application.Platform.runLater(() -> closeWindow());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }).start();

        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось сохранить настройки: " + e.getMessage());
        }
    }

    //Создает объект DatabaseConfig из текущих значений полей формы
    private DatabaseConfig getCurrentFormConfig() {
        return new DatabaseConfig(
                hostField.getText().trim(),
                portField.getText().trim(),
                dbNameField.getText().trim(),
                usernameField.getText().trim(),
                passwordField.getText() // Пароль не обрезаем (может содержать пробелы)
        );
    }

    //Закрывает текущее окно настроек
    private void closeWindow() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }

    //Показывает диалоговое окно с сообщением об ошибке
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    // метод для открытия окна настроек базы данных
     //Используется как точка входа для отображения окна настроек из других частей приложения
    public static void openDatabaseSettings() {
        try {
            // Создание нового окна настроек
            Stage settingsStage = new Stage();
            settingsStage.setTitle("Настройка базы данных");
            settingsStage.initModality(Modality.APPLICATION_MODAL); // Модальное окно
            VBox root = createSettingsUI();
            Scene scene = new Scene(root, 500, 400);
            settingsStage.setScene(scene);
            settingsStage.setResizable(false);
            settingsStage.showAndWait(); // Модальное окно (ожидает закрытия)

        } catch (Exception e) {
            System.err.println("Не удалось открыть окно настроек БД: " + e.getMessage());
            e.printStackTrace();
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Ошибка");
            alert.setHeaderText("Не удалось создать окно настроек БД");
            alert.setContentText("Ошибка: " + e.getMessage());
            alert.showAndWait();
        }
    }

    //Создает пользовательский интерфейс для настроек БД
    private static VBox createSettingsUI() {
        VBox root = new VBox(15);
        root.setPadding(new javafx.geometry.Insets(20));
        root.setStyle("-fx-background-color: white;");
        Label titleLabel = new Label("Настройка подключения к базе данных");
        titleLabel.setStyle("-fx-font-size: 18; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        ColumnConstraints col1 = new ColumnConstraints();
        col1.setPrefWidth(150);
        ColumnConstraints col2 = new ColumnConstraints();
        col2.setPrefWidth(250);
        grid.getColumnConstraints().addAll(col1, col2);

        TextField hostField = new TextField();
        hostField.setPromptText("localhost");
        TextField portField = new TextField();
        portField.setPromptText("5432");
        TextField dbNameField = new TextField();
        dbNameField.setPromptText("music_store");
        TextField usernameField = new TextField();
        usernameField.setPromptText("postgres");
        PasswordField passwordField = new PasswordField();

        grid.add(new Label("Хост:"), 0, 0);
        grid.add(hostField, 1, 0);
        grid.add(new Label("Порт:"), 0, 1);
        grid.add(portField, 1, 1);
        grid.add(new Label("Имя БД:"), 0, 2);
        grid.add(dbNameField, 1, 2);
        grid.add(new Label("Логин:"), 0, 3);
        grid.add(usernameField, 1, 3);
        grid.add(new Label("Пароль:"), 0, 4);
        grid.add(passwordField, 1, 4);

        Label statusLabel = new Label("Заполните параметры подключения");
        statusLabel.setStyle("-fx-text-fill: #666; -fx-font-size: 13;");

        ProgressBar progressBar = new ProgressBar();
        progressBar.setVisible(false);
        progressBar.setPrefWidth(370);

        HBox buttonBox = new HBox(10);
        buttonBox.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);

        Button testButton = new Button("Тест подключения");
        testButton.setStyle("-fx-background-color: #3498db; -fx-text-fill: white;");

        Button saveButton = new Button("Сохранить");
        saveButton.setStyle("-fx-background-color: #27ae60; -fx-text-fill: white;");

        Button cancelButton = new Button("Отмена");
        cancelButton.setStyle("-fx-background-color: #e74c3c; -fx-text-fill: white;");

        buttonBox.getChildren().addAll(testButton, saveButton, cancelButton);

        try {
            Properties props = new Properties();
            File configFile = new File("database.properties");
            if (configFile.exists()) {
                try (FileInputStream fis = new FileInputStream(configFile)) {
                    props.load(fis);
                    hostField.setText(props.getProperty("host", "localhost"));
                    portField.setText(props.getProperty("port", "5434"));
                    dbNameField.setText(props.getProperty("dbName", "music_store"));
                    usernameField.setText(props.getProperty("username", "postgres"));
                    passwordField.setText(props.getProperty("password", ""));
                    statusLabel.setText("Текущие настройки загружены");
                    statusLabel.setStyle("-fx-text-fill: #27ae60;");
                }
            }
        } catch (IOException e) {
            System.err.println("Не удалось загрузить настройки: " + e.getMessage());
        }
        // Обработчик для кнопки тестирования подключения
        testButton.setOnAction(e -> {
            DatabaseConfig testConfig = new DatabaseConfig(
                    hostField.getText().trim(),
                    portField.getText().trim(),
                    dbNameField.getText().trim(),
                    usernameField.getText().trim(),
                    passwordField.getText()
            );

            if (testConfig.getHost().trim().isEmpty() ||
                    testConfig.getPort().trim().isEmpty() ||
                    testConfig.getDbName().trim().isEmpty() ||
                    testConfig.getUsername().trim().isEmpty()) {

                statusLabel.setText("❌ Заполните все поля!");
                statusLabel.setStyle("-fx-text-fill: #e74c3c;");
                return;
            }

            progressBar.setVisible(true);
            testButton.setDisable(true);
            saveButton.setDisable(true);
            statusLabel.setText("Подключение к базе данных...");
            statusLabel.setStyle("-fx-text-fill: #3498db;");

            new Thread(() -> {
                try {
                    DbConnection db = new DbConnection();
                    boolean success = db.testConnection(testConfig);

                    if (success) {
                        javafx.application.Platform.runLater(() -> {
                            statusLabel.setText("✅ Подключение успешно!");
                            statusLabel.setStyle("-fx-text-fill: #27ae60;");
                            saveButton.setDisable(false);
                        });
                    } else {
                        javafx.application.Platform.runLater(() -> {
                            statusLabel.setText("❌ Ошибка подключения");
                            statusLabel.setStyle("-fx-text-fill: #e74c3c;");
                        });
                    }

                } catch (Exception ex) {
                    javafx.application.Platform.runLater(() -> {
                        statusLabel.setText("❌ Ошибка: " + ex.getMessage());
                        statusLabel.setStyle("-fx-text-fill: #e74c3c;");
                    });

                } finally {
                    javafx.application.Platform.runLater(() -> {
                        progressBar.setVisible(false);
                        testButton.setDisable(false);
                    });
                }
            }).start();
        });

        saveButton.setOnAction(e -> {
            DatabaseConfig newConfig = new DatabaseConfig(
                    hostField.getText().trim(),
                    portField.getText().trim(),
                    dbNameField.getText().trim(),
                    usernameField.getText().trim(),
                    passwordField.getText()
            );

            if (newConfig.getHost().trim().isEmpty() ||
                    newConfig.getPort().trim().isEmpty() ||
                    newConfig.getDbName().trim().isEmpty() ||
                    newConfig.getUsername().trim().isEmpty()) {

                statusLabel.setText("❌ Заполните все поля!");
                statusLabel.setStyle("-fx-text-fill: #e74c3c;");
                return;
            }

            try {
                DbConnection db = new DbConnection();
                db.updateConfig(newConfig);

                Properties props = new Properties();
                props.setProperty("host", newConfig.getHost());
                props.setProperty("port", newConfig.getPort());
                props.setProperty("dbName", newConfig.getDbName());
                props.setProperty("username", newConfig.getUsername());
                props.setProperty("password", newConfig.getPassword());

                try (FileOutputStream fos = new FileOutputStream("database.properties")) {
                    props.store(fos, "Database Configuration for Music Store");
                }

                statusLabel.setText("✅ Настройки сохранены успешно!");
                statusLabel.setStyle("-fx-text-fill: #27ae60;");

                new Thread(() -> {
                    try {
                        Thread.sleep(1000);
                        javafx.application.Platform.runLater(() -> {
                            Stage stage = (Stage) cancelButton.getScene().getWindow();
                            stage.close();
                        });
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    }
                }).start();

            } catch (Exception ex) {
                statusLabel.setText("❌ Ошибка сохранения: " + ex.getMessage());
                statusLabel.setStyle("-fx-text-fill: #e74c3c;");
            }
        });

        cancelButton.setOnAction(e -> {
            Stage stage = (Stage) cancelButton.getScene().getWindow();
            stage.close();
        });

        // Валидатор для поля порта
        portField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue.matches("\\d*")) {
                portField.setText(oldValue);
            }
        });

        root.getChildren().addAll(
                titleLabel,
                grid,
                statusLabel,
                progressBar,
                buttonBox
        );

        return root;
    }
}