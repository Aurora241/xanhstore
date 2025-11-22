package com.example.quanlykhoraucu;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.app.DatePickerDialog; // <--- IMPORT QUAN TRỌNG
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;
import com.google.android.material.button.MaterialButton;

import com.example.quanlykhoraucu.adapter.ProductAdapter;
import com.example.quanlykhoraucu.data.Product;
import com.example.quanlykhoraucu.data.Transaction;
import com.example.quanlykhoraucu.utils.FirebaseUtils;
import com.github.mikephil.charting.charts.BarChart;
// ... (giữ nguyên các import chart cũ)
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ReportActivity extends AppCompatActivity {

    // Views
    private RadioGroup radioGroupMode;
    private TextView tvRevenue, tvProfit, tvOrderCount, tvInventoryValue, tvSelectedDate;
    private MaterialButton btnOpenCalendar;
    private LinearLayout layoutDatePicker; // Bấm vào cả cụm để mở lịch

    private BarChart barChart;
    private RecyclerView rvLowStock, rvTopSelling;

    // Data & Logic
    private List<Transaction> allTransactions = new ArrayList<>();
    private List<Product> allProducts = new ArrayList<>();
    private ProductAdapter lowStockAdapter, topSellingAdapter;

    private Calendar selectedCalendar = Calendar.getInstance();
    private boolean isViewByMonth = false;
    private static final DecimalFormat DECIMAL_FORMAT = new DecimalFormat("#,###");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report);

        initViews();
        setupEvents();
        loadDataFromFirebase();

        // Cập nhật text ngày lúc đầu
        updateDateLabel();
    }

    private void initViews() {
        // Xóa calendarView, thêm các nút mới
        radioGroupMode = findViewById(R.id.radioGroupMode);
        tvSelectedDate = findViewById(R.id.tv_selected_date);
        btnOpenCalendar = findViewById(R.id.btn_open_calendar);
        layoutDatePicker = findViewById(R.id.layout_date_picker);

        tvRevenue = findViewById(R.id.tv_revenue);
        tvProfit = findViewById(R.id.tv_profit);
        tvOrderCount = findViewById(R.id.tv_order_count);
        tvInventoryValue = findViewById(R.id.tv_inventory_value);

        barChart = findViewById(R.id.barChart);
        rvLowStock = findViewById(R.id.rv_low_stock);
        rvTopSelling = findViewById(R.id.rv_top_selling);

        rvLowStock.setLayoutManager(new LinearLayoutManager(this));
        rvTopSelling.setLayoutManager(new LinearLayoutManager(this));
    }

    private void setupEvents() {
        // 1. Sự kiện mở lịch (DatePickerDialog)
        View.OnClickListener openCalendarAction = v -> showDatePickerDialog();

        btnOpenCalendar.setOnClickListener(openCalendarAction);
        layoutDatePicker.setOnClickListener(openCalendarAction);

        // 2. Sự kiện đổi chế độ Ngày/Tháng
        radioGroupMode.setOnCheckedChangeListener((group, checkedId) -> {
            isViewByMonth = (checkedId == R.id.rb_month);
            updateDateLabel(); // Cập nhật lại text hiển thị
            updateStatistics(); // Tính toán lại số liệu
        });
    }

    // --- HÀM HIỂN THỊ CỬA SỔ LỊCH ---
    private void showDatePickerDialog() {
        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, year, month, dayOfMonth) -> {
                    // Khi người dùng chọn xong ngày
                    selectedCalendar.set(Calendar.YEAR, year);
                    selectedCalendar.set(Calendar.MONTH, month);
                    selectedCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                    updateDateLabel(); // Cập nhật text
                    updateStatistics(); // Tính lại số liệu
                },
                selectedCalendar.get(Calendar.YEAR),
                selectedCalendar.get(Calendar.MONTH),
                selectedCalendar.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }

    // Hàm cập nhật text hiển thị ngày
    private void updateDateLabel() {
        SimpleDateFormat sdf;
        if (isViewByMonth) {
            sdf = new SimpleDateFormat("MM/yyyy", Locale.getDefault());
            tvSelectedDate.setText(sdf.format(selectedCalendar.getTime())); // Chỉ hiện Tháng/Năm
        } else {
            sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            tvSelectedDate.setText(sdf.format(selectedCalendar.getTime())); // Hiện đầy đủ
        }
    }

    // --- PHẦN DƯỚI GIỮ NGUYÊN (Logic tính toán) ---
    // Copy lại hàm loadDataFromFirebase, updateStatistics, updateTopSellingList, setupBarChart từ bài trước
    // CHỈ CẦN LƯU Ý: Trong updateStatistics, xóa dòng set text cho tvSelectedDate đi vì đã có hàm updateDateLabel lo rồi.

    private void loadDataFromFirebase() {
        // ... (Code y hệt bài trước) ...
        FirebaseUtils.getProductsRef().addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allProducts.clear();
                double totalInvValue = 0;
                List<Product> lowStockList = new ArrayList<>();
                SharedPreferences prefs = getSharedPreferences("AppConfig", MODE_PRIVATE);

                for (DataSnapshot data : snapshot.getChildren()) {
                    Product p = data.getValue(Product.class);
                    if (p != null) {
                        allProducts.add(p);
                        totalInvValue += (p.price * p.inventoryQty);
                        int limit = prefs.getInt("threshold_" + p.unit, 10);
                        if (p.inventoryQty <= limit) {
                            lowStockList.add(p);
                        }
                    }
                }
                tvInventoryValue.setText(DECIMAL_FORMAT.format(totalInvValue) + " đ");
                lowStockAdapter = new ProductAdapter(lowStockList);
                rvLowStock.setAdapter(lowStockAdapter);
                updateStatistics();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) { }
        });

        FirebaseUtils.getTransactionsRef().addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                allTransactions.clear();
                for (DataSnapshot data : snapshot.getChildren()) {
                    Transaction t = data.getValue(Transaction.class);
                    if (t != null) allTransactions.add(t);
                }
                updateStatistics();
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) { }
        });
    }

    private void updateStatistics() {
        if (allTransactions.isEmpty()) return;

        double revenue = 0;
        double cost = 0;
        int orderCount = 0;
        Map<String, Integer> productSalesMap = new HashMap<>();

        SimpleDateFormat sdfFilter;
        if (isViewByMonth) {
            sdfFilter = new SimpleDateFormat("MM/yyyy", Locale.getDefault());
        } else {
            sdfFilter = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        }
        String targetDate = sdfFilter.format(selectedCalendar.getTime());

        for (Transaction t : allTransactions) {
            String transDate = sdfFilter.format(t.timestamp);
            if (transDate.equals(targetDate)) {
                double totalMoney = t.price * t.quantity;
                if ("XUAT".equals(t.type)) {
                    revenue += totalMoney;
                    orderCount++;
                    int qty = productSalesMap.getOrDefault(t.productId, 0);
                    productSalesMap.put(t.productId, qty + t.quantity);
                } else if ("NHAP".equals(t.type)) {
                    cost += totalMoney;
                }
            }
        }

        tvRevenue.setText(DECIMAL_FORMAT.format(revenue) + " đ");
        tvOrderCount.setText(String.valueOf(orderCount));
        double profit = revenue - cost;
        tvProfit.setText(DECIMAL_FORMAT.format(profit) + " đ");
        tvProfit.setTextColor(profit >= 0 ? Color.parseColor("#388E3C") : Color.parseColor("#D32F2F"));

        setupBarChart((float) cost, (float) revenue);
        updateTopSellingList(productSalesMap);
    }

    private void updateTopSellingList(Map<String, Integer> salesMap) {
        // ... (Giữ nguyên code cũ) ...
        List<Map.Entry<String, Integer>> sortedList = new ArrayList<>(salesMap.entrySet());
        sortedList.sort((e1, e2) -> e2.getValue().compareTo(e1.getValue()));

        List<Product> topProducts = new ArrayList<>();
        int count = 0;
        for (Map.Entry<String, Integer> entry : sortedList) {
            if (count >= 5) break;
            for (Product p : allProducts) {
                if (p.id.equals(entry.getKey())) {
                    topProducts.add(p);
                    break;
                }
            }
            count++;
        }
        topSellingAdapter = new ProductAdapter(topProducts);
        rvTopSelling.setAdapter(topSellingAdapter);
    }

    private void setupBarChart(float importVal, float exportVal) {
        // ... (Giữ nguyên code cũ) ...
        int currentNightMode = getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK;
        int textColor = (currentNightMode == android.content.res.Configuration.UI_MODE_NIGHT_YES) ? Color.WHITE : Color.BLACK;

        ArrayList<BarEntry> entries = new ArrayList<>();
        entries.add(new BarEntry(0, importVal));
        entries.add(new BarEntry(1, exportVal));

        BarDataSet dataSet = new BarDataSet(entries, "Giá trị (VNĐ)");
        dataSet.setColors(Color.parseColor("#F44336"), Color.parseColor("#4CAF50"));
        dataSet.setValueTextColor(textColor);
        dataSet.setValueTextSize(12f);
        dataSet.setValueFormatter(new com.github.mikephil.charting.formatter.ValueFormatter() {
            @Override public String getFormattedValue(float value) { return DECIMAL_FORMAT.format(value); }
        });

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.6f);

        barChart.setData(barData);
        barChart.getDescription().setEnabled(false);
        barChart.getLegend().setTextColor(textColor);

        XAxis xAxis = barChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(new String[]{"NHẬP", "XUẤT"}));
        xAxis.setTextColor(textColor);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);

        barChart.getAxisLeft().setTextColor(textColor);
        barChart.getAxisRight().setEnabled(false);
        barChart.animateY(800);
        barChart.invalidate();
    }
}