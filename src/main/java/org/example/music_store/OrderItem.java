package org.example.music_store;

public class OrderItem {
    private int id;
    private int orderId;
    private int productId;
    private String productName;
    private int quantity;
    private double priceAtPurchase;

    public OrderItem() {}

    public OrderItem(int id, int orderId, int productId, String productName, int quantity, double priceAtPurchase) {
        this.id = id;
        this.orderId = orderId;
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.priceAtPurchase = priceAtPurchase;
    }

    //возвращает уникальный идентификатор позиции
    public int getId() { return id; }
    //устанавливает уникальный идентификатор позиции
    public void setId(int id) { this.id = id; }

    //возвращает ID заказа, к которому принадлежит позиция
    public int getOrderId() { return orderId; }
    //устанавливает связь с заказом
    public void setOrderId(int orderId) { this.orderId = orderId; }
    //возвращает идентификатор товара
    public int getProductId() { return productId; }
    //устанавливает идентификатор товара
    public void setProductId(int productId) { this.productId = productId; }
    //возвращает название товара
    public String getProductName() { return productName; }
    //устанавливает название товара
    public void setProductName(String productName) { this.productName = productName; }
    //возвращает количество товара в позиции
    public int getQuantity() { return quantity; }
    //устанавливает количество товара
    public void setQuantity(int quantity) { this.quantity = quantity; }
    //возвращает цену товара на момент покупки
    public double getPriceAtPurchase() { return priceAtPurchase; }
    //устанавливает цену товара (фиксирует историческую цену)
    public void setPriceAtPurchase(double priceAtPurchase) { this.priceAtPurchase = priceAtPurchase; }
    // Метод для расчета общей стоимости позиции
    // Возвращает общую сумму за данный товар в позиции
    public double getItemTotal() {
        return quantity * priceAtPurchase;
    }
}