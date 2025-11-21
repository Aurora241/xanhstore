package com.example.quanlykhoraucu;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.annotation.NonNull;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.example.quanlykhoraucu.data.Product;
import com.example.quanlykhoraucu.utils.Constants;
import com.example.quanlykhoraucu.utils.FirebaseUtils;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

public class SettingsActivity extends AppCompatActivity {

    private LinearLayout layoutThresholdsContainer;
    private SharedPreferences prefs;
    private ActivityResultLauncher<String> generalImportLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        prefs = getSharedPreferences("AppConfig", MODE_PRIVATE);

        layoutThresholdsContainer = findViewById(R.id.layout_thresholds_container);

        Button btnSave = findViewById(R.id.btn_save_threshold);
        Button btnExportCSV = findViewById(R.id.btn_export_csv);
        Button btnDataManage = findViewById(R.id.btn_data_management);

        // 1. CẤU HÌNH NGƯỠNG (Tự động tạo ô nhập)
        generateThresholdInputs();

        btnSave.setOnClickListener(v -> saveThresholds());

        // 2. ĐĂNG KÝ TRÌNH CHỌN FILE
        setupFilePicker();

        // 3. SỰ KIỆN NÚT QUẢN LÝ DỮ LIỆU
        if (btnDataManage != null) {
            btnDataManage.setOnClickListener(v -> showDataOptionsDialog());
        }

