package com.example.quanlykhoraucu;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.Toast;

import com.example.quanlykhoraucu.data.User;
import com.example.quanlykhoraucu.utils.FirebaseUtils;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

public class AddUserActivity extends AppCompatActivity {

    private TextInputEditText etUser, etPass, etName;
    private RadioGroup rgRole;
    private Button btnSubmit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_user); // Đảm bảo tên XML đúng

        etUser = findViewById(R.id.et_reg_username);
        etPass = findViewById(R.id.et_reg_password);
        etName = findViewById(R.id.et_reg_fullname);
        rgRole = findViewById(R.id.rg_role);
        btnSubmit = findViewById(R.id.btn_register_submit);

        btnSubmit.setOnClickListener(v -> attemptCreateUser());
    }

    private void attemptCreateUser() {
        String u = etUser.getText().toString().trim();
        String p = etPass.getText().toString().trim();
        String n = etName.getText().toString().trim();

        if (u.isEmpty() || p.isEmpty() || n.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập đủ thông tin", Toast.LENGTH_SHORT).show();
            return;
        }

        // --- KIỂM TRA TRÙNG TÊN TRÊN FIREBASE ---
        FirebaseUtils.getUsersRef().orderByChild("username").equalTo(u)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            // Đã có người dùng tên này
                            Toast.makeText(AddUserActivity.this, "Tên đăng nhập đã tồn tại!", Toast.LENGTH_SHORT).show();
                        } else {
                            // Chưa có -> Tạo mới
                            String role = "STAFF";
                            if (rgRole.getCheckedRadioButtonId() == R.id.rb_admin) {
                                role = "ADMIN";
                            }

                            User newUser = new User(u, p, n, role);
                            FirebaseUtils.saveUser(newUser); // Lưu lên mây

                            Toast.makeText(AddUserActivity.this, "Thêm nhân viên thành công!", Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(AddUserActivity.this, "Lỗi kiểm tra: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }
}