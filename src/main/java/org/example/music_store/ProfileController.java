package org.example.music_store;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.collections.FXCollections;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import java.io.IOException;
import java.util.List;
import java.util.Optional;

public class ProfileController {
    @FXML private Label userNameLabel;
    @FXML private Label userFullNameLabel;
    @FXML private Label userPhoneLabel;
    @FXML private Label userRoleLabel;

    @FXML private Button myDataButton;
    @FXML private Button cartButtonProfile;
    @FXML private Button ordersButtonProfile;

    @FXML private StackPane contentPane;
    @FXML private ScrollPane myDataContent;
    @FXML private VBox cartContent;
    @FXML private VBox ordersContent;

    @FXML private VBox emptyCartMessage;
    @FXML private VBox cartItemsContent;
    @FXML private Button goToCatalogButton;
    @FXML private VBox noOrdersMessage;
    @FXML private VBox ordersListContent;

    // Поля редактирования личной информации
    @FXML private TextField editFirstNameField;
    @FXML private TextField editLastNameField;
    @FXML private TextField editMiddleNameField;
    @FXML private TextField editPhoneField;

    // Поля для смены пароля
    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Button savePersonalInfoButton;
    @FXML private Button changePasswordButton;

    // Таблица корзины
    @FXML private TableView<CartItem> cartTable;
    @FXML private TableColumn<CartItem, String> cartProductColumn;
    @FXML private TableColumn<CartItem, Double> cartPriceColumn;
    @FXML private TableColumn<CartItem, Integer> cartQuantityColumn;
    @FXML private TableColumn<CartItem, Double> cartTotalColumn;
    @FXML private TableColumn<CartItem, Void> cartActionsColumn;
    @FXML private Label cartTotalLabel;
    @FXML private Button checkoutButton;

    // Таблица заказов
    @FXML private TableView<Order> ordersTable;
    @FXML private TableColumn<Order, Integer> orderIdColumn;
    @FXML private TableColumn<Order, Double> orderAmountColumn;
    @FXML private TableColumn<Order, String> orderStatusColumn;
    @FXML private TableColumn<Order, String> orderDateColumn;
    @FXML private TableColumn<Order, Void> orderDetailsColumn;

    @FXML private Button backButton;
    @FXML private Button logoutButton;

    private DbConnection db = new DbConnection();
    private String currentUsername;
    private int currentUserId;
    private int currentUserRole;  // 1 - администратор, 2 - клиент

    @FXML
    private void initialize() {
        setupTables();        // Настройка таблиц корзины и заказов
        setupEventHandlers(); // Настройка обработчиков событий для кнопок
    }

