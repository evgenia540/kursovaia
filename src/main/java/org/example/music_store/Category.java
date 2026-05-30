package org.example.music_store;

public class Category {
    private int id;
    private String name;
    private String description;
    private Integer parentId;
    private String parentName;
    private int level;
    private String russianName;

    public Category(int id, String name, String description) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.level = 0;
    }

    //Конструктор для создания категории с русским названием.
    public Category(int id, String name, String description, String russianName) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.russianName = russianName;
        this.level = 0;
    }

    public Category(int id, String name, String description, Integer parentId, String parentName, int level) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.parentId = parentId;
        this.parentName = parentName;
        this.level = level;
    }


    //Возвращает уникальный идентификатор категории.
    public int getId() { return id; }
    //Устанавливает уникальный идентификатор категории.
    public void setId(int id) { this.id = id; }
    //Возвращает название категории.
    public String getName() { return name; }
    //Устанавливает название категории.
    public void setName(String name) { this.name = name; }
    //Возвращает описание категории.
    public String getDescription() { return description; }
    //Устанавливает описание категории.
    public void setDescription(String description) { this.description = description; }
    //Возвращает ID родительской категории.
    public Integer getParentId() { return parentId; }
    //Устанавливает ID родительской категории.
    public void setParentId(Integer parentId) { this.parentId = parentId; }
    //Возвращает название родительской категории.
    public String getParentName() { return parentName; }
    //Устанавливает название родительской категории.
    public void setParentName(String parentName) { this.parentName = parentName; }
    //Возвращает уровень категории в иерархии.
    public int getLevel() { return level; }
    //Устанавливает уровень категории в иерархии.
    public void setLevel(int level) { this.level = level; }
    //Возвращает русское название категории для отображения пользователю.
    public String getRussianName() { return russianName; }
    //Устанавливает русское название категории.
    public void setRussianName(String russianName) { this.russianName = russianName; }
     //Возвращает русское название, если оно задано, иначе обычное название.

    @Override
    public String toString() {
        return russianName != null ? russianName : name;
    }

    //Возвращает полный путь к категории в иерархии.
    public String getFullPath() {
        if (parentName != null) {
            return parentName + " → " + name;
        }
        return name;
    }
}