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

public class AdminProfileController {

    @FXML private Label userNameLabel;
    @FXML private Label userRoleLabel;
    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, Integer> userIdColumn;
    @FXML private TableColumn<User, String> userLoginColumn;
    @FXML private TableColumn<User, String> userNameColumn;
    @FXML private TableColumn<User, String> userRoleColumn;
    @FXML private TableColumn<User, String> userStatusColumn;
    @FXML private TableColumn<User, Void> userActionsColumn;

    @FXML private Button backButton;
    @FXML private Button logoutButton;
    @FXML private Button refreshButton;
    @FXML private Button blockUserButton;
    @FXML private Button unblockUserButton;

    private DbConnection db = new DbConnection();
    private String currentUsername;
    private int currentUserId;

    @FXML
    private void initialize() {
        setupTable(); // Настройка столбцов таблицы пользователей
        setupEventHandlers(); // Настройка обработчиков событий для кнопок
    }

    //Устанавливает информацию о текущем пользователе (администраторе)
     // и загружает список всех пользователей
    public void setUserInfo(String username, int userId) {
        this.currentUsername = username;
        this.currentUserId = userId;
        userNameLabel.setText(username);
        userRoleLabel.setText("Администратор");
        loadUsers();
    }

    //Настраивает столбцы таблицы пользователей:
    //  Определяет, какие данные из объекта User отображать в каждом столбце
    private void setupTable() {
        userIdColumn.setCellValueFactory(new PropertyValueFactory<>("id"));
        userLoginColumn.setCellValueFactory(new PropertyValueFactory<>("login"));
        userNameColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().getLastName() + " " + cellData.getValue().getFirstName()
                ));

        userRoleColumn.setCellValueFactory(new PropertyValueFactory<>("roleName"));
        userStatusColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().isBlocked() ? "Заблокирован" : "Активен"
                ));

        //Настройка столбца действий: добавляет кнопку "Просмотр" для каждого пользователя
        // При нажатии открывает детальную информацию о пользователе
        userActionsColumn.setCellFactory(col -> new TableCell<User, Void>() {
            private final Button viewButton = new Button("Просмотр");

            {
                viewButton.setOnAction(e -> {
                    User user = getTableView().getItems().get(getIndex());
                    viewUserDetails(user);
                });
            }

            //Метод обновления ячейки таблицы
             // Определяет, отображать ли кнопку в текущей строке
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : viewButton);
            }
        });
    }

    //Настраивает обработчики событий для всех кнопок интерфейса
    //Каждой кнопке назначается соответствующий метод-обработчик
    private void setupEventHandlers() {
        backButton.setOnAction(e -> goBack());
        logoutButton.setOnAction(e -> logout());
        refreshButton.setOnAction(e -> loadUsers());
        blockUserButton.setOnAction(e -> blockSelectedUser());
        unblockUserButton.setOnAction(e -> unblockSelectedUser());
    }

    //Загружает список всех пользователей из базы данных и отображает их в таблице
    private void loadUsers() {
        try {
            List<User> users = db.getAllUsers();
            usersTable.setItems(FXCollections.observableArrayList(users));
        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось загрузить пользователей");
        }
    }

    //Отображает детальную информацию о выбранном пользователе в диалоговом окне
     // Показывает основную информацию и количество заказов пользователя
    private void viewUserDetails(User user) {
        try {
            List<Order> userOrders = db.getUserOrders(user.getId());
            Dialog<Void> dialog = new Dialog<>();
            dialog.setTitle("Детальная информация о пользователе");
            dialog.setHeaderText("Пользователь: " + user.getLogin());

            VBox content = new VBox(10);
            content.setPadding(new javafx.geometry.Insets(10));

            Label infoLabel = new Label(
                    "ФИО: " + user.getLastName() + " " + user.getFirstName() +
                            (user.getMiddleName() != null ? " " + user.getMiddleName() : "") + "\n" +
                            "Логин: " + user.getLogin() + "\n" +
                            "Телефон: " + (user.getPhone() != null ? user.getPhone() : "Не указан") + "\n" +
                            "Роль: " + user.getRoleName() + "\n" +
                            "Статус: " + (user.isBlocked() ? "Заблокирован" : "Активен") + "\n" +
                            "Заказов: " + userOrders.size()
            );
            content.getChildren().add(infoLabel);
            dialog.getDialogPane().setContent(content);
            dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        } catch (Exception e) {
            showAlert("Ошибка", "Не удалось загрузить детали пользователя");
        }
    }

    //Блокирует выбранного пользователя
    // Не позволяет заблокировать самого себя
    // Запрашивает подтверждение перед блокировкой
    private void blockSelectedUser() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected != null && selected.getId() != currentUserId) {
            // Создание диалога подтверждения
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Подтверждение блокировки");
            confirm.setHeaderText("Блокировка пользователя");
            confirm.setContentText("Заблокировать пользователя: " + selected.getLogin() + "?");
            confirm.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    try {
                        db.blockUser(selected.getId());
                        loadUsers();
                        showAlert("Успех", "Пользователь заблокирован");
                    } catch (Exception ex) {
                        showAlert("Ошибка", "Не удалось заблокировать пользователя");
                    }
                }
            });
        } else if (selected != null && selected.getId() == currentUserId) {
            showAlert("Ошибка", "Нельзя заблокировать самого себя");
        }
    }

    //Разблокирует выбранного пользователя
    //  Запрашивает подтверждение перед разблокировкой
    private void unblockSelectedUser() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Подтверждение разблокировки");
            confirm.setHeaderText("Разблокировка пользователя");
            confirm.setContentText("Разблокировать пользователя: " + selected.getLogin() + "?");
            confirm.showAndWait().ifPresent(response -> {
                if (response == ButtonType.OK) {
                    try {
                        db.unblockUser(selected.getId());
                        loadUsers();
                        showAlert("Успех", "Пользователь разблокирован");
                    } catch (Exception ex) {
                        showAlert("Ошибка", "Не удалось разблокировать пользователя");
                    }
                }
            });
        }
    }

    //Возвращает пользователя в главное меню администратора
     //Загружает и отображает admin-view.fxml
    private void goBack() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("admin-view.fxml"));
            Parent root = loader.load();

            AdminController controller = loader.getController();
            controller.setUsername(currentUsername);

            Stage stage = (Stage) backButton.getScene().getWindow();
            stage.setScene(new Scene(root, 1100, 800));
            stage.setTitle("Music Store - Панель администратора");

        } catch (IOException e) {
            showAlert("Ошибка", "Не удалось вернуться на предыдущую страницу");
            e.printStackTrace();
        }
    }

    //Выполняет выход из системы
    // Возвращает пользователя на экран авторизации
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