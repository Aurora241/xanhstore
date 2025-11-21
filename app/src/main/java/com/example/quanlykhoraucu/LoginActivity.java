package com.example.quanlykhoraucu;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

// QUAN TRỌNG: Import đúng thư viện của Google Material
import com.google.android.material.textfield.TextInputEditText;

import com.example.quanlykhoraucu.data.User;
import com.example.quanlykhoraucu.utils.FirebaseUtils;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

public class LoginActivity extends AppCompatActivity {

    // 1. Sửa kiểu dữ liệu thành TextInputEditText cho khớp với XML
    private TextInputEditText etUsername, etPassword;
    private Button btnLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        // 2. Ánh xạ (ID khớp với file XML bạn gửi)
        etUsername = findViewById(R.id.et_username);
        etPassword = findViewById(R.id.et_password);
        btnLogin = findViewById(R.id.btn_login);

        // 3. Kiểm tra và tạo Admin mặc định
        checkAndCreateDefaultAdmin();

        // 4. Xử lý đăng nhập
        btnLogin.setOnClickListener(v -> {
            Log.d("LOGIN_DEBUG", "Đã bấm nút đăng nhập");
            handleLogin();
        });
    }

    private void checkAndCreateDefaultAdmin() {
        FirebaseUtils.getUsersRef().get().addOnSuccessListener(snapshot -> {
            if (!snapshot.exists() || snapshot.getChildrenCount() == 0) {
                User admin = new User("admin", "123456", "Quản trị viên", "ADMIN");
                FirebaseUtils.saveUser(admin);
                Log.d("LOGIN_DEBUG", "Đã tạo Admin mặc định");
            } else {
                Log.d("LOGIN_DEBUG", "Đã có user trong hệ thống");
            }
        }).addOnFailureListener(e -> {
            Log.e("LOGIN_DEBUG", "Lỗi kết nối Firebase: " + e.getMessage());
        });
    }

    private void handleLogin() {
        // Kiểm tra null để tránh lỗi crash app
        if (etUsername.getText() == null || etPassword.getText() == null) return;

        String user = etUsername.getText().toString().trim();
        String pass = etPassword.getText().toString().trim();

        if (user.isEmpty() || pass.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập đầy đủ thông tin", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "Đang kiểm tra...", Toast.LENGTH_SHORT).show();
        btnLogin.setEnabled(false);
        btnLogin.setText("Đang xử lý...");

        // Logic Đăng nhập Firebase
        FirebaseUtils.getUsersRef().orderByChild("username").equalTo(user)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        btnLogin.setEnabled(true);
                        btnLogin.setText("Truy Cập Hệ Thống");

                        if (snapshot.exists()) {
                            Log.d("LOGIN_DEBUG", "Tìm thấy username: " + user);
                            boolean isPasswordCorrect = false;

                            for (DataSnapshot data : snapshot.getChildren()) {
                                User validUser = data.getValue(User.class);
                                if (validUser != null && validUser.password.equals(pass)) {
                                    loginSuccess(validUser);
                                    isPasswordCorrect = true;
                                    break; // Thoát vòng lặp ngay khi tìm thấy
                                }
                            }

                            if (!isPasswordCorrect) {
                                Toast.makeText(LoginActivity.this, "Sai mật khẩu!", Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            Log.d("LOGIN_DEBUG", "Không tìm thấy username: " + user);
                            Toast.makeText(LoginActivity.this, "Tài khoản không tồn tại!", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        btnLogin.setEnabled(true);
                        btnLogin.setText("Truy Cập Hệ Thống");
                        Log.e("LOGIN_DEBUG", "Lỗi Firebase: " + error.getMessage());
                        Toast.makeText(LoginActivity.this, "Lỗi kết nối: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void loginSuccess(User user) {
        Log.d("LOGIN_DEBUG", "Đăng nhập thành công: " + user.username);
        SharedPreferences prefs = getSharedPreferences("AppConfig", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("USER_ROLE", user.role);
        editor.putString("FULL_NAME", user.fullName);
        editor.apply();

        Toast.makeText(this, "Xin chào " + user.fullName, Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
    }
}