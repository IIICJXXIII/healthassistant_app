package com.example.healthassistant.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.healthassistant.R;
import com.example.healthassistant.data.model.SleepRecord;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SleepRecordAdapter extends RecyclerView.Adapter<SleepRecordAdapter.RecordViewHolder> {

    private List<SleepRecord> records = new ArrayList<>();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

    private OnItemLongClickListener longClickListener;

    public interface OnItemLongClickListener {
        void onItemLongClick(SleepRecord record);
    }

    public void setOnItemLongClickListener(OnItemLongClickListener listener) {
        this.longClickListener = listener;
    }


    @NonNull
    @Override
    public RecordViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.sleep_record_item, parent, false);
        return new RecordViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RecordViewHolder holder, int position) {
        SleepRecord currentRecord = records.get(position);

        holder.durationTextView.setText(String.format(Locale.getDefault(), "%.1f 小时", currentRecord.durationHours));

        String qualityAndDateDetails = String.format("质量: %s, 记录于: %s",
                currentRecord.quality,
                dateFormat.format(currentRecord.recordDate));

        holder.qualityAndDateTextView.setText(qualityAndDateDetails);

        // 为整个列表项设置长按监听器
        holder.itemView.setOnLongClickListener(v -> {
            if (longClickListener != null) {
                longClickListener.onItemLongClick(currentRecord);
                return true; // 事件已消费
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return records.size();
    }

    public void setRecords(List<SleepRecord> records) {
        this.records = records;
        notifyDataSetChanged();
    }

    static class RecordViewHolder extends RecyclerView.ViewHolder {
        // ViewHolder 中的变量名与您的代码保持一致
        private final TextView durationTextView;
        private final TextView qualityAndDateTextView;

        public RecordViewHolder(@NonNull View itemView) {
            super(itemView);
            durationTextView = itemView.findViewById(R.id.tv_duration_item);
            qualityAndDateTextView = itemView.findViewById(R.id.tv_quality_and_date_item);
        }
    }
}