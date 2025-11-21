package com.example.quanlykhoraucu;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView; // Nhớ import cái này
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.example.quanlykhoraucu.adapter.ProductAdapter;
import com.example.quanlykhoraucu.data.Product;
import com.example.quanlykhoraucu.utils.FirebaseUtils;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class CategoryActivity extends AppCompatActivity {

    private TextView tvTitle;
    private RecyclerView recyclerView;
    private SearchView searchView; // Biến cho thanh tìm kiếm
    private ProductAdapter adapter;

    private List<Product> mListOriginal; // Danh sách gốc (Full data)
    private List<Product> mListDisplay;  // Danh sách hiển thị (Đã lọc)

    private String currentCategory;
    private String initialQuery = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_category);

        // 1. Ánh xạ View
        tvTitle = findViewById(R.id.tv_category_title);
        recyclerView = findViewById(R.id.recycler_view_products);
        FloatingActionButton fabAdd = findViewById(R.id.fab_add_product);
        searchView = findViewById(R.id.search_view_category); // Ánh xạ Search View

        // 2. Khởi tạo List và Adapter
        mListOriginal = new ArrayList<>();
        mListDisplay = new ArrayList<>();

        adapter = new ProductAdapter(mListDisplay); // Adapter gắn với list hiển thị
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // 3. Nhận dữ liệu từ Intent (Để biết đang xem danh mục nào)
        if (getIntent().hasExtra(MainActivity.EXTRA_CATEGORY)) {
            currentCategory = getIntent().getStringExtra(MainActivity.EXTRA_CATEGORY);
            tvTitle.setText(currentCategory);
        } else if (getIntent().hasExtra(MainActivity.EXTRA_SEARCH_QUERY)) {
            // Nếu từ trang chủ tìm kiếm sang
            initialQuery = getIntent().getStringExtra(MainActivity.EXTRA_SEARCH_QUERY);
            tvTitle.setText("Kết quả tìm kiếm");
            if (fabAdd != null) fabAdd.setVisibility(View.GONE);

            // Set text sẵn vào ô tìm kiếm
            searchView.setQuery(initialQuery, false);
        } else {
            currentCategory = "Tất Cả";
            tvTitle.setText(currentCategory);
        }

        // 4. Kiểm tra quyền Nhân Viên
        SharedPreferences prefs = getSharedPreferences("AppConfig", MODE_PRIVATE);
        String role = prefs.getString("USER_ROLE", "STAFF");
        if (role.equals("STAFF") && fabAdd != null) {
            fabAdd.setVisibility(View.GONE);
        }

        // 5. Sự kiện Click
        adapter.setOnItemClickListener(product -> {
            Intent intent = new Intent(CategoryActivity.this, ProductDetailActivity.class);
            intent.putExtra("PRODUCT_ID", product.id);
            startActivity(intent);
        });

        if (fabAdd != null) {
            fabAdd.setOnClickListener(v -> {
                Intent intent = new Intent(CategoryActivity.this, ProductDetailActivity.class);
                intent.putExtra("CATEGORY_NAME", currentCategory);
                startActivity(intent);
            });
        }

        // 6. Cấu hình Tìm kiếm tại chỗ
        setupLocalSearch();

        // 7. Lắng nghe dữ liệu từ Firebase
        listenForData();
    }

    private void setupLocalSearch() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                filterData(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                filterData(newText); // Lọc ngay khi gõ
                return true;
            }
        });
    }

    // Hàm lọc dữ liệu từ list Gốc sang list Hiển thị
    private void filterData(String query) {
        mListDisplay.clear();

        if (query == null || query.isEmpty()) {
            // Nếu không nhập gì -> Hiển thị hết (theo danh mục hiện tại)
            mListDisplay.addAll(mListOriginal);
        } else {
            // Chuẩn hóa từ khóa (bỏ dấu, chữ thường)
            String normalizedQuery = MainActivity.removeDiacritics(query);

            for (Product p : mListOriginal) {
                // Chuẩn hóa tên sản phẩm
                String normalizedName = MainActivity.removeDiacritics(p.name);

                // So sánh
                if (normalizedName.contains(normalizedQuery)) {
                    mListDisplay.add(p);
                }
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void listenForData() {
        FirebaseUtils.getProductsRef().addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                mListOriginal.clear();

                for (DataSnapshot data : snapshot.getChildren()) {
                    Product product = data.getValue(Product.class);
                    if (product != null) {
                        // Chỉ lấy những sản phẩm thuộc danh mục hiện tại (nếu không phải xem Tất cả)
                        // Nếu là chế độ Tìm kiếm từ trang chủ (initialQuery) thì lấy hết để lọc sau
                        if (initialQuery != null || "Tất Cả".equals(currentCategory) || product.category.equals(currentCategory)) {
                            mListOriginal.add(product);
                        }
                    }
                }

                // Sau khi tải xong dữ liệu gốc, thực hiện lọc (nếu đang có từ khóa trong ô tìm kiếm)
                String currentQuery = searchView.getQuery().toString();
                filterData(currentQuery);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(CategoryActivity.this, "Lỗi tải dữ liệu: " + error.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}