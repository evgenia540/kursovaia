package org.example.music_store;

import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;

public class Order {
    private int id;
    private int customerId;
    private String customerName;
    private LocalDateTime orderDate;
    private double totalAmount;
    private String status;
    private List<OrderItem> items;

    public Order() {
        this.items = new ArrayList<>();
        this.orderDate = LocalDateTime.now();
    }

    //создает заказ с заданными значениями полей
    public Order(int id, int customerId, LocalDateTime orderDate, double totalAmount, String status) {
        this.id = id;
        this.customerId = customerId;
        this.orderDate = orderDate;
        this.totalAmount = totalAmount;
        this.status = status;
        this.items = new ArrayList<>();
    }

    //возвращает уникальный идентификатор заказа
    public int getId() { return id; }
    //устанавливает уникальный идентификатор заказа
    public void setId(int id) { this.id = id; }
    //возвращает идентификатор клиента, сделавшего заказ
    public int getCustomerId() { return customerId; }
    //устанавливает идентификатор клиента
    public void setCustomerId(int customerId) { this.customerId = customerId; }
    //возвращает имя клиента
    public String getCustomerName() { return customerName; }
    //устанавливает имя клиента
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    //возвращает дату и время создания заказа
    public LocalDateTime getOrderDate() { return orderDate; }
    //устанавливает дату и время заказа
    public void setOrderDate(LocalDateTime orderDate) { this.orderDate = orderDate; }
    //возвращает общую сумму заказа
    public double getTotalAmount() { return totalAmount; }
    //устанавливает общую сумму заказа
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }
    //возвращает текущий статус заказа
    public String getStatus() { return status; }
    //устанавливает статус заказа
    public void setStatus(String status) { this.status = status; }
    //возвращает список товаров в заказе
    public List<OrderItem> getItems() { return items; }
    //устанавливает список товаров заказа
    public void setItems(List<OrderItem> items) { this.items = items; }
    // Метод для добавления одного товара в заказ
    public void addItem(OrderItem item) {
        this.items.add(item);
    }
    // Метод для расчета общего количества товаров в заказе
    // Суммирует количество каждого товара
    public int getTotalItems() {
        return items.stream().mapToInt(OrderItem::getQuantity).sum();
    }
}