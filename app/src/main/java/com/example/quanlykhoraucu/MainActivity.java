package com.example.quanlykhoraucu;

import androidx.annotation.NonNull;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.SearchView;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.TextView;

import com.example.quanlykhoraucu.data.Product;
import com.example.quanlykhoraucu.utils.FirebaseUtils;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class MainActivity extends AppCompatActivity {

    private View btnFruits, btnVegetables, btnTubers, btnSpices;
    private Button btnViewReport;
    private SearchView searchView;
    private ImageButton btnMenu; // Đổi tên btnSettings thành btnMenu cho chuẩn

    public static final String EXTRA_CATEGORY = "com.example.quanlykhoraucu.CATEGORY";
    public static final String EXTRA_SEARCH_QUERY = "SEARCH_QUERY";

    public static String removeDiacritics(String text) {
        if (text == null) return "";
        text = text.toLowerCase();
        String normalizedText = Normalizer.normalize(text, Normalizer.Form.NFD);
        Pattern pattern = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
        return pattern.matcher(normalizedText).replaceAll("");
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);


        setContentView(R.layout.activity_main);

        // 2. Ánh xạ Views
        btnFruits = findViewById(R.id.btn_fruits);
        btnVegetables = findViewById(R.id.btn_vegetables);
        btnTubers = findViewById(R.id.btn_tubers);
        btnSpices = findViewById(R.id.btn_spices);
        btnViewReport = findViewById(R.id.btn_view_report);
        searchView = findViewById(R.id.search_view_main);
        btnMenu = findViewById(R.id.btn_menu); // Đảm bảo trong XML ID là btn_menu
        SharedPreferences prefs = getSharedPreferences("AppConfig", MODE_PRIVATE);
        // 3. Kiểm tra quyền
        String role = prefs.getString("USER_ROLE", "STAFF");

        if (role.equals("STAFF")) {
            // Nhân viên -> Chỉ ẩn nút Báo cáo, KHÔNG ẨN nút Menu (để còn đăng xuất)
            if (btnViewReport != null) btnViewReport.setVisibility(View.GONE);

            TextView tvSubtitle = findViewById(R.id.tv_subtitle);
            if (tvSubtitle != null) tvSubtitle.setText("Chế độ: Nhân Viên");
        }

        // 4. Thiết lập sự kiện click danh mục
        btnFruits.setOnClickListener(v -> launchCategoryActivity("Trái Cây"));
        btnVegetables.setOnClickListener(v -> launchCategoryActivity("Rau"));
        btnTubers.setOnClickListener(v -> launchCategoryActivity("Củ Quả"));
        btnSpices.setOnClickListener(v -> launchCategoryActivity("Gia Vị"));

        // 5. Sự kiện nút Menu (Hiển thị menu tùy theo quyền)
        if (btnMenu != null) {
            btnMenu.setOnClickListener(v -> showMenu(v));
        }

        // 6. Sự kiện nút Báo cáo
        if (btnViewReport != null) {
            btnViewReport.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, ReportActivity.class);
                startActivity(intent);
            });
        }

        // 7. Tìm kiếm
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                if (query != null && !query.isEmpty()) {
                    launchSearchActivity(query);
                }
                searchView.clearFocus();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                return false;
            }
        });

        // 8. Tự động kiểm tra hàng tồn kho
        checkLowStockAndAlert();
    }

    // --- CÁC HÀM PHỤ TRỢ ---

    private void launchCategoryActivity(String category) {
        Intent intent = new Intent(MainActivity.this, CategoryActivity.class);
        intent.putExtra(EXTRA_CATEGORY, category);
        startActivity(intent);
    }

    private void launchSearchActivity(String query) {
        Intent intent = new Intent(MainActivity.this, CategoryActivity.class);
        intent.putExtra(EXTRA_SEARCH_QUERY, query);
        startActivity(intent);
    }

    // Hàm hiển thị Menu thông minh (Admin thấy nhiều, Staff thấy ít)
    private void showMenu(View view) {
        PopupMenu popup = new PopupMenu(this, view);

        SharedPreferences prefs = getSharedPreferences("AppConfig", MODE_PRIVATE);
        String role = prefs.getString("USER_ROLE", "STAFF");

        // Nạp menu tương ứng
        if (role.equals("ADMIN")) {
            popup.getMenuInflater().inflate(R.menu.menu_admin, popup.getMenu());
        } else {
            // Đảm bảo bạn đã tạo file res/menu/menu_staff.xml chứa nút Đăng xuất
            popup.getMenuInflater().inflate(R.menu.menu_staff, popup.getMenu());
        }

        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_user_management) {
                startActivity(new Intent(MainActivity.this, UserManagementActivity.class));
                return true;
            } else if (id == R.id.action_settings) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
                return true;
            } else if (id == R.id.action_logout) {
                performLogout();
                return true;
            }
            return false;
        });
        popup.show();
    }

    private void performLogout() {
        SharedPreferences prefs = getSharedPreferences("AppConfig", MODE_PRIVATE);
        prefs.edit().remove("USER_ROLE").remove("FULL_NAME").apply();

        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    // Hàm kiểm tra tồn kho (Đã thêm đầy đủ import)
    private void checkLowStockAndAlert() {
        FirebaseUtils.getProductsRef().addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<String> lowStockItems = new ArrayList<>();
                SharedPreferences prefs = getSharedPreferences("AppConfig", MODE_PRIVATE);

                for (DataSnapshot data : snapshot.getChildren()) {
                    Product p = data.getValue(Product.class);
                    if (p != null) {
                        String key = "threshold_" + p.unit;
                        int limit = prefs.getInt(key, 10);

                        if (p.inventoryQty <= limit) {
                            String message = "● " + p.name + " (Còn: " + p.inventoryQty + " " + p.unit + ")";
                            lowStockItems.add(message);
                        }
                    }
                }

                if (!lowStockItems.isEmpty()) {
                    showAlertDialog(lowStockItems);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) { }
        });
    }

    private void showAlertDialog(List<String> items) {
        // Chuyển List thành mảng String
        String[] itemArray = items.toArray(new String[0]);

        // Sử dụng MaterialAlertDialogBuilder thay vì AlertDialog.Builder
        new MaterialAlertDialogBuilder(this)
                .setTitle("⚠️ CẢNH BÁO SẮP HẾT HÀNG")
                .setIcon(android.R.drawable.ic_dialog_alert)

                // Set danh sách sản phẩm
                .setItems(itemArray, null)

                // Nút xác nhận
                .setPositiveButton("Đã Tiếp Nhận", (dialog, which) -> {
                    dialog.dismiss();
                })

                // Ngăn người dùng bấm ra ngoài để tắt
                .setCancelable(false)

                // Hiển thị
                .show();
    }
}