package com.example.healthassistant.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.example.healthassistant.R;
import com.example.healthassistant.data.model.Content;
import java.util.ArrayList;
import java.util.List;

public class ContentAdapter extends RecyclerView.Adapter<ContentAdapter.ContentViewHolder> {

    private List<Content> contentList = new ArrayList<>();
    private OnItemClickListener itemClickListener;
    private OnFavoriteClickListener favoriteClickListener;

    // --- 接口定义 ---
    public interface OnItemClickListener {
        void onItemClick(Content content);
    }
    public interface OnFavoriteClickListener {
        void onFavoriteClick(Content content, int position);
    }

    // --- 监听器设置方法 ---
    public void setOnItemClickListener(OnItemClickListener listener) {
        this.itemClickListener = listener;
    }
    public void setOnFavoriteClickListener(OnFavoriteClickListener listener) {
        this.favoriteClickListener = listener;
    }

    public void setContentList(List<Content> contentList) {
        this.contentList = contentList;
        notifyDataSetChanged();
    }

    /**
     * 用于“乐观更新”的单个列表项刷新方法
     * @param position 要更新的项在列表中的位置
     * @param isFavorited 新的收藏状态
     */
    public void updateItemFavoriteStatus(int position, boolean isFavorited) {
        if (position >= 0 && position < contentList.size()) {
            Content content = contentList.get(position);
            content.isFavorited = isFavorited;
            notifyItemChanged(position);
        }
    }


    @NonNull
    @Override
    public ContentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.content_recommend_item, parent, false);
        return new ContentViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ContentViewHolder holder, int position) {
        Content content = contentList.get(position);
        holder.bind(content, position, itemClickListener, favoriteClickListener);
    }

    @Override
    public int getItemCount() {
        return contentList.size();
    }

    static class ContentViewHolder extends RecyclerView.ViewHolder {
        ImageView coverImageView;
        TextView typeTextView;
        TextView titleTextView;
        TextView descriptionTextView;
        ImageView favoriteImageView;

        public ContentViewHolder(@NonNull View itemView) {
            super(itemView);
            coverImageView = itemView.findViewById(R.id.iv_content_cover);
            typeTextView = itemView.findViewById(R.id.tv_content_type);
            titleTextView = itemView.findViewById(R.id.tv_content_title);
            descriptionTextView = itemView.findViewById(R.id.tv_content_description);
            favoriteImageView = itemView.findViewById(R.id.iv_favorite);
        }

        public void bind(final Content content, final int position, final OnItemClickListener itemListener, final OnFavoriteClickListener favListener) {
            titleTextView.setText(content.title);
            descriptionTextView.setText(content.description);
            if ("video".equals(content.type)) {
                typeTextView.setText("健康视频");
            } else {
                typeTextView.setText("健康文章");
            }
            Glide.with(itemView.getContext())
                    .load(content.coverImageUrl)
                    .placeholder(R.drawable.ic_placeholder_image)
                    .into(coverImageView);

            itemView.setOnClickListener(v -> {
                if (itemListener != null) {
                    itemListener.onItemClick(content);
                }
            });

            if (content.isFavorited) {
                favoriteImageView.setImageResource(R.drawable.ic_favorite);
            } else {
                favoriteImageView.setImageResource(R.drawable.ic_favorite_border);
            }

            favoriteImageView.setOnClickListener(v -> {
                if (favListener != null) {
                    favListener.onFavoriteClick(content, position);
                }
            });
        }
    }
}