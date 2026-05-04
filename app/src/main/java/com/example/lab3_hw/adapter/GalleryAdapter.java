package com.example.lab3_hw.adapter;

import android.annotation.SuppressLint;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.paging.PagingDataAdapter;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.example.lab3_hw.databinding.ItemImageBinding;
import com.example.lab3_hw.ml.ImageAnalyzer;
import com.example.lab3_hw.model.ImageItem;

public class GalleryAdapter extends PagingDataAdapter<ImageItem, GalleryAdapter.ViewHolder> {

    private final ImageAnalyzer analyzer;

    // Constructor
    public GalleryAdapter(@NonNull DiffUtil.ItemCallback<ImageItem> diffCallback, ImageAnalyzer analyzer) {
        super(diffCallback);
        this.analyzer = analyzer;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemImageBinding binding = ItemImageBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ImageItem item = getItem(position);
        if (item != null) {
            holder.bind(item, analyzer);
        }
    }


    public static class ViewHolder extends RecyclerView.ViewHolder {
        private final ItemImageBinding binding;

        public ViewHolder(ItemImageBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        @SuppressLint("SetTextI18n")
        public void bind(final ImageItem item, final ImageAnalyzer analyzer) {
            //
            binding.tagsTextView.setText(item.getTags());

            // 1. Kiểm tra Cache AI: Nếu đã phân tích rồi thì hiện luôn, chưa thì báo đang chờ
            if (item.getMlLabels() != null) {
                binding.mlLabelsTextView.setText("AI: " + item.getMlLabels());
            } else {
                binding.mlLabelsTextView.setText("AI: Analyzing...");
            }

            // 2. Load ảnh dạng Bitmap bằng Glide để đẩy qua ML Kit
            Glide.with(binding.imageView.getContext())
                    .asBitmap()
                    .load(item.getImageUrl())
                    .into(new CustomTarget<Bitmap>() {

                        @Override
                        public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                            // Gắn ảnh lên ImageView
                            binding.imageView.setImageBitmap(resource);

                            // Nếu chưa có nhãn AI, tiến hành gọi ImageAnalyzer
                            if (item.getMlLabels() == null) {
                                analyzer.analyzeImage(resource, resultTags -> {
                                    // Lưu kết quả vào item để làm cache tạm thời
                                    item.setMlLabels(resultTags);
                                    // Cập nhật lên UI
                                    binding.mlLabelsTextView.setText("AI: " + resultTags);
                                });
                            }
                        }

                        @Override
                        public void onLoadCleared(@Nullable Drawable placeholder) {
                            // Xóa ảnh khi view bị tái sử dụng (Recycled)
                            binding.imageView.setImageDrawable(placeholder);
                        }
                    });
        }
    }

    // DiffUtil chuẩn cho Paging 3 để so sánh dữ liệu cũ và mới
    public static class ImageDiffCallback extends DiffUtil.ItemCallback<ImageItem> {
        @Override
        public boolean areItemsTheSame(@NonNull ImageItem oldItem, @NonNull ImageItem newItem) {
            // So sánh dựa trên ID của ảnh từ Pixabay
            return oldItem.getId() == newItem.getId();
        }

        @Override
        public boolean areContentsTheSame(@NonNull ImageItem oldItem, @NonNull ImageItem newItem) {
            // So sánh toàn bộ nội dung (yêu cầu class ImageItem phải ghi đè hàm equals)
            return oldItem.equals(newItem);
        }
    }
}