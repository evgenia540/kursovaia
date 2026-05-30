package org.example.music_store;

import java.time.LocalDate;

public class User {
    private int id;
    private String login;
    private String password;
    private String lastName;
    private String firstName;
    private String middleName;
    private String phone;
    private int roleId;
    private String roleName;
    private boolean isBlocked;
    private int failedLoginAttempts;

    public User(int id, String login, String password, String lastName,
                String firstName, String middleName, String phone, int roleId) {
        this.id = id;
        this.login = login;
        this.password = password;
        this.lastName = lastName;
        this.firstName = firstName;
        this.middleName = middleName;
        this.phone = phone;
        this.roleId = roleId;
    }

    // возвращает уникальный идентификатор пользователя
    public int getId() { return id; }
    //устанавливает новый идентификатор пользователя
    public void setId(int id) { this.id = id; }
    //возвращает логин пользователя для аутентификации
    public String getLogin() { return login; }
    //изменяет логин пользователя
    public void setLogin(String login) { this.login = login; }
    //возвращает пароль пользователя
    public String getPassword() { return password; }
    //добовляет или изменяет пароль пользователя
    public void setPassword(String password) { this.password = password; }
    // возвращает фамилию пользователя
    public String getLastName() { return lastName; }
    //изменяет фамилию пользователя
    public void setLastName(String lastName) { this.lastName = lastName; }
    //возвращает имя пользователя
    public String getFirstName() { return firstName; }
    //изменяет имя пользователя
    public void setFirstName(String firstName) { this.firstName = firstName; }
    //возвращает отчество пользователя
    public String getMiddleName() { return middleName; }
    //изменяет отчество пользователя
    public void setMiddleName(String middleName) { this.middleName = middleName; }
    //возвращает контактный телефон пользователя
    public String getPhone() { return phone; }
    //изменяет телефон пользователя
    public void setPhone(String phone) { this.phone = phone; }
    //возвращает идентификатор роли пользователя
    public int getRoleId() { return roleId; }
    //изменяет роль пользователя по идентификатору
    public void setRoleId(int roleId) { this.roleId = roleId; }
    //возвращает название роли пользователя (например, "Администратор", "Покупатель")
    public String getRoleName() { return roleName; }
    //устанавливает название роли пользователя
    public void setRoleName(String roleName) { this.roleName = roleName; }
    // проверяет, заблокирован ли пользователь в системе
    // Возвращает: true - пользователь заблокирован, false - активен
    public boolean isBlocked() { return isBlocked; }
    //блокирует или разблокирует пользователя
    public void setBlocked(boolean blocked) { isBlocked = blocked; }
    //возвращает количество неудачных попыток входа
    public int getFailedLoginAttempts() { return failedLoginAttempts; }
    //устанавливает количество неудачных попыток входа
    public void setFailedLoginAttempts(int failedLoginAttempts) { this.failedLoginAttempts = failedLoginAttempts; }

    private String fullName;
    private LocalDate birthDate;
    private String email;
    private String inn;
    private String passportNumber;

    //возвращает полное имя пользователя (ФИО)
    public String getFullName() { return fullName; }
    // Назначение: устанавливает полное имя пользователя
    public void setFullName(String fullName) { this.fullName = fullName; }
    //возвращает дату рождения пользователя
    public LocalDate getBirthDate() { return birthDate; }
    //устанавливает дату рождения пользователя
    public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }
    //возвращает электронную почту пользователя
    public String getEmail() { return email; }
    //изменяет электронную почту пользователя
    public void setEmail(String email) { this.email = email; }
    //возвращает ИНН
    public String getInn() { return inn; }
    //устанавливает ИНН пользователя
    public void setInn(String inn) { this.inn = inn; }
    //возвращает номер паспорта пользователя
    public String getPassportNumber() { return passportNumber; }
    //устанавливает номер паспорта пользователя
    public void setPassportNumber(String passportNumber) { this.passportNumber = passportNumber; }
}