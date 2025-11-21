package com.example.quanlykhoraucu.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.quanlykhoraucu.R;
import com.example.quanlykhoraucu.data.Transaction;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder> {

    private List<Transaction> transactionList;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

    public TransactionAdapter(List<Transaction> transactionList) {
        this.transactionList = transactionList;
    }

    @NonNull
    @Override
    public TransactionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_transaction, parent, false);
        return new TransactionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TransactionViewHolder holder, int position) {
        Transaction currentTransaction = transactionList.get(position);
        boolean isImport = "NHAP".equals(currentTransaction.type);

        holder.tvType.setText(isImport ? "NHẬP KHO" : "XUẤT KHO");
        int color = isImport ?
                holder.itemView.getContext().getResources().getColor(android.R.color.holo_green_dark) :
                holder.itemView.getContext().getResources().getColor(android.R.color.holo_red_dark);
        holder.tvType.setTextColor(color);

        double totalPrice = currentTransaction.price * currentTransaction.quantity;
        String priceLabel = isImport ? "Giá vốn: " : "Giá bán: ";

        holder.tvQty.setText(String.format("SL: %d | %s %,.0f đ",
                currentTransaction.quantity,
                priceLabel,
                currentTransaction.price));

        holder.tvPrice.setText(String.format("Tổng: %,.0f đ", totalPrice));
        holder.tvDate.setText(dateFormat.format(new Date(currentTransaction.timestamp)));

        // 👇 HIỂN THỊ NGƯỜI THỰC HIỆN
        if (currentTransaction.userName != null && !currentTransaction.userName.isEmpty()) {
            holder.tvUser.setText("Bởi: " + currentTransaction.userName);
            holder.tvUser.setVisibility(View.VISIBLE);
        } else {
            holder.tvUser.setVisibility(View.GONE); // Ẩn nếu là giao dịch cũ chưa có tên
        }
    }

    @Override
    public int getItemCount() {
        return transactionList == null ? 0 : transactionList.size();
    }

    static class TransactionViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvType, tvQty, tvPrice, tvDate, tvUser; // Thêm tvUser

        public TransactionViewHolder(@NonNull View itemView) {
            super(itemView);
            tvType = itemView.findViewById(R.id.tv_trans_type);
            tvQty = itemView.findViewById(R.id.tv_trans_qty);
            tvPrice = itemView.findViewById(R.id.tv_trans_price);
            tvDate = itemView.findViewById(R.id.tv_trans_date);
            tvUser = itemView.findViewById(R.id.tv_trans_user); // Ánh xạ ID mới
        }
    }
}