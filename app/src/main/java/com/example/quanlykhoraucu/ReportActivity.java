package com.example.quanlykhoraucu;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import com.example.quanlykhoraucu.adapter.ProductAdapter;
import com.example.quanlykhoraucu.data.Product;
import com.example.quanlykhoraucu.data.Transaction;
import com.example.quanlykhoraucu.utils.FirebaseUtils; // Sử dụng Firebase
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ReportActivity extends AppCompatActivity {

    private TextView tvTotalInventoryValue, tvMonthlyProfit;
    private BarChart barChart;
    private RecyclerView rvLowStock, rvTopSelling;
    private ProductAdapter lowStockAdapter, topSellingAdapter;

    private static final DecimalFormat DECIMAL_FORMAT = new DecimalFormat("#,### VNĐ");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report);

        // 1. Ánh xạ View
        tvTotalInventoryValue = findViewById(R.id.tv_total_inventory_value);
        tvMonthlyProfit = findViewById(R.id.tv_monthly_profit);
        barChart = findViewById(R.id.barChart);
        rvLowStock = findViewById(R.id.rv_low_stock);
        rvTopSelling = findViewById(R.id.rv_top_selling);

        // 2. Cấu hình RecyclerView
        rvLowStock.setLayoutManager(new LinearLayoutManager(this));
        rvTopSelling.setLayoutManager(new LinearLayoutManager(this));

        // 3. Tải dữ liệu từ Firebase
        loadInventoryData(); // Tải tồn kho & Cảnh báo
        loadTransactionData(); // Tải doanh thu & Biểu đồ
    }

    // --- PHẦN 1: TẢI DỮ LIỆU SẢN PHẨM (Tồn kho & Cảnh báo) ---
    private void loadInventoryData() {
        FirebaseUtils.getProductsRef().addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                double totalValue = 0;
                List<Product> lowStockList = new ArrayList<>();
                SharedPreferences prefs = getSharedPreferences("AppConfig", MODE_PRIVATE);

                for (DataSnapshot data : snapshot.getChildren()) {
                    Product p = data.getValue(Product.class);
                    if (p != null) {
                        // 1. Tính tổng giá trị tồn kho (Giá bán * Số lượng)
                        totalValue += (p.price * p.inventoryQty);

                        // 2. Kiểm tra cảnh báo hết hàng (Theo từng đơn vị)
                        String key = "threshold_" + p.unit;
                        int limit = prefs.getInt(key, 10); // Mặc định 10 nếu chưa cài
                        if (p.inventoryQty <= limit) {
                            lowStockList.add(p);
                        }
                    }
                }

                // Cập nhật UI
                tvTotalInventoryValue.setText(DECIMAL_FORMAT.format(totalValue));

                // Hiển thị danh sách cảnh báo
                lowStockAdapter = new ProductAdapter(lowStockList);
                rvLowStock.setAdapter(lowStockAdapter);
                lowStockAdapter.setOnItemClickListener(null); // Chỉ xem, không click
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) { }
        });
    }

    // --- PHẦN 2: TẢI DỮ LIỆU GIAO DỊCH (Doanh thu, Biểu đồ, Top bán) ---
    private void loadTransactionData() {
        FirebaseUtils.getTransactionsRef().addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                double revenue = 0;
                double cost = 0;
                float countImportMoney = 0;
                float countExportMoney = 0;

                // Map đếm số lượng xuất để tìm Top Bán Chạy
                Map<String, Integer> productExportCountMap = new HashMap<>();

                // Xác định thời gian tháng này
                Calendar cal = Calendar.getInstance();
                cal.set(Calendar.DAY_OF_MONTH, 1);
                cal.set(Calendar.HOUR_OF_DAY, 0);
                long startMonth = cal.getTimeInMillis();
                long endMonth = System.currentTimeMillis();

                for (DataSnapshot data : snapshot.getChildren()) {
                    Transaction t = data.getValue(Transaction.class);
                    if (t != null) {
                        // Chỉ tính giao dịch trong tháng này
                        if (t.timestamp >= startMonth && t.timestamp <= endMonth) {
                            double totalMoney = t.price * t.quantity;

                            if ("XUAT".equals(t.type)) {
                                revenue += totalMoney;
                                countExportMoney += totalMoney;

                                // Cộng dồn cho Top Bán Chạy (Key là ProductID)
                                int currentQty = productExportCountMap.containsKey(t.productId) ? productExportCountMap.get(t.productId) : 0;
                                productExportCountMap.put(t.productId, currentQty + t.quantity);

                            } else if ("NHAP".equals(t.type)) {
                                cost += totalMoney;
                                countImportMoney += totalMoney;
                            }
                        }
                    }
                }

                // 1. Cập nhật Lợi Nhuận
                double monthlyProfit = revenue - cost;
                tvMonthlyProfit.setText(DECIMAL_FORMAT.format(monthlyProfit));
                if (monthlyProfit >= 0) {
                    tvMonthlyProfit.setTextColor(Color.parseColor("#388E3C"));
                } else {
                    tvMonthlyProfit.setTextColor(Color.parseColor("#D32F2F"));
                }

                // 2. Vẽ Biểu đồ
                setupBarChart(countImportMoney, countExportMoney);

                // 3. Xử lý Top Bán Chạy (Cần lấy tên sản phẩm từ ID)
                loadTopSellingProducts(productExportCountMap);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) { }
        });
    }

    // Hàm phụ: Lấy thông tin sản phẩm cho Top Bán Chạy
    private void loadTopSellingProducts(Map<String, Integer> exportMap) {
        // Sắp xếp Map giảm dần
        List<Map.Entry<String, Integer>> sortedList = new ArrayList<>(exportMap.entrySet());
        sortedList.sort((e1, e2) -> e2.getValue().compareTo(e1.getValue()));

        // Lấy top 5 ID
        List<String> topIds = new ArrayList<>();
        int count = 0;
        for (Map.Entry<String, Integer> entry : sortedList) {
            if (count >= 5) break;
            topIds.add(entry.getKey());
            count++;
        }

        // Truy vấn Firebase để lấy thông tin chi tiết của các ID này
        // (Cách đơn giản: Lấy lại list Product đã load ở phần Inventory, nhưng ở đây ta query lại cho chắc)
        FirebaseUtils.getProductsRef().get().addOnSuccessListener(snapshot -> {
            List<Product> topList = new ArrayList<>();
            for (DataSnapshot data : snapshot.getChildren()) {
                Product p = data.getValue(Product.class);
                if (p != null && topIds.contains(p.id)) {
                    // Gán số lượng đã bán vào biến tạm nào đó để hiển thị (nếu muốn)
                    // Ở đây ta cứ hiện sản phẩm ra đã
                    topList.add(p);
                }
            }
            // Sắp xếp lại topList theo đúng thứ tự của topIds (vì Firebase trả về không theo thứ tự)
            List<Product> finalTopList = new ArrayList<>();
            for (String id : topIds) {
                for (Product p : topList) {
                    if (p.id.equals(id)) {
                        finalTopList.add(p);
                        break;
                    }
                }
            }

            topSellingAdapter = new ProductAdapter(finalTopList);
            rvTopSelling.setAdapter(topSellingAdapter);
            topSellingAdapter.setOnItemClickListener(null);
        });
    }

    // Hàm vẽ biểu đồ (Giữ nguyên logic cũ)
    private void setupBarChart(float importMoney, float exportMoney) {
        int currentNightMode = getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        boolean isDarkMode = currentNightMode == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        int textColor = isDarkMode ? Color.WHITE : Color.BLACK;

        ArrayList<BarEntry> entries = new ArrayList<>();
        entries.add(new BarEntry(0, importMoney));
        entries.add(new BarEntry(1, exportMoney));

        BarDataSet dataSet = new BarDataSet(entries, "Tổng giá trị (VNĐ)");
        dataSet.setColors(Color.parseColor("#4CAF50"), Color.parseColor("#F44336"));
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(textColor);

        dataSet.setValueFormatter(new com.github.mikephil.charting.formatter.ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return DECIMAL_FORMAT.format(value);
            }
        });

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.5f);

        barChart.setData(barData);
        barChart.getDescription().setEnabled(false);
        barChart.getLegend().setEnabled(true);
        barChart.getLegend().setTextColor(textColor);

        XAxis xAxis = barChart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(new String[]{"NHẬP", "XUẤT"}));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);
        xAxis.setTextColor(textColor);
        xAxis.setAxisLineColor(textColor);

        barChart.getAxisRight().setEnabled(false);
        barChart.getAxisLeft().setAxisMinimum(0f);
        barChart.getAxisLeft().setTextColor(textColor);
        barChart.getAxisLeft().setAxisLineColor(textColor);
        barChart.getAxisLeft().setValueFormatter(new com.github.mikephil.charting.formatter.ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return DECIMAL_FORMAT.format(value);
            }
        });

        barChart.animateY(1000);
        barChart.invalidate();
    }
}