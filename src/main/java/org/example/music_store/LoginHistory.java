package org.example.music_store;

import java.time.LocalDateTime;

public class LoginHistory {

    private int id;
    private int userId;
    private String userName;
    private LocalDateTime loginTime;
    private String status;
    private String ipAddress;

    public LoginHistory(int id, int userId, String userName, LocalDateTime loginTime, String status, String ipAddress) {
        this.id = id;
        this.userId = userId;
        this.userName = userName;
        this.loginTime = loginTime;
        this.status = status;
        this.ipAddress = ipAddress;
    }
    //Возвращает уникальный идентификатор записи в истории.
    public int getId() {
        return id;
    }

    //Устанавливает уникальный идентификатор записи.
    public void setId(int id) {
        this.id = id;
    }

    //Возвращает идентификатор пользователя, связанного с записью.
    public int getUserId() {
        return userId;
    }
    //Устанавливает идентификатор пользователя.
    public void setUserId(int userId) {
        this.userId = userId;
    }

    //Возвращает имя пользователя для отображения.
    public String getUserName() {
        return userName;
    }

    //Устанавливает имя пользователя для отображения.

    public void setUserName(String userName) {
        this.userName = userName;
    }
    //Возвращает дату и время попытки входа.
    public LocalDateTime getLoginTime() {
        return loginTime;
    }
    //Устанавливает дату и время попытки входа.
    public void setLoginTime(LocalDateTime loginTime) {
        this.loginTime = loginTime;
    }
    //Возвращает статус попытки входа.
    public String getStatus() {
        return status;
    }
    //Устанавливает статус попытки входа.
    public void setStatus(String status) {
        this.status = status;
    }

    //Возвращает IP-адрес, с которого была выполнена попытка входа.
    public String getIpAddress() {
        return ipAddress;
    }

    //Устанавливает IP-адрес клиента.
    public void setIpAddress(String ipAddress) {
        this.ipAddress = ipAddress;
    }
}