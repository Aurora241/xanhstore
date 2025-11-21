package com.example.quanlykhoraucu.data;

// Bạn có thể xóa hết các @Entity, @PrimaryKey của Room cũ đi, hoặc cứ để đó cũng không sao (nếu muốn dùng song song).
// Nhưng tốt nhất là xóa cho gọn nếu đã quyết tâm dùng Firebase.

public class Product {
    // Đổi id từ int sang String để chứa key của Firebase (ví dụ: "-N8a7s..."))
    public String id;
    public String name;
    public String category;
    public String unit;
    public double price;
    public double costPrice;
    public int inventoryQty;

    // 1. BẮT BUỘC: Constructor rỗng cho Firebase
    public Product() {
    }

    // 2. Constructor đầy đủ để mình dùng
    public Product(String id, String name, String category, String unit, double price, double costPrice, int inventoryQty) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.unit = unit;
        this.price = price;
        this.costPrice = costPrice;
        this.inventoryQty = inventoryQty;
    }

    // Có thể thêm constructor không ID nếu cần (khi tạo mới chưa có ID)
    public Product(String name, String category, String unit, double price, double costPrice, int inventoryQty) {
        this.name = name;
        this.category = category;
        this.unit = unit;
        this.price = price;
        this.costPrice = costPrice;
        this.inventoryQty = inventoryQty;
    }

    // ... Các getter/setter nếu bạn muốn giữ ...
    // Nhưng với Firebase, để public các biến như trên là tiện nhất.

    // Hàm tiện ích lấy tên (giữ lại từ code cũ để đỡ phải sửa nhiều chỗ)
    public String getName() { return name; }
    public int getInventoryQty() { return inventoryQty; }
    public String getUnit() { return unit; }
}