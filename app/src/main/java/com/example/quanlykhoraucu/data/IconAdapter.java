package com.example.quanlykhoraucu.data;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.quanlykhoraucu.R;
import java.util.List;

public class IconAdapter extends RecyclerView.Adapter<IconAdapter.IconViewHolder> {

    private List<IconItem> mListIcon;
    private OnIconClickListener mListener;

    // Interface trả về đối tượng IconItem khi click
    public interface OnIconClickListener {
        void onIconClick(IconItem item);
    }

    // --- CLASS QUAN TRỌNG: ICON ITEM ---
    public static class IconItem {
        public String name;     // Tên hiển thị (Ví dụ: "Hoa")
        public String resName;  // Tên file ảnh (Ví dụ: "ic_flowers") <--- PHẢI CÓ CÁI NÀY
        public int resId;       // ID tài nguyên (R.drawable.ic_flowers)

        public IconItem(String name, String resName, int resId) {
            this.name = name;
            this.resName = resName;
            this.resId = resId;
        }
    }
    // -----------------------------------

    public IconAdapter(List<IconItem> list, OnIconClickListener listener) {
        this.mListIcon = list;
        this.mListener = listener;
    }

    @NonNull
    @Override
    public IconViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_icon_selection, parent, false); // Đảm bảo bạn có layout này
        return new IconViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull IconViewHolder holder, int position) {
        IconItem item = mListIcon.get(position);
        holder.imgIcon.setImageResource(item.resId);
        holder.tvName.setText(item.name);

        // Sự kiện click
        holder.itemView.setOnClickListener(v -> {
            // Đổi màu nền hoặc viền để biết đang chọn (Tùy chọn)
            if (mListener != null) {
                mListener.onIconClick(item); // Trả về item chứa resName chuẩn
            }
        });
    }

    @Override
    public int getItemCount() {
        return mListIcon == null ? 0 : mListIcon.size();
    }

    public static class IconViewHolder extends RecyclerView.ViewHolder {
        ImageView imgIcon;
        TextView tvName;

        public IconViewHolder(@NonNull View itemView) {
            super(itemView);
            // Đảm bảo ID trong item_icon_selection.xml khớp ở đây
            imgIcon = itemView.findViewById(R.id.img_icon_option);
            tvName = itemView.findViewById(R.id.tv_icon_name);
        }
    }
}