package org.example.music_store;

import javafx.scene.image.Image;
import java.util.Map;
import java.util.HashMap;
import java.io.File;

public class Product {
    private int id;
    private String name;
    private String description;
    private double price;
    private int quantity;
    private String imageUrl;
    private int categoryId;
    private String categoryName;
    private Map<String, String> specifications;
    private transient Image image;

    public Product() {
        this.specifications = new HashMap<>();
    }

    public Product(int id, String name, double price, int quantity, String imageUrl) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.quantity = quantity;
        this.imageUrl = imageUrl;
        this.specifications = new HashMap<>();
        loadImage();
    }

    // Метод для загрузки изображения товара из различных источников
    public void loadImage() {
        if (imageUrl != null && !imageUrl.trim().isEmpty()) {
            try {
                String path = imageUrl.trim();
                Image loadedImage = null;

                // Проверяем разные варианты пути к изображению:
                if (path.startsWith("images/")) {
                    // Вариант 1: Из ресурсов проекта
                    try {
                        loadedImage = new Image(getClass().getResourceAsStream("/" + path));
                    } catch (Exception e1) {
                        // Вариант 2: Из файловой системы
                        try {
                            File file = new File("src/main/resources/" + path);
                            if (file.exists()) {
                                loadedImage = new Image("file:" + file.getAbsolutePath());
                            }
                        } catch (Exception e2) {
                            // Вариант 3: Как абсолютный путь
                            try {
                                if (new File(path).exists()) {
                                    loadedImage = new Image("file:" + path);
                                }
                            } catch (Exception e3) {

                            }
                        }
                    }
                } else if (new File(path).exists()) {
                    // Если путь указан как абсолютный и файл существует
                    loadedImage = new Image("file:" + path);
                }

                // Если изображение успешно загружено и без ошибок
                if (loadedImage != null && !loadedImage.isError()) {
                    this.image = loadedImage;
                    return;
                }
            } catch (Exception e) {
                System.err.println("Ошибка загрузки изображения для " + name + ": " + e.getMessage());
            }
        }

        // Если не удалось загрузить изображение, используем изображение по умолчанию
        this.image = getDefaultImage();
    }

    // Метод для получения изображения по умолчанию
    private Image getDefaultImage() {
        try {
            // Пытаемся загрузить изображение по умолчанию из ресурсов
            return new Image(getClass().getResourceAsStream("/images/default-product.png"));
        } catch (Exception e) {
            // Если изображение по умолчанию не найдено
            return null;
        }
    }

    //возвращает уникальный идентификатор товара
    public int getId() { return id; }
    //устанавливает уникальный идентификатор товара
    public void setId(int id) { this.id = id; }
    //возвращает название товара
    public String getName() { return name; }
    //устанавливает название товара
    public void setName(String name) { this.name = name; }
    //возвращает описание товара
    public String getDescription() { return description; }
    //устанавливает описание товара
    public void setDescription(String description) { this.description = description; }
    //возвращает цену товара
    public double getPrice() { return price; }
    //устанавливает цену товара
    public void setPrice(double price) { this.price = price; }
    //возвращает количество товара на складе
    public int getQuantity() { return quantity; }
    //устанавливает количество товара
    public void setQuantity(int quantity) { this.quantity = quantity; }
    //возвращает путь к изображению товара
    public String getImageUrl() { return imageUrl; }
    //устанавливает путь к изображению и загружает изображение
    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
        loadImage();
    }

    //возвращает ID категории товара
    public int getCategoryId() { return categoryId; }
    //устанавливает ID категории
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }
    //возвращает название категории
    public String getCategoryName() { return categoryName; }
    //устанавливает название категории
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }
    //возвращает характеристики товара
    public Map<String, String> getSpecifications() { return specifications; }
    //устанавливает все характеристики товара
    public void setSpecifications(Map<String, String> specifications) { this.specifications = specifications; }
    //возвращает объект изображения
    public Image getImage() {
        if (image == null) {
            loadImage();
        }
        return image;
    }
    //устанавливает объект изображения
    public void setImage(Image image) { this.image = image; }
    // Метод для добавления одной характеристики товара
    public void addSpecification(String key, String value) {
        this.specifications.put(key, value);
    }
    // Метод для получения значения конкретной характеристики
    public String getSpecification(String key) {
        return this.specifications.get(key);
    }
    // для удобного отображения товара
    @Override
    public String toString() {
        return name + " (" + price + " руб.)";  // Формат: "Название (цена руб.)"
    }
}