package org.example.music_store;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.collections.FXCollections;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;

public class EditProductController {

    @FXML private Label titleLabel;
    @FXML private Label idLabel;
    @FXML private TextField nameField;
    @FXML private TextArea descriptionField;
    @FXML private TextField priceField;
    @FXML private TextField quantityField;
    @FXML private ComboBox<Category> categoryComboBox;
    @FXML private TextField imageUrlField;
    @FXML private Button browseButton;
    @FXML private Button saveButton;
    @FXML private Button cancelButton;
    @FXML private Label statusLabel;
    @FXML private ImageView previewImageView;

    private DbConnection db = new DbConnection();
    private Product currentProduct;
    private ProductsManagementController productsManagementController;
    private String selectedImagePath = "";

    @FXML
    private void initialize() {
        setupEventHandlers();
        loadCategories();
    }

    //Устанавливает редактируемый товар.
    public void setProduct(Product product) {
        this.currentProduct = product;
        loadProductData();
    }
    //Устанавливает ссылку на контроллер управления товарами для обновления списка после сохранения.
    public void setProductsManagementController(ProductsManagementController controller) {
        this.productsManagementController = controller;
    }

    //Настраивает обработчики событий для элементов интерфейса.
    private void setupEventHandlers() {
        saveButton.setOnAction(e -> handleSave());
        cancelButton.setOnAction(e -> handleCancel());
        browseButton.setOnAction(e -> handleBrowseImage());
        imageUrlField.textProperty().addListener((observable, oldValue, newValue) -> {
            updateImagePreview(newValue);
        });
    }
    //Обновляет предпросмотр изображения товара.
    private void updateImagePreview(String imagePath) {
        if (imagePath != null && !imagePath.trim().isEmpty()) {
            try {
                Image image;
                if (imagePath.startsWith("file:")) {
                    // Загрузка из файловой системы с префиксом "file:"
                    image = new Image(imagePath);
                } else if (imagePath.startsWith("images/")) {
                    // Загрузка из ресурсов проекта (папка images)
                    try {
                        image = new Image(getClass().getResourceAsStream("/" + imagePath));
                    } catch (Exception e) {
                        // Если не найдено в ресурсах, пробуем как файл
                        File file = new File("src/main/resources/" + imagePath);
                        if (file.exists()) {
                            image = new Image("file:" + file.getAbsolutePath());
                        } else {
                            throw new Exception("Файл не найден");
                        }
                    }
                } else if (new File(imagePath).exists()) {
                    image = new Image("file:" + imagePath);
                } else {
                    image = loadDefaultImage();
                }
                previewImageView.setImage(image);
                previewImageView.setFitWidth(150);
                previewImageView.setFitHeight(150);
                previewImageView.setPreserveRatio(true);
            } catch (Exception e) {
                // В случае ошибки показываем изображение по умолчанию
                previewImageView.setImage(loadDefaultImage());
            }
        } else {
            // Если путь пустой, показываем изображение по умолчанию
            previewImageView.setImage(loadDefaultImage());
        }
    }

    //Загружает изображение по умолчанию из ресурсов проекта
    private Image loadDefaultImage() {
        try {
            return new Image(getClass().getResourceAsStream("/images/default-product.png"));
        } catch (Exception e) {
            return null;
        }
    }

    //Загружает данные текущего товара в поля формы.
    private void loadProductData() {
        if (currentProduct != null) {
            titleLabel.setText("Редактирование товара: " + currentProduct.getName());
            idLabel.setText(String.valueOf(currentProduct.getId()));
            nameField.setText(currentProduct.getName());
            descriptionField.setText(currentProduct.getDescription());
            priceField.setText(String.valueOf(currentProduct.getPrice()));
            quantityField.setText(String.valueOf(currentProduct.getQuantity()));

            // Загрузка изображения, если оно есть
            if (currentProduct.getImageUrl() != null && !currentProduct.getImageUrl().isEmpty()) {
                imageUrlField.setText(currentProduct.getImageUrl());
                updateImagePreview(currentProduct.getImageUrl());
            }

            // Установка выбранной категории
            for (Category category : categoryComboBox.getItems()) {
                if (category.getId() == currentProduct.getCategoryId()) {
                    categoryComboBox.setValue(category);
                    break;
                }
            }
        }
    }

    //Загружает список категорий из базы данных и заполняет выпадающий список.
    private void loadCategories() {
        try {
            List<Category> categories = db.getCategories();
            categoryComboBox.setItems(FXCollections.observableArrayList(categories));
        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось загрузить категории: " + e.getMessage());
            e.printStackTrace();
        }
    }

