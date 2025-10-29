package com.example.healthassistant.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.healthassistant.R;
import com.example.healthassistant.data.model.ExerciseRecord;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ExerciseRecordAdapter extends RecyclerView.Adapter<ExerciseRecordAdapter.RecordViewHolder> {

    private List<ExerciseRecord> records = new ArrayList<>();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

    // 用于处理长按事件的回调接口
    private OnItemLongClickListener longClickListener;

    // 长按事件接口的定义
    public interface OnItemLongClickListener {
        void onItemLongClick(ExerciseRecord record);
    }

    // 一个公共方法，用于从外部（Fragment）设置监听器
    public void setOnItemLongClickListener(OnItemLongClickListener listener) {
        this.longClickListener = listener;
    }


    @NonNull
    @Override
    public RecordViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.exercise_record_item, parent, false);
        return new RecordViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecordViewHolder holder, int position) {
        ExerciseRecord currentRecord = records.get(position);
        holder.exerciseTypeTextView.setText(currentRecord.type);

        // 在详情中也显示消耗的热量
        String details = String.format(Locale.getDefault(), "%d 分钟 / %.1f Kcal - %s",
                currentRecord.durationMinutes,
                currentRecord.caloriesBurned,
                dateFormat.format(currentRecord.recordDate)); // 直接使用Date对象
        holder.durationAndDateTextView.setText(details);

        // 为整个列表项（itemView）设置长按监听器
        holder.itemView.setOnLongClickListener(view -> {
            if (longClickListener != null) {
                longClickListener.onItemLongClick(currentRecord);
                return true; // 返回 true 表示事件已被消费
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return records.size();
    }

    public void setRecords(List<ExerciseRecord> records) {
        this.records = records;
        notifyDataSetChanged();
    }

    // ViewHolder 保持不变, 请确保布局文件中有对应的ID
    static class RecordViewHolder extends RecyclerView.ViewHolder {
        private final TextView exerciseTypeTextView;
        private final TextView durationAndDateTextView;

        public RecordViewHolder(@NonNull View itemView) {
            super(itemView);
            exerciseTypeTextView = itemView.findViewById(R.id.tv_exercise_type_item);
            durationAndDateTextView = itemView.findViewById(R.id.tv_duration_and_date_item);
        }
    }
}