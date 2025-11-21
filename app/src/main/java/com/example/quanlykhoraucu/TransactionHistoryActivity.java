package com.example.quanlykhoraucu;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import com.example.quanlykhoraucu.adapter.TransactionAdapter;
import com.example.quanlykhoraucu.data.Transaction;
import com.example.quanlykhoraucu.utils.FirebaseUtils;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TransactionHistoryActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private TransactionAdapter adapter;
    private List<Transaction> mList;
    private String productId; // Đổi thành String
    private String productName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_history);

        // Ánh xạ View
        TextView tvTitle = findViewById(R.id.tv_history_title); // Đảm bảo bạn có ID này trong XML, hoặc xóa dòng này nếu không cần
        recyclerView = findViewById(R.id.recycler_view_history);

        // Cấu hình RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        mList = new ArrayList<>();
        adapter = new TransactionAdapter(mList);
        recyclerView.setAdapter(adapter);

        // Nhận dữ liệu từ Intent
        if (getIntent().hasExtra("PRODUCT_ID")) {
            productId = getIntent().getStringExtra("PRODUCT_ID");

            // Lấy tên sản phẩm để hiện lên tiêu đề (Optional)
            if (getIntent().hasExtra("PRODUCT_NAME")) {
                productName = getIntent().getStringExtra("PRODUCT_NAME");
                if (tvTitle != null) tvTitle.setText("Lịch sử: " + productName);
            }

            // Gọi hàm tải dữ liệu
            loadHistoryFromFirebase();
        } else {
            Toast.makeText(this, "Không xác định được sản phẩm", Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void loadHistoryFromFirebase() {
        // Query: Tìm trong bảng 'transactions' những dòng nào có 'productId' bằng ID đang xem
        FirebaseUtils.getTransactionsRef()
                .orderByChild("productId")
                .equalTo(productId)
                .addValueEventListener(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        mList.clear(); // Xóa list cũ để tránh trùng lặp

                        for (DataSnapshot data : snapshot.getChildren()) {
                            Transaction transaction = data.getValue(Transaction.class);
                            if (transaction != null) {
                                mList.add(transaction);
                            }
                        }

                        // Sắp xếp: Mới nhất lên đầu (Dựa vào timestamp)
                        Collections.sort(mList, (t1, t2) -> Long.compare(t2.timestamp, t1.timestamp));

                        // Cập nhật giao diện
                        adapter.notifyDataSetChanged();

                        if (mList.isEmpty()) {
                            Toast.makeText(TransactionHistoryActivity.this, "Chưa có lịch sử giao dịch nào.", Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Toast.makeText(TransactionHistoryActivity.this, "Lỗi tải lịch sử: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }
}