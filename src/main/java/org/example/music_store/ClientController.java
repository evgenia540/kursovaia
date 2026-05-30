package org.example.music_store;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.collections.ObservableList;
import javafx.stage.Stage;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

public class ClientController {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> categoryFilter;
    @FXML private ComboBox<String> priceFilter;
    @FXML private Label userLabel;
    @FXML private Label totalLabel;
    @FXML private Button profileButton;
    @FXML private Button cartButton;
    @FXML private Button logoutButton;

    @FXML private ScrollPane productsScrollPane;
    @FXML private TilePane productsTilePane;

    private DbConnection db = new DbConnection();
    private String currentUsername; // Текущее имя пользователя
    private int currentUserId;

     // Настраивает интерфейс, фильтры и загружает товары
    @FXML
    private void initialize() {
        setupTilePane();
        setupFilters();
        setupEventHandlers();
        loadProducts();
    }

    //Устанавливает имя пользователя и обновляет интерфейс
    public void setUsername(String username) {
        this.currentUsername = username;
        userLabel.setText("Добро пожаловать, " + username + "!");
        try {
            this.currentUserId = db.getUserIdByLogin(username);
            updateCartCount();
        } catch (Exception e) {
            this.currentUserId = 0;
            System.err.println("Ошибка получения ID пользователя: " + e.getMessage());
        }
    }

    //Устанавливает и имя пользователя и его ID
   //  Используется, когда ID уже известен из другого окна
    public void setUserInfo(String username, int userId) {
        this.currentUsername = username;
        this.currentUserId = userId;
        userLabel.setText("Добро пожаловать, " + username + "!");
        updateCartCount();
    }

    //Настраивает параметры контейнера TilePane для отображения товаров плиткой
    private void setupTilePane() {
        if (productsTilePane != null) {
            productsTilePane.setPadding(new javafx.geometry.Insets(10)); // Отступы
            productsTilePane.setHgap(15);
            productsTilePane.setVgap(15);
            productsTilePane.setPrefTileWidth(280);
            productsTilePane.setPrefTileHeight(380);
        }
    }

    //Создает визуальную карточку товара для отображения в интерфейсе
    private VBox createProductCard(Product product) {
        VBox card = new VBox();
        card.setSpacing(10);
        card.setPadding(new javafx.geometry.Insets(15));
        card.setStyle("-fx-background-color: white; -fx-border-color: #e0e0e0; -fx-border-radius: 8; -fx-background-radius: 8; -fx-effect: dropshadow(gaussian, rgba(0,0,0,0.1), 5, 0, 0, 2);");
        card.setPrefWidth(250);
        card.setPrefHeight(360);

        // Изображение товара
        ImageView imageView = new ImageView();
        imageView.setFitWidth(220);
        imageView.setFitHeight(160);
        imageView.setPreserveRatio(true);
        Image image = product.getImage();
        if (image != null && !image.isError()) {
            imageView.setImage(image);
        } else {
            try {
                Image defaultImage = new Image(getClass().getResourceAsStream("/images/default-product.png"));
                imageView.setImage(defaultImage);
            } catch (Exception e) {

            }
        }

        // Название товара
        Label nameLabel = new Label(product.getName());
        nameLabel.setStyle("-fx-font-size: 16; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");
        nameLabel.setWrapText(true);
        nameLabel.setMaxWidth(220);

        // Описание товара
        String description = product.getDescription();
        if (description != null && description.length() > 60) {
            description = description.substring(0, 60) + "...";
        }
        Label descLabel = new Label(description != null ? description : "Описание отсутствует");
        descLabel.setStyle("-fx-font-size: 12; -fx-text-fill: #666;");
        descLabel.setWrapText(true);
        descLabel.setMaxWidth(220);

        // Категория товара
        Label categoryLabel = new Label(product.getCategoryName());
        categoryLabel.setStyle("-fx-font-size: 12; -fx-text-fill: #3498db; -fx-font-weight: bold;");
        // Цена товара
        Label priceLabel = new Label(String.format("%.2f руб.", product.getPrice()));
        priceLabel.setStyle("-fx-font-size: 18; -fx-font-weight: bold; -fx-text-fill: #27ae60;");

        // Кнопка добавления в корзину
        HBox actionBox = new HBox();
        actionBox.setSpacing(10);
        actionBox.setAlignment(Pos.CENTER_LEFT);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button addButton = new Button("В корзину");
        addButton.setStyle("-fx-background-color: #3498db; -fx-text-fill: white; -fx-font-weight: bold;");
        addButton.setOnAction(e -> addToCart(product));

        // Проверка наличия товара на складе
        int quantity = product.getQuantity();
        if (quantity <= 0) {
            addButton.setDisable(true); // Отключаем кнопку если товара нет
            addButton.setText("Нет в наличии");
            addButton.setStyle("-fx-background-color: #cccccc; -fx-text-fill: #666;");
        }

        card.getChildren().addAll(imageView, nameLabel, descLabel, categoryLabel, priceLabel, addButton);

        return card;
    }

