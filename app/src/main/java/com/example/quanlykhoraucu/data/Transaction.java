package com.example.quanlykhoraucu.data;

public class Transaction {
    public String id;
    public String productId;
    public String type; // "NHAP" hoặc "XUAT"
    public int quantity;
    public double price;
    public long timestamp;

    // 👇 1. THÊM BIẾN NÀY
    public String userName;

    // Constructor rỗng (Bắt buộc cho Firebase)
    public Transaction() {
    }

    // 👇 2. CẬP NHẬT CONSTRUCTOR NÀY (Thêm String userName vào cuối)
    public Transaction(String productId, String type, int quantity, double price, long timestamp, String userName) {
        this.productId = productId;
        this.type = type;
        this.quantity = quantity;
        this.price = price;
        this.timestamp = timestamp;
        this.userName = userName; // Gán giá trị
    }
}