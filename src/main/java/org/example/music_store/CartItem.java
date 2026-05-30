package org.example.music_store;

public class CartItem {
    private int id;
    private int userId;
    private int productId;
    private int quantity;
    private Product product;

    public CartItem(int id, int userId, int productId, int quantity, Product product) {
        this.id = id;
        this.userId = userId;
        this.productId = productId;
        this.quantity = quantity;
        this.product = product;
    }
    //Возвращает уникальный идентификатор записи в корзине.
    public int getId() { return id; }
    //Устанавливает уникальный идентификатор записи в корзине.
    public void setId(int id) { this.id = id; }
    //Возвращает идентификатор пользователя, которому принадлежит корзина.
    public int getUserId() { return userId; }
    //Устанавливает идентификатор пользователя-владельца корзины.
    public void setUserId(int userId) { this.userId = userId; }
    //Возвращает идентификатор товара, находящегося в корзине.
    public int getProductId() { return productId; }
    //Устанавливает идентификатор товара в корзине.
    public void setProductId(int productId) { this.productId = productId; }
    //Возвращает количество данного товара в корзине.
    public int getQuantity() { return quantity; }
    //Устанавливает количество товара в корзине.
    public void setQuantity(int quantity) { this.quantity = quantity; }
    //Возвращает полный объект товара со всей информацией.
    public Product getProduct() { return product; }
    //Устанавливает объект товара для этой записи в корзине.
    public void setProduct(Product product) { this.product = product; }
}