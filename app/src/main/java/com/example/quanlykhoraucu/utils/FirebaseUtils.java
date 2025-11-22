package com.example.quanlykhoraucu.utils;

import com.example.quanlykhoraucu.data.Product;
import com.example.quanlykhoraucu.data.Transaction;
import com.example.quanlykhoraucu.data.User;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class FirebaseUtils {
    // 👇 ĐÂY LÀ ĐƯỜNG DẪN KẾT NỐI ĐÚNG (Đã sửa từ link console của bạn)
    // Nếu bạn chọn Server Singapore thì đuôi là .asia-southeast1.firebasedatabase.app
    // Nếu Mỹ thì là .firebaseio.com. Mình để mặc định Singapore theo dự án của bạn.
    private static final String DB_URL = "https://quanlykhoxanh-default-rtdb.asia-southeast1.firebasedatabase.app";

    // Lấy tham chiếu đến bảng "products"
    public static DatabaseReference getProductsRef() {
        // 👇 QUAN TRỌNG: Phải truyền DB_URL vào đây
        return FirebaseDatabase.getInstance(DB_URL).getReference("products");
    }

    // Lấy tham chiếu đến bảng "users"
    public static DatabaseReference getUsersRef() {
        return FirebaseDatabase.getInstance(DB_URL).getReference("users");
    }

    // Lấy tham chiếu đến bảng "transactions"
    public static DatabaseReference getTransactionsRef() {
        return FirebaseDatabase.getInstance(DB_URL).getReference("transactions");
    }

    // --- CÁC HÀM HỖ TRỢ THÊM/SỬA/XÓA ---

    // 1. Thêm hoặc Sửa sản phẩm
    public static void saveProduct(Product product) {
        DatabaseReference ref = getProductsRef();

        if (product.id == null || product.id.isEmpty()) {
            String key = ref.push().getKey();
            product.id = key;
        }

        ref.child(product.id).setValue(product);
    }

    // 2. Xóa sản phẩm
    public static void deleteProduct(String productId) {
        getProductsRef().child(productId).removeValue();
    }

    // 3. Ghi lịch sử giao dịch
    public static void logTransaction(Transaction transaction) {
        DatabaseReference ref = getTransactionsRef();
        String key = ref.push().getKey();
        transaction.id = key;
        ref.child(key).setValue(transaction);
    }

    // 4. Lưu User (Tạo/Sửa)
    public static void saveUser(User user) {
        DatabaseReference ref = getUsersRef();
        if (user.id == null || user.id.isEmpty()) {
            String key = ref.push().getKey();
            user.id = key;
        }
        ref.child(user.id).setValue(user);
    }
    public static DatabaseReference getCategoriesRef() {
        return FirebaseDatabase.getInstance(DB_URL).getReference("categories");
    }
    // 5. Xóa User
    public static void deleteUser(String userId) {
        getUsersRef().child(userId).removeValue();
    }
}