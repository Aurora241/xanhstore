package com.example.quanlykhoraucu;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import com.example.quanlykhoraucu.adapter.UserAdapter;
import com.example.quanlykhoraucu.data.User;
import com.example.quanlykhoraucu.utils.FirebaseUtils;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class UserManagementActivity extends AppCompatActivity {

    private RecyclerView rvUsers;
    private UserAdapter adapter;
    private List<User> mUserList;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_user_management);

        rvUsers = findViewById(R.id.rv_users);
        rvUsers.setLayoutManager(new LinearLayoutManager(this));

        mUserList = new ArrayList<>();
        adapter = new UserAdapter(mUserList, new UserAdapter.OnUserActionListener() {
            @Override
            public void onDelete(User user) {
                confirmDelete(user);
            }

            @Override
            public void onClick(User user) {
                // MỞ MÀN HÌNH PROFILE
                Intent intent = new Intent(UserManagementActivity.this, UserProfileActivity.class);
                intent.putExtra("USER_ID", user.id); // Truyền ID sang để tải dữ liệu
                startActivity(intent);
            }
        });
        rvUsers.setAdapter(adapter);// Sử dụng Interface xóa
        rvUsers.setAdapter(adapter);

        FloatingActionButton fabAdd = findViewById(R.id.fab_add_user);
        fabAdd.setOnClickListener(v -> {
            Intent intent = new Intent(UserManagementActivity.this, AddUserActivity.class);
            startActivity(intent);
        });

        // Lắng nghe dữ liệu User từ Firebase
        listenForUsers();
    }

    private void listenForUsers() {
        FirebaseUtils.getUsersRef().addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                mUserList.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    User user = data.getValue(User.class);
                    if (user != null) {
                        user.id = data.getKey(); // Gán Key Firebase vào ID cho chắc
                        mUserList.add(user);
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(UserManagementActivity.this, "Lỗi tải: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void confirmDelete(User user) {
        if ("ADMIN".equals(user.role)) {
            // Không nên cho xóa Admin
            new AlertDialog.Builder(this)
                    .setTitle("Cảnh báo")
                    .setMessage("Không thể xóa tài khoản Quản trị viên!")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Xóa nhân viên")
                .setMessage("Xóa tài khoản " + user.username + " vĩnh viễn?")
                .setPositiveButton("Xóa", (dialog, which) -> {
                    // Xóa trên Firebase
                    FirebaseUtils.deleteUser(user.id);
                    Toast.makeText(this, "Đã xóa nhân viên", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }
}