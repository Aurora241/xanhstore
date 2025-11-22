package com.example.quanlykhoraucu.adapter;

import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.quanlykhoraucu.R;
import com.example.quanlykhoraucu.data.Category;
import com.example.quanlykhoraucu.utils.ImageUtils;

import java.util.List;

public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder> {

    // 1. CHỈ KHAI BÁO 1 BỘ BIẾN DUY NHẤT
    private List<Category> mListCategory;
    private OnCategoryClickListener mListener;

    public interface OnCategoryClickListener {
        void onClick(Category category);
        void onLongClick(Category category);
    }

    // 2. CONSTRUCTOR: Gán dữ liệu vào đúng biến mListCategory
    public CategoryAdapter(List<Category> list, OnCategoryClickListener listener) {
        this.mListCategory = list;
        this.mListener = listener;
    }

    @NonNull
    @Override
    public CategoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_category, parent, false);
        return new CategoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CategoryViewHolder holder, int position) {
        Category cat = mListCategory.get(position);
        if (cat == null) return;

        holder.tvName.setText(cat.name != null ? cat.name : "Không tên");

        try {
            String type = (cat.type != null) ? cat.type : "DEFAULT";
            String rawResource = (cat.resource != null) ? cat.resource : "ic_fruits";

            if ("BASE64".equals(type)) {
                // Xử lý ảnh upload (Giữ nguyên)
                Bitmap bitmap = ImageUtils.stringToBitmap(rawResource);
                if (bitmap != null) holder.imgIcon.setImageBitmap(bitmap);
                else holder.imgIcon.setImageResource(R.drawable.ic_fruits);
            } else {
                // --- XỬ LÝ ICON CÓ SẴN (ĐÃ NÂNG CẤP) ---

                // 1. Xóa khoảng trắng thừa (quan trọng)
                String iconName = rawResource.trim();

                // 2. Lấy Context để dùng nhiều lần
                android.content.Context context = holder.itemView.getContext();
                String packageName = context.getPackageName();

                // 3. Thử tìm lần 1: Tìm chính xác tên
                int resId = context.getResources().getIdentifier(iconName, "drawable", packageName);

                // 4. Thử tìm lần 2: Nếu không thấy, thử thêm tiền tố "ic_" (Phòng trường hợp lưu thiếu)
                if (resId == 0 && !iconName.startsWith("ic_")) {
                    resId = context.getResources().getIdentifier("ic_" + iconName, "drawable", packageName);
                }

                // 5. Kiểm tra kết quả
                if (resId != 0) {
                    holder.imgIcon.setImageResource(resId);
                } else {
                    // Vẫn không tìm thấy -> Hiện trái cây
                    holder.imgIcon.setImageResource(R.drawable.ic_fruits);

                    // [MẸO DEBUG] In ra Logcat để bạn biết tại sao lỗi
                    System.out.println("DEBUG_ERR: Không tìm thấy file ảnh nào tên là [" + iconName + "] hoặc [ic_" + iconName + "]");
                }
            }
        } catch (Exception e) {
            holder.imgIcon.setImageResource(R.drawable.ic_fruits);
            e.printStackTrace();
        }

        // Sự kiện click (Giữ nguyên)
        holder.itemView.setOnClickListener(v -> {
            if (mListener != null) mListener.onClick(cat);
        });
        holder.itemView.setOnLongClickListener(v -> {
            if (mListener != null) mListener.onLongClick(cat);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        // 4. Đếm trên mListCategory
        return mListCategory == null ? 0 : mListCategory.size();
    }

    public static class CategoryViewHolder extends RecyclerView.ViewHolder {
        private ImageView imgIcon;
        private TextView tvName;

        public CategoryViewHolder(@NonNull View itemView) {
            super(itemView);
            imgIcon = itemView.findViewById(R.id.img_category_icon);
            tvName = itemView.findViewById(R.id.tv_category_name);
        }
    }
}