    //Настраивает фильтры для поиска и сортировки товаров
    private void setupFilters() {
        // Наполнение фильтра категорий
        categoryFilter.getItems().addAll("Все категории", "Гитары", "Клавишные", "Ударные",
                "Струнные", "Духовые", "Аксессуары");
        categoryFilter.setValue("Все категории");

        // Наполнение фильтра цен
        priceFilter.getItems().addAll("Любая цена", "До 5000 руб.", "5000-10000 руб.",
                "10000-20000 руб.", "Свыше 20000 руб.");
        priceFilter.setValue("Любая цена");

        // Назначение обработчиков фильтров
        categoryFilter.setOnAction(e -> applyFilters());
        priceFilter.setOnAction(e -> applyFilters());
        searchField.textProperty().addListener((observable, oldValue, newValue) -> applyFilters()); // При вводе текста
    }

    //Настраивает обработчики событий для кнопок интерфейса
    private void setupEventHandlers() {
        profileButton.setOnAction(e -> openProfile());
        cartButton.setOnAction(e -> openCart());
        logoutButton.setOnAction(e -> logout());
    }

    //Загружает товары из базы данных и отображает их
    private void loadProducts() {
        try {
            ObservableList<Product> products = db.getProducts();
            displayProducts(products);
            updateCartCount();
        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось загрузить товары: " + e.getMessage());
            e.printStackTrace();
        }
    }

    //Отображает список товаров в интерфейсе
    private void displayProducts(List<Product> products) {
        if (productsTilePane != null) {
            productsTilePane.getChildren().clear(); // Очистка предыдущих товаров

            // Создание карточек для каждого товара
            for (Product product : products) {
                product.loadImage();
                VBox card = createProductCard(product);
                productsTilePane.getChildren().add(card);
            }

            // Если товаров нет, показываем сообщение
            if (products.isEmpty()) {
                Label emptyLabel = new Label("🎵 Товары не найдены\nПопробуйте изменить параметры поиска");
                emptyLabel.setStyle("-fx-font-size: 16; -fx-text-fill: #7f8c8d; -fx-text-alignment: center;");
                productsTilePane.getChildren().add(emptyLabel);
            }
        }
    }

    // Применяет фильтры поиска к списку товаров
   //  Фильтрует по тексту поиска, категории и цене
    private void applyFilters() {
        String searchTerm = searchField.getText().trim().toLowerCase(); // Текст поиска
        String selectedCategory = categoryFilter.getValue(); // Выбранная категория
        String selectedPrice = priceFilter.getValue(); // Выбранный диапазон цен

        try {
            ObservableList<Product> allProducts = db.getProducts();
            List<Product> filteredProducts = allProducts.stream()
                    .filter(product -> {
                        // Фильтр по тексту поиска
                        if (!searchTerm.isEmpty()) {
                            boolean nameMatches = product.getName().toLowerCase().contains(searchTerm);
                            boolean descMatches = product.getDescription() != null &&
                                    product.getDescription().toLowerCase().contains(searchTerm);
                            if (!nameMatches && !descMatches) return false;
                        }

                        // Фильтр по категории
                        if (!selectedCategory.equals("Все категории")) {
                            return selectedCategory.equals(product.getCategoryName());
                        }

                        // Фильтр по цене
                        if (!selectedPrice.equals("Любая цена")) {
                            double price = product.getPrice();
                            switch (selectedPrice) {
                                case "До 5000 руб.":
                                    return price <= 5000;
                                case "5000-10000 руб.":
                                    return price > 5000 && price <= 10000;
                                case "10000-20000 руб.":
                                    return price > 10000 && price <= 20000;
                                case "Свыше 20000 руб.":
                                    return price > 20000;
                            }
                        }

                        return true;
                    })
                    .collect(Collectors.toList());

            displayProducts(filteredProducts); // Отображение отфильтрованных товаров
        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось применить фильтры: " + e.getMessage());
        }
    }

