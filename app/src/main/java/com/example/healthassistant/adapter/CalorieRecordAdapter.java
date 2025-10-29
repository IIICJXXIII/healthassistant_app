package com.example.healthassistant.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.healthassistant.R;
import com.example.healthassistant.data.model.CalorieRecord;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CalorieRecordAdapter extends RecyclerView.Adapter<CalorieRecordAdapter.RecordViewHolder> {

    private List<CalorieRecord> records = new ArrayList<>();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

    // 用于处理长按事件的回调接口
    private OnItemLongClickListener longClickListener;

    // 长按事件接口的定义
    public interface OnItemLongClickListener {
        void onItemLongClick(CalorieRecord record);
    }

    // 一个公共方法，用于从外部（Fragment）设置监听器
    public void setOnItemLongClickListener(OnItemLongClickListener listener) {
        this.longClickListener = listener;
    }

    @NonNull
    @Override
    public RecordViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.calorie_record_item, parent, false);
        return new RecordViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecordViewHolder holder, int position) {
        CalorieRecord currentRecord = records.get(position);
        holder.foodNameTextView.setText(currentRecord.foodName);
        String details = String.format(Locale.getDefault(), "%d kcal - %s",
                currentRecord.calories,
                dateFormat.format(currentRecord.recordDate)); // 直接使用Date对象
        holder.caloriesAndDateTextView.setText(details);

        // 为整个列表项（itemView）设置长按监听器
        holder.itemView.setOnLongClickListener(view -> {
            if (longClickListener != null) {
                // 回调接口方法，将被 Fragment 实现
                longClickListener.onItemLongClick(currentRecord);
                return true; // 返回 true 表示事件已经被消费，不会再触发短按点击
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return records.size();
    }

    public void setRecords(List<CalorieRecord> records) {
        this.records = records;
        notifyDataSetChanged();
    }


    static class RecordViewHolder extends RecyclerView.ViewHolder {
        private final TextView foodNameTextView;
        private final TextView caloriesAndDateTextView;

        public RecordViewHolder(@NonNull View itemView) {
            super(itemView);
            foodNameTextView = itemView.findViewById(R.id.tv_food_name_item);
            caloriesAndDateTextView = itemView.findViewById(R.id.tv_calories_and_date_item);
        }
    }
}