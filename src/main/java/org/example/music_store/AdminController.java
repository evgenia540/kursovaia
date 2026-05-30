package org.example.music_store;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.collections.FXCollections;
import javafx.stage.Stage;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.geometry.Insets;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

public class AdminController {

    @FXML private Label userLabel;
    @FXML private Label statsLabel;
    @FXML private Button logoutButton;
    @FXML private Button profileButton;

    @FXML private Button usersButton;
    @FXML private Button productsButton;
    @FXML private Button ordersButton;
    @FXML private Button historyButton;

    private DbConnection db = new DbConnection();
    private String currentUsername;
    private int currentUserId;

    @FXML
    private void initialize() {
        setupEventHandlers();
        loadStatistics();
    }

    //Устанавливает имя пользователя и обновляет интерфейс
    public void setUsername(String username) {
        this.currentUsername = username;
        userLabel.setText("Администратор: " + username);
        try {
            this.currentUserId = db.getUserIdByLogin(username);
        } catch (Exception e) {
            this.currentUserId = 1;
        }
    }

    //Настраивает обработчики событий для всех кнопок интерфейса
    private void setupEventHandlers() {
        logoutButton.setOnAction(e -> logout());
        profileButton.setOnAction(e -> showProfile());
        usersButton.setOnAction(e -> showUsersManagement());
        productsButton.setOnAction(e -> showProductsManagement());
        ordersButton.setOnAction(e -> showOrdersManagement());
        historyButton.setOnAction(e -> showLoginHistory());
    }

    //Открывает окно профиля пользователя
    private void showProfile() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("profile-view.fxml"));
            Parent root = loader.load();
            ProfileController controller = loader.getController();
            controller.setUserInfo(currentUsername, currentUserId, 1);
            Stage stage = (Stage) profileButton.getScene().getWindow();
            stage.setScene(new Scene(root, 1100, 800));
            stage.setTitle("Music Store - Мой профиль");

        } catch (IOException e) {
            showAlert("Ошибка", "Не удалось загрузить профиль");
            e.printStackTrace();
        }
    }

    //Отображает окно управления пользователями с возможностью блокировки/разблокировки
    private void showUsersManagement() {
        try {
            Stage usersStage = new Stage();
            usersStage.setTitle("Управление пользователями");

            VBox root = new VBox(10);
            root.setPadding(new Insets(10));

            Label title = new Label("👥 Управление пользователями");
            title.setStyle("-fx-font-size: 18; -fx-font-weight: bold;");

            // Кнопки управления
            Button refreshBtn = new Button("🔄 Обновить");
            Button blockBtn = new Button(" Заблокировать");
            blockBtn.setStyle("-fx-background-color: #EF4444; -fx-text-fill: white;");
            Button unblockBtn = new Button("✅ Разблокировать");
            unblockBtn.setStyle("-fx-background-color: #10B981; -fx-text-fill: white;");

            HBox buttonBox = new HBox(10, refreshBtn, blockBtn, unblockBtn);
            TableView<User> usersTable = new TableView<>();
            TableColumn<User, Integer> idCol = new TableColumn<>("ID");
            idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
            TableColumn<User, String> nameCol = new TableColumn<>("ФИО");
            nameCol.setCellValueFactory(cellData -> {
                User user = cellData.getValue();
                return new javafx.beans.property.SimpleStringProperty(
                        user.getLastName() + " " + user.getFirstName() +
                                (user.getMiddleName() != null ? " " + user.getMiddleName() : "")
                );
            });

            TableColumn<User, String> loginCol = new TableColumn<>("Логин");
            loginCol.setCellValueFactory(new PropertyValueFactory<>("login"));

            TableColumn<User, String> roleCol = new TableColumn<>("Роль");
            roleCol.setCellValueFactory(new PropertyValueFactory<>("roleName"));

            TableColumn<User, String> statusCol = new TableColumn<>("Статус");
            statusCol.setCellValueFactory(cellData -> {
                User user = cellData.getValue();
                return new javafx.beans.property.SimpleStringProperty(
                        user.isBlocked() ? "Заблокирован" : "Активен"
                );
            });

            // Столбец с действиями (просмотр деталей пользователя)
            TableColumn<User, Void> actionsCol = new TableColumn<>("Действия");
            actionsCol.setCellFactory(col -> new TableCell<User, Void>() {
                private final Button viewBtn = new Button("Просмотр");

                {
                    viewBtn.setOnAction(e -> {
                        User user = getTableView().getItems().get(getIndex());
                        viewUserDetails(user);
                    });
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty) {
                        setGraphic(null);
                    } else {
                        setGraphic(viewBtn);
                    }
                }
            });

            usersTable.getColumns().addAll(idCol, nameCol, loginCol, roleCol, statusCol, actionsCol);

            final Button finalRefreshBtn = refreshBtn;
            final TableView<User> finalUsersTable = usersTable;
            refreshBtn.setOnAction(e -> {
                try {
                    List<User> users = db.getAllUsers();
                    finalUsersTable.setItems(FXCollections.observableArrayList(users));
                } catch (Exception ex) {
                    showAlert("Ошибка", "Не удалось загрузить пользователей");
                }
            });

            blockBtn.setOnAction(e -> {
                User selected = finalUsersTable.getSelectionModel().getSelectedItem();
                if (selected != null && selected.getId() != currentUserId) {
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Подтверждение блокировки");
                    confirm.setHeaderText("Блокировка пользователя");
                    confirm.setContentText("Заблокировать пользователя: " + selected.getLogin() + "?");

                    confirm.showAndWait().ifPresent(response -> {
                        if (response == ButtonType.OK) {
                            try {
                                db.blockUser(selected.getId());
                                finalRefreshBtn.fire();
                                showAlert("Успех", "Пользователь заблокирован");
                            } catch (Exception exception) {
                                showAlert("Ошибка", "Не удалось заблокировать пользователя");
                            }
                        }
                    });
                } else if (selected != null && selected.getId() == currentUserId) {
                    showAlert("Ошибка", "Нельзя заблокировать самого себя"); // Защита от блокировки себя
                }
            });

            // Обработчик разблокировки пользователя
            unblockBtn.setOnAction(e -> {
                User selected = finalUsersTable.getSelectionModel().getSelectedItem();
                if (selected != null) {
                    Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
                    confirm.setTitle("Подтверждение разблокировки");
                    confirm.setHeaderText("Разблокировка пользователя");
                    confirm.setContentText("Разблокировать пользователя: " + selected.getLogin() + "?");

                    confirm.showAndWait().ifPresent(response -> {
                        if (response == ButtonType.OK) {
                            try {
                                db.unblockUser(selected.getId());
                                finalRefreshBtn.fire();
                                showAlert("Успех", "Пользователь разблокирован");
                            } catch (Exception exception) {
                                showAlert("Ошибка", "Не удалось разблокировать пользователя");
                            }
                        }
                    });
                }
            });

            root.getChildren().addAll(title, buttonBox, usersTable);
            refreshBtn.fire();

            Scene scene = new Scene(root, 900, 600);
            usersStage.setScene(scene);
            usersStage.initOwner(profileButton.getScene().getWindow());
            usersStage.show();

        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось открыть управление пользователями");
        }
    }

    //Отображает детальную информацию о пользователе, включая историю заказов
    private void viewUserDetails(User user) {
        try {
            List<Order> userOrders = db.getUserOrders(user.getId());
            Dialog<Void> dialog = new Dialog<>();
            dialog.setTitle("Детальная информация о пользователе");
            dialog.setHeaderText("Пользователь: " + user.getLogin());
            VBox content = new VBox(10);
            content.setPadding(new Insets(10));

            Label infoLabel = new Label(
                    "ФИО: " + user.getLastName() + " " + user.getFirstName() +
                            (user.getMiddleName() != null ? " " + user.getMiddleName() : "") + "\n" +
                            "Логин: " + user.getLogin() + "\n" +
                            "Телефон: " + (user.getPhone() != null ? user.getPhone() : "Не указан") + "\n" +
                            "Роль: " + user.getRoleName() + "\n" +
                            "Статус: " + (user.isBlocked() ? "Заблокирован" : "Активен") + "\n" +
                            "Заказов: " + userOrders.size()
            );
            infoLabel.setStyle("-fx-font-size: 14;");

            content.getChildren().add(infoLabel);

            // Отображение истории заказов
            if (!userOrders.isEmpty()) {
                Label ordersLabel = new Label("Последние заказы:");
                ordersLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14;");

                TableView<Order> ordersTable = new TableView<>();
                ordersTable.setPrefHeight(200);

                TableColumn<Order, Integer> idCol = new TableColumn<>("ID");
                idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
                idCol.setPrefWidth(50);

                TableColumn<Order, Double> amountCol = new TableColumn<>("Сумма");
                amountCol.setCellValueFactory(new PropertyValueFactory<>("totalAmount"));
                amountCol.setPrefWidth(100);

                TableColumn<Order, String> statusCol = new TableColumn<>("Статус");
                statusCol.setCellValueFactory(cellData -> {
                    Order order = cellData.getValue();
                    String russianStatus = translateOrderStatus(order.getStatus());
                    return new javafx.beans.property.SimpleStringProperty(russianStatus);
                });
                statusCol.setPrefWidth(120);

                TableColumn<Order, String> dateCol = new TableColumn<>("Дата");
                dateCol.setCellValueFactory(cellData -> {
                    Order order = cellData.getValue();
                    return new javafx.beans.property.SimpleStringProperty(
                            order.getOrderDate().toLocalDate().toString()
                    );
                });
                dateCol.setPrefWidth(100);

                ordersTable.getColumns().addAll(idCol, amountCol, statusCol, dateCol);
                ordersTable.setItems(FXCollections.observableArrayList(userOrders));

                content.getChildren().addAll(ordersLabel, ordersTable);
            }

            dialog.getDialogPane().setContent(content);
            dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
            dialog.showAndWait();

        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось загрузить детали пользователя");
        }
    }

    //Переводит статус заказа с английского на русский язык
    private String translateOrderStatus(String status) {
        if (status == null) return "";

        switch (status.toUpperCase()) {
            case "PENDING": return "В ожидании";
            case "PROCESSING": return "В обработке";
            case "COMPLETED": return "Выполнен";
            case "CANCELLED": return "Отменен";
            case "SHIPPED": return "Отправлен";
            case "DELIVERED": return "Доставлен";
            default: return status;
        }
    }

    //Открывает окно управления товарами
    private void showProductsManagement() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("products-management-view.fxml"));
            Parent root = loader.load();

            ProductsManagementController controller = loader.getController();
            controller.setUsername(currentUsername);

            Stage stage = new Stage();
            stage.setTitle("Управление товарами");
            stage.setScene(new Scene(root, 1000, 700));
            stage.initOwner(profileButton.getScene().getWindow());
            stage.show();

        } catch (IOException e) {
            showAlert("Ошибка", "Не удалось открыть управление товарами");
            e.printStackTrace();
        }
    }

    // Отображает окно управления заказами с возможностью изменения статусов
    private void showOrdersManagement() {
        try {
            Stage ordersStage = new Stage();
            ordersStage.setTitle("Управление заказами");

            VBox root = new VBox(10);
            root.setPadding(new Insets(10));

            Label title = new Label("📦 Управление заказами");
            title.setStyle("-fx-font-size: 18; -fx-font-weight: bold;");

            Button refreshBtn = new Button("🔄 Обновить");

            HBox buttonBox = new HBox(10, refreshBtn);
            TableView<Order> ordersTable = new TableView<>();
            TableColumn<Order, Integer> idCol = new TableColumn<>("ID");
            idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
            idCol.setPrefWidth(50);

            TableColumn<Order, String> customerCol = new TableColumn<>("Клиент");
            customerCol.setCellValueFactory(new PropertyValueFactory<>("customerName"));
            customerCol.setPrefWidth(150);

            // Столбец товаров в заказе
            TableColumn<Order, String> productsCol = new TableColumn<>("Товары");
            productsCol.setCellValueFactory(cellData -> {
                Order order = cellData.getValue();
                try {
                    List<OrderItem> items = db.getOrderItems(order.getId());
                    if (items.isEmpty()) {
                        return new javafx.beans.property.SimpleStringProperty("Нет товаров");
                    }

                    // Формирование строки со всеми товарами
                    StringBuilder productsText = new StringBuilder();
                    for (OrderItem item : items) {
                        productsText.append("• ")
                                .append(item.getProductName())
                                .append(" - ")
                                .append(item.getQuantity())
                                .append(" шт.\n");
                    }

                    return new javafx.beans.property.SimpleStringProperty(productsText.toString());
                } catch (Exception exception) {
                    return new javafx.beans.property.SimpleStringProperty("Ошибка загрузки");
                }
            });
            productsCol.setPrefWidth(250);

            // Столбец цены товара
            TableColumn<Order, Double> itemPriceCol = new TableColumn<>("Цена товара");
            itemPriceCol.setCellValueFactory(cellData -> {
                Order order = cellData.getValue();
                try {
                    List<OrderItem> items = db.getOrderItems(order.getId());
                    if (items.isEmpty()) {
                        return new javafx.beans.property.SimpleDoubleProperty(0.0).asObject();
                    }

                    // Берем цену первого товара в заказе
                    double price = items.get(0).getPriceAtPurchase();
                    return new javafx.beans.property.SimpleDoubleProperty(price).asObject();
                } catch (Exception exception) {
                    return new javafx.beans.property.SimpleDoubleProperty(0.0).asObject();
                }
            });
            itemPriceCol.setPrefWidth(100);
            itemPriceCol.setCellFactory(col -> new TableCell<Order, Double>() {
                @Override
                protected void updateItem(Double price, boolean empty) {
                    super.updateItem(price, empty);
                    if (empty || price == null) {
                        setText("");
                    } else {
                        setText(String.format("%.2f руб.", price));
                    }
                }
            });

            // Столбец общей суммы заказа
            TableColumn<Order, Double> totalCol = new TableColumn<>("Общая сумма");
            totalCol.setCellValueFactory(new PropertyValueFactory<>("totalAmount"));
            totalCol.setPrefWidth(120);
            totalCol.setCellFactory(col -> new TableCell<Order, Double>() {
                @Override
                protected void updateItem(Double amount, boolean empty) {
                    super.updateItem(amount, empty);
                    if (empty || amount == null) {
                        setText("");
                    } else {
                        setText(String.format("%.2f руб.", amount));
                        setStyle("-fx-font-weight: bold; -fx-text-fill: #2c3e50;");
                    }
                }
            });

            // Столбец статуса заказа
            TableColumn<Order, String> statusCol = new TableColumn<>("Статус");
            statusCol.setCellValueFactory(cellData -> {
                Order order = cellData.getValue();
                return new javafx.beans.property.SimpleStringProperty(translateOrderStatus(order.getStatus()));
            });
            statusCol.setPrefWidth(100);

            // Столбец даты заказа
            TableColumn<Order, String> dateCol = new TableColumn<>("Дата");
            dateCol.setCellValueFactory(cellData -> {
                Order order = cellData.getValue();
                return new javafx.beans.property.SimpleStringProperty(
                        order.getOrderDate().toLocalDate().toString() // Только дата
                );
            });
            dateCol.setPrefWidth(100);

            // Контекстное меню для изменения статуса заказа
            ContextMenu contextMenu = new ContextMenu();
            MenuItem pendingItem = new MenuItem("В ожидании");
            MenuItem completedItem = new MenuItem("✅ Выполнен");
            MenuItem cancelledItem = new MenuItem("❌ Отменен");

            contextMenu.getItems().addAll(pendingItem, completedItem, cancelledItem);
            final TableView<Order> finalOrdersTable = ordersTable;

            // Обработчики для пунктов меню изменения статуса
            pendingItem.setOnAction(e -> changeOrderStatus(finalOrdersTable, "PENDING"));
            completedItem.setOnAction(e -> changeOrderStatus(finalOrdersTable, "COMPLETED"));
            cancelledItem.setOnAction(e -> changeOrderStatus(finalOrdersTable, "CANCELLED"));
            ordersTable.setContextMenu(contextMenu);
            ordersTable.getColumns().addAll(idCol, customerCol, productsCol, itemPriceCol, totalCol, statusCol, dateCol);

            // Обработчик обновления списка заказов
            refreshBtn.setOnAction(e -> {
                try {
                    List<Order> orders = db.getOrders();
                    finalOrdersTable.setItems(FXCollections.observableArrayList(orders));

                } catch (Exception exception) {
                    showAlert("Ошибка", "Не удалось загрузить заказы");
                }
            });

            root.getChildren().addAll(title, buttonBox, ordersTable);
            refreshBtn.fire(); // Автоматическая загрузка данных

            Scene scene = new Scene(root, 1200, 600);
            ordersStage.setScene(scene);
            ordersStage.initOwner(profileButton.getScene().getWindow());
            ordersStage.show();

        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось открыть управление заказами");
        }
    }

    //Изменяет статус выбранного заказа
    private void changeOrderStatus(TableView<Order> ordersTable, String newStatus) {
        Order selected = ordersTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Изменение статуса заказа");
            confirm.setHeaderText("Заказ #" + selected.getId());
            confirm.setContentText("Изменить статус на \"" + translateOrderStatus(newStatus) + "\"?");

            confirm.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    try {
                        boolean success = db.updateOrderStatus(selected.getId(), newStatus);
                        if (success) {
                            // Обновляем статус в таблице
                            selected.setStatus(newStatus);
                            ordersTable.refresh(); // Обновляем отображение таблицы

                            // Показываем уведомление
                            showAlert("Успех", "Статус заказа #" + selected.getId() +
                                    " изменен на: " + translateOrderStatus(newStatus));
                        } else {
                            showAlert("Ошибка", "Не удалось изменить статус заказа");
                        }
                    } catch (Exception exception) {
                        showAlert("Ошибка", "Ошибка при изменении статуса: " + exception.getMessage());
                    }
                }
            });
        } else {
            showAlert("Ошибка", "Выберите заказ для изменения статуса");
        }
    }

    //Отображает окно истории входов пользователей с возможностью фильтрации
    private void showLoginHistory() {
        try {
            Stage historyStage = new Stage();
            historyStage.setTitle("История входов");

            VBox root = new VBox(10);
            root.setPadding(new Insets(10));

            Label title = new Label("📊 История входов пользователей");
            title.setStyle("-fx-font-size: 18; -fx-font-weight: bold;");

            Button refreshBtn = new Button("🔄 Обновить");
            Button filterBtn = new Button("🔍 Фильтровать по пользователю");
            Button clearFilterBtn = new Button("Сбросить фильтр");

            HBox buttonBox = new HBox(10, refreshBtn, filterBtn, clearFilterBtn);
            TableView<LoginHistory> historyTable = new TableView<>();
            TableColumn<LoginHistory, String> userCol = new TableColumn<>("Пользователь");
            userCol.setCellValueFactory(new PropertyValueFactory<>("userName"));
            userCol.setPrefWidth(200);

            TableColumn<LoginHistory, String> timeCol = new TableColumn<>("Время");
            timeCol.setCellValueFactory(cellData -> {
                LoginHistory history = cellData.getValue();
                return new javafx.beans.property.SimpleStringProperty(
                        history.getLoginTime().toString()
                );
            });
            timeCol.setPrefWidth(180);

            TableColumn<LoginHistory, String> statusCol = new TableColumn<>("Статус");
            statusCol.setCellValueFactory(new PropertyValueFactory<>("status"));
            statusCol.setPrefWidth(120);

            TableColumn<LoginHistory, String> ipCol = new TableColumn<>("IP адрес");
            ipCol.setCellValueFactory(new PropertyValueFactory<>("ipAddress"));
            ipCol.setPrefWidth(120);

            historyTable.getColumns().addAll(userCol, timeCol, statusCol, ipCol);

            final TableView<LoginHistory> finalHistoryTable = historyTable;
            refreshBtn.setOnAction(e -> {
                try {
                    List<LoginHistory> history = db.getLoginHistory();
                    finalHistoryTable.setItems(FXCollections.observableArrayList(history));
                } catch (Exception exception) {
                    showAlert("Ошибка", "Не удалось загрузить историю входов");
                }
            });

            // Обработчик фильтрации по пользователю
            filterBtn.setOnAction(e -> {
                try {
                    List<User> users = db.getAllUsers();
                    List<String> logins = users.stream()
                            .map(User::getLogin)
                            .sorted()
                            .collect(Collectors.toList());

                    logins.add(0, "Все пользователи");
                    ChoiceDialog<String> dialog = new ChoiceDialog<>("Все пользователи", logins);
                    dialog.setTitle("Фильтр по пользователю");
                    dialog.setHeaderText("Выберите пользователя для фильтрации:");
                    dialog.setContentText("Логин пользователя:");

                    dialog.showAndWait().ifPresent(selectedLogin -> {
                        try {
                            List<LoginHistory> allHistory = db.getLoginHistory();

                            if ("Все пользователи".equals(selectedLogin)) {
                                // Показать всю историю
                                finalHistoryTable.setItems(FXCollections.observableArrayList(allHistory));
                            } else {
                                int selectedUserId = -1;
                                // Поиск ID пользователя по логину
                                for (User user : users) {
                                    if (selectedLogin.equals(user.getLogin())) {
                                        selectedUserId = user.getId();
                                        break;
                                    }
                                }

                                if (selectedUserId != -1) {
                                    final int filterUserId = selectedUserId;
                                    // Фильтрация истории по ID пользователя
                                    List<LoginHistory> filtered = allHistory.stream()
                                            .filter(h -> h.getUserId() == filterUserId)
                                            .collect(Collectors.toList());
                                    finalHistoryTable.setItems(FXCollections.observableArrayList(filtered));
                                }
                            }
                        } catch (Exception exception) {
                            showAlert("Ошибка", "Не удалось применить фильтр");
                        }
                    });
                } catch (Exception exception) {
                    showAlert("Ошибка", "Не удалось загрузить пользователей для фильтра");
                }
            });

            // Обработчик сброса фильтра
            clearFilterBtn.setOnAction(e -> {
                try {
                    List<LoginHistory> history = db.getLoginHistory();
                    finalHistoryTable.setItems(FXCollections.observableArrayList(history));
                } catch (Exception exception) {
                    showAlert("Ошибка", "Не удалось сбросить фильтр");
                }
            });

            root.getChildren().addAll(title, buttonBox, historyTable);
            refreshBtn.fire();

            Scene scene = new Scene(root, 800, 600);
            historyStage.setScene(scene);
            historyStage.initOwner(profileButton.getScene().getWindow());
            historyStage.show();

        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось открыть историю входов");
        }
    }

    //Загружает и отображает статистику магазина
      //Считает пользователей, товары, заказы и выручку
    private void loadStatistics() {
        try {
            List<User> users = db.getAllUsers();
            List<Order> orders = db.getOrders();
            List<Product> products = db.getAllProducts();

            // Подсчет статистики
            int activeUsers = (int) users.stream().filter(u -> !u.isBlocked()).count();
            int blockedUsers = (int) users.stream().filter(User::isBlocked).count();
            double totalRevenue = orders.stream().mapToDouble(Order::getTotalAmount).sum();
            int lowStockProducts = (int) products.stream().filter(p -> p.getQuantity() < 5).count();
            long pendingOrders = orders.stream().filter(o -> "PENDING".equals(o.getStatus())).count();

            if (statsLabel != null) {
                // Форматирование и вывод статистики
                statsLabel.setText(String.format(
                        "📊 Статистика магазина:\n" +
                                "• Пользователей: %d (активных: %d, заблокированных: %d)\n" +
                                "• Товаров в каталоге: %d (мало на складе: %d)\n" +
                                "• Заказов: %d (в ожидании: %d)\n" +
                                "• Общая выручка: %.2f руб.",
                        users.size(), activeUsers, blockedUsers,
                        products.size(), lowStockProducts,
                        orders.size(), pendingOrders, totalRevenue
                ));
            }
        } catch (Exception e) {
            if (statsLabel != null) {
                statsLabel.setText("Не удалось загрузить статистику");
            }
        }
    }

    //Метод для обновления статистики после изменений в товарах
    public void loadProducts() {
        loadStatistics(); // Просто вызывает обновление статистики
    }

    //Выполняет выход из системы и возвращает на экран авторизации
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

    //Показывает информационное диалоговое окно
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}