    //Добавляет товар в корзину пользователя
    private void addToCart(Product product) {
        if (currentUserId <= 0) {
            showAlert("Ошибка", "Пожалуйста, войдите в систему!");
            return;
        }

        try {
            // Добавление товара в корзину (1 штука)
            boolean success = db.addToCart(currentUserId, product.getId(), 1);
            if (success) {
                showAlert("Успех", "Товар \"" + product.getName() + "\" добавлен в корзину!");
                updateCartCount(); // Обновление информации о корзине
            } else {
                showAlert("Ошибка", "Не удалось добавить товар в корзину");
            }
        } catch (Exception e) {
            showAlert("Ошибка", "Ошибка: " + e.getMessage());
            e.printStackTrace();
        }
    }

    //Обновляет информацию о корзине в интерфейсе
    // Показывает количество товаров и общую сумму
    private void updateCartCount() {
        try {
            ObservableList<CartItem> cartItems = db.getCartItems(currentUserId); // Товары в корзине
            int itemCount = cartItems.stream().mapToInt(CartItem::getQuantity).sum(); // Общее количество
            double total = cartItems.stream() // Общая сумма
                    .mapToDouble(item -> item.getProduct().getPrice() * item.getQuantity())
                    .sum();

            cartButton.setText("🛒 Корзина (" + itemCount + ")");
            totalLabel.setText(String.format("В корзине: %d товаров на %.2f руб.", itemCount, total));
        } catch (Exception e) {
            // В случае ошибки показываем пустую корзину
            cartButton.setText("🛒 Корзина (0)");
            totalLabel.setText("В корзине: 0 товаров на 0 руб.");
        }
    }

    //Открывает окно профиля пользователя
    private void openProfile() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("customer-profile-view.fxml"));
            Parent root = loader.load();
            // Получение контроллера профиля и передача данных
            CustomerProfileController controller = loader.getController();
            controller.setUserInfo(currentUsername, currentUserId);
            Stage stage = (Stage) profileButton.getScene().getWindow();
            stage.setScene(new Scene(root, 900, 700));
            stage.setTitle("Music Store - Мой профиль");

        } catch (IOException e) {
            showAlert("Ошибка", "Не удалось открыть профиль");
            e.printStackTrace();
        }
    }

    //Открывает окно корзины покупок
    private void openCart() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("cart-view.fxml"));
            Parent root = loader.load();
            CartController controller = loader.getController();
            controller.setUserInfo(currentUsername, currentUserId);
            Stage stage = new Stage();
            stage.setTitle("Корзина покупок");
            stage.setScene(new Scene(root, 800, 600));

            Stage currentStage = (Stage) cartButton.getScene().getWindow();
            stage.initOwner(currentStage);
            stage.showAndWait();

            updateCartCount();
            loadProducts();
        } catch (IOException e) {
            showAlert("Ошибка", "Не удалось открыть корзину");
            e.printStackTrace();
        }
    }

    //Выполняет выход пользователя из системы
      //Закрывает текущее окно и открывает окно авторизации
    private void logout() {
        // Подтверждение выхода
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Подтверждение выхода");
        confirm.setHeaderText("Выход из системы");
        confirm.setContentText("Вы уверены, что хотите выйти?");

        // Если пользователь подтвердил выход
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            Stage stage = (Stage) logoutButton.getScene().getWindow();
            stage.close(); // Закрытие текущего окна

            try {
                // Открытие окна авторизации
                FXMLLoader loader = new FXMLLoader(getClass().getResource("login-view.fxml"));
                Parent root = loader.load();

                Stage loginStage = new Stage();
                loginStage.setTitle("Вход в систему");
                loginStage.setScene(new Scene(root, 400, 300));
                loginStage.show();
            } catch (IOException e) {
                e.printStackTrace();
            }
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