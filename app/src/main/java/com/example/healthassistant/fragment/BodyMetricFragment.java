package com.example.healthassistant.fragment;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.healthassistant.R;
import com.example.healthassistant.adapter.BodyMetricRecordAdapter;
import com.example.healthassistant.data.model.BodyMetricRecord;
import com.example.healthassistant.data.network.AppDatabase;
import com.example.healthassistant.data.network.RetrofitClient;
import com.example.healthassistant.data.network.UserApiService;
import com.google.android.material.textfield.TextInputEditText;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class BodyMetricFragment extends Fragment implements BodyMetricRecordAdapter.OnItemLongClickListener {

    private TextInputEditText etHeight, etWeight;
    private Button btnSave, btnChangeTime;
    private TextView tvSelectedTime;
    private RecyclerView rvHistory;
    private BodyMetricRecordAdapter adapter;

    private UserApiService apiService;
    private AppDatabase db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private BodyMetricRecord recordToUpdate = null;
    private final Calendar selectedCalendar = Calendar.getInstance();
    private final SimpleDateFormat dateTimeFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        apiService = RetrofitClient.getUserApiService(requireContext());
        db = AppDatabase.getDatabase(requireContext());
        return inflater.inflate(R.layout.fragment_bodymetric, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        etHeight = view.findViewById(R.id.et_metric_height);
        etWeight = view.findViewById(R.id.et_metric_weight);
        btnSave = view.findViewById(R.id.btn_save_metric);
        rvHistory = view.findViewById(R.id.rv_bodymetric_history);

        // 绑定时间和日期控件
        tvSelectedTime = view.findViewById(R.id.tv_selected_time_metric);
        btnChangeTime = view.findViewById(R.id.btn_change_time_metric);

        setupRecyclerView();
        setupListeners(); // 将监听器设置统一到一个方法

        db.bodyMetricDao().getAllRecords().observe(getViewLifecycleOwner(), records -> {
            if (records != null) {
                adapter.setRecords(records);
            }
        });

        updateSelectedTimeUI(); // 初始化时间显示
    }

    @Override
    public void onResume() {
        super.onResume();
        fetchHistoryFromServer();
    }

    private void setupRecyclerView() {
        adapter = new BodyMetricRecordAdapter();
        adapter.setOnItemLongClickListener(this);
        rvHistory.setLayoutManager(new LinearLayoutManager(getContext()));
        rvHistory.setAdapter(adapter);
    }

    // 集中的监听器设置方法
    private void setupListeners() {
        btnSave.setOnClickListener(v -> saveOrUpdateMetric());
        btnChangeTime.setOnClickListener(v -> showDateTimePicker());
    }

    private void fetchHistoryFromServer() {
        apiService.getBodyMetricHistory().enqueue(new Callback<List<BodyMetricRecord>>() {
            @Override
            public void onResponse(@NonNull Call<List<BodyMetricRecord>> call, @NonNull Response<List<BodyMetricRecord>> response) {
                if (isAdded() && response.isSuccessful() && response.body() != null) {
                    executor.execute(() -> {
                        db.bodyMetricDao().clearAll();
                        db.bodyMetricDao().insertAll(response.body());
                    });
                }
            }
            @Override
            public void onFailure(@NonNull Call<List<BodyMetricRecord>> call, @NonNull Throwable t) {
                if(isAdded()) {
                    Toast.makeText(getContext(), "无法加载历史记录", Toast.LENGTH_SHORT).show();
                }
            }
        });
    }

    private void saveOrUpdateMetric() {
        String heightStr = etHeight.getText().toString();
        String weightStr = etWeight.getText().toString();

        if (TextUtils.isEmpty(heightStr) || TextUtils.isEmpty(weightStr)) {
            Toast.makeText(getContext(), "请输入身高和体重", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            BodyMetricRecord record = new BodyMetricRecord();
            record.heightCm = Float.parseFloat(heightStr);
            record.weightKg = Float.parseFloat(weightStr);
            // 【6. 修改】使用 selectedCalendar 获取选择的时间
            record.recordDate = selectedCalendar.getTime();
            Log.d("TIME_TRACE", "1. [前端准备发送] Java Date对象: " + record.recordDate.toString());
            Call<BodyMetricRecord> apiCall;
            boolean isUpdating = recordToUpdate != null;

            if (isUpdating) {
                apiCall = apiService.updateBodyMetricRecord(recordToUpdate.id, record);
            } else {
                apiCall = apiService.saveBodyMetric(record);
            }

            btnSave.setEnabled(false);
            btnSave.setText("保存中...");

            apiCall.enqueue(new Callback<BodyMetricRecord>() {
                @Override
                public void onResponse(@NonNull Call<BodyMetricRecord> call, @NonNull Response<BodyMetricRecord> response) {
                    if (isAdded()) {
                        if (response.isSuccessful()) {
                            Toast.makeText(getContext(), "操作成功！", Toast.LENGTH_SHORT).show();
                            fetchHistoryFromServer();
                            resetInputFields();
                        } else {
                            Toast.makeText(getContext(), "操作失败: " + response.code(), Toast.LENGTH_SHORT).show();
                        }
                        btnSave.setEnabled(true);
                    }
                }
                @Override
                public void onFailure(@NonNull Call<BodyMetricRecord> call, @NonNull Throwable t) {
                    if(isAdded()) {
                        btnSave.setEnabled(true);
                        Toast.makeText(getContext(), "网络错误", Toast.LENGTH_SHORT).show();
                    }
                }
            });

        } catch (NumberFormatException e) {
            Toast.makeText(getContext(), "请输入有效的数字", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onItemLongClick(BodyMetricRecord record) {
        if (getContext() == null) return;
        final CharSequence[] options = {"修改", "删除", "取消"};
        new AlertDialog.Builder(getContext())
                .setTitle("选择操作")
                .setItems(options, (dialog, item) -> {
                    if (item == 0) {
                        prepareForUpdate(record);
                    } else if (item == 1) {
                        showDeleteConfirmationDialog(record);
                    }
                })
                .show();
    }

    private void showDeleteConfirmationDialog(BodyMetricRecord record) {
        new AlertDialog.Builder(getContext())
                .setTitle("确认删除")
                .setMessage("您确定要删除这条记录吗？")
                .setPositiveButton("确定", (dialog, which) -> {
                    apiService.deleteBodyMetricRecord(record.id).enqueue(new Callback<Void>() {
                        @Override
                        public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                            if(isAdded() && response.isSuccessful()) {
                                Toast.makeText(getContext(), "删除成功", Toast.LENGTH_SHORT).show();
                                fetchHistoryFromServer();
                            } else if (isAdded()) {
                                Toast.makeText(getContext(), "删除失败", Toast.LENGTH_SHORT).show();
                            }
                        }
                        @Override
                        public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                            if(isAdded()) Toast.makeText(getContext(), "网络错误", Toast.LENGTH_SHORT).show();
                        }
                    });
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void prepareForUpdate(BodyMetricRecord record) {
        recordToUpdate = record;
        etHeight.setText(String.valueOf(record.heightCm));
        etWeight.setText(String.valueOf(record.weightKg));
        // 准备更新时，也要更新日历和UI
        selectedCalendar.setTime(record.recordDate);
        updateSelectedTimeUI();
        btnSave.setText("确认修改");
        etHeight.requestFocus();
    }

    private void resetInputFields() {
        etHeight.setText("");
        etWeight.setText("");
        recordToUpdate = null;
        btnSave.setText("保存本次记录");
        // 重置时，也要将日历重置为当前时间
        selectedCalendar.setTimeInMillis(System.currentTimeMillis());
        updateSelectedTimeUI();
        etHeight.clearFocus();
    }

    // 日期时间选择的完整逻辑 ---

    private void showDateTimePicker() {
        final Calendar calendar = Calendar.getInstance();
        calendar.setTime(selectedCalendar.getTime());

        new DatePickerDialog(requireContext(), (view, year, month, dayOfMonth) -> {
            calendar.set(Calendar.YEAR, year);
            calendar.set(Calendar.MONTH, month);
            calendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);

            new TimePickerDialog(requireContext(), (timeView, hourOfDay, minute) -> {
                calendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                calendar.set(Calendar.MINUTE, minute);
                selectedCalendar.setTime(calendar.getTime());
                updateSelectedTimeUI();
            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show();

        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void updateSelectedTimeUI() {
        tvSelectedTime.setText("记录时间: " + dateTimeFormat.format(selectedCalendar.getTime()));
    }
}