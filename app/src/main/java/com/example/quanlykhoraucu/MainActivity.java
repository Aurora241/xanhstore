package com.example.quanlykhoraucu;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.provider.MediaStore;
import android.graphics.Bitmap;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

import com.example.quanlykhoraucu.data.IconAdapter;
import com.example.quanlykhoraucu.utils.ImageUtils;
import java.io.IOException;
import android.net.Uri;
import android.widget.ImageView;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import com.example.quanlykhoraucu.adapter.CategoryAdapter;
import com.example.quanlykhoraucu.data.Category;
import com.example.quanlykhoraucu.data.Product;
import com.example.quanlykhoraucu.utils.FirebaseUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class MainActivity extends AppCompatActivity {

    private Button btnViewReport;
    private SearchView searchView;
    private ImageButton btnMenu;

    // --- PHẦN DANH MỤC ĐỘNG ---
    private RecyclerView rvCategories;
    private CategoryAdapter categoryAdapter;
    private List<Category> mListCategory;
    private MaterialButton btnAddCategory;

    // --- XỬ LÝ ẢNH & DIALOG ---
    private ActivityResultLauncher<Intent> imagePickerLauncher;
    private Uri selectedImageUri = null;
    private ImageView imgPreviewInDialog;

    // [QUAN TRỌNG] Biến cờ để biết đang Sửa hay Thêm mới
    private boolean isEditingMode = false;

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
        try {

            setContentView(R.layout.activity_main);

            // 1. Ánh xạ Views
            btnViewReport = findViewById(R.id.btn_view_report);
            searchView = findViewById(R.id.search_view_main);
            btnMenu = findViewById(R.id.btn_menu);
            rvCategories = findViewById(R.id.rv_categories);
            btnAddCategory = findViewById(R.id.btn_add_category);

            // 2. Kiểm tra quyền (Role)
            SharedPreferences prefs = getSharedPreferences("AppConfig", MODE_PRIVATE);
            String role = prefs.getString("USER_ROLE", "STAFF");

            if ("STAFF".equals(role)) {
                if (btnViewReport != null) btnViewReport.setVisibility(View.GONE);
                if (btnAddCategory != null) btnAddCategory.setVisibility(View.GONE);
                TextView tvSubtitle = findViewById(R.id.tv_subtitle);
                if (tvSubtitle != null) tvSubtitle.setText("Chế độ: Nhân Viên");
            }

            // 3. Cấu hình RecyclerView
            setupCategoryRecyclerView(role);

            // 4. Tạo danh mục mặc định nếu chưa có (Chạy 1 lần đầu)
            createDefaultCategoriesIfEmpty();

            // 5. Sự kiện các nút
            if (btnMenu != null) btnMenu.setOnClickListener(this::showMenu);
            if (btnViewReport != null) {
                btnViewReport.setOnClickListener(v -> startActivity(new Intent(MainActivity.this, ReportActivity.class)));
            }
            if (btnAddCategory != null) {
                btnAddCategory.setOnClickListener(v -> showAddCategoryDialog());
            }

            // 6. Tìm kiếm
            searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
                @Override
                public boolean onQueryTextSubmit(String query) {
                    if (query != null && !query.isEmpty()) launchSearchActivity(query);
                    searchView.clearFocus();
                    return true;
                }

                @Override
                public boolean onQueryTextChange(String newText) {
                    return false;
                }
            });

            // 7. Cảnh báo tồn kho
            checkLowStockAndAlert();

            // 8. Đăng ký kết quả chọn ảnh (Dùng chung cho cả Thêm và Sửa)
            imagePickerLauncher = registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                            selectedImageUri = result.getData().getData();
                            if (imgPreviewInDialog != null) {
                                imgPreviewInDialog.setImageURI(selectedImageUri);
                            }
                        }
                    }
            );
        }catch (Exception e) {
            // NẾU CÓ LỖI, NÓ SẼ HIỆN Ở ĐÂY THAY VÌ VĂNG APP
            e.printStackTrace();
            Toast.makeText(this, "Lỗi chết App: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    // --- LOGIC RECYCLERVIEW & SỰ KIỆN ---
    private void setupCategoryRecyclerView(String role) {
        rvCategories.setLayoutManager(new GridLayoutManager(this, 2));
        mListCategory = new ArrayList<>();

        categoryAdapter = new CategoryAdapter(mListCategory, new CategoryAdapter.OnCategoryClickListener() {
            @Override
            public void onClick(Category category) {
                Intent intent = new Intent(MainActivity.this, CategoryActivity.class);
                intent.putExtra(EXTRA_CATEGORY, category.name);
                startActivity(intent);
            }

            @Override
            public void onLongClick(Category category) {
                // Chỉ ADMIN mới được hiện menu Sửa/Xóa
                if ("ADMIN".equals(role)) {
                    showActionDialog(category);
                }
            }
        });
            rvCategories.setAdapter(categoryAdapter);
        loadCategories();
    }

    private void loadCategories() {
        FirebaseUtils.getCategoriesRef().addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                mListCategory.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    Category cat = data.getValue(Category.class);
                    if (cat != null) {
                        cat.id = data.getKey();
                        mListCategory.add(cat);
                    }
                }
                categoryAdapter.notifyDataSetChanged();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) { }
        });
    }

    // --- LOGIC TẠO MỚI & MẶC ĐỊNH ---
    private void createDefaultCategoriesIfEmpty() {
        FirebaseUtils.getCategoriesRef().addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (!snapshot.exists() || snapshot.getChildrenCount() == 0) {
                    addDefaultCategory("Trái cây", "ic_fruits");
                    addDefaultCategory("Rau xanh", "ic_vegetables");
                    addDefaultCategory("Các loại củ", "ic_tubers");
                    addDefaultCategory("Gia vị", "ic_spices");
                    Toast.makeText(MainActivity.this, "Đã khởi tạo danh mục mẫu!", Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) { }
        });
    }

    private void addDefaultCategory(String name, String iconName) {
        String key = FirebaseUtils.getCategoriesRef().push().getKey();
        Category cat = new Category(key, name, "DEFAULT", iconName);
        FirebaseUtils.getCategoriesRef().child(key).setValue(cat);
    }

    // --- HỘP THOẠI THÊM DANH MỤC ---
    private void showAddCategoryDialog() {
        isEditingMode = false; // Đánh dấu là đang THÊM MỚI
        selectedImageUri = null;

        View view = getLayoutInflater().inflate(R.layout.dialog_add_category, null);
        EditText etName = view.findViewById(R.id.et_cat_name);
        RecyclerView rvIcons = view.findViewById(R.id.rv_icon_selection);
        // Gán vào biến toàn cục để callback nhận diện
        imgPreviewInDialog = view.findViewById(R.id.img_preview_upload);
        Button btnPick = view.findViewById(R.id.btn_pick_image);

        // Setup danh sách icon
        List<IconAdapter.IconItem> icons = getIconList();
        final String[] selectedDefaultIconRes = {icons.get(0).resName};

        rvIcons.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(this, RecyclerView.HORIZONTAL, false));
        rvIcons.setAdapter(new IconAdapter(icons, item -> {
            selectedDefaultIconRes[0] = item.resName;
            selectedImageUri = null; // Ưu tiên icon
            imgPreviewInDialog.setImageResource(android.R.drawable.ic_menu_gallery);
            Toast.makeText(this, "Đã chọn: " + item.resName, Toast.LENGTH_SHORT).show();
        }));

        btnPick.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            imagePickerLauncher.launch(intent);
        });

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(view)
                .setPositiveButton("Thêm", null)
                .setNegativeButton("Hủy", null)
                .create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) {
                etName.setError("Nhập tên loại!");
                return;
            }

            if (selectedImageUri != null) {
                // Lưu ảnh tự chọn (Base64)
                try {
                    Bitmap bitmap = MediaStore.Images.Media.getBitmap(this.getContentResolver(), selectedImageUri);
                    Bitmap resizedBitmap = ImageUtils.getResizedBitmap(bitmap, 300);
                    String resource = ImageUtils.bitmapToString(resizedBitmap);
                    saveCategoryToDatabase(name, "BASE64", resource);
                    dialog.dismiss();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            } else {
                // Lưu icon mặc định
                saveCategoryToDatabase(name, "DEFAULT", selectedDefaultIconRes[0]);
                dialog.dismiss();
            }
        });
    }

    private void saveCategoryToDatabase(String name, String type, String resource) {
        String key = FirebaseUtils.getCategoriesRef().push().getKey();
        Category newCat = new Category(key, name, type, resource);
        FirebaseUtils.getCategoriesRef().child(key).setValue(newCat);
    }

    // --- HỘP THOẠI SỬA/XÓA (Action Dialog) ---
    private void showActionDialog(Category category) {
        String[] options = {"✏️ Chỉnh sửa (Tên & Ảnh)", "🗑️ Xóa danh mục"};

        new AlertDialog.Builder(this)
                .setTitle("Tùy chọn: " + category.name)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        showEditCategoryDialog(category);
                    } else {
                        showDeleteCategoryDialog(category);
                    }
                })
                .show();
    }

    // --- HỘP THOẠI CHỈNH SỬA (EDIT) ---
    private void showEditCategoryDialog(Category category) {
        isEditingMode = true; // Đánh dấu là đang CHỈNH SỬA
        selectedImageUri = null;

        View view = getLayoutInflater().inflate(R.layout.dialog_add_category, null);
        EditText etName = view.findViewById(R.id.et_cat_name);
        RecyclerView rvIcons = view.findViewById(R.id.rv_icon_selection);
        imgPreviewInDialog = view.findViewById(R.id.img_preview_upload);
        Button btnPick = view.findViewById(R.id.btn_pick_image);
        TextView tvTitle = view.findViewById(R.id.tv_title_dialog); // Có thể null nếu layout chưa thêm ID này

        // Điền dữ liệu cũ
        if (tvTitle != null) tvTitle.setText("Chỉnh sửa danh mục");
        etName.setText(category.name);

        final String[] currentType = {category.type};
        final String[] currentResource = {category.resource};

        // Hiển thị ảnh cũ
        if ("BASE64".equals(category.type)) {
            imgPreviewInDialog.setImageBitmap(ImageUtils.stringToBitmap(category.resource));
        } else {
            imgPreviewInDialog.setImageResource(R.drawable.ic_vegetables); // Ảnh tạm nếu là icon
        }

        // Setup List Icon
        List<IconAdapter.IconItem> icons = getIconList();
        rvIcons.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(this, RecyclerView.HORIZONTAL, false));
        rvIcons.setAdapter(new IconAdapter(icons, item -> {
            currentType[0] = "DEFAULT";
            currentResource[0] = item.resName;
            selectedImageUri = null;
            imgPreviewInDialog.setImageResource(item.resId);
        }));

        btnPick.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            imagePickerLauncher.launch(intent);
        });

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(view)
                .setTitle("Chỉnh Sửa: " + category.name)
                .setPositiveButton("Lưu Thay Đổi", null)
                .setNegativeButton("Hủy", null)
                .create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String newName = etName.getText().toString().trim();
            if (newName.isEmpty()) {
                etName.setError("Tên trống!");
                return;
            }

            // Nếu người dùng chọn ảnh mới từ thư viện
            if (selectedImageUri != null) {
                try {
                    Bitmap bitmap = MediaStore.Images.Media.getBitmap(this.getContentResolver(), selectedImageUri);
                    Bitmap resizedBitmap = ImageUtils.getResizedBitmap(bitmap, 300);
                    currentType[0] = "BASE64";
                    currentResource[0] = ImageUtils.bitmapToString(resizedBitmap);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }

            // Cập nhật Firebase
            Category updatedCat = new Category(category.id, newName, currentType[0], currentResource[0]);
            FirebaseUtils.getCategoriesRef().child(category.id).setValue(updatedCat)
                    .addOnSuccessListener(a -> {
                        Toast.makeText(this, "Đã cập nhật!", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    });

            isEditingMode = false; // Reset cờ
        });

        dialog.setOnDismissListener(d -> isEditingMode = false);
    }

    // --- HỘP THOẠI XÓA (DELETE CASCADE) ---
    private void showDeleteCategoryDialog(Category category) {
        new AlertDialog.Builder(this)
                .setTitle("⚠️ Xóa: " + category.name)
                .setMessage("CẢNH BÁO: Sẽ xóa danh mục này VÀ TẤT CẢ SẢN PHẨM bên trong.\n\nBạn chắc chắn chứ?")
                .setIcon(android.R.drawable.ic_dialog_alert)
                .setPositiveButton("Xóa Hết", (dialog, which) -> deleteCategoryAndItsProducts(category))
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void deleteCategoryAndItsProducts(Category category) {
        com.google.firebase.database.Query productQuery = FirebaseUtils.getProductsRef()
                .orderByChild("category")
                .equalTo(category.name);

        productQuery.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                long count = snapshot.getChildrenCount();
                for (DataSnapshot productSnapshot : snapshot.getChildren()) {
                    productSnapshot.getRef().removeValue();
                }
                FirebaseUtils.getCategoriesRef().child(category.id).removeValue()
                        .addOnSuccessListener(a -> Toast.makeText(MainActivity.this, "Đã xóa danh mục và " + count + " sản phẩm!", Toast.LENGTH_LONG).show());
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) { }
        });
    }

    // --- HÀM TIỆN ÍCH: LẤY DANH SÁCH ICON ---
    // Đã cập nhật đúng tên file trong drawable như bạn cung cấp (ic_dried, ic_flowers...)
    private List<IconAdapter.IconItem> getIconList() {
        List<IconAdapter.IconItem> icons = new ArrayList<>();
        icons.add(new IconAdapter.IconItem("Trái cây", "ic_fruits", R.drawable.ic_fruits));
        icons.add(new IconAdapter.IconItem("Rau", "ic_vegetables", R.drawable.ic_vegetables));
        icons.add(new IconAdapter.IconItem("Củ", "ic_tubers", R.drawable.ic_tubers));
        icons.add(new IconAdapter.IconItem("Gia vị", "ic_spices", R.drawable.ic_spices));

        // CÁC ICON MỚI (Lưu ý: đảm bảo file trong drawable tên là ic_dried.png, ic_flowers.png...)
        icons.add(new IconAdapter.IconItem("Đồ khô", "dried", R.drawable.ic_dried));
        icons.add(new IconAdapter.IconItem("Hoa", "flowers", R.drawable.ic_flowers));
        icons.add(new IconAdapter.IconItem("Ngũ cốc", "grains", R.drawable.ic_grains));
        icons.add(new IconAdapter.IconItem("Nấm", "mushrooms", R.drawable.ic_mushrooms));
        icons.add(new IconAdapter.IconItem("Hạt", "nuts", R.drawable.ic_nuts));

        return icons;
    }

    // --- CÁC HÀM CŨ ---
    private void launchSearchActivity(String query) {
        Intent intent = new Intent(MainActivity.this, CategoryActivity.class);
        intent.putExtra(EXTRA_SEARCH_QUERY, query);
        startActivity(intent);
    }

    private void showMenu(View view) {
        PopupMenu popup = new PopupMenu(this, view);
        SharedPreferences prefs = getSharedPreferences("AppConfig", MODE_PRIVATE);
        String role = prefs.getString("USER_ROLE", "STAFF");

        if ("ADMIN".equals(role)) popup.getMenuInflater().inflate(R.menu.menu_admin, popup.getMenu());
        else popup.getMenuInflater().inflate(R.menu.menu_staff, popup.getMenu());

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

    private void checkLowStockAndAlert() {
        FirebaseUtils.getProductsRef().addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<String> lowStockItems = new ArrayList<>();
                SharedPreferences prefs = getSharedPreferences("AppConfig", MODE_PRIVATE);
                for (DataSnapshot data : snapshot.getChildren()) {
                    Product p = data.getValue(Product.class);
                    if (p != null) {
                        int limit = prefs.getInt("threshold_" + p.unit, 10);
                        if (p.inventoryQty <= limit) {
                            lowStockItems.add("● " + p.name + " (Còn: " + p.inventoryQty + " " + p.unit + ")");
                        }
                    }
                }
                if (!lowStockItems.isEmpty()) showAlertDialog(lowStockItems);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) { }
        });
    }

    private void showAlertDialog(List<String> items) {
        if (isFinishing() || isDestroyed()) return;
        new MaterialAlertDialogBuilder(this, com.google.android.material.R.style.ThemeOverlay_MaterialComponents_MaterialAlertDialog_Centered)
                .setTitle("⚠️ CẢNH BÁO SẮP HẾT HÀNG")
                .setItems(items.toArray(new String[0]), null)
                .setPositiveButton("Đã Tiếp Nhận", null)
                .setCancelable(false)
                .show();
    }
}