    //Обработчик нажатия кнопки "Обзор" для выбора изображения.
     //Открывает диалоговое окно выбора файла
    private void handleBrowseImage() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Выберите изображение товара");
        // Настройка фильтров расширений файлов
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Изображения", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"),
                new FileChooser.ExtensionFilter("Все файлы", "*.*")
        );

        // Отображение диалогового окна
        File selectedFile = fileChooser.showOpenDialog(browseButton.getScene().getWindow());
        if (selectedFile != null) {
            try {
                selectedImagePath = selectedFile.getAbsolutePath();
                imageUrlField.setText(selectedImagePath);
                updateImagePreview(selectedImagePath);

            } catch (Exception e) {
                showAlert("Ошибка", "Не удалось загрузить изображение: " + e.getMessage());
            }
        }
    }

    //Копирует выбранное изображение в папку проекта для постоянного хранения.
     //Генерирует уникальное имя файла на основе названия товара.
    private String copyImageToProject(String sourcePath, String productName) throws Exception {
        File sourceFile = new File(sourcePath);
        String originalFileName = sourceFile.getName();
        String fileExtension = "";
        int dotIndex = originalFileName.lastIndexOf('.');
        if (dotIndex > 0) {
            fileExtension = originalFileName.substring(dotIndex);
        }

        // Создание безопасного имени файла
        String safeProductName = productName.replaceAll("[^a-zA-Z0-9а-яА-ЯёЁ]", "_");
        // Генерация уникального имени файла с временной меткой
        String newFileName = safeProductName + "_" + System.currentTimeMillis() + fileExtension;

        // Папка для изображений в проекте
        Path targetDir = Paths.get("src/main/resources/images/");
        if (!Files.exists(targetDir)) {
            Files.createDirectories(targetDir);
        }

        // Копирование файла
        Path targetPath = targetDir.resolve(newFileName);
        Files.copy(sourceFile.toPath(), targetPath, StandardCopyOption.REPLACE_EXISTING);

        return "images/" + newFileName;
    }

    //Обработчик нажатия кнопки "Сохранить".
     //Проверяет введенные данные, обновляет товар в базе данных и закрывает окно.
    private void handleSave() {
        if (!validateInput()) {
            return;
        }

        try {
            // Обновление данных товара из полей формы
            currentProduct.setName(nameField.getText().trim());
            currentProduct.setDescription(descriptionField.getText().trim());
            currentProduct.setPrice(Double.parseDouble(priceField.getText().trim()));
            currentProduct.setQuantity(Integer.parseInt(quantityField.getText().trim()));

            // Обновление категории
            Category selectedCategory = categoryComboBox.getValue();
            if (selectedCategory != null) {
                currentProduct.setCategoryId(selectedCategory.getId());
                currentProduct.setCategoryName(selectedCategory.getRussianName());
            }

            String newImageUrl = imageUrlField.getText().trim();

            // Обработка изображения, копирование в проект
            if (!selectedImagePath.isEmpty() && new File(selectedImagePath).exists()) {
                newImageUrl = copyImageToProject(selectedImagePath, currentProduct.getName());
                currentProduct.setImageUrl(newImageUrl);
            } else if (!newImageUrl.isEmpty() && !newImageUrl.equals(currentProduct.getImageUrl())) {
                currentProduct.setImageUrl(newImageUrl);
            }

            // Сохранение изменений в базе данных
            boolean success = db.updateProduct(currentProduct);

            if (success) {
                statusLabel.setText("Товар успешно обновлен!");
                statusLabel.setStyle("-fx-text-fill: green;");

                // Обновление списка товаров в основном окне
                if (productsManagementController != null) {
                    productsManagementController.loadProducts();
                }

                // Автоматическое закрытие окна через 1 секунду
                new Thread(() -> {
                    try {
                        Thread.sleep(1000);
                        javafx.application.Platform.runLater(() -> closeWindow());
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }).start();
            } else {
                statusLabel.setText("Ошибка при обновлении товара!");
                statusLabel.setStyle("-fx-text-fill: red;");
            }

        } catch (NumberFormatException e) {
            statusLabel.setText("Ошибка в формате чисел! Проверьте цену и количество.");
            statusLabel.setStyle("-fx-text-fill: red;");
        } catch (Exception e) {
            statusLabel.setText("Ошибка: " + e.getMessage());
            statusLabel.setStyle("-fx-text-fill: red;");
            e.printStackTrace();
        }
    }

    //Проверяет корректность введенных данных в форме.
    private boolean validateInput() {
        // Проверка обязательных полей
        if (nameField.getText().trim().isEmpty()) {
            showAlert("Ошибка", "Введите название товара!");
            return false;
        }

        if (priceField.getText().trim().isEmpty()) {
            showAlert("Ошибка", "Введите цену товара!");
            return false;
        }

        if (quantityField.getText().trim().isEmpty()) {
            showAlert("Ошибка", "Введите количество товара!");
            return false;
        }

        if (categoryComboBox.getValue() == null) {
            showAlert("Ошибка", "Выберите категорию товара!");
            return false;
        }

        // Проверка формата и диапазона цены
        try {
            double price = Double.parseDouble(priceField.getText().trim());
            if (price <= 0) {
                showAlert("Ошибка", "Цена должна быть больше 0!");
                return false;
            }
        } catch (NumberFormatException e) {
            showAlert("Ошибка", "Неверный формат цены!");
            return false;
        }

        // Проверка формата и диапазона количества
        try {
            int quantity = Integer.parseInt(quantityField.getText().trim());
            if (quantity < 0) {
                showAlert("Ошибка", "Количество не может быть отрицательным!");
                return false;
            }
        } catch (NumberFormatException e) {
            showAlert("Ошибка", "Неверный формат количества!");
            return false;
        }

        return true;
    }

    //Обработчик нажатия кнопки "Отмена". Закрывает окно редактирования.
    private void handleCancel() {
        closeWindow();
    }

    //Закрывает текущее окно.
    private void closeWindow() {
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        stage.close();
    }

    //Показывает диалоговое окно с сообщением об ошибке.
    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}