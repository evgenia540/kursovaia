package org.example.music_store;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.ImageView;
import javafx.scene.image.Image;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.stage.Stage;
import javafx.scene.layout.HBox;
import javafx.util.Callback;
import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class ProductsManagementController {

    @FXML
    private TextField searchField;
    @FXML
    private ComboBox<String> categoryFilter;
    @FXML
    private Label statsLabel;

    @FXML
    private TableView<Product> productsTable;

    @FXML
    private TableColumn<Product, Integer> idColumn;       // ID товара
    @FXML
    private TableColumn<Product, String> imageColumn;     // Изображение товара
    @FXML
    private TableColumn<Product, String> nameColumn;      // Название товара
    @FXML
    private TableColumn<Product, String> categoryColumn;  // Категория товара
    @FXML
    private TableColumn<Product, Double> priceColumn;     // Цена товара
    @FXML
    private TableColumn<Product, Integer> quantityColumn; // Количество на складе
    @FXML
    private TableColumn<Product, Void> actionsColumn;     // Действия (редактировать/удалить)

    @FXML
    private Button addProductButton;  // Кнопка добавления нового товара
    @FXML
    private Button refreshButton;     // Кнопка обновления списка товаров
    @FXML
    private Button backButton;

    private DbConnection db = new DbConnection();
    private String currentUsername;

    // Метод инициализации, вызываемый автоматически после загрузки FXML
    @FXML
    private void initialize() {
        setupTable();
        setupFilters();
        setupEventHandlers();
        loadProducts();
    }

    // Метод для установки имени текущего пользователя (администратора)
    public void setUsername(String username) {
        this.currentUsername = username;
    }

    // Настройка колонок таблицы товаров
    private void setupTable() {
        // Настройка колонки ID
        idColumn.setCellValueFactory(new PropertyValueFactory<>("id"));

        // Настройка колонки с изображениями
        imageColumn.setCellFactory(new Callback<TableColumn<Product, String>, TableCell<Product, String>>() {
            @Override
            public TableCell<Product, String> call(TableColumn<Product, String> param) {
                return new TableCell<Product, String>() {
                    private final ImageView imageView = new ImageView();

                    {
                        // Настройка размеров изображения
                        imageView.setFitWidth(50);
                        imageView.setFitHeight(50);
                        imageView.setPreserveRatio(true);
                    }

                    @Override
                    protected void updateItem(String item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty || getTableView().getItems().get(getIndex()).getImage() == null) {
                            setGraphic(null);
                        } else {
                            Product product = getTableView().getItems().get(getIndex());
                            Image image = product.getImage();
                            if (image != null && !image.isError()) {
                                // Если изображение загружено успешно, показываем его
                                imageView.setImage(image);
                                setGraphic(imageView);
                            } else {
                                // Если ошибка загрузки, показываем изображение по умолчанию
                                try {
                                    Image defaultImage = new Image(getClass().getResourceAsStream("/images/default-product.png"));
                                    imageView.setImage(defaultImage);
                                    setGraphic(imageView);
                                } catch (Exception e) {
                                    setGraphic(null);
                                }
                            }
                        }
                    }
                };
            }
        });
        imageColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(""));

        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        categoryColumn.setCellValueFactory(new PropertyValueFactory<>("categoryName"));
        priceColumn.setCellValueFactory(new PropertyValueFactory<>("price"));
        quantityColumn.setCellValueFactory(new PropertyValueFactory<>("quantity"));

        // Форматирование колонки цены
        priceColumn.setCellFactory(column -> new TableCell<Product, Double>() {
            @Override
            protected void updateItem(Double price, boolean empty) {
                super.updateItem(price, empty);
                if (empty || price == null) {
                    setText(null);
                } else {
                    setText(String.format("%.2f руб.", price));
                }
            }
        });

        // Настройка колонки действий (редактировать/удалить)
        actionsColumn.setCellFactory(col -> new TableCell<Product, Void>() {
            private final Button editButton = new Button("Редактировать");
            private final Button deleteButton = new Button("Удалить");
            private final HBox buttons = new HBox(5, editButton, deleteButton);

            {
                // Настройка стилей кнопок
                editButton.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-size: 12;");
                deleteButton.setStyle("-fx-background-color: #f44336; -fx-text-fill: white; -fx-font-size: 12;");

                // Обработчик для кнопки редактирования
                editButton.setOnAction(e -> {
                    Product product = getTableView().getItems().get(getIndex());
                    editProduct(product);
                });

                // Обработчик для кнопки удаления
                deleteButton.setOnAction(e -> {
                    Product product = getTableView().getItems().get(getIndex());
                    deleteProduct(product);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    setGraphic(buttons);
                }
            }
        });
    }

    // Настройка фильтров поиска и категорий
    private void setupFilters() {
        // Добавляем категории
        categoryFilter.getItems().addAll("Все категории", "Гитары", "Клавишные", "Ударные",
                "Струнные", "Духовые", "Аксессуары");
        categoryFilter.setValue("Все категории");

        // Обработчики изменения фильтров
        categoryFilter.setOnAction(e -> applyFilters());
        searchField.textProperty().addListener((observable, oldValue, newValue) -> applyFilters());
    }

    // Настройка обработчиков событий для кнопок
    private void setupEventHandlers() {
        addProductButton.setOnAction(e -> openAddProductWindow()); // Открыть окно добавления товара
        refreshButton.setOnAction(e -> loadProducts());            // Обновить список товаров
        backButton.setOnAction(e -> closeWindow());               // Закрыть окно
    }

    // Метод загрузки товаров из базы данных
    public void loadProducts() {
        try {
            ObservableList<Product> products = db.getAllProducts();

            // Загружаем изображения для каждого товара
            for (Product product : products) {
                product.loadImage();
            }

            productsTable.setItems(products);
            applyFilters(); // Применяем фильтры
        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось загрузить товары: " + e.getMessage());
            e.printStackTrace();
        }
    }

    // Метод применения фильтров поиска и категорий
    private void applyFilters() {
        String searchTerm = searchField.getText().trim().toLowerCase(); // Поисковый запрос
        String selectedCategory = categoryFilter.getValue();            // Выбранная категория

        List<Product> allProducts = productsTable.getItems();

        // Фильтрация товаров
        List<Product> filteredProducts = allProducts.stream()
                .filter(product -> {
                    // Фильтр по поисковому запросу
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

                    return true; // Если фильтры не заданы, показываем все товары
                })
                .collect(Collectors.toList());

        productsTable.setItems(FXCollections.observableArrayList(filteredProducts));
    }

    // Метод для открытия окна редактирования товара
    private void editProduct(Product product) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("edit-product-view.fxml"));
            Parent root = loader.load();

            EditProductController controller = loader.getController();
            controller.setProduct(product);
            controller.setProductsManagementController(this);
            // Создаем новое окно для редактирования
            Stage stage = new Stage();
            stage.setTitle("Редактирование товара: " + product.getName());
            stage.setScene(new Scene(root, 600, 700));
            stage.initOwner(productsTable.getScene().getWindow());
            stage.showAndWait();
            loadProducts();

        } catch (IOException e) {
            showAlert("Ошибка", "Не удалось открыть окно редактирования товара");
            e.printStackTrace();
        }
    }

    // Метод для удаления товара
    private void deleteProduct(Product product) {
        // Создаем диалог подтверждения удаления
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Подтверждение удаления");
        confirm.setHeaderText("Удаление товара");
        confirm.setContentText("Вы уверены, что хотите удалить товар:\n" +
                "\"" + product.getName() + "\"?\n\n" +
                "Это действие нельзя отменить.");

        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                // Пытаемся удалить товар из базы данных
                boolean success = db.deleteProduct(product.getId());
                if (success) {
                    showAlert("Успех", "Товар \"" + product.getName() + "\" успешно удален");
                    loadProducts();
                } else {
                    showAlert("Ошибка", "Не удалось удалить товар. Возможно, он есть в активных заказах.");
                }
            } catch (Exception e) {
                showAlert("Ошибка", "Ошибка при удалении товара: " + e.getMessage());
            }
        }
    }

    // Метод для открытия окна добавления нового товара
    private void openAddProductWindow() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("add-product-view.fxml"));
            Parent root = loader.load();

            AddProductController controller = loader.getController();
            controller.setProductsManagementController(this);

            Stage stage = new Stage();
            stage.setTitle("Добавление нового товара");
            stage.setScene(new Scene(root, 600, 700));
            stage.initOwner(productsTable.getScene().getWindow());
            stage.showAndWait();
            loadProducts();

        } catch (IOException e) {
            showAlert("Ошибка", "Не удалось открыть окно добавления товара");
            e.printStackTrace();
        }
    }

    // Метод для закрытия текущего окна
    private void closeWindow() {
        Stage stage = (Stage) backButton.getScene().getWindow();
        stage.close();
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