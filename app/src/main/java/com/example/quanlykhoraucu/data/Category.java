package com.example.quanlykhoraucu.data;

public class Category {
    public String id;
    public String name;

    // --- SỬA ĐOẠN NÀY ---
    // Gán sẵn giá trị mặc định để không bao giờ bị null
    public String type = "DEFAULT";
    public String resource = "ic_fruits";

    // 1. Constructor rỗng (Firebase dùng cái này để map dữ liệu)
    public Category() {
    }

    // 2. Constructor đầy đủ
    public Category(String id, String name, String type, String resource) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.resource = resource;
    }

    // 3. Constructor cũ (để tương thích code cũ)
    public Category(String id, String name) {
        this.id = id;
        this.name = name;
        this.type = "DEFAULT";
        this.resource = "ic_fruits";
    }
}