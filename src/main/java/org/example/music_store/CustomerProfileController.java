package org.example.music_store;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.io.IOException;
import java.util.List;
import java.util.regex.Pattern;

public class CustomerProfileController {

    @FXML private Label userNameLabel;
    @FXML private Label userRoleLabel;
    @FXML private Label loginLabel;
    @FXML private Label fullNameLabel;

    @FXML private TextField lastNameField;
    @FXML private TextField firstNameField;
    @FXML private TextField middleNameField;
    @FXML private DatePicker birthDatePicker;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private TextField innField;
    @FXML private Label passportLabel;

    @FXML private Label totalOrdersLabel;
    @FXML private Label totalSpentLabel;
    @FXML private Label lastOrderDateLabel;
    @FXML private Label averageOrderLabel;

    @FXML private Button saveButton;
    @FXML private Button ordersHistoryButton;
    @FXML private Button backButton;
    @FXML private Button logoutButton;

    private DbConnection db = new DbConnection();
    private String currentUsername;
    private int currentUserId;

    @FXML
    private void initialize() {
        setupEventHandlers();
        setupValidators();
    }

    //Устанавливает информацию о текущем пользователе и загружает данные профиля
    public void setUserInfo(String username, int userId) {
        this.currentUsername = username;
        this.currentUserId = userId;
        userNameLabel.setText(username);
        userRoleLabel.setText("Клиент");
        loadUserData();
        loadOrdersStatistics();
    }

    //Настраивает обработчики событий для всех кнопок интерфейса
    private void setupEventHandlers() {
        saveButton.setOnAction(e -> saveUserData());
        ordersHistoryButton.setOnAction(e -> showOrdersHistory());
        backButton.setOnAction(e -> goBack());
        logoutButton.setOnAction(e -> logout());
    }

