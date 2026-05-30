package org.example.music_store;

public class DatabaseConfig {

    private String host;
    private String port;
    private String dbName;
    private String username;
    private String password;

    public DatabaseConfig() {
        this.host = "localhost";
        this.port = "5434";
        this.dbName = "music_store";
        this.username = "postgres";
        this.password = ""; // Внимание: в production среде пароль должен быть защищен!
    }

    public DatabaseConfig(String host, String port, String dbName, String username, String password) {
        this.host = host;
        this.port = port;
        this.dbName = dbName;
        this.username = username;
        this.password = password;
    }


    //Возвращает хост сервера базы данных.
    public String getHost() { return host; }

    //Устанавливает хост сервера базы данных.
    public void setHost(String host) { this.host = host; }

    //Возвращает порт сервера базы данных.

    public String getPort() { return port; }

    //Устанавливает порт сервера базы данных.
    public void setPort(String port) { this.port = port; }

    //Возвращает имя базы данных.
    public String getDbName() { return dbName; }

    //Устанавливает имя базы данных.

    public void setDbName(String dbName) { this.dbName = dbName; }

    //Возвращает имя пользователя для подключения к БД.
    public String getUsername() { return username; }

    //Устанавливает имя пользователя для подключения к БД.
    public void setUsername(String username) { this.username = username; }

    //Возвращает пароль для подключения к БД
    public String getPassword() { return password; }

    //Устанавливает пароль для подключения к БД.
    public void setPassword(String password) { this.password = password; }

    //Формирует строку подключения
    public String getConnectionString() {
        return "jdbc:postgresql://" + host + ":" + port + "/" + dbName + "?currentSchema=public";
    }
}