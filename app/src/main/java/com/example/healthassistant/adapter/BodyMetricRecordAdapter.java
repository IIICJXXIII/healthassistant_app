package com.example.healthassistant.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.healthassistant.R;
import com.example.healthassistant.data.model.BodyMetricRecord;
import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BodyMetricRecordAdapter extends RecyclerView.Adapter<BodyMetricRecordAdapter.ViewHolder> {

    private List<BodyMetricRecord> records = new ArrayList<>();
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
    private final DecimalFormat decimalFormat = new DecimalFormat("#.0");
    private OnItemLongClickListener longClickListener; // 【新增】长按监听器

    // 为长按事件定义接口
    public interface OnItemLongClickListener {
        void onItemLongClick(BodyMetricRecord record);
    }

    // 设置监听器的方法
    public void setOnItemLongClickListener(OnItemLongClickListener listener) {
        this.longClickListener = listener;
    }

    public void setRecords(List<BodyMetricRecord> records) {
        this.records = records;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.bodymetric_record_item, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        BodyMetricRecord record = records.get(position);
        holder.bind(record);

        // 为整个列表项设置长按监听器
        holder.itemView.setOnLongClickListener(v -> {
            if (longClickListener != null) {
                longClickListener.onItemLongClick(record);
                return true; // 返回true，表示事件已被消费
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return records.size();
    }

    class ViewHolder extends RecyclerView.ViewHolder {
        private final TextView tvMetricInfo;
        private final TextView tvMetricDate;
        private final TextView tvMetricBmi;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMetricInfo = itemView.findViewById(R.id.tv_metric_info);
            tvMetricDate = itemView.findViewById(R.id.tv_metric_date);
            tvMetricBmi = itemView.findViewById(R.id.tv_metric_bmi);
        }

        public void bind(BodyMetricRecord record) {
            String info = String.format(Locale.getDefault(), "体重: %s kg / 身高: %s cm",
                    decimalFormat.format(record.weightKg),
                    decimalFormat.format(record.heightCm));
            tvMetricInfo.setText(info);

            if (record.recordDate != null) {
                tvMetricDate.setText(dateFormat.format(record.recordDate));
            }

            if (record.bmi != null && record.bmi > 0) {
                tvMetricBmi.setText(String.format(Locale.getDefault(), "BMI: %s", decimalFormat.format(record.bmi)));
                tvMetricBmi.setVisibility(View.VISIBLE);
            } else {
                tvMetricBmi.setVisibility(View.GONE);
            }
        }
    }
}