package org.example.music_store;

public class Role {
    private int id;
    private String roleName;

    public Role(int id, String roleName) {
        this.id = id;
        this.roleName = roleName;
    }

    //возвращает значение приватного поля id
    public int getId() { return id; }
    // Назначение устанавливает новое значение для приватного поля id
    public void setId(int id) { this.id = id; }
    //возвращает значение приватного поля roleName
    public String getRoleName() { return roleName; }
    //устанавливает новое значение для приватного поля roleName
    public void setRoleName(String roleName) { this.roleName = roleName; }
}