package org.example.music_store;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.time.LocalDate;
import java.time.Period;
import java.util.regex.Pattern;

public class RegisterController {
    @FXML private TextField lastNameField;
    @FXML private TextField firstNameField;
    @FXML private TextField middleNameField;
    @FXML private TextField fullNameField;
    @FXML private DatePicker birthDatePicker;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private TextField innField;
    @FXML private TextField passportField;
    @FXML private TextField loginField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;

    @FXML private Button registerButton;
    @FXML private Button cancelButton;
    @FXML private Label statusLabel;

    private DbConnection db = new DbConnection();

    // Метод инициализации, вызываемый автоматически после загрузки FXML
    @FXML
    private void initialize() {
        setupEventHandlers();
        setupValidators();
    }

    // Настройка обработчиков для кнопок
    private void setupEventHandlers() {
        registerButton.setOnAction(e -> handleRegister()); // Обработчик регистрации
        cancelButton.setOnAction(e -> handleCancel());     // Обработчик отмены
    }

    // Настройка валидаторов для полей ввода
    private void setupValidators() {
        // Валидатор для телефона: только цифры, + и дефисы
        phoneField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue.matches("^[+7\\d-]*$")) {
                phoneField.setText(oldValue); // Откатываем недопустимые символы
            }
        });
        phoneField.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal) {
                formatPhoneNumber();
            }
        });

        // Валидатор для ИНН: только цифры, максимум 12 символов
        innField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue.matches("\\d*")) {
                innField.setText(oldValue);
            }
            if (newValue.length() > 12) {
                innField.setText(newValue.substring(0, 12)); // Обрезаем до 12 цифр
            }
        });

        // Валидатор для паспорта: только цифры, максимум 10 символов
        passportField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue.matches("\\d*")) {
                passportField.setText(oldValue);
            }
            if (newValue.length() > 10) {
                passportField.setText(newValue.substring(0, 10)); // Обрезаем до 10 цифр
            }
        });
    }

    // Метод форматирования номера телефона
    private void formatPhoneNumber() {
        String phone = phoneField.getText().replaceAll("[^\\d]", ""); // Удаляем все нецифровые символы
        if (phone.length() >= 11) {
            if (phone.startsWith("8")) {
                phone = "7" + phone.substring(1); // Заменяем 8 на 7
            }
            if (phone.startsWith("7") && phone.length() == 11) {
                // Форматируем: +7-XXX-XXX-XX-XX
                String formatted = "+7-" + phone.substring(1, 4) + "-" +
                        phone.substring(4, 7) + "-" +
                        phone.substring(7, 9) + "-" +
                        phone.substring(9, 11);
                phoneField.setText(formatted);
            }
        }
    }

    // Обработчик регистрации пользователя
    private void handleRegister() {
        if (!validateInput()) {
            return; // Если валидация не прошла, прерываем регистрацию
        }
        try {
            String firstName = firstNameField.getText().trim();
            String lastName = lastNameField.getText().trim();
            String middleName = middleNameField.getText().trim();
            String phone = phoneField.getText().trim();
            String login = loginField.getText().trim();
            String password = passwordField.getText().trim();
            String fullName = fullNameField.getText().trim();
            LocalDate birthDate = birthDatePicker.getValue();
            String email = emailField.getText().trim();
            String inn = innField.getText().trim();
            String passport = passportField.getText().trim();
            // Регистрация пользователя в базе данных
            boolean success = db.registerUser(login, password, firstName, lastName,
                    middleName, 2, phone, fullName, birthDate,
                    email, inn, passport);

            if (success) {
                statusLabel.setText("Регистрация успешна!");
                statusLabel.setStyle("-fx-text-fill: green;");
            } else {
                statusLabel.setText("Ошибка: Пользователь с таким логином или паспортом уже существует");
                statusLabel.setStyle("-fx-text-fill: red;");
            }
        } catch (Exception e) {
            statusLabel.setText("Ошибка регистрации: " + e.getMessage());
            statusLabel.setStyle("-fx-text-fill: red;");
            e.printStackTrace(); }
    }

    // Валидация всех полей формы регистрации
    private boolean validateInput() {
        if (lastNameField.getText().trim().isEmpty() ||
                firstNameField.getText().trim().isEmpty() ||
                fullNameField.getText().trim().isEmpty() ||
                birthDatePicker.getValue() == null ||
                emailField.getText().trim().isEmpty() ||
                phoneField.getText().trim().isEmpty() ||
                passportField.getText().trim().isEmpty() ||
                loginField.getText().trim().isEmpty() ||
                passwordField.getText().isEmpty() ||
                confirmPasswordField.getText().isEmpty()) {

            statusLabel.setText("Заполните все обязательные поля (*)!");
            return false;
        }
        String fullName = fullNameField.getText().trim();
        if (fullName.length() > 40) {
            statusLabel.setText("Полное имя не должно превышать 40 символов!");
            return false;
        }
        if (!fullName.matches("^[А-Яа-яЁёA-Za-z\\s-]+$")) {
            statusLabel.setText("Полное имя не должно содержать цифры и специальные символы!");
            return false;
        }
        // Валидация возраста (не менее 16 лет)
        LocalDate birthDate = birthDatePicker.getValue();
        LocalDate now = LocalDate.now();
        Period age = Period.between(birthDate, now);
        if (age.getYears() < 16) {
            statusLabel.setText("Пользователь должен быть старше 16 лет!");
            return false;
        }
        // Валидация email
        String email = emailField.getText().trim();
        if (email.length() > 64) {
            statusLabel.setText("Email не должен превышать 64 символов!");
            return false;
        }
        if (!Pattern.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$", email)) {
            statusLabel.setText("Введите корректный email (формат: user@domain.zone)!");
            return false;
        }
        // Валидация телефона
        String phone = phoneField.getText().trim();
        if (!Pattern.matches("^\\+7-\\d{3}-\\d{3}-\\d{2}-\\d{2}$", phone)) {
            statusLabel.setText("Телефон должен быть в формате: +7-XXX-XXX-XX-XX!");
            return false;
        }
        // Валидация ИНН
        String inn = innField.getText().trim();
        if (!inn.isEmpty()) {
            if (inn.length() != 12) {
                statusLabel.setText("ИНН должен содержать ровно 12 цифр!");
                return false;
            }
            if (!inn.matches("\\d{12}")) {
                statusLabel.setText("ИНН должен содержать только цифры!");
                return false;
            }
            if (inn.startsWith("00")) {
                statusLabel.setText("ИНН не должен начинаться с 00!");
                return false;
            }
        }

        // Валидация паспорта
        String passport = passportField.getText().trim();
        if (passport.length() != 10) {
            statusLabel.setText("Номер паспорта должен содержать 10 цифр!");
            return false;
        }
        if (!passport.matches("\\d{10}")) {
            statusLabel.setText("Номер паспорта должен содержать только цифры!");
            return false;
        }
        // Проверка серии паспорта (должна быть от 01 до 99)
        String series = passport.substring(0, 2);
        int seriesNum = Integer.parseInt(series);
        if (seriesNum < 1 || seriesNum > 99) {
            statusLabel.setText("Серия паспорта должна быть от 01 до 99!");
            return false;
        }
        // Проверка уникальности логина в базе данных
        try {
            if (db.userExists(loginField.getText().trim())) {
                statusLabel.setText("Пользователь с таким логином уже существует!");
                return false;
            }
        } catch (Exception e) {
            statusLabel.setText("Ошибка проверки логина!");
            return false;
        }
        // Валидация пароля
        if (passwordField.getText().length() < 6) {
            statusLabel.setText("Пароль должен быть не менее 6 символов!");
            return false;
        }

        if (!passwordField.getText().equals(confirmPasswordField.getText())) {
            statusLabel.setText("Пароли не совпадают!");
            return false;
        }

        return true;
    }
    // Обработчик отмены регистрации
    private void handleCancel() {
        closeWindow();
    }
    // Закрытие окна регистрации
    private void closeWindow() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }
}