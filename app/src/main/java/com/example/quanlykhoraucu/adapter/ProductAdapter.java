package com.example.quanlykhoraucu.adapter;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.quanlykhoraucu.R;
import com.example.quanlykhoraucu.data.Product;
import com.example.quanlykhoraucu.utils.Constants; // Nếu bạn đã tạo file Constants

import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.ProductViewHolder> {

    private List<Product> productList;
    private OnItemClickListener listener;

    // 1. Interface
    public interface OnItemClickListener {
        void onItemClick(Product product);
    }

    // 2. Setter Listener
    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public ProductAdapter(List<Product> productList) {
        this.productList = productList;
    }

    public void setProducts(List<Product> products) {
        this.productList = products;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ProductViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Lưu ý: Đảm bảo tên layout trùng với tên file XML của bạn (item_productlist hoặc item_product_list)
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_product_list, parent, false);
        return new ProductViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProductViewHolder holder, int position) {
        Product currentProduct = productList.get(position);

        // Hiển thị thông tin cơ bản
        holder.tvName.setText(currentProduct.getName());
        holder.tvPrice.setText(String.format("%,.0f đ", currentProduct.price));

        // Hiển thị số lượng (Chỉ số)
        holder.tvQty.setText(String.valueOf(currentProduct.inventoryQty));

        // Hiển thị đơn vị vào ô nhỏ bên dưới
        if (holder.tvUnitLabel != null) {
            holder.tvUnitLabel.setText(currentProduct.unit);
        }

        // --- LOGIC CẢNH BÁO TỒN KHO ĐỘNG (QUAN TRỌNG) ---

        // 1. Lấy SharedPreferences
        Context context = holder.itemView.getContext();
        SharedPreferences prefs = context.getSharedPreferences("AppConfig", Context.MODE_PRIVATE);

        // 2. Lấy ngưỡng cài đặt riêng cho đơn vị này (VD: threshold_Kg, threshold_Hộp)
        // Key phải trùng khớp với logic lưu bên SettingsActivity
        String key = "threshold_" + currentProduct.unit;

        // Nếu chưa cài đặt cho đơn vị này, lấy mặc định là 10
        int limit = prefs.getInt(key, 10);

        // 3. So sánh và đổi màu
        if (currentProduct.inventoryQty <= limit) {
            // Sắp hết hàng -> Màu ĐỎ
            holder.tvQty.setTextColor(Color.parseColor("#D32F2F"));
        } else {
            // An toàn -> Màu XANH
            holder.tvQty.setTextColor(Color.parseColor("#388E3C"));
        }
        // ----------------------------------------------------

        // Xử lý click item
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onItemClick(currentProduct);
            }
        });
    }

    @Override
    public int getItemCount() {
        return productList == null ? 0 : productList.size();
    }

    static class ProductViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvName;
        private final TextView tvQty;
        private final TextView tvPrice;
        private final TextView tvUnitLabel;

        public ProductViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_product_name);
            tvQty = itemView.findViewById(R.id.tv_inventory_qty);
            tvPrice = itemView.findViewById(R.id.tv_price);
            tvUnitLabel = itemView.findViewById(R.id.tv_unit_label);
        }
    }
}