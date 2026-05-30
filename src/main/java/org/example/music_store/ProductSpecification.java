package org.example.music_store;

public class ProductSpecification {
    private int id;
    private int productId;
    private String attributeName;
    private String attributeValue;

    public ProductSpecification() {}

    //создает характеристику со всеми значениями
    public ProductSpecification(int id, int productId, String attributeName, String attributeValue) {
        this.id = id;
        this.productId = productId;
        this.attributeName = attributeName;
        this.attributeValue = attributeValue;
    }

    //возвращает уникальный идентификатор характеристики
    public int getId() { return id; }
    //устанавливает уникальный идентификатор характеристики
    public void setId(int id) { this.id = id; }

    // возвращает ID связанного товара
    public int getProductId() { return productId; }
    // устанавливает связь с товаром
    public void setProductId(int productId) { this.productId = productId; }

    // возвращает название характеристики
    public String getAttributeName() { return attributeName; }
    //устанавливает название характеристики
    public void setAttributeName(String attributeName) { this.attributeName = attributeName; }

    //возвращает значение характеристики
    public String getAttributeValue() { return attributeValue; }
    //устанавливает значение характеристики
    public void setAttributeValue(String attributeValue) { this.attributeValue = attributeValue; }
}