        // 4. SỰ KIỆN NÚT XUẤT
        if (btnExportCSV != null) {
            btnExportCSV.setOnClickListener(v -> exportToCSV());
        }
    }

    // --- CÁC HÀM XỬ LÝ FILE ---

    private void setupFilePicker() {
        generalImportLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null) {
                String fileName = getFileName(uri).toLowerCase();
                if (fileName.endsWith(".csv")) {
                    importFromCSV(uri);
                } else {
                    importFromSQLiteDB(uri);
                }
            }
        });
    }

    private void showDataOptionsDialog() {
        String[] options = {
                "📤  1. Xuất dữ liệu ra Excel (.CSV)",
                "📥  2. Nhập dữ liệu (File .CSV hoặc .db cũ)"
        };

        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Quản lý Dữ liệu");
        builder.setItems(options, (dialog, which) -> {
            switch (which) {
                case 0:
                    exportToCSV();
                    break;
                case 1:
                    Toast.makeText(this, "Vui lòng chọn file .csv hoặc .db", Toast.LENGTH_SHORT).show();
                    generalImportLauncher.launch("*/*");
                    break;
            }
        });
        builder.show();
    }

    private String getFileName(Uri uri) {
        String result = null;
        if (uri.getScheme().equals("content")) {
            try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if(index >= 0) result = cursor.getString(index);
                }
            }
        }
        if (result == null) {
            result = uri.getPath();
            int cut = result.lastIndexOf('/');
            if (cut != -1) {
                result = result.substring(cut + 1);
            }
        }
        return result;
    }

    // --- HÀM NHẬP/XUẤT ---

    private void importFromCSV(Uri uri) {
        Toast.makeText(this, "Đang đọc CSV...", Toast.LENGTH_SHORT).show();
        Executors.newSingleThreadExecutor().execute(() -> {
            int count = 0;
            try {
                InputStream inputStream = getContentResolver().openInputStream(uri);
                BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
                String line;
                reader.readLine();
                while ((line = reader.readLine()) != null) {
                    try {
                        String[] tokens = line.split(",");
                        if (tokens.length >= 7) {
                            String id = cleanString(tokens[0]);
                            String name = cleanString(tokens[1]);
                            String category = cleanString(tokens[2]);
                            double cost = Double.parseDouble(cleanString(tokens[3]));
                            double price = Double.parseDouble(cleanString(tokens[4]));
                            int qty = Integer.parseInt(cleanString(tokens[5]));
                            String unit = cleanString(tokens[6]);
                            Product p = new Product(id, name, category, unit, price, cost, qty);
                            if (id.isEmpty() || id.equals("null")) FirebaseUtils.saveProduct(p);
                            else FirebaseUtils.getProductsRef().child(id).setValue(p);
                            count++;
                        }
                    } catch (Exception e) { e.printStackTrace(); }
                }
                reader.close();
                int finalCount = count;
                runOnUiThread(() -> Toast.makeText(this, "Đã nhập " + finalCount + " món từ CSV!", Toast.LENGTH_LONG).show());
            } catch (IOException e) {
                runOnUiThread(() -> Toast.makeText(this, "Lỗi đọc file CSV", Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void importFromSQLiteDB(Uri uri) {
        Toast.makeText(this, "Đang đọc DB cũ...", Toast.LENGTH_SHORT).show();
        Executors.newSingleThreadExecutor().execute(() -> {
            File tempFile = null;
            SQLiteDatabase sqliteDB = null;
            int count = 0;
            try {
                tempFile = new File(getCacheDir(), "temp_restore.db");
                InputStream inputStream = getContentResolver().openInputStream(uri);
                FileOutputStream outputStream = new FileOutputStream(tempFile);
                byte[] buffer = new byte[1024];
                int length;
                while ((length = inputStream.read(buffer)) > 0) outputStream.write(buffer, 0, length);
                outputStream.close();
                inputStream.close();

                sqliteDB = SQLiteDatabase.openDatabase(tempFile.getPath(), null, SQLiteDatabase.OPEN_READONLY);
                Cursor cursor = sqliteDB.rawQuery("SELECT * FROM products", null);

                if (cursor != null && cursor.moveToFirst()) {
                    int idxName = cursor.getColumnIndex("name");
                    int idxCategory = cursor.getColumnIndex("category");
                    int idxUnit = cursor.getColumnIndex("unit");
                    int idxPrice = cursor.getColumnIndex("price");
                    int idxCost = cursor.getColumnIndex("costPrice");
                    if (idxCost == -1) idxCost = cursor.getColumnIndex("cost_price");
                    int idxQty = cursor.getColumnIndex("inventoryQty");
                    if (idxQty == -1) idxQty = cursor.getColumnIndex("inventory_qty");

                    do {
                        try {
                            String name = cursor.getString(idxName);
                            String category = cursor.getString(idxCategory);
                            String unit = cursor.getString(idxUnit);
                            double price = cursor.getDouble(idxPrice);
                            double cost = (idxCost != -1) ? cursor.getDouble(idxCost) : 0;
                            int qty = (idxQty != -1) ? cursor.getInt(idxQty) : 0;
                            Product p = new Product(null, name, category, unit, price, cost, qty);
                            FirebaseUtils.saveProduct(p);
                            count++;
                        } catch (Exception e) { e.printStackTrace(); }
                    } while (cursor.moveToNext());
                    cursor.close();
                }
                int finalCount = count;
                runOnUiThread(() -> Toast.makeText(this, "Đã khôi phục " + finalCount + " sản phẩm!", Toast.LENGTH_LONG).show());
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> Toast.makeText(this, "Lỗi đọc file DB: " + e.getMessage(), Toast.LENGTH_LONG).show());
            } finally {
                if (sqliteDB != null) sqliteDB.close();
                if (tempFile != null) tempFile.delete();
            }
        });
    }

    // --- CẤU HÌNH NGƯỠNG ---

    private void generateThresholdInputs() {
        layoutThresholdsContainer.removeAllViews();
        for (String unit : Constants.UNITS) {
            int savedValue = prefs.getInt("threshold_" + unit, Constants.DEFAULT_THRESHOLD);
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            params.setMargins(0, 0, 0, 16);
            row.setLayoutParams(params);

            TextView tvLabel = new TextView(this);
            tvLabel.setText(unit + ":");
            tvLabel.setWidth(200);
            tvLabel.setTextSize(16);

            EditText etInput = new EditText(this);
            etInput.setInputType(InputType.TYPE_CLASS_NUMBER);
            etInput.setText(String.valueOf(savedValue));
            etInput.setHint("Số lượng");
            LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.0f);
            etInput.setLayoutParams(inputParams);

            row.addView(tvLabel);
            row.addView(etInput);
            layoutThresholdsContainer.addView(row);
        }
    }

    private void saveThresholds() {
        SharedPreferences.Editor editor = prefs.edit();
        for (int i = 0; i < layoutThresholdsContainer.getChildCount(); i++) {
            LinearLayout row = (LinearLayout) layoutThresholdsContainer.getChildAt(i);
            EditText etInput = (EditText) row.getChildAt(1);
            String unitName = Constants.UNITS[i];
            String valueStr = etInput.getText().toString();
            if (!valueStr.isEmpty()) {
                int value = Integer.parseInt(valueStr);
                editor.putInt("threshold_" + unitName, value);
            }
        }
        editor.apply();
        Toast.makeText(this, "Đã cập nhật cấu hình!", Toast.LENGTH_SHORT).show();
    }

    private void exportToCSV() {
        Toast.makeText(this, "Đang tải dữ liệu...", Toast.LENGTH_SHORT).show();
        FirebaseUtils.getProductsRef().addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Product> products = new ArrayList<>();
                for (DataSnapshot data : snapshot.getChildren()) {
                    Product p = data.getValue(Product.class);
                    if (p != null) products.add(p);
                }
                createAndShareCsvFile(products);
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) { }
        });
    }

    private void createAndShareCsvFile(List<Product> products) {
        try {
            String fileName = "KhoRauCu_Data_" + System.currentTimeMillis() + ".csv";
            File file = new File(getExternalFilesDir(null), fileName);
            FileWriter writer = new FileWriter(file);
            writer.append("\uFEFFID,Tên Sản Phẩm,Danh Mục,Giá Nhập,Giá Bán,Tồn Kho,Đơn Vị\n");
            for (Product p : products) {
                writer.append(escapeCSV(p.id)).append(",");
                writer.append(escapeCSV(p.name)).append(",");
                writer.append(escapeCSV(p.category)).append(",");
                writer.append(String.valueOf(p.costPrice)).append(",");
                writer.append(String.valueOf(p.price)).append(",");
                writer.append(String.valueOf(p.inventoryQty)).append(",");
                writer.append(escapeCSV(p.unit)).append("\n");
            }
            writer.flush();
            writer.close();
            shareFile(file, "Lưu file CSV");
        } catch (IOException e) {
            Toast.makeText(this, "Lỗi xuất file", Toast.LENGTH_SHORT).show();
        }
    }

    private void shareFile(File file, String title) {
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".provider", file);
        Intent intent = new Intent(Intent.ACTION_SEND);
        intent.setType("text/csv");
        intent.putExtra(Intent.EXTRA_STREAM, uri);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(intent, title));
    }

    private String escapeCSV(String data) {
        if (data == null) return "";
        if (data.contains(",")) return "\"" + data + "\"";
        return data;
    }

    private String cleanString(String input) {
        if (input == null) return "";
        return input.replace("\"", "").trim();
    }
}