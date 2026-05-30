package org.example.music_store;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.collections.FXCollections;
import javafx.stage.Stage;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import java.io.IOException;
import java.util.List;
import java.util.Optional;

public class CartController {

    @FXML private Label userLabel;
    @FXML private VBox emptyCartMessage;
    @FXML private VBox cartItemsContent;
    @FXML private Button goToCatalogButton;

    // Элементы таблицы товаров в корзине
    @FXML private TableView<CartItem> cartTable;
    @FXML private TableColumn<CartItem, String> cartProductColumn;
    @FXML private TableColumn<CartItem, Double> cartPriceColumn;
    @FXML private TableColumn<CartItem, Integer> cartQuantityColumn;
    @FXML private TableColumn<CartItem, Double> cartTotalColumn;
    @FXML private TableColumn<CartItem, Void> cartActionsColumn;
    @FXML private Label cartTotalLabel;

    // Кнопки управления корзиной
    @FXML private Button continueShoppingButton;
    @FXML private Button checkoutButton;
    @FXML private Button backButton;
    @FXML private Button confirmCheckoutButton;

    private DbConnection db = new DbConnection();
    private String currentUsername;
    private int currentUserId;

    @FXML
    private void initialize() {
        setupTable(); // Настройка столбцов таблицы корзины
        setupEventHandlers(); // Настройка обработчиков событий для кнопок
    }

    public void setUserInfo(String username, int userId) {
        this.currentUsername = username;
        this.currentUserId = userId;
        userLabel.setText(username);
        loadCartData();
    }

    //Настраивает столбцы таблицы корзины покупок
     // Определяет, какие данные из объекта CartItem отображать в каждом столбце
    private void setupTable() {
        cartProductColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(cellData.getValue().getProduct().getName()));

        cartPriceColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleDoubleProperty(cellData.getValue().getProduct().getPrice()).asObject());

        cartQuantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        cartTotalColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleDoubleProperty(
                        cellData.getValue().getProduct().getPrice() * cellData.getValue().getQuantity()
                ).asObject());

        //Столбец действий: добавляет кнопки "Изменить" и "Удалить" для каждого товара
         //Позволяет пользователю изменять количество или удалять товары из корзины

        cartActionsColumn.setCellFactory(col -> new TableCell<CartItem, Void>() {
            private final Button editButton = new Button("Изменить");
            private final Button removeButton = new Button("Удалить");
            private final HBox buttons = new HBox(5, editButton, removeButton);

            {
                // Обработчик кнопки "Удалить"
                removeButton.setOnAction(e -> {
                    CartItem item = getTableView().getItems().get(getIndex());
                    removeFromCart(item);
                });

                // Обработчик кнопки "Изменить"
                editButton.setOnAction(e -> {
                    CartItem item = getTableView().getItems().get(getIndex());
                    editCartItemQuantity(item);
                });
            }

            //Метод обновления ячейки таблицы
             // Определяет, отображать ли кнопки действий в текущей строке
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : buttons);
            }
        });
    }

    //Настраивает обработчики событий для всех кнопок интерфейса корзины
     //Каждой кнопке назначается соответствующий метод-обработчик
    private void setupEventHandlers() {
        continueShoppingButton.setOnAction(e -> goBackToCatalog());
        checkoutButton.setOnAction(e -> goBackToCatalog());
        backButton.setOnAction(e -> goBack());
        goToCatalogButton.setOnAction(e -> goBackToCatalog());
        confirmCheckoutButton.setOnAction(e -> checkout());
    }

    //Загружает данные корзины пользователя из базы данных
    //  Отображает либо содержимое корзины, либо сообщение о пустой корзине

    private void loadCartData() {
        try {
            // Получение списка товаров в корзине пользователя
            List<CartItem> cartItems = db.getCartItems(currentUserId);

            if (cartItems.isEmpty()) {
                // Если корзина пуста, показываем сообщение и скрываем таблицу
                emptyCartMessage.setVisible(true);
                cartItemsContent.setVisible(false);
            } else {
                // Если в корзине есть товары, показываем таблицу и скрываем сообщение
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

    //Удаляет выбранный товар из корзины пользователя
    private void removeFromCart(CartItem item) {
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

    //Изменяет количество выбранного товара в корзине
     //Открывает диалоговое окно для ввода нового количества
    private void editCartItemQuantity(CartItem item) {
        // Создание диалогового окна для ввода количества
        TextInputDialog dialog = new TextInputDialog(String.valueOf(item.getQuantity()));
        dialog.setTitle("Изменение количества");
        dialog.setHeaderText("Товар: " + item.getProduct().getName());
        dialog.setContentText("Введите новое количество:");
        Optional<String> result = dialog.showAndWait();
        if (result.isPresent()) {
            try {
                int newQuantity = Integer.parseInt(result.get());
                // Если количество меньше или равно 0, удаляем товар
                if (newQuantity <= 0) {
                    removeFromCart(item);
                    return;
                }

                // Обновление количества товара в базе данных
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

    //Оформляет заказ на основе товаров в корзине
      //Запрашивает подтверждение, создает заказ и очищает корзину
    private void checkout() {
        try {
            // Проверка, что корзина не пуста
            List<CartItem> cartItems = db.getCartItems(currentUserId);
            if (cartItems.isEmpty()) {
                showAlert("Ошибка", "Корзина пуста");
                return;
            }

            // Расчет общей суммы заказа
            double total = db.calculateCartTotal(currentUserId);
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Оформление заказа");
            confirm.setHeaderText("Подтверждение заказа");
            confirm.setContentText(String.format(
                    "Вы уверены, что хотите оформить заказ?\n\nКоличество товаров: %d\nОбщая сумма: %.2f руб.%s",
                    cartItems.stream().mapToInt(CartItem::getQuantity).sum(), // Суммарное количество товаров
                    total,
                    total > 10000 ? "\n\nВключена скидка 10%!" : "" // Информация о скидке при большой сумме
            ));

            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.OK) {
                boolean success = db.createOrder(currentUserId);
                if (success) {
                    showAlert("Успех", "Заказ успешно оформлен!");
                    loadCartData(); // Обновляем корзину (она должна стать пустой)
                } else {
                    showAlert("Ошибка", "Не удалось оформить заказ");
                }
            }

        } catch (Exception e) {
            showAlert("Ошибка", "Ошибка при оформлении заказа: " + e.getMessage());
        }
    }

    //Возвращает пользователя в каталог товаров
    //Вызывает метод goBack() для навигации
    private void goBackToCatalog() {
        goBack();
    }

    //Возвращает пользователя в главное меню клиента
    //  Загружает и отображает client-view.fxml
    private void goBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("client-view.fxml"));
            Parent root = loader.load();
            ClientController controller = loader.getController();
            controller.setUsername(currentUsername);
            Stage stage = (Stage) backButton.getScene().getWindow();
            stage.setScene(new Scene(root, 1000, 700));
            stage.setTitle("Music Store - Каталог товаров");

        } catch (IOException e) {
            showAlert("Ошибка", "Не удалось вернуться в каталог");
            e.printStackTrace();
        }
    }

    //Показывает информационное диалоговое окно с заданным заголовком и сообщением
    //Используется для уведомлений пользователя об успешных операциях или ошибках
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}