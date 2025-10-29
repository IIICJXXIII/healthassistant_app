package com.example.healthassistant.fragment;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.healthassistant.R;
import com.example.healthassistant.adapter.SleepRecordAdapter;
import com.example.healthassistant.data.model.SleepRecord;
import com.example.healthassistant.data.network.AppDatabase;
import com.example.healthassistant.data.network.RetrofitClient;
import com.example.healthassistant.data.network.UserApiService;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class SleepFragment extends Fragment implements SleepRecordAdapter.OnItemLongClickListener {

    // --- UI控件 ---
    private EditText etDuration;
    private RadioGroup rgQuality;
    private TextView tvSelectedTime;
    private Button btnChangeTime;
    private Button btnSave;
    private RecyclerView rvHistory;
    private SleepRecordAdapter adapter;

    // --- 数据与网络 ---
    private AppDatabase db;
    private UserApiService apiService;
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();

    // --- 状态变量 ---
    private final Calendar selectedCalendar = Calendar.getInstance();
    private final SimpleDateFormat dateTimeFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
    private SleepRecord recordToUpdate = null;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        apiService = RetrofitClient.getUserApiService(requireContext());
        db = AppDatabase.getDatabase(requireContext());
        return inflater.inflate(R.layout.fragment_sleep, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initializeViews(view);
        setupRecyclerView(view);
        setupListeners();
        observeLocalHistory();
        fetchHistoryFromServer();
    }

    private void initializeViews(@NonNull View view) {
        etDuration = view.findViewById(R.id.et_sleep_duration);
        rgQuality = view.findViewById(R.id.rg_sleep_quality);
        btnSave = view.findViewById(R.id.btn_save_sleep);
        tvSelectedTime = view.findViewById(R.id.tv_selected_time_sleep);
        btnChangeTime = view.findViewById(R.id.btn_change_time_sleep);
        rvHistory = view.findViewById(R.id.rv_sleep_history);
        updateSelectedTimeUI();
    }

    private void setupRecyclerView(@NonNull View view) {
        adapter = new SleepRecordAdapter();
        adapter.setOnItemLongClickListener(this);
        rvHistory.setLayoutManager(new LinearLayoutManager(getContext()));
        rvHistory.setAdapter(adapter);
    }

    private void setupListeners() {
        btnSave.setOnClickListener(v -> saveOrUpdateRecordToServer());
        btnChangeTime.setOnClickListener(v -> showDateTimePicker());
    }

    // --- 数据同步与展示 ---
    private void fetchHistoryFromServer() {
        Toast.makeText(getContext(), "正在同步睡眠记录...", Toast.LENGTH_SHORT).show();
        apiService.getAllSleepRecords().enqueue(new Callback<List<SleepRecord>>() {
            @Override
            public void onResponse(@NonNull Call<List<SleepRecord>> call, @NonNull Response<List<SleepRecord>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    updateLocalDatabase(response.body());
                } else {
                    Toast.makeText(getContext(), "同步失败: " + response.message(), Toast.LENGTH_LONG).show();
                }
            }
            @Override
            public void onFailure(@NonNull Call<List<SleepRecord>> call, @NonNull Throwable t) {
                Toast.makeText(getContext(), "网络错误: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void updateLocalDatabase(List<SleepRecord> records) {
        databaseExecutor.execute(() -> {
            db.sleepDao().clearAll();
            db.sleepDao().insertAll(records);
        });
    }

    private void observeLocalHistory() {
        db.sleepDao().getAllRecords().observe(getViewLifecycleOwner(), records -> {
            if (records != null) {
                adapter.setRecords(records);
            }
        });
    }

    // --- 处理用户操作 (增/改/删) ---
    private void saveOrUpdateRecordToServer() {
        String durationStr = etDuration.getText().toString().trim();
        int selectedQualityId = rgQuality.getCheckedRadioButtonId();

        if (TextUtils.isEmpty(durationStr) || selectedQualityId == -1) {
            Toast.makeText(getContext(), "请填写所有字段", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            SleepRecord record = new SleepRecord();
            record.durationHours = Float.parseFloat(durationStr);
            RadioButton selectedRadioButton = requireView().findViewById(selectedQualityId);
            record.quality = selectedRadioButton.getText().toString();
            record.recordDate = selectedCalendar.getTime();

            Call<SleepRecord> apiCall;
            if (recordToUpdate != null) {
                record.id = recordToUpdate.id;
                apiCall = apiService.updateSleepRecord(record.id, record);
            } else {
                apiCall = apiService.saveSleepRecord(record);
            }

            btnSave.setEnabled(false);
            btnSave.setText("保存中...");

            apiCall.enqueue(new Callback<SleepRecord>() {
                @Override
                public void onResponse(@NonNull Call<SleepRecord> call, @NonNull Response<SleepRecord> response) {
                    btnSave.setEnabled(true);
                    if (response.isSuccessful()) {
                        Toast.makeText(getContext(), "操作成功！", Toast.LENGTH_SHORT).show();
                        fetchHistoryFromServer();
                        resetInputFields();
                    } else {
                        Toast.makeText(getContext(), "操作失败: " + response.code(), Toast.LENGTH_SHORT).show();
                    }
                }
                @Override
                public void onFailure(@NonNull Call<SleepRecord> call, @NonNull Throwable t) {
                    btnSave.setEnabled(true);
                    Toast.makeText(getContext(), "网络错误: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        } catch (NumberFormatException e) {
            Toast.makeText(getContext(), "请输入有效的睡眠时长", Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteRecordFromServer(SleepRecord record) {
        apiService.deleteSleepRecord(record.id).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(getContext(), "删除成功！", Toast.LENGTH_SHORT).show();
                    fetchHistoryFromServer();
                } else {
                    Toast.makeText(getContext(), "删除失败: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                Toast.makeText(getContext(), "网络错误: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public void onItemLongClick(SleepRecord record) {
        final CharSequence[] options = {"修改", "删除", "取消"};
        new AlertDialog.Builder(requireContext())
                .setTitle("选择操作")
                .setItems(options, (dialog, item) -> {
                    if ("修改".equals(options[item])) {
                        prepareForUpdate(record);
                    } else if ("删除".equals(options[item])) {
                        showDeleteConfirmationDialog(record);
                    } else {
                        dialog.dismiss();
                    }
                })
                .show();
    }

    private void showDeleteConfirmationDialog(SleepRecord record) {
        new AlertDialog.Builder(requireContext())
                .setTitle("确认删除")
                .setMessage("您确定要删除这条记录吗？")
                .setPositiveButton("确定", (dialog, which) -> deleteRecordFromServer(record))
                .setNegativeButton("取消", null)
                .show();
    }

    private void prepareForUpdate(SleepRecord record) {
        recordToUpdate = record;
        etDuration.setText(String.format(Locale.getDefault(), "%.1f", record.durationHours));
        for (int i = 0; i < rgQuality.getChildCount(); i++) {
            RadioButton radioButton = (RadioButton) rgQuality.getChildAt(i);
            if (radioButton.getText().toString().equals(record.quality)) {
                radioButton.setChecked(true);
                break;
            }
        }
        selectedCalendar.setTime(record.recordDate);
        updateSelectedTimeUI();
        btnSave.setText("确认修改");
        etDuration.requestFocus();
    }

    private void resetInputFields() {
        etDuration.setText("");
        rgQuality.clearCheck();
        btnSave.setText("保存睡眠记录");
        recordToUpdate = null;
        selectedCalendar.setTimeInMillis(System.currentTimeMillis());
        updateSelectedTimeUI();
        etDuration.clearFocus();
    }

    private void showDateTimePicker() {
        new DatePickerDialog(requireContext(), (view, year, month, dayOfMonth) -> {
            selectedCalendar.set(Calendar.YEAR, year);
            selectedCalendar.set(Calendar.MONTH, month);
            selectedCalendar.set(Calendar.DAY_OF_MONTH, dayOfMonth);
            new TimePickerDialog(requireContext(), (timeView, hourOfDay, minute) -> {
                selectedCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
                selectedCalendar.set(Calendar.MINUTE, minute);
                updateSelectedTimeUI();
            }, selectedCalendar.get(Calendar.HOUR_OF_DAY), selectedCalendar.get(Calendar.MINUTE), true).show();
        }, selectedCalendar.get(Calendar.YEAR), selectedCalendar.get(Calendar.MONTH), selectedCalendar.get(Calendar.DAY_OF_MONTH)).show();
    }

    private void updateSelectedTimeUI() {
        tvSelectedTime.setText("记录时间: " + dateTimeFormat.format(selectedCalendar.getTime()));
    }
}