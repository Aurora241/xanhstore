package com.example.quanlykhoraucu.data;

public class User {
    public String id; // Đổi int -> String
    public String username;
    public String password;
    public String fullName;
    public String role;

    // 1. Constructor rỗng
    public User() {
    }

    // 2. Constructor đầy đủ
    public User(String username, String password, String fullName, String role) {
        this.username = username;
        this.password = password;
        this.fullName = fullName;
        this.role = role;
    }
}