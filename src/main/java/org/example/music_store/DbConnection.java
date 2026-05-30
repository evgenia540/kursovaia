package org.example.music_store;

import java.sql.*;
import javafx.collections.ObservableList;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.time.LocalDate;
import java.util.Properties;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

public class DbConnection {
    private String HOST = "localhost";
    private String PORT = "5434";
    private String DB_NAME = "music_store";
    private String LOGIN = "postgres";
    private String PASS = "";

    private Connection dbConn = null;

    //Хеширует пароль
     //Используется для безопасного хранения паролей в базе данных.
    private String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes());
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            System.err.println("Ошибка хеширования: " + e.getMessage());
            return Integer.toString(password.hashCode());
        }
    }

    public Connection getConnection() throws ClassNotFoundException, SQLException {
        DatabaseConfig config = loadDatabaseConfig();
        String connStr = "jdbc:postgresql://" + config.getHost() + ":" + config.getPort() +
                "/" + config.getDbName() + "?currentSchema=public";

        Class.forName("org.postgresql.Driver");
        dbConn = DriverManager.getConnection(connStr, config.getUsername(), config.getPassword());
        return dbConn;
    }

    //Тестирует подключение к базе данных с использованием предоставленных настроек.
     //Используется при настройке подключения к БД в интерфейсе администратора.
    public boolean testConnection(DatabaseConfig testConfig) {
        try {
            Class.forName("org.postgresql.Driver");

            String connStr = "jdbc:postgresql://" + testConfig.getHost() + ":" +
                    testConfig.getPort() + "/" + testConfig.getDbName() +
                    "?currentSchema=public";

            System.out.println("Тестирование соединения: " + connStr);

            try (Connection testConn = DriverManager.getConnection(
                    connStr,
                    testConfig.getUsername(),
                    testConfig.getPassword())) {

                boolean isConnected = testConn != null && !testConn.isClosed();
                System.out.println("Результат тестирования: " + (isConnected ? "УСПЕХ" : "ОШИБКА"));
                return isConnected;
            }
        } catch (ClassNotFoundException e) {
            System.err.println("Драйвер PostgreSQL не найден: " + e.getMessage());
            return false;
        } catch (SQLException e) {
            System.err.println("Ошибка SQL при тестировании соединения: " + e.getMessage());
            return false;
        } catch (Exception e) {
            System.err.println("Ошибка тестирования соединения: " + e.getMessage());
            return false;
        }
    }

    //Обновляет настройки подключения к базе данных и сохраняет их в файл.
    // Закрывает текущее соединение, если оно активно.
    public void updateConfig(DatabaseConfig newConfig) {
        this.HOST = newConfig.getHost();
        this.PORT = newConfig.getPort();
        this.DB_NAME = newConfig.getDbName();
        this.LOGIN = newConfig.getUsername();
        this.PASS = newConfig.getPassword();

        saveConfigToFile();

        try {
            if (dbConn != null && !dbConn.isClosed()) {
                dbConn.close();
                dbConn = null;
                System.out.println("Соединение с БД закрыто после изменения настроек");
            }
        } catch (SQLException e) {
            System.err.println("Ошибка при закрытии соединения: " + e.getMessage());
        }
    }

    //Сохраняет текущие настройки подключения к БД
     //Используется для сохранения настроек между сеансами работы приложения.
    private void saveConfigToFile() {
        try {
            Properties props = new Properties();
            props.setProperty("host", HOST);
            props.setProperty("port", PORT);
            props.setProperty("dbName", DB_NAME);
            props.setProperty("username", LOGIN);
            props.setProperty("password", PASS);

            try (FileOutputStream fos = new FileOutputStream("database.properties")) {
                props.store(fos, "Database Configuration for Music Store");
                System.out.println("Настройки БД сохранены в файл: " + HOST + ":" + PORT);
            }
        } catch (IOException e) {
            System.err.println("Не удалось сохранить настройки БД: " + e.getMessage());
        }
    }

    //Возвращает текущие настройки подключения к БД
    public DatabaseConfig getCurrentConfig() {
        return new DatabaseConfig(HOST, PORT, DB_NAME, LOGIN, PASS);
    }

    //Регистрирует нового пользователя в системе.
     //Проверяет уникальность логина и номера паспорта перед регистрацией.
   // Хранит пароль в хешированном виде.
    public boolean registerUser(String login, String password, String firstName,
                                String lastName, String middleName, int roleId, String phone,
                                String fullName, LocalDate birthDate, String email,
                                String inn, String passportNumber)
            throws SQLException, ClassNotFoundException {
        // Проверка существования пользователя с таким логином
        if (userExists(login)) {
            return false;
        }
        // Проверка уникальности номера паспорта
        if (passportExists(passportNumber)) {
            return false;
        }
        // ХЕШИРУЕМ ПАРОЛЬ ПЕРЕД СОХРАНЕНИЕМ
        String hashedPassword = hashPassword(password);
        String sql = "INSERT INTO users (login, password, first_name, last_name, middle_name, " +
                "role_id, is_blocked, failed_login_attempts, phone, full_name, " +
                "birth_date, email, inn, passport_number) " +
                "VALUES (?, ?, ?, ?, ?, ?, FALSE, 0, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, login);
            stmt.setString(2, hashedPassword);  // Сохраняем хешированный пароль
            stmt.setString(3, firstName);
            stmt.setString(4, lastName);
            stmt.setString(5, middleName);
            stmt.setInt(6, roleId);
            stmt.setString(7, phone);
            stmt.setString(8, fullName);
            stmt.setDate(9, java.sql.Date.valueOf(birthDate));
            stmt.setString(10, email);
            stmt.setString(11, inn.isEmpty() ? null : inn);
            stmt.setString(12, passportNumber);

            int rowsAffected = stmt.executeUpdate();

            if (rowsAffected > 0) {
                logLoginAttempt(getUserIdByLogin(login), "REGISTERED", getClientIP());
            }

            return rowsAffected > 0;
        }
    }

    //Загружает настройки подключения к БД
     //Если файл не существует, возвращает настройки по умолчанию.
    private DatabaseConfig loadDatabaseConfig() {
        Properties props = new Properties();
        try {
            File configFile = new File("database.properties");
            if (configFile.exists()) {
                try (FileInputStream fis = new FileInputStream(configFile)) {
                    props.load(fis);
                    return new DatabaseConfig(
                            props.getProperty("host", "localhost"),
                            props.getProperty("port", "5434"),
                            props.getProperty("dbName", "music_store"),
                            props.getProperty("username", "postgres"),
                            props.getProperty("password", "")
                    );
                }
            }
        } catch (IOException e) {
            System.err.println("Не удалось загрузить настройки БД: " + e.getMessage());
        }
        return new DatabaseConfig();
    }

    //Аутентифицирует пользователя по логину и паролю.
     //Проверяет хеши паролей, блокировку учетной записи и количество неудачных попыток.
     //Возвращает role_id при успешной аутентификации, 0 при неудаче, -1 при блокировке.
     //Автоматически обновляет старые пароли на хешированные.

    public int authenticateUser(String username, String password) throws SQLException, ClassNotFoundException {
        String sql = "SELECT id, password, is_blocked, failed_login_attempts, role_id FROM users WHERE login = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                int userId = rs.getInt("id");
                String dbPassword = rs.getString("password");
                boolean isBlocked = rs.getBoolean("is_blocked");
                int failedAttempts = rs.getInt("failed_login_attempts");
                int roleId = rs.getInt("role_id");

                System.out.println("Найден пользователь: " + username +
                        ", неудачных попыток: " + failedAttempts +
                        ", заблокирован: " + isBlocked);

                // Проверка блокировки
                if (isBlocked) {
                    logLoginAttempt(userId, "BLOCKED", getClientIP());
                    return -1;
                }
                // ХЕШИРУЕМ ВВЕДЕННЫЙ ПАРОЛЬ И СРАВНИВАЕМ С ХЕШОМ ИЗ БД
                String hashedInput = hashPassword(password);
                // Проверяем сначала хешированный пароль
                if (dbPassword != null && dbPassword.equals(hashedInput)) {
                    resetFailedAttempts(userId);
                    logLoginAttempt(userId, "SUCCESS", getClientIP());
                    return roleId;
                }
                // Для обратной совместимости: если пароль в БД не хеширован
                else if (dbPassword != null && dbPassword.equals(password)) {
                    // Автоматически обновляем пароль на хешированный
                    updatePasswordToHash(userId, password);
                    resetFailedAttempts(userId);
                    logLoginAttempt(userId, "SUCCESS", getClientIP());
                    return roleId;
                }
                // Неверный пароль
                else {
                    int newFailedAttempts = failedAttempts + 1;
                    incrementFailedAttempts(userId);
                    logLoginAttempt(userId, "FAILED_PASSWORD", getClientIP());

                    if (newFailedAttempts >= 3) {
                        blockUser(userId);
                        logLoginAttempt(userId, "BLOCKED_AUTO", getClientIP());
                        return -1;
                    }

                    return 0;
                }
            } else {
                logLoginAttempt(-1, "USER_NOT_FOUND", getClientIP());
                return 0;
            }
        } catch (Exception e) {
            System.err.println("Ошибка аутентификации: " + e.getMessage());
            throw e;
        }
    }

    //Обновляет пароль пользователя на хешированную версию.
     //Используется для обратной совместимости со старыми пользователями.
    private void updatePasswordToHash(int userId, String plainPassword) throws SQLException, ClassNotFoundException {
        String hashedPassword = hashPassword(plainPassword);
        String sql = "UPDATE users SET password = ? WHERE id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, hashedPassword);
            stmt.setInt(2, userId);
            stmt.executeUpdate();
            System.out.println("Пароль пользователя ID " + userId + " обновлен на хешированный");
        }
    }
    //Получает все товары из базы данных, включая те, которых нет в наличии.
     //Используется для административного интерфейса.

    public ObservableList<Product> getAllProducts() throws SQLException, ClassNotFoundException {
        ObservableList<Product> products = javafx.collections.FXCollections.observableArrayList();
        String sql = "SELECT p.id, p.name, p.description, p.price, p.quantity, p.image_url, " +
                "c.name as category_name, c.id as category_id " +
                "FROM products p LEFT JOIN categories c ON p.category_id = c.id " +
                "ORDER BY p.name";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Product product = new Product();
                product.setId(rs.getInt("id"));
                product.setName(rs.getString("name"));
                product.setDescription(rs.getString("description"));
                product.setPrice(rs.getDouble("price"));
                product.setQuantity(rs.getInt("quantity"));
                product.setImageUrl(rs.getString("image_url"));
                product.setCategoryId(rs.getInt("category_id"));
                product.setCategoryName(rs.getString("category_name"));
                products.add(product);
            }
        }
        return products;
    }

    //Получает только доступные товары
    //Используется для отображения товаров в каталоге для покупателей.
    public ObservableList<Product> getProducts() throws SQLException, ClassNotFoundException {
        ObservableList<Product> products = javafx.collections.FXCollections.observableArrayList();
        String sql = "SELECT p.id, p.name, p.description, p.price, p.quantity, p.image_url, " +
                "c.name as category_name, c.id as category_id " +
                "FROM products p LEFT JOIN categories c ON p.category_id = c.id " +
                "WHERE p.quantity > 0 ORDER BY p.name";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Product product = new Product();
                product.setId(rs.getInt("id"));
                product.setName(rs.getString("name"));
                product.setDescription(rs.getString("description"));
                product.setPrice(rs.getDouble("price"));
                product.setQuantity(rs.getInt("quantity"));
                product.setImageUrl(rs.getString("image_url"));
                product.setCategoryId(rs.getInt("category_id"));
                product.setCategoryName(rs.getString("category_name"));
                products.add(product);
            }
        }
        return products;
    }

    //Ищет товары по названию
      //Возвращает только товары, которые есть в наличии
    public ObservableList<Product> searchProducts(String searchTerm) throws SQLException, ClassNotFoundException {
        ObservableList<Product> products = javafx.collections.FXCollections.observableArrayList();
        String sql = "SELECT p.id, p.name, p.description, p.price, p.quantity, p.image_url, " +
                "c.name as category_name, c.id as category_id " +
                "FROM products p LEFT JOIN categories c ON p.category_id = c.id " +
                "WHERE (p.name ILIKE ? OR p.description ILIKE ?) AND p.quantity > 0 " +
                "ORDER BY p.name";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, "%" + searchTerm + "%");
            stmt.setString(2, "%" + searchTerm + "%");
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Product product = new Product();
                product.setId(rs.getInt("id"));
                product.setName(rs.getString("name"));
                product.setDescription(rs.getString("description"));
                product.setPrice(rs.getDouble("price"));
                product.setQuantity(rs.getInt("quantity"));
                product.setImageUrl(rs.getString("image_url"));
                product.setCategoryId(rs.getInt("category_id"));
                product.setCategoryName(rs.getString("category_name"));
                products.add(product);
            }
        }
        return products;
    }

    //Добавляет новый товар в базу данных.
      //Используется администратором для пополнения каталога.
    public boolean addProduct(String name, String description, double price, int quantity,
                              String imageUrl, int categoryId)
            throws SQLException, ClassNotFoundException {

        String sql = "INSERT INTO products (name, description, price, quantity, image_url, category_id) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, name);
            stmt.setString(2, description);
            stmt.setDouble(3, price);
            stmt.setInt(4, quantity);
            stmt.setString(5, imageUrl);
            stmt.setInt(6, categoryId);

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        }
    }

    //Обновляет информацию о существующем товаре.
    public boolean updateProduct(Product product) throws SQLException, ClassNotFoundException {
        String sql = "UPDATE products SET name = ?, description = ?, price = ?, quantity = ?, " +
                "image_url = ?, category_id = ? WHERE id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, product.getName());
            stmt.setString(2, product.getDescription());
            stmt.setDouble(3, product.getPrice());
            stmt.setInt(4, product.getQuantity());
            stmt.setString(5, product.getImageUrl());
            stmt.setInt(6, product.getCategoryId());
            stmt.setInt(7, product.getId());

            return stmt.executeUpdate() > 0;
        }
    }

     //Удаляет товар из базы данных.
    public boolean deleteProduct(int productId) throws SQLException, ClassNotFoundException {
        String checkSql = "SELECT COUNT(*) FROM order_items WHERE product_id = ?";
        String deleteSql = "DELETE FROM products WHERE id = ?";

        try (Connection conn = getConnection();
             PreparedStatement checkStmt = conn.prepareStatement(checkSql)) {

            checkStmt.setInt(1, productId);
            ResultSet rs = checkStmt.executeQuery();

            if (rs.next() && rs.getInt(1) > 0) {
                return false;
            }

            PreparedStatement deleteStmt = conn.prepareStatement(deleteSql);
            deleteStmt.setInt(1, productId);
            return deleteStmt.executeUpdate() > 0;
        }
    }

    //Добавляет товар в корзину пользователя.
     //Если товар уже есть в корзине, увеличивает его количество.
    public boolean addToCart(int userId, int productId, int quantity) throws SQLException, ClassNotFoundException {
        String checkSql = "SELECT id, quantity FROM cart WHERE user_id = ? AND product_id = ?";
        String insertSql = "INSERT INTO cart (user_id, product_id, quantity) VALUES (?, ?, ?)";
        String updateSql = "UPDATE cart SET quantity = quantity + ? WHERE user_id = ? AND product_id = ?";

        try (Connection conn = getConnection()) {
            PreparedStatement checkStmt = conn.prepareStatement(checkSql);
            checkStmt.setInt(1, userId);
            checkStmt.setInt(2, productId);
            ResultSet rs = checkStmt.executeQuery();

            if (rs.next()) {
                PreparedStatement updateStmt = conn.prepareStatement(updateSql);
                updateStmt.setInt(1, quantity);
                updateStmt.setInt(2, userId);
                updateStmt.setInt(3, productId);
                return updateStmt.executeUpdate() > 0;
            } else {
                PreparedStatement insertStmt = conn.prepareStatement(insertSql);
                insertStmt.setInt(1, userId);
                insertStmt.setInt(2, productId);
                insertStmt.setInt(3, quantity);
                return insertStmt.executeUpdate() > 0;
            }
        }
    }

    //Получает все товары из корзины пользователя с полной информацией о товарах.
    public ObservableList<CartItem> getCartItems(int userId) throws SQLException, ClassNotFoundException {
        ObservableList<CartItem> cartItems = javafx.collections.FXCollections.observableArrayList();
        String sql = "SELECT c.id, c.product_id, c.quantity, p.name, p.price, p.image_url, p.description, " +
                "c2.name as category_name " +
                "FROM cart c JOIN products p ON c.product_id = p.id " +
                "LEFT JOIN categories c2 ON p.category_id = c2.id " +
                "WHERE c.user_id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Product product = new Product();
                product.setId(rs.getInt("product_id"));
                product.setName(rs.getString("name"));
                product.setPrice(rs.getDouble("price"));
                product.setImageUrl(rs.getString("image_url"));
                product.setDescription(rs.getString("description"));
                product.setCategoryName(rs.getString("category_name"));

                CartItem cartItem = new CartItem(
                        rs.getInt("id"),
                        userId,
                        rs.getInt("product_id"),
                        rs.getInt("quantity"),
                        product
                );
                cartItems.add(cartItem);
            }
        }
        return cartItems;
    }

    //Рассчитывает общую стоимость корзины пользователя.
     //Применяет скидку 10% если общая сумма превышает 10,000.
    public double calculateCartTotal(int userId) throws SQLException, ClassNotFoundException {
        ObservableList<CartItem> cartItems = getCartItems(userId);
        double total = 0;

        for (CartItem item : cartItems) {
            total += item.getProduct().getPrice() * item.getQuantity();
        }

        if (total > 10000) {
            total *= 0.9; // 10% скидка
        }

        return total;
    }

    //Создает заказ на основе товаров в корзине пользователя.
     //Проверяет наличие товаров, создает заказ, обновляет остатки товаров и очищает корзину.
    public boolean createOrder(int userId) throws SQLException, ClassNotFoundException {
        ObservableList<CartItem> cartItems = getCartItems(userId);
        if (cartItems.isEmpty()) return false;
        for (CartItem item : cartItems) {
            try {
                String checkQuantitySql = "SELECT quantity FROM products WHERE id = ?";
                try (Connection conn = getConnection();
                     PreparedStatement checkStmt = conn.prepareStatement(checkQuantitySql)) {

                    checkStmt.setInt(1, item.getProductId());
                    ResultSet rs = checkStmt.executeQuery();

                    if (rs.next()) {
                        int availableQuantity = rs.getInt("quantity");
                        if (availableQuantity < item.getQuantity()) {
                            throw new SQLException("Недостаточно товара: " + item.getProduct().getName() +
                                    ". Доступно: " + availableQuantity + ", запрошено: " + item.getQuantity());
                        }
                    }
                }
            } catch (Exception e) {
                System.out.println("Quantity check error: " + e.getMessage());
                return false;
            }
        }

        double total = calculateCartTotal(userId);
        String orderSql = "INSERT INTO orders (user_id, total_amount, status) VALUES (?, ?, 'PENDING')";
        String orderItemsSql = "INSERT INTO order_items (order_id, product_id, quantity, price) VALUES (?, ?, ?, ?)";
        String updateProductSql = "UPDATE products SET quantity = quantity - ? WHERE id = ?";
        String clearCartSql = "DELETE FROM cart WHERE user_id = ?";

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);

            PreparedStatement orderStmt = conn.prepareStatement(orderSql, Statement.RETURN_GENERATED_KEYS);
            orderStmt.setInt(1, userId);
            orderStmt.setDouble(2, total);
            orderStmt.executeUpdate();

            ResultSet rs = orderStmt.getGeneratedKeys();
            int orderId = rs.next() ? rs.getInt(1) : 0;

            PreparedStatement itemsStmt = conn.prepareStatement(orderItemsSql);
            PreparedStatement updateStmt = conn.prepareStatement(updateProductSql);

            for (CartItem item : cartItems) {
                itemsStmt.setInt(1, orderId);
                itemsStmt.setInt(2, item.getProductId());
                itemsStmt.setInt(3, item.getQuantity());
                itemsStmt.setDouble(4, item.getProduct().getPrice());
                itemsStmt.addBatch();

                updateStmt.setInt(1, item.getQuantity());
                updateStmt.setInt(2, item.getProductId());
                updateStmt.addBatch();
            }

            itemsStmt.executeBatch();
            updateStmt.executeBatch();

            PreparedStatement clearStmt = conn.prepareStatement(clearCartSql);
            clearStmt.setInt(1, userId);
            clearStmt.executeUpdate();

            conn.commit();
            return true;

        } catch (SQLException e) {
            System.out.println("Order creation error: " + e.getMessage());
            return false;
        }
    }

    //Удаляет товар из корзины пользователя.
    public boolean removeFromCart(int cartItemId) throws SQLException, ClassNotFoundException {
        String sql = "DELETE FROM cart WHERE id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, cartItemId);
            return stmt.executeUpdate() > 0;
        }
    }

    //Обновляет количество товара в корзине.
    public boolean updateCartItemQuantity(int cartItemId, int newQuantity) throws SQLException, ClassNotFoundException {
        String sql = "UPDATE cart SET quantity = ? WHERE id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, newQuantity);
            stmt.setInt(2, cartItemId);
            return stmt.executeUpdate() > 0;
        }
    }

    //Получает список всех пользователей системы с информацией о ролях.
    //Используется в административном интерфейсе.
    public ObservableList<User> getAllUsers() throws SQLException, ClassNotFoundException {
        ObservableList<User> users = javafx.collections.FXCollections.observableArrayList();
        String sql = "SELECT u.id, u.last_name, u.first_name, u.middle_name, u.login, " +
                "u.role_id, r.role_name, u.is_blocked, u.failed_login_attempts, u.phone " +
                "FROM users u JOIN roles r ON u.role_id = r.id " +
                "ORDER BY u.last_name, u.first_name";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                User user = new User(
                        rs.getInt("id"),
                        rs.getString("login"),
                        "", // Пустой пароль, так как он не нужен для отображения
                        rs.getString("last_name"),
                        rs.getString("first_name"),
                        rs.getString("middle_name"),
                        rs.getString("phone"),
                        rs.getInt("role_id")
                );
                user.setRoleName(rs.getString("role_name"));
                user.setBlocked(rs.getBoolean("is_blocked"));
                user.setFailedLoginAttempts(rs.getInt("failed_login_attempts"));
                users.add(user);
            }
        }
        return users;
    }

    //Переводит статус заказа с английского на русский для отображения в интерфейсе.
    public String translateOrderStatus(String status) {
        if (status == null) return "";

        switch (status.toUpperCase()) {
            case "PENDING": return "В ожидании";
            case "COMPLETED": return "Выполнен";
            case "CANCELLED": return "Отменен";
            default: return status;
        }
    }

     //Блокирует пользователя по ID.
     //Используется администратором
    public boolean blockUser(int userId) throws SQLException, ClassNotFoundException {
        String sql = "UPDATE users SET is_blocked = TRUE WHERE id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            return stmt.executeUpdate() > 0;
        }
    }

    //Разблокирует пользователя по ID и сбрасывает счетчик неудачных попыток входа.
    public boolean unblockUser(int userId) throws SQLException, ClassNotFoundException {
        String sql = "UPDATE users SET is_blocked = FALSE, failed_login_attempts = 0 WHERE id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            int rowsAffected = stmt.executeUpdate();

            if (rowsAffected > 0) {
                logLoginAttempt(userId, "UNBLOCKED", getClientIP());
            }

            return rowsAffected > 0;
        }
    }

     //Получает историю входов пользователей
     // Используется для мониторинга безопасности системы.
    public ObservableList<LoginHistory> getLoginHistory() throws SQLException, ClassNotFoundException {
        ObservableList<LoginHistory> history = javafx.collections.FXCollections.observableArrayList();
        String sql = "SELECT lh.id, lh.user_id, " +
                "CASE " +
                "   WHEN u.id IS NOT NULL THEN u.last_name || ' ' || u.first_name || ' (' || u.login || ')' " +
                "   ELSE 'Неизвестный пользователь' " +
                "END as user_name, " +
                "lh.login_time, lh.status, lh.ip_address " +
                "FROM login_history lh " +
                "LEFT JOIN users u ON lh.user_id = u.id " +
                "ORDER BY lh.login_time DESC LIMIT 100";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                String status = rs.getString("status");
                String statusInRussian = getStatusInRussian(status);

                LoginHistory loginHistory = new LoginHistory(
                        rs.getInt("id"),
                        rs.getInt("user_id"),
                        rs.getString("user_name"),
                        rs.getTimestamp("login_time").toLocalDateTime(),
                        statusInRussian,
                        rs.getString("ip_address")
                );
                history.add(loginHistory);
            }
        }
        return history;
    }

    //Переводит статус входа с английского на русский.
    public String getStatusInRussian(String status) {
        switch (status) {
            case "SUCCESS": return "Успешно";
            case "FAILED_PASSWORD": return "Неверный пароль";
            case "BLOCKED": return "Заблокирован";
            case "BLOCKED_AUTO": return "Заблокирован (авто)";
            case "USER_NOT_FOUND": return "Пользователь не найден";
            case "REGISTERED": return "Зарегистрирован";
            case "UNBLOCKED": return "Разблокирован";
            default: return status;
        }
    }

    //Получает все заказы из системы с информацией о клиентах.
     //Используется в административном интерфейсе.
    public ObservableList<Order> getOrders() throws SQLException, ClassNotFoundException {
        ObservableList<Order> orders = javafx.collections.FXCollections.observableArrayList();
        String sql = "SELECT o.id, o.user_id, o.total_amount, o.status, o.order_date, " +
                "u.last_name, u.first_name, u.middle_name " +
                "FROM orders o JOIN users u ON o.user_id = u.id ORDER BY o.order_date DESC";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                Order order = new Order();
                order.setId(rs.getInt("id"));
                order.setCustomerId(rs.getInt("user_id"));
                order.setTotalAmount(rs.getDouble("total_amount"));
                order.setStatus(rs.getString("status"));
                order.setOrderDate(rs.getTimestamp("order_date").toLocalDateTime());
                order.setCustomerName(rs.getString("last_name") + " " +
                        rs.getString("first_name") + " " +
                        (rs.getString("middle_name") != null ? rs.getString("middle_name") : ""));
                orders.add(order);
            }
        }
        return orders;
    }

    //Логирует попытку входа в систему.
    private void logLoginAttempt(int userId, String status, String ipAddress) throws SQLException, ClassNotFoundException {
        String sql = "INSERT INTO login_history (user_id, status, ip_address) VALUES (?, ?, ?)";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            if (userId == -1) {
                stmt.setNull(1, java.sql.Types.INTEGER);
            } else {
                stmt.setInt(1, userId);
            }
            stmt.setString(2, status);
            stmt.setString(3, ipAddress);
            stmt.executeUpdate();
        }
    }

    //Увеличивает счетчик неудачных попыток входа для пользователя.
    private void incrementFailedAttempts(int userId) throws SQLException, ClassNotFoundException {
        String sql = "UPDATE users SET failed_login_attempts = failed_login_attempts + 1, last_failed_login = ? WHERE id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            stmt.setInt(2, userId);
            stmt.executeUpdate();
        }
    }

    //Сбрасывает счетчик неудачных попыток входа для пользователя.
     //Используется при успешном входе.
    private void resetFailedAttempts(int userId) throws SQLException, ClassNotFoundException {
        String sql = "UPDATE users SET failed_login_attempts = 0, last_failed_login = NULL WHERE id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            stmt.executeUpdate();
        }
    }

    //Проверяет существование пользователя с указанным логином.
    public boolean userExists(String login) throws SQLException, ClassNotFoundException {
        String sql = "SELECT COUNT(*) as count FROM users WHERE login = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, login);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt("count") > 0;
            }
            return false;
        }
    }

    //Получает статус пользователя (заблокирован/активен и количество неудачных попыток).
    public String getUserStatus(String username) throws SQLException, ClassNotFoundException {
        String sql = "SELECT is_blocked, failed_login_attempts FROM users WHERE login = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, username);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                boolean isBlocked = rs.getBoolean("is_blocked");
                int failedAttempts = rs.getInt("failed_login_attempts");

                if (isBlocked) {
                    return "Заблокирован (3 неудачные попытки)";
                } else {
                    return "Активен (неудачных попыток: " + failedAttempts + "/3)";
                }
            }
            return "Пользователь не найден";
        }
    }

    //Возвращает IP-адрес клиента

    private String getClientIP() {
        return "127.0.0.1";
    }

    //Закрывает соединение с базой данных, если оно открыто.
    public void closeConnection() throws SQLException {
        if (dbConn != null && !dbConn.isClosed()) {
            dbConn.close();
            System.out.println("Соединение с БД закрыто");
        }
    }

    //Проверяет существование пользователя с указанным номером паспорта.
    public boolean passportExists(String passportNumber) throws SQLException, ClassNotFoundException {
        String sql = "SELECT COUNT(*) as count FROM users WHERE passport_number = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, passportNumber);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt("count") > 0;
            }
            return false;
        }
    }

    //КАТЕГОРИИ

    //Получает список всех категорий товаров.
    public ObservableList<Category> getCategories() throws SQLException, ClassNotFoundException {
        ObservableList<Category> categories = javafx.collections.FXCollections.observableArrayList();
        String sql = "SELECT id, name, description FROM categories ORDER BY name";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                String categoryName = rs.getString("name");
                String russianName = translateCategoryToRussian(categoryName);
                Category category = new Category(
                        rs.getInt("id"),
                        categoryName,
                        rs.getString("description"),
                        russianName
                );
                categories.add(category);
            }
        }
        return categories;
    }

    //Переводит название категории с английского на русский.
    public String translateCategoryToRussian(String englishName) {
        if (englishName == null) return "";

        String lowerName = englishName.toLowerCase();

        if (lowerName.contains("guitar")) return "Гитары";
        if (lowerName.contains("keyboard") || lowerName.contains("piano")) return "Клавишные";
        if (lowerName.contains("drum") || lowerName.contains("percussion")) return "Ударные";
        if (lowerName.contains("string")) return "Струнные";
        if (lowerName.contains("wind") || lowerName.contains("brass") || lowerName.contains("woodwind")) return "Духовые";
        if (lowerName.contains("amplifier") || lowerName.contains("amp")) return "Усилители";
        if (lowerName.contains("accessory") || lowerName.contains("strings") || lowerName.contains("pick")) return "Аксессуары";

        return englishName;
    }

    //Получает идентификатор категорий на их русские названия.
    public Map<Integer, String> getCategoryRussianNames() throws SQLException, ClassNotFoundException {
        Map<Integer, String> categoryMap = new HashMap<>();
        String sql = "SELECT id, name FROM categories";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                int id = rs.getInt("id");
                String englishName = rs.getString("name");
                String russianName = translateCategoryToRussian(englishName);
                categoryMap.put(id, russianName);
            }
        }
        return categoryMap;
    }

    //Получает товары в заказе.

    public ObservableList<OrderItem> getOrderItems(int orderId) throws SQLException, ClassNotFoundException {
        ObservableList<OrderItem> items = javafx.collections.FXCollections.observableArrayList();
        String sql = "SELECT oi.id, oi.order_id, oi.product_id, p.name as product_name, " +
                "oi.quantity, oi.price as price_at_purchase " +
                "FROM order_items oi " +
                "JOIN products p ON oi.product_id = p.id " +
                "WHERE oi.order_id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, orderId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                OrderItem item = new OrderItem(
                        rs.getInt("id"),
                        rs.getInt("order_id"),
                        rs.getInt("product_id"),
                        rs.getString("product_name"),
                        rs.getInt("quantity"),
                        rs.getDouble("price_at_purchase")
                );
                items.add(item);
            }
        }
        return items;
    }

    //Получает заказы конкретного пользователя.
    public ObservableList<Order> getUserOrders(int userId) throws SQLException, ClassNotFoundException {
        ObservableList<Order> orders = javafx.collections.FXCollections.observableArrayList();
        String sql = "SELECT o.id, o.user_id, o.order_date, o.total_amount, o.status, " +
                "u.last_name, u.first_name, u.middle_name " +
                "FROM orders o " +
                "JOIN users u ON o.user_id = u.id " +
                "WHERE o.user_id = ? " +
                "ORDER BY o.order_date DESC";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            while (rs.next()) {
                Order order = new Order();
                order.setId(rs.getInt("id"));
                order.setCustomerId(rs.getInt("user_id"));
                order.setOrderDate(rs.getTimestamp("order_date").toLocalDateTime());
                order.setTotalAmount(rs.getDouble("total_amount"));
                order.setStatus(rs.getString("status"));
                order.setCustomerName(
                        rs.getString("last_name") + " " +
                                rs.getString("first_name") + " " +
                                (rs.getString("middle_name") != null ? rs.getString("middle_name") : "")
                );
                orders.add(order);
            }
        }
        return orders;
    }

    //Получает идентификатор пользователя по логину.
    public int getUserIdByLogin(String login) throws SQLException, ClassNotFoundException {
        String sql = "SELECT id FROM users WHERE login = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, login);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt("id");
            }
            return -1;
        }
    }

    //Получает полную информацию о пользователе по ID.
    public User getUserById(int userId) throws SQLException, ClassNotFoundException {
        String sql = "SELECT u.id, u.last_name, u.first_name, u.middle_name, u.login, " +
                "u.role_id, r.role_name, u.is_blocked, u.failed_login_attempts, u.phone, " +
                "u.full_name, u.birth_date, u.email, u.inn, u.passport_number " +
                "FROM users u JOIN roles r ON u.role_id = r.id WHERE u.id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                User user = new User(
                        rs.getInt("id"),
                        rs.getString("login"),
                        "", // Пустой пароль для безопасности
                        rs.getString("last_name"),
                        rs.getString("first_name"),
                        rs.getString("middle_name"),
                        rs.getString("phone"),
                        rs.getInt("role_id")
                );

                user.setRoleName(rs.getString("role_name"));
                user.setBlocked(rs.getBoolean("is_blocked"));
                user.setFailedLoginAttempts(rs.getInt("failed_login_attempts"));

                user.setFullName(rs.getString("full_name"));

                java.sql.Date birthDate = rs.getDate("birth_date");
                if (birthDate != null) {
                    user.setBirthDate(birthDate.toLocalDate());
                }

                user.setEmail(rs.getString("email"));
                user.setInn(rs.getString("inn"));
                user.setPassportNumber(rs.getString("passport_number"));

                return user;
            }
        }
        return null;
    }

    //Обновляет информацию о пользователе.
    public boolean updateUser(int userId, String firstName, String lastName, String middleName, String phone)
            throws SQLException, ClassNotFoundException {
        String sql = "UPDATE users SET first_name = ?, last_name = ?, middle_name = ?, phone = ? WHERE id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, firstName);
            stmt.setString(2, lastName);
            stmt.setString(3, middleName != null ? middleName : "");
            stmt.setString(4, phone != null ? phone : "");
            stmt.setInt(5, userId);

            return stmt.executeUpdate() > 0;
        }
    }

    //Обновляет статус заказа.
    public boolean updateOrderStatus(int orderId, String newStatus) throws SQLException, ClassNotFoundException {
        String sql = "UPDATE orders SET status = ? WHERE id = ?";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, newStatus);
            stmt.setInt(2, orderId);

            return stmt.executeUpdate() > 0;
        }
    }

    //получает количество товаров с низким запасом (меньше 5 единиц).
    public int getLowStockProductsCount() throws SQLException, ClassNotFoundException {
        String sql = "SELECT COUNT(*) as count FROM products WHERE quantity < 5";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            if (rs.next()) {
                return rs.getInt("count");
            }
            return 0;
        }
    }

    //Получает общую выручку от выполненных заказов.
    public double getTotalRevenue() throws SQLException, ClassNotFoundException {
        String sql = "SELECT COALESCE(SUM(total_amount), 0) as total FROM orders WHERE status = 'COMPLETED'";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            if (rs.next()) {
                return rs.getDouble("total");
            }
            return 0;
        }
    }

    //Получает количество заблокированных пользователей.
    public int getBlockedUsersCount() throws SQLException, ClassNotFoundException {
        String sql = "SELECT COUNT(*) as count FROM users WHERE is_blocked = TRUE";

        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            if (rs.next()) {
                return rs.getInt("count");
            }
            return 0;
        }
    }
}