    //Настраивает валидаторы для полей ввода
    // Обеспечивает корректность вводимых данных
    private void setupValidators() {
        // Валидатор для поля ИНН: только цифры и максимум 12 символов
        innField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (!newValue.matches("\\d*")) { // Разрешаем только цифры
                innField.setText(oldValue);
            }
            if (newValue.length() > 12) { // Ограничение длины ИНН
                innField.setText(newValue.substring(0, 12)); //до 12 символов
            }
        });

        // Форматирование номера телефона
        phoneField.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal) {
                formatPhoneNumber();
            }
        });
    }

     // Форматирует номер телефона в российском формате: +7-XXX-XXX-XX-XX
     //Преобразует различные форматы ввода в единый стандарт
    private void formatPhoneNumber() {
        String phone = phoneField.getText().replaceAll("[^\\d]", ""); // Удаляем все нецифровые символы

        if (phone.length() >= 11) {
            if (phone.startsWith("8")) {
                phone = "7" + phone.substring(1);
            }

            // Форматирование 7XXXXXXXXXX в +7-XXX-XXX-XX-XX
            if (phone.startsWith("7") && phone.length() == 11) {
                String formatted = "+7-" + phone.substring(1, 4) + "-" +
                        phone.substring(4, 7) + "-" +
                        phone.substring(7, 9) + "-" +
                        phone.substring(9, 11);
                phoneField.setText(formatted);
            }
        }
    }

    //Загружает данные пользователя из базы данных по ID
   //Получает полную информацию о пользователе и отображает её
    private void loadUserData() {
        try {
            User user = db.getUserById(currentUserId);
            if (user != null) {
                displayUserInfo(user);
            }
        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось загрузить данные профиля: " + e.getMessage());
            e.printStackTrace();
        }
    }

    //Отображает информацию о пользователе в интерфейсе
      //Заполняет все поля формы данными из объекта User
    private void displayUserInfo(User user) {
        if (user != null) {
            loginLabel.setText(currentUsername);
            userNameLabel.setText(currentUsername);
            lastNameField.setText(user.getLastName() != null ? user.getLastName() : "");
            firstNameField.setText(user.getFirstName() != null ? user.getFirstName() : "");
            middleNameField.setText(user.getMiddleName() != null ? user.getMiddleName() : "");
            String fullName = user.getLastName() + " " + user.getFirstName() +
                    (user.getMiddleName() != null ? " " + user.getMiddleName() : "");
            fullNameLabel.setText(fullName);
            phoneField.setText(user.getPhone() != null ? user.getPhone() : "");

            try {
                // Email
                if (user.getEmail() != null) {
                    emailField.setText(user.getEmail());
                }

                // ИНН
                if (user.getInn() != null) {
                    innField.setText(user.getInn());
                }

                // Паспортные данные
                if (user.getPassportNumber() != null) {
                    passportLabel.setText(user.getPassportNumber());
                }

                // Дата рождения
                if (user.getBirthDate() != null) {
                    birthDatePicker.setValue(user.getBirthDate());
                }
            } catch (Exception e) {
                System.out.println("Некоторые поля пользователя не доступны: " + e.getMessage());
            }
        }
    }

    //Сохраняет изменения данных пользователя в базе данных
    private void saveUserData() {
        String lastName = lastNameField.getText().trim();
        String firstName = firstNameField.getText().trim();
        String middleName = middleNameField.getText().trim();
        String phone = phoneField.getText().trim();
        String email = emailField.getText().trim();
        String inn = innField.getText().trim();

        if (!validateInput(lastName, firstName, phone, email, inn)) {
            return;
        }

        try {
            boolean success = db.updateUser(currentUserId, firstName, lastName, middleName, phone);

            if (success) {
                showAlert("Успех", "Данные успешно обновлены!");
                loadUserData(); // Перезагрузка данных для отображения изменений
            } else {
                showAlert("Ошибка", "Не удалось обновить данные");
            }
        } catch (Exception e) {
            showAlert("Ошибка", "Ошибка при обновлении данных: " + e.getMessage());
            e.printStackTrace();
        }
    }

    //Проверяет корректность введенных данных перед сохранением
    private boolean validateInput(String lastName, String firstName, String phone, String email, String inn) {
        // Проверка обязательных полей
        if (lastName.isEmpty() || firstName.isEmpty()) {
            showAlert("Ошибка", "Фамилия и имя обязательны для заполнения!");
            return false;
        }

        // Проверка минимальной длины фамилии
        if (lastName.length() < 2) {
            showAlert("Ошибка", "Фамилия должна быть не менее 2 символов!");
            return false;
        }

        // Проверка минимальной длины имени
        if (firstName.length() < 2) {
            showAlert("Ошибка", "Имя должно быть не менее 2 символов!");
            return false;
        }

        // Проверка формата номера телефона
        if (!phone.isEmpty() && !phone.matches("^\\+7-\\d{3}-\\d{3}-\\d{2}-\\d{2}$")) {
            showAlert("Ошибка", "Телефон должен быть в формате: +7-XXX-XXX-XX-XX!");
            return false;
        }

        // Проверка формата email
        if (!email.isEmpty() && !Pattern.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$", email)) {
            showAlert("Ошибка", "Введите корректный email (формат: user@domain.zone)!");
            return false;
        }

        // Проверка ИНН
        if (!inn.isEmpty()) {
            if (inn.length() != 12) {
                showAlert("Ошибка", "ИНН должен содержать ровно 12 цифр!");
                return false;
            }
            if (!inn.matches("\\d{12}")) {
                showAlert("Ошибка", "ИНН должен содержать только цифры!");
                return false;
            }
            if (inn.startsWith("00")) {
                showAlert("Ошибка", "ИНН не должен начинаться с 00!");
                return false;
            }
        }

        return true;
    }

    //Загружает и отображает статистику заказов пользователя
    //Рассчитывает общее количество заказов, сумму, дату последнего заказа и средний чек
    private void loadOrdersStatistics() {
        try {
            // Получение списка заказов пользователя
            List<Order> orders = db.getUserOrders(currentUserId);
            int totalOrders = orders.size(); // Общее количество заказов
            double totalSpent = orders.stream().mapToDouble(Order::getTotalAmount).sum(); // Общая сумма

            // Отображение основной статистики
            totalOrdersLabel.setText(String.valueOf(totalOrders));
            totalSpentLabel.setText(String.format("%.2f руб.", totalSpent));

            if (!orders.isEmpty()) {
                Order lastOrder = orders.get(0);
                lastOrderDateLabel.setText(lastOrder.getOrderDate().toLocalDate().toString());
                // Расчет среднего чека
                double averageOrder = totalSpent / totalOrders;
                averageOrderLabel.setText(String.format("%.2f руб.", averageOrder));
            } else {
                // Если заказов нет, отображаем соответствующие сообщения
                lastOrderDateLabel.setText("Нет заказов");
                averageOrderLabel.setText("0 руб.");
            }

        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось загрузить статистику заказов");
            e.printStackTrace();
        }
    }

    //Открывает окно истории заказов пользователя
    private void showOrdersHistory() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("orders-history-view.fxml"));
            Parent root = loader.load();
            OrdersHistoryController controller = loader.getController();
            controller.setUserInfo(currentUsername, currentUserId);
            Stage stage = (Stage) ordersHistoryButton.getScene().getWindow();
            stage.setScene(new Scene(root, 1000, 700));
            stage.setTitle("Music Store - История заказов");

        } catch (IOException e) {
            showAlert("Ошибка", "Не удалось загрузить историю заказов");
            e.printStackTrace();
        }
    }

    //Возвращает пользователя в главное меню клиента (каталог товаров)
     //Загружает и отображает client-view.fxml
    private void goBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("client-view.fxml"));
            Parent root = loader.load();
            ClientController controller = loader.getController();
            controller.setUserInfo(currentUsername, currentUserId);
            Stage stage = (Stage) backButton.getScene().getWindow();
            stage.setScene(new Scene(root, 1000, 700));
            stage.setTitle("Music Store - Каталог товаров");

        } catch (IOException e) {
            showAlert("Ошибка", "Не удалось вернуться в каталог");
            e.printStackTrace();
        }
    }

    //Выполняет выход пользователя из системы
     // Возвращает на экран авторизации
    private void logout() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("login-view.fxml"));
            Parent root = loader.load();
            Stage stage = (Stage) logoutButton.getScene().getWindow();
            stage.setScene(new Scene(root, 600, 600));
            stage.setTitle("Music Store - Авторизация");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    //Показывает информационное диалоговое окно с заданным заголовком и сообщением
     // Используется для уведомлений пользователя об успешных операциях или ошибках
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}