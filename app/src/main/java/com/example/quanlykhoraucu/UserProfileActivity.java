package com.example.quanlykhoraucu;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import android.os.Bundle;
import android.widget.Button;
import android.widget.RadioGroup;
import android.widget.Toast;

import com.example.quanlykhoraucu.data.User;
import com.example.quanlykhoraucu.utils.FirebaseUtils;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.DataSnapshot;

public class UserProfileActivity extends AppCompatActivity {

    private TextInputEditText etName, etUser, etPass;
    private RadioGroup rgRole;
    private Button btnSave, btnDelete;

    private String userId;
    private User currentUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_profile);

        // Ánh xạ
        etName = findViewById(R.id.et_edit_fullname);
        etUser = findViewById(R.id.et_edit_username);
        etPass = findViewById(R.id.et_edit_password);
        rgRole = findViewById(R.id.rg_edit_role);
        btnSave = findViewById(R.id.btn_save_user);
        btnDelete = findViewById(R.id.btn_delete_user_profile);

        // Nhận ID
        if (getIntent().hasExtra("USER_ID")) {
            userId = getIntent().getStringExtra("USER_ID");
            loadUserData(userId);
        } else {
            finish();
        }

        // Sự kiện Lưu
        btnSave.setOnClickListener(v -> saveUserChanges());

        // Sự kiện Xóa
        btnDelete.setOnClickListener(v -> confirmDelete());
    }

    private void loadUserData(String uid) {
        FirebaseUtils.getUsersRef().child(uid).get().addOnSuccessListener(snapshot -> {
            if (snapshot.exists()) {
                currentUser = snapshot.getValue(User.class);
                if (currentUser != null) {
                    // Điền dữ liệu vào ô
                    etName.setText(currentUser.fullName);
                    etUser.setText(currentUser.username);
                    // Mật khẩu để trống, chỉ điền nếu muốn đổi

                    if ("ADMIN".equals(currentUser.role)) {
                        rgRole.check(R.id.rb_edit_admin);
                    } else {
                        rgRole.check(R.id.rb_edit_staff);
                    }
                }
            }
        });
    }

    private void saveUserChanges() {
        String newName = etName.getText().toString().trim();
        String newUser = etUser.getText().toString().trim();
        String newPass = etPass.getText().toString().trim();

        if (newName.isEmpty() || newUser.isEmpty()) {
            Toast.makeText(this, "Tên và Username không được để trống", Toast.LENGTH_SHORT).show();
            return;
        }

        // Cập nhật object
        currentUser.fullName = newName;
        currentUser.username = newUser;

        // Nếu có nhập mật khẩu mới thì đổi, không thì giữ cũ
        if (!newPass.isEmpty()) {
            currentUser.password = newPass;
        }

        // Cập nhật role
        if (rgRole.getCheckedRadioButtonId() == R.id.rb_edit_admin) {
            currentUser.role = "ADMIN";
        } else {
            currentUser.role = "STAFF";
        }

        // Lưu lên Firebase (Hàm saveUser sẽ ghi đè nếu trùng ID)
        FirebaseUtils.saveUser(currentUser);
        Toast.makeText(this, "Cập nhật thành công!", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void confirmDelete() {
        if ("ADMIN".equals(currentUser.role)) {
            Toast.makeText(this, "Không thể xóa Admin!", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Xóa nhân viên")
                .setMessage("Bạn chắc chắn muốn xóa?")
                .setPositiveButton("Xóa", (dialog, which) -> {
                    FirebaseUtils.deleteUser(userId);
                    Toast.makeText(this, "Đã xóa!", Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }
}