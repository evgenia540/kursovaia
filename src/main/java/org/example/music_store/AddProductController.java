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

public class AddProductController {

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
    private ProductsManagementController productsManagementController;
    private String selectedImagePath = "";

     //Метод инициализации, настраивает обработчики событий и загружает категории
    @FXML
    private void initialize() {
        setupEventHandlers();
        loadCategories();
    }

    //метод устанавливает контроллер управления товарами для обратной связи
    public void setProductsManagementController(ProductsManagementController controller) {
        this.productsManagementController = controller;
    }

    //Настраивает обработчики событий для всех кнопок и полей
    private void setupEventHandlers() {
        saveButton.setOnAction(e -> handleSave());
        cancelButton.setOnAction(e -> handleCancel());
        browseButton.setOnAction(e -> handleBrowseImage());
        imageUrlField.textProperty().addListener((observable, oldValue, newValue) -> {
            updateImagePreview(newValue);
        });
    }

    //метод обновляет предпросмотр изображения на основе указанного пути

    private void updateImagePreview(String imagePath) {
        if (imagePath != null && !imagePath.trim().isEmpty()) {
            try {
                Image image;
                // Обработка различных форматов путей к изображению:
                if (imagePath.startsWith("file:")) {
                    // Абсолютный путь с протоколом file:
                    image = new Image(imagePath);
                } else if (imagePath.startsWith("images/")) {
                    // Относительный путь в проекте
                    try {
                        image = new Image(getClass().getResourceAsStream("/" + imagePath));
                    } catch (Exception e) {
                        // Попытка найти файл различными способами
                        File file = new File(imagePath);
                        if (file.exists()) {
                            image = new Image("file:" + imagePath);
                        } else {
                            File projectFile = new File("src/main/resources/" + imagePath);
                            if (projectFile.exists()) {
                                image = new Image("file:" + projectFile.getAbsolutePath());
                            } else {
                                throw new Exception("Файл не найден");
                            }
                        }
                    }
                } else if (new File(imagePath).exists()) {
                    // Абсолютный путь к файлу
                    image = new Image("file:" + imagePath);
                } else {
                    // Если изображение не найдено, загружаем изображение по умолчанию
                    image = loadDefaultImage();
                }

                previewImageView.setImage(image);
                previewImageView.setFitWidth(150);
                previewImageView.setFitHeight(150);
                previewImageView.setPreserveRatio(true);
            } catch (Exception e) {
                // При ошибке загрузки показываем изображение по умолчанию
                previewImageView.setImage(loadDefaultImage());
            }
        } else {
            // При пустом пути показываем изображение по умолчанию
            previewImageView.setImage(loadDefaultImage());
        }
    }
    // метод загружает изображение по умолчанию для предпросмотра
    private Image loadDefaultImage() {
        try {
            return new Image(getClass().getResourceAsStream("/images/default-product.png"));
        } catch (Exception e) {
            return null;
        }
    }

    //метод загружает список категорий из базы данных

    private void loadCategories() {
        try {
            List<Category> categories = db.getCategories();
            categoryComboBox.setItems(FXCollections.observableArrayList(categories));
        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось загрузить категории: " + e.getMessage());
            e.printStackTrace();
        }
    }

    //метод открывает диалоговое окно для выбора файла изображения

    private void handleBrowseImage() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Выберите изображение товара");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Изображения", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"),
                new FileChooser.ExtensionFilter("Все файлы", "*.*")
        );

        // Отображение диалогового окна выбора файла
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

    //метод обрабатывает сохранение товара в базу данных
     //Собирает данные из полей, валидирует их и сохраняет товар

    private void handleSave() {
        if (!validateInput()) {
            return; // Прерывание если валидация не прошла
        }

        try {
            // Получение данных из полей формы
            String name = nameField.getText().trim();
            String description = descriptionField.getText().trim();
            double price = Double.parseDouble(priceField.getText().trim());
            int quantity = Integer.parseInt(quantityField.getText().trim());
            Category selectedCategory = categoryComboBox.getValue();

            if (selectedCategory == null) {
                showAlert("Ошибка", "Выберите категорию товара!");
                return;
            }

            String imageUrl = "";

            // Обработка изображения:
            // Если выбрано новое изображение через диалог
            if (!selectedImagePath.isEmpty() && new File(selectedImagePath).exists()) {
                imageUrl = copyImageToProject(selectedImagePath, name);
            }
            //Если введен путь к существующему изображению
            else if (!imageUrlField.getText().trim().isEmpty()) {
                String existingPath = imageUrlField.getText().trim();
                if (existingPath.startsWith("images/")) {
                    imageUrl = existingPath; // Использовать существующий путь в проекте
                } else if (new File(existingPath).exists()) {
                    imageUrl = copyImageToProject(existingPath, name); // Скопировать в проект
                }
            }
            // Использовать изображение по умолчанию
            else {
                imageUrl = "images/default-product.png";
            }

            // Добавление товара в базу данных
            boolean success = db.addProduct(name, description, price, quantity, imageUrl, selectedCategory.getId());

            if (success) {
                statusLabel.setText("Товар успешно добавлен!");
                statusLabel.setStyle("-fx-text-fill: green;");

                if (productsManagementController != null) {
                    productsManagementController.loadProducts();
                }

                new Thread(() -> {
                    try {
                        Thread.sleep(1000);
                        javafx.application.Platform.runLater(() -> closeWindow());
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }).start();
            } else {
                statusLabel.setText("Ошибка при добавлении товара!");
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

    //Копирует выбранное изображение в папку проекта и возвращает относительный путь
    private String copyImageToProject(String sourcePath, String productName) throws Exception {
        File sourceFile = new File(sourcePath);
        String originalFileName = sourceFile.getName();
        String fileExtension = "";
        int dotIndex = originalFileName.lastIndexOf('.');
        if (dotIndex > 0) {
            fileExtension = originalFileName.substring(dotIndex); // Извлечение расширения файла
        }

        String safeProductName = productName.replaceAll("[^a-zA-Z0-9а-яА-ЯёЁ]", "_");
        String newFileName = safeProductName + "_" + System.currentTimeMillis() + fileExtension;
        Path targetDir = Paths.get("src/main/resources/images/");
        if (!Files.exists(targetDir)) {
            Files.createDirectories(targetDir);
        }
        Path targetPath = targetDir.resolve(newFileName);
        Files.copy(sourceFile.toPath(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        return "images/" + newFileName;
    }

    //Проверяет корректность введенных данных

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

        // Проверка формата и корректности цены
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

        // Проверка формата и корректности количества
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

    private void handleCancel() {
        closeWindow();
    }

    //Закрывает текущее окно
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
}