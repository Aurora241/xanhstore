package com.example.quanlykhoraucu;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.TextView;
import android.widget.Toast;

import com.example.quanlykhoraucu.data.Product;
import com.example.quanlykhoraucu.data.Transaction;
import com.example.quanlykhoraucu.utils.Constants;
import com.example.quanlykhoraucu.utils.FirebaseUtils; // Import Helper
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.DataSnapshot;

public class ProductDetailActivity extends AppCompatActivity {

    private Product currentProduct;
    private String productId = null; // Đổi từ int sang String cho Firebase
    private String currentCategory;
    private int originalQty = 0;

    // Khai báo View
    private TextInputEditText etName, etPrice, etCostPrice, etTransQty;
    private AutoCompleteTextView actvUnit;
    private TextView tvCurrentQty, tvTitle;
    private MaterialButton btnImport, btnExport, btnSave, btnDelete, btnViewHistory;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product_detail);

        // 1. Ánh xạ Views
        tvTitle = findViewById(R.id.tv_detail_title);
        etName = findViewById(R.id.et_product_name);
        etPrice = findViewById(R.id.et_price);
        etCostPrice = findViewById(R.id.et_cost_price);
        etTransQty = findViewById(R.id.et_trans_qty);
        actvUnit = findViewById(R.id.actv_unit);
        tvCurrentQty = findViewById(R.id.tv_current_qty);

        btnImport = findViewById(R.id.btn_import);
        btnExport = findViewById(R.id.btn_export);
        btnSave = findViewById(R.id.btn_save_changes);
        btnDelete = findViewById(R.id.btn_delete_product);
        btnViewHistory = findViewById(R.id.btn_view_history);

        // 2. Cấu hình Dropdown Đơn vị
        ArrayAdapter<String> adapterUnit = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, Constants.UNITS);
        actvUnit.setAdapter(adapterUnit);

        // 3. Xử lý Logic nhận dữ liệu
        if (getIntent().hasExtra("PRODUCT_ID")) {
            // --- CHẾ ĐỘ SỬA ---
            // Firebase dùng ID là String, không phải Int
            productId = getIntent().getStringExtra("PRODUCT_ID");
            loadProductData(productId);

            btnSave.setOnClickListener(v -> saveAllChanges(false)); // false = update
            btnDelete.setOnClickListener(v -> deleteProduct());

            btnImport.setOnClickListener(v -> updateTemporaryStock(true));
            btnExport.setOnClickListener(v -> updateTemporaryStock(false));

            btnViewHistory.setOnClickListener(v -> {
                Intent intent = new Intent(ProductDetailActivity.this, TransactionHistoryActivity.class);
                intent.putExtra("PRODUCT_ID", productId);
                // intent.putExtra("PRODUCT_NAME", currentProduct.name);
                startActivity(intent);
            });

        } else if (getIntent().hasExtra("CATEGORY_NAME")) {
            // --- CHẾ ĐỘ THÊM MỚI ---
            currentCategory = getIntent().getStringExtra("CATEGORY_NAME");
            tvTitle.setText("Thêm Mới (" + currentCategory + ")");

            // Tạo sản phẩm rỗng (ID là null để Firebase tự sinh)
            currentProduct = new Product("", currentCategory, "Kg", 0.0, 0.0, 0);
            originalQty = 0;

            View cardInventory = findViewById(R.id.card_inventory_management); // Nhớ ID trong XML
            if (cardInventory != null) cardInventory.setVisibility(View.GONE);

            btnDelete.setVisibility(View.GONE);
            btnViewHistory.setVisibility(View.GONE);

            btnSave.setOnClickListener(v -> saveAllChanges(true)); // true = insert
        }

        // 4. --- PHÂN QUYỀN NHÂN VIÊN ---
        SharedPreferences prefs = getSharedPreferences("AppConfig", MODE_PRIVATE);
        String role = prefs.getString("USER_ROLE", "STAFF");

        if (role.equals("STAFF")) {
            btnDelete.setVisibility(View.GONE);

            etName.setEnabled(false);
            etPrice.setEnabled(false);
            etCostPrice.setEnabled(false);
            actvUnit.setEnabled(false);

            btnSave.setText("Lưu Cập Nhật Kho");
        }
    }

    // --- HÀM TẢI DỮ LIỆU TỪ FIREBASE ---
    private void loadProductData(String id) {
        FirebaseUtils.getProductsRef().child(id).get().addOnSuccessListener(new OnSuccessListener<DataSnapshot>() {
            @Override
            public void onSuccess(DataSnapshot dataSnapshot) {
                if (dataSnapshot.exists()) {
                    currentProduct = dataSnapshot.getValue(Product.class);
                    if (currentProduct != null) {
                        // Gán ID lại cho chắc (vì đôi khi object trả về ko có ID trong body)
                        currentProduct.id = id;
                        originalQty = currentProduct.inventoryQty;

                        // Cập nhật UI
                        tvTitle.setText("Chi tiết: " + currentProduct.name);
                        etName.setText(currentProduct.name);
                        etPrice.setText(String.valueOf(currentProduct.price));
                        etCostPrice.setText(String.valueOf(currentProduct.costPrice));
                        actvUnit.setText(currentProduct.unit, false);

                        updateInventoryInfoUI();
                    }
                } else {
                    Toast.makeText(ProductDetailActivity.this, "Sản phẩm không tồn tại (có thể đã bị xóa)", Toast.LENGTH_SHORT).show();
                    finish();
                }
            }
        });
    }

    private void updateInventoryInfoUI() {
        if (currentProduct != null) {
            tvCurrentQty.setText(currentProduct.inventoryQty + " " + currentProduct.unit);
        }
    }

    // Cập nhật tồn kho tạm thời (RAM) - Logic này giữ nguyên
    private void updateTemporaryStock(boolean isImport) {
        String qtyText = etTransQty.getText().toString();
        if (qtyText.isEmpty()) {
            etTransQty.setError("Nhập số lượng!");
            return;
        }
        try {
            int amount = Integer.parseInt(qtyText);
            if (amount <= 0) {
                etTransQty.setError("Số lượng phải > 0");
                return;
            }
            if (isImport) {
                currentProduct.inventoryQty += amount;
                Toast.makeText(ProductDetailActivity.this, "Đã thêm " + amount + " (Chưa lưu)", Toast.LENGTH_SHORT).show();
            } else {
                if (currentProduct.inventoryQty >= amount) {
                    currentProduct.inventoryQty -= amount;
                    Toast.makeText(ProductDetailActivity.this, "Đã giảm " + amount + " (Chưa lưu)", Toast.LENGTH_SHORT).show();
                } else {
                    etTransQty.setError("Không đủ tồn kho!");
                    return;
                }
            }
            updateInventoryInfoUI();
            etTransQty.setText("");
            etTransQty.clearFocus();
        } catch (NumberFormatException e) {
            etTransQty.setError("Số không hợp lệ");
        }
    }

    // --- LƯU LÊN FIREBASE ---
    private void saveAllChanges(boolean isNew) {
        String newName = etName.getText().toString().trim();
        String newUnit = actvUnit.getText().toString().trim();
        String strPrice = etPrice.getText().toString().trim();
        String strCostPrice = etCostPrice.getText().toString().trim();

        if (newName.isEmpty() || newUnit.isEmpty() || strPrice.isEmpty() || strCostPrice.isEmpty()) {
            Toast.makeText(this, "Vui lòng nhập đủ thông tin", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            double price = Double.parseDouble(strPrice);
            double costPrice = Double.parseDouble(strCostPrice);

            // Cập nhật thông tin vào đối tượng hiện tại
            currentProduct.name = newName;
            currentProduct.unit = newUnit;
            currentProduct.price = price;
            currentProduct.costPrice = costPrice;
            // Lưu ý: inventoryQty đã được cập nhật qua các nút Nhập/Xuất hoặc mặc định là 0

            // --- LOGIC KIỂM TRA TRÙNG TÊN ---
            if (isNew) {
                // Nếu đang ở chế độ Thêm Mới -> Kiểm tra xem tên đã có chưa
                checkDuplicateNameAndSave(currentProduct);
            } else {
                // Nếu đang ở chế độ Sửa (Đã có ID) -> Lưu thẳng
                saveToFirebase(currentProduct, false);
            }

        } catch (NumberFormatException e) {
            Toast.makeText(this, "Giá tiền không hợp lệ", Toast.LENGTH_SHORT).show();
        }
    }

    // Hàm mới: Kiểm tra trùng tên trên Firebase
    private void checkDuplicateNameAndSave(Product productToCheck) {
        Toast.makeText(this, "Đang kiểm tra dữ liệu...", Toast.LENGTH_SHORT).show();

        FirebaseUtils.getProductsRef()
                .orderByChild("name")
                .equalTo(productToCheck.name)
                .addListenerForSingleValueEvent(new com.google.firebase.database.ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists()) {
                            // TRƯỜNG HỢP TRÙNG TÊN: Lấy sản phẩm cũ ra
                            for (DataSnapshot data : snapshot.getChildren()) {
                                Product existingProduct = data.getValue(Product.class);
                                if (existingProduct != null) {
                                    // Gán ID của sản phẩm cũ vào sản phẩm mới
                                    productToCheck.id = data.getKey();
                                    // (Tùy chọn) Có thể giữ lại số lượng cũ hoặc ghi đè.
                                    // Theo yêu cầu của bạn là "thay đổi thông tin", nên ta sẽ ghi đè số lượng mới.

                                    Toast.makeText(ProductDetailActivity.this, "Sản phẩm đã tồn tại! Đang cập nhật...", Toast.LENGTH_SHORT).show();
                                    saveToFirebase(productToCheck, false); // false vì giờ nó thành update
                                    return; // Tìm thấy 1 cái là dừng luôn
                                }
                            }
                        } else {
                            // TRƯỜNG HỢP KHÔNG TRÙNG: Tạo mới bình thường
                            saveToFirebase(productToCheck, true);
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull com.google.firebase.database.DatabaseError error) {
                        Toast.makeText(ProductDetailActivity.this, "Lỗi kiểm tra: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    // Tách hàm lưu ra riêng để tái sử dụng
    private void saveToFirebase(Product product, boolean isNewRecord) {
        // 1. Lưu sản phẩm
        FirebaseUtils.saveProduct(product);

        // 2. Ghi lịch sử (Logic cũ)
        if (!isNewRecord) { // Chỉ ghi log khi update
            int diff = product.inventoryQty - originalQty;
            if (diff != 0) {
                String type = (diff > 0) ? "NHAP" : "XUAT";
                int quantity = Math.abs(diff);
                double transPrice = (diff > 0) ? product.costPrice : product.price;
                SharedPreferences prefs = getSharedPreferences("AppConfig", Context.MODE_PRIVATE);
                String currentUser = prefs.getString("FULL_NAME", "Unknown User"); // Lấy tên đầy đủ
                Transaction trans = new Transaction(
                        product.id,
                        type,
                        quantity,
                        transPrice,
                        System.currentTimeMillis(),
                        currentUser
                );
                FirebaseUtils.logTransaction(trans);
            }
        }

        Toast.makeText(this, "Lưu thành công!", Toast.LENGTH_SHORT).show();
        finish();
    }
    private void deleteProduct() {
        if (currentProduct != null && currentProduct.id != null) {
            FirebaseUtils.deleteProduct(currentProduct.id);
            Toast.makeText(this, "Đã xóa sản phẩm", Toast.LENGTH_SHORT).show();
            finish();
        }
    }
}