    // метод для установки информации о пользователе
    public void setUserInfo(String username, int userId) {
        this.currentUsername = username;
        this.currentUserId = userId;

        // Получение данных пользователя из базы данных и определение роли
        try {
            User user = db.getUserById(userId);
            if (user != null) {
                this.currentUserRole = user.getRoleId();
                loadUserData();                // Загрузка данных пользователя
                showMyData();                  // Показ раздела "Мои данные" по умолчанию
                configureInterfaceForRole();   // Настройка интерфейса в зависимости от роли
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Метод для обратной совместимости
    public void setUser(String username, int userId) {
        setUserInfo(username, userId);
    }

    // Метод для установки пользователя с явным указанием роли
    public void setUserInfo(String username, int userId, int roleId) {
        this.currentUsername = username;
        this.currentUserId = userId;
        this.currentUserRole = roleId;
        loadUserData();
        showMyData();
        configureInterfaceForRole();
    }

    // Метод настройки интерфейса в зависимости от роли пользователя
    private void configureInterfaceForRole() {
        if (currentUserRole == 1) { // ADMIN
            hideClientElements();
            userRoleLabel.setText("Администратор");
        } else {
            userRoleLabel.setText("Клиент");
            loadCartData();
            loadUserOrders();
        }
    }

    // Метод скрытия элементов интерфейса для клиентов
    private void hideClientElements() {
        if (cartButtonProfile != null) {
            cartButtonProfile.setVisible(false);
            cartButtonProfile.setManaged(false); // Также удаляем из макета
        }

        if (ordersButtonProfile != null) {
            ordersButtonProfile.setVisible(false);
            ordersButtonProfile.setManaged(false);
        }

        if (checkoutButton != null) {
            checkoutButton.setVisible(false);
            checkoutButton.setManaged(false);
        }
        if (goToCatalogButton != null) {
            goToCatalogButton.setVisible(false);
            goToCatalogButton.setManaged(false);
        }
    }

    // Загрузка данных пользователя из базы данных
    private void loadUserData() {
        try {
            User user = db.getUserById(currentUserId);
            displayUserInfo(user); // Отображение данных пользователя в интерфейсе

        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось загрузить данные профиля: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Отображение информации о пользователе в элементах интерфейса
    private void displayUserInfo(User user) {
        if (user != null) {
            userNameLabel.setText(user.getLogin() != null ? user.getLogin() : "");
            userFullNameLabel.setText(
                    user.getLastName() + " " + user.getFirstName() + " " +
                            (user.getMiddleName() != null ? user.getMiddleName() : "")
            );
            userPhoneLabel.setText(user.getPhone() != null ? user.getPhone() : "Не указан");
            editFirstNameField.setText(user.getFirstName());
            editLastNameField.setText(user.getLastName());
            editMiddleNameField.setText(user.getMiddleName() != null ? user.getMiddleName() : "");
            editPhoneField.setText(user.getPhone() != null ? user.getPhone() : "");
            userRoleLabel.setText(user.getRoleId() == 1 ? "Администратор" : "Клиент");
        }
    }

    // Настройка таблиц корзины и заказов
    private void setupTables() {
        if (cartTable != null) {
            cartProductColumn.setCellValueFactory(cellData ->
                    new javafx.beans.property.SimpleStringProperty(cellData.getValue().getProduct().getName()));
            cartPriceColumn.setCellValueFactory(cellData ->
                    new javafx.beans.property.SimpleDoubleProperty(cellData.getValue().getProduct().getPrice()).asObject());
            cartQuantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
            cartTotalColumn.setCellValueFactory(cellData ->
                    new javafx.beans.property.SimpleDoubleProperty(
                            cellData.getValue().getProduct().getPrice() * cellData.getValue().getQuantity()
                    ).asObject());

            // Настройка колонки с действиями для корзины
            cartActionsColumn.setCellFactory(col -> new TableCell<CartItem, Void>() {
                private final Button editButton = new Button("Изменить");
                private final Button removeButton = new Button("Удалить");
                private final HBox buttons = new HBox(5, editButton, removeButton);

                {
                    // Обработчик для кнопки удаления
                    removeButton.setOnAction(e -> {
                        CartItem item = getTableView().getItems().get(getIndex());
                        removeFromCart(item);
                    });

                    // Обработчик для кнопки изменения количества
                    editButton.setOnAction(e -> {
                        CartItem item = getTableView().getItems().get(getIndex());
                        editCartItemQuantity(item);
                    });
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    setGraphic(empty ? null : buttons); // Показываем кнопки только для заполненных строк
                }
            });
        }
        // Настройка таблицы заказов
        if (ordersTable != null) {
            orderIdColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
            orderAmountColumn.setCellValueFactory(new PropertyValueFactory<>("totalAmount"));
            orderStatusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
            orderDateColumn.setCellValueFactory(cellData ->
                    new javafx.beans.property.SimpleStringProperty(
                            cellData.getValue().getOrderDate().toString()
                    ));

            // Настройка колонки с кнопкой просмотра деталей заказа
            orderDetailsColumn.setCellFactory(col -> new TableCell<Order, Void>() {
                private final Button detailsButton = new Button("Детали");

                {
                    detailsButton.setOnAction(e -> {
                        Order order = getTableView().getItems().get(getIndex());
                        showOrderDetails(order);
                    });
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    setGraphic(empty ? null : detailsButton);
                }
            });
        }
    }

    // Настройка обработчиков событий для всех кнопок
    private void setupEventHandlers() {
        backButton.setOnAction(e -> goBack());
        logoutButton.setOnAction(e -> logout());
        myDataButton.setOnAction(e -> showMyData());

        // Обработчики для клиентских кнопок
        if (cartButtonProfile != null) {
            cartButtonProfile.setOnAction(e -> showCart());
        }

        if (ordersButtonProfile != null) {
            ordersButtonProfile.setOnAction(e -> showOrders());
        }

        if (goToCatalogButton != null) {
            goToCatalogButton.setOnAction(e -> goBackToCatalog());
        }

        savePersonalInfoButton.setOnAction(e -> savePersonalInfo());
        changePasswordButton.setOnAction(e -> changePassword());

        if (checkoutButton != null) {
            checkoutButton.setOnAction(e -> checkout());
        }
    }

    // Метод для показа раздела "Мои данные"
    public void showMyData() {
        myDataContent.setVisible(true);
        if (currentUserRole == 2) {
            cartContent.setVisible(false);
            ordersContent.setVisible(false);
        }
    }

    // Метод для показа раздела "Корзина"
    public void showCart() {
        if (currentUserRole != 2) return; // Проверка роли
        myDataContent.setVisible(false);
        cartContent.setVisible(true);
        ordersContent.setVisible(false);
        loadCartData();
    }
    // Метод для показа раздела "Заказы"
    public void showOrders() {
        if (currentUserRole != 2) return; // Проверка роли
        myDataContent.setVisible(false);
        cartContent.setVisible(false);
        ordersContent.setVisible(true);
        loadUserOrders();
    }

    // Метод для перехода в каталог
    private void goBackToCatalog() {
        goBack();
    }

    // Загрузка данных корзины пользователя
    private void loadCartData() {
        if (currentUserRole != 2) return;

        try {
            List<CartItem> cartItems = db.getCartItems(currentUserId);

            if (cartItems.isEmpty()) {
                // Если корзина пуста, показываем сообщение об этом
                emptyCartMessage.setVisible(true);
                cartItemsContent.setVisible(false);
            } else {
                // Если есть товары, показываем таблицу с товарами
                emptyCartMessage.setVisible(false);
                cartItemsContent.setVisible(true);

                cartTable.setItems(FXCollections.observableArrayList(cartItems));
                double total = db.calculateCartTotal(currentUserId);
                cartTotalLabel.setText(String.format("Итого: %.2f руб.", total));
            }

        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось загрузить корзину: " + e.getMessage());
        }
    }

    // Загрузка истории заказов пользователя
    private void loadUserOrders() {
        if (currentUserRole != 2) return; // Только для клиентов

        try {
            List<Order> orders = db.getUserOrders(currentUserId);

            if (orders.isEmpty()) {
                // Если заказов нет, показываем сообщение
                noOrdersMessage.setVisible(true);
                ordersListContent.setVisible(false);
            } else {
                // Если есть заказы, показываем таблицу
                noOrdersMessage.setVisible(false);
                ordersListContent.setVisible(true);
                ordersTable.setItems(FXCollections.observableArrayList(orders));
            }
        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось загрузить заказы: " + e.getMessage());
        }
    }

    // Сохранение измененной личной информации
    private void savePersonalInfo() {
        String firstName = editFirstNameField.getText().trim();
        String lastName = editLastNameField.getText().trim();
        String middleName = editMiddleNameField.getText().trim();
        String phone = editPhoneField.getText().trim();

        // Валидация обязательных полей
        if (firstName.isEmpty() || lastName.isEmpty()) {
            showAlert("Ошибка", "Имя и фамилия обязательны для заполнения!");
            return;
        }

        try {
            boolean success = db.updateUser(currentUserId, firstName, lastName, middleName, phone);
            if (success) {
                showAlert("Успех", "Данные профиля успешно обновлены!");
                loadUserData(); // Обновляем отображение данных
            } else {
                showAlert("Ошибка", "Не удалось обновить данные профиля");
            }
        } catch (Exception e) {
            showAlert("Ошибка", "Ошибка при обновлении данных: " + e.getMessage());
        }
    }

    // Смена пароля пользователя
    private void changePassword() {
        String currentPass = currentPasswordField.getText();
        String newPass = newPasswordField.getText();
        String confirmPass = confirmPasswordField.getText();

        // Валидация заполнения всех полей
        if (currentPass.isEmpty() || newPass.isEmpty() || confirmPass.isEmpty()) {
            showAlert("Ошибка", "Заполните все поля паролей!");
            return;
        }

        // Проверка совпадения нового пароля и его подтверждения
        if (!newPass.equals(confirmPass)) {
            showAlert("Ошибка", "Новые пароли не совпадают!");
            return;
        }

        // Проверка минимальной длины пароля
        if (newPass.length() < 4) {
            showAlert("Ошибка", "Новый пароль должен быть не менее 4 символов!");
            return;
        }

        try {
            // Проверка текущего пароля
            int authResult = db.authenticateUser(currentUsername, currentPass);
            if (authResult <= 0) {
                showAlert("Ошибка", "Текущий пароль неверен!");
                return;
            }

            // Временное сообщение
            showAlert("Информация", "Функция смены пароля находится в разработке");
            currentPasswordField.clear();
            newPasswordField.clear();
            confirmPasswordField.clear();

        } catch (Exception e) {
            showAlert("Ошибка", "Ошибка при смене пароля: " + e.getMessage());
        }
    }

    // Удаление товара из корзины
    private void removeFromCart(CartItem item) {
        if (currentUserRole != 2) return; // Только для клиентов

        try {
            boolean success = db.removeFromCart(item.getId());
            if (success) {
                showAlert("Успех", "Товар удален из корзины");
                loadCartData(); // Обновляем отображение корзины
            }
        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось удалить товар из корзины");
        }
    }

    // Изменение количества товара в корзине
    private void editCartItemQuantity(CartItem item) {
        if (currentUserRole != 2) return;

        // Диалог для ввода нового количества
        TextInputDialog dialog = new TextInputDialog(String.valueOf(item.getQuantity()));
        dialog.setTitle("Изменение количества");
        dialog.setHeaderText("Товар: " + item.getProduct().getName());
        dialog.setContentText("Введите новое количество:");

        Optional<String> result = dialog.showAndWait();
        if (result.isPresent()) {
            try {
                int newQuantity = Integer.parseInt(result.get());
                if (newQuantity <= 0) {
                    // Если количество 0 или меньше, удаляем товар из корзины
                    removeFromCart(item);
                    return;
                }

                boolean success = db.updateCartItemQuantity(item.getId(), newQuantity);
                if (success) {
                    showAlert("Успех", "Количество обновлено");
                    loadCartData();
                }
            } catch (NumberFormatException e) {
                showAlert("Ошибка", "Введите корректное число");
            } catch (Exception e) {
                showAlert("Ошибка", "Ошибка при обновлении количества");
            }
        }
    }

    // Оформление заказа из корзины
    private void checkout() {
        if (currentUserRole != 2) return;

        try {
            List<CartItem> cartItems = db.getCartItems(currentUserId);
            if (cartItems.isEmpty()) {
                showAlert("Ошибка", "Корзина пуста");
                return;
            }

            double total = db.calculateCartTotal(currentUserId);

            // Диалог подтверждения заказа
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Оформление заказа");
            confirm.setHeaderText("Подтверждение заказа");
            confirm.setContentText(String.format(
                    "Вы уверены, что хотите оформить заказ?\n\nКоличество товаров: %d\nОбщая сумма: %.2f руб.%s",
                    cartItems.stream().mapToInt(CartItem::getQuantity).sum(),
                    total,
                    total > 10000 ? "\n\nВключена скидка 10%!" : "" // Пример скидки
            ));

            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.OK) {
                boolean success = db.createOrder(currentUserId);
                if (success) {
                    showAlert("Успех", "Заказ успешно оформлен!");
                    loadCartData();    // Обновляем корзину
                    loadUserOrders();  // Обновляем список заказов
                } else {
                    showAlert("Ошибка", "Не удалось оформить заказ");
                }
            }

        } catch (Exception e) {
            showAlert("Ошибка", "Ошибка при оформлении заказа: " + e.getMessage());
        }
    }

    // Показ детальной информации о заказе
    private void showOrderDetails(Order order) {
        if (currentUserRole != 2) return;

        try {
            List<OrderItem> items = db.getOrderItems(order.getId());

            // Создаем диалоговое окно с деталями заказа
            Dialog<Void> dialog = new Dialog<>();
            dialog.setTitle("Детали заказа #" + order.getId());
            dialog.setHeaderText("Заказ от " + order.getOrderDate());

            TableView<OrderItem> detailsTable = new TableView<>();

            // Настраиваем колонки таблицы с товарами заказа
            TableColumn<OrderItem, String> productCol = new TableColumn<>("Товар");
            productCol.setCellValueFactory(new PropertyValueFactory<>("productName"));
            productCol.setPrefWidth(200);

            TableColumn<OrderItem, Integer> quantityCol = new TableColumn<>("Количество");
            quantityCol.setCellValueFactory(new PropertyValueFactory<>("quantity"));
            quantityCol.setPrefWidth(100);

            TableColumn<OrderItem, Double> priceCol = new TableColumn<>("Цена");
            priceCol.setCellValueFactory(new PropertyValueFactory<>("priceAtPurchase"));
            priceCol.setPrefWidth(100);

            TableColumn<OrderItem, Double> itemTotalCol = new TableColumn<>("Сумма");
            itemTotalCol.setCellValueFactory(cellData ->
                    new javafx.beans.property.SimpleDoubleProperty(
                            cellData.getValue().getItemTotal()
                    ).asObject());
            itemTotalCol.setPrefWidth(100);

            detailsTable.getColumns().addAll(productCol, quantityCol, priceCol, itemTotalCol);
            detailsTable.setItems(FXCollections.observableArrayList(items));

            // Добавляем информацию о сумме и статусе заказа
            Label totalLabel = new Label(String.format("Общая сумма заказа: %.2f руб.", order.getTotalAmount()));
            totalLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14;");

            Label statusLabel = new Label("Статус: " + order.getStatus());

            VBox content = new VBox(10, detailsTable, statusLabel, totalLabel);
            content.setPadding(new javafx.geometry.Insets(10));

            dialog.getDialogPane().setContent(content);
            dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            dialog.showAndWait();

        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось загрузить детали заказа");
        }
    }

    // Возврат на предыдущую страницу
    private void goBack() {
        try {
            if (currentUserRole == 1) {
                // Для администратора возвращаемся в панель администратора
                FXMLLoader loader = new FXMLLoader(getClass().getResource("admin-view.fxml"));
                Parent root = loader.load();

                AdminController controller = loader.getController();
                controller.setUsername(currentUsername);

                Stage stage = (Stage) backButton.getScene().getWindow();
                stage.setScene(new Scene(root, 1100, 800));
                stage.setTitle("Music Store - Панель администратора");

            } else {
                // Для клиента возвращаемся в каталог товаров
                FXMLLoader loader = new FXMLLoader(getClass().getResource("client-view.fxml"));
                Parent root = loader.load();

                ClientController controller = loader.getController();
                controller.setUserInfo(currentUsername, currentUserId);

                Stage stage = (Stage) backButton.getScene().getWindow();
                stage.setScene(new Scene(root, 1000, 700));
                stage.setTitle("Music Store - Каталог товаров");
            }

        } catch (IOException e) {
            showAlert("Ошибка", "Не удалось вернуться на предыдущую страницу");
            e.printStackTrace();
        }
    }

    // Выход из системы (возврат на страницу авторизации)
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
    // Вспомогательный метод для показа информационных сообщений
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}