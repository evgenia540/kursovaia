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
import java.io.IOException;
import java.util.List;

public class OrdersHistoryController {

    @FXML private Label userLabel;
    @FXML private VBox noOrdersMessage;
    @FXML private VBox ordersListContent;


    // Таблица для отображения списка заказов
    @FXML private TableView<Order> ordersTable;
    @FXML private TableColumn<Order, Integer> orderIdColumn;
    @FXML private TableColumn<Order, String> orderDateColumn;
    @FXML private TableColumn<Order, Double> orderAmountColumn;
    @FXML private TableColumn<Order, String> orderStatusColumn;
    @FXML private TableColumn<Order, Integer> orderItemsCountColumn;
    @FXML private TableColumn<Order, Void> orderDetailsColumn;

    @FXML private Button backButton;

    private DbConnection db = new DbConnection();
    private String currentUsername;
    private int currentUserId;


    @FXML
    private void initialize() {
        setupTable();
        setupEventHandlers();
    }

    // Метод для установки информации о пользователе и загрузки его заказов
    public void setUserInfo(String username, int userId) {
        this.currentUsername = username;
        this.currentUserId = userId;
        userLabel.setText(username);  // Отображаем имя пользователя
        loadOrders();  // Загружаем заказы пользователя
    }

    // Настройка колонок таблицы заказов
    private void setupTable() {
        // Связываем колонки с полями класса Order
        orderIdColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        orderDateColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().getOrderDate().toString()
                ));

        orderAmountColumn.setCellValueFactory(new PropertyValueFactory<>("totalAmount"));
        orderStatusColumn.setCellValueFactory(cellData -> {
            Order order = cellData.getValue();
            String russianStatus = translateOrderStatus(order.getStatus());
            return new javafx.beans.property.SimpleStringProperty(russianStatus);
        });

        // Для количества товаров считаем размер списка
        orderItemsCountColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleIntegerProperty(
                        cellData.getValue().getItems().size()
                ).asObject());

        // Создаем колонку с кнопкой "Детали" для каждого заказа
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

    private String translateOrderStatus(String status) {
        if (status == null) return "";

        switch (status.toUpperCase()) {
            case "PENDING": return "В ожидании";
            case "COMPLETED": return "Выполнен";
            default: return status;
        }
    }

    // Настройка обработчиков событий для кнопок
    private void setupEventHandlers() {
        backButton.setOnAction(e -> goBack());
    }

    // Метод для загрузки заказов пользователя из базы данных
    private void loadOrders() {
        try {
            List<Order> orders = db.getUserOrders(currentUserId);

            if (orders.isEmpty()) {
                // Если заказов нет, показываем сообщение об этом
                noOrdersMessage.setVisible(true);
                ordersListContent.setVisible(false);
            } else {
                // Если есть заказы, скрываем сообщение и показываем таблицу
                noOrdersMessage.setVisible(false);
                ordersListContent.setVisible(true);
                ordersTable.setItems(FXCollections.observableArrayList(orders));  // Заполняем таблицу
            }
        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось загрузить заказы: " + e.getMessage());
        }
    }

    // Метод для отображения детальной информации о конкретном заказе
    private void showOrderDetails(Order order) {
        try {
            // Получаем список товаров из заказа
            List<OrderItem> items = db.getOrderItems(order.getId());

            // Создаем диалоговое окно с деталями заказа
            Dialog<Void> dialog = new Dialog<>();
            dialog.setTitle("Детали заказа #" + order.getId());
            dialog.setHeaderText("Заказ от " + order.getOrderDate());

            // Создаем таблицу для отображения товаров заказа
            TableView<OrderItem> detailsTable = new TableView<>();

            // Настраиваем колонки для таблицы товаров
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
                            cellData.getValue().getItemTotal()  // Вызываем метод getItemTotal() для расчета суммы
                    ).asObject());
            itemTotalCol.setPrefWidth(100);

            // Добавляем колонки в таблицу
            detailsTable.getColumns().addAll(productCol, quantityCol, priceCol, itemTotalCol);
            detailsTable.setItems(FXCollections.observableArrayList(items));

            // Создаем метки с общей суммой и статусом заказа
            Label totalLabel = new Label(String.format("Общая сумма заказа: %.2f руб.", order.getTotalAmount()));
            totalLabel.setStyle("-fx-font-weight: bold; -fx-font-size: 14;");

            Label statusLabel = new Label("Статус: " + order.getStatus());
            VBox content = new VBox(10, detailsTable, statusLabel, totalLabel);
            content.setPadding(new javafx.geometry.Insets(10));
            dialog.getDialogPane().setContent(content);
            dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);  // Добавляем кнопку закрытия
            dialog.showAndWait();  // Показываем диалоговое окно

        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось загрузить детали заказа");
        }
    }

    // Метод для возврата в профиль пользователя
    private void goBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("customer-profile-view.fxml"));
            Parent root = loader.load();
            // Получаем контроллер профиля и передаем ему информацию о пользователе
            CustomerProfileController controller = loader.getController();
            controller.setUserInfo(currentUsername, currentUserId);
            // Получаем текущее окно и меняем его сцену
            Stage stage = (Stage) backButton.getScene().getWindow();
            stage.setScene(new Scene(root, 900, 700));
            stage.setTitle("Music Store - Мой профиль");

        } catch (IOException e) {
            showAlert("Ошибка", "Не удалось вернуться в профиль");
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