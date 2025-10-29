package com.example.healthassistant.fragment;

import android.Manifest;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.healthassistant.R;
import com.example.healthassistant.adapter.CalorieRecordAdapter;
import com.example.healthassistant.data.model.CalorieRecord;
import com.example.healthassistant.data.model.ai.DoubaoRequest;
import com.example.healthassistant.data.model.ai.DoubaoResponse;
import com.example.healthassistant.data.network.AppDatabase;
import com.example.healthassistant.data.network.RetrofitClient; // 确保您有这个类
import com.example.healthassistant.data.network.UserApiService;
import com.example.healthassistant.data.network.ai.DoubaoApiService;
import com.example.healthassistant.data.network.ai.DoubaoRetrofitClient;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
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

public class CalorieFragment extends Fragment implements CalorieRecordAdapter.OnItemLongClickListener {

    private static final String TAG = "CalorieFragment";
    private static final String KEY_IMAGE_URI = "camera_image_uri";

    // --- UI控件 ---
    private ImageView ivFoodPreview;
    private Button btnTakePhoto;
    private Button btnManualRecord;
    private TextView tvCalorieResult;
    private LinearLayout layoutManualRecord;
    private EditText etFoodName;
    private EditText etCalories;
    private Button btnSaveCalorie;
    private RecyclerView rvHistory;
    private CalorieRecordAdapter calorieAdapter;
    private TextView tvSelectedTime;
    private Button btnChangeTime;

    // --- 数据与网络 ---
    private UserApiService apiService;
    private AppDatabase db;
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();

    // --- 状态变量 ---
    private CalorieRecord recordToUpdate = null;
    private final Calendar selectedCalendar = Calendar.getInstance();
    private Uri imageUri;

    // --- 图片与AI相关的 ActivityResultLauncher ---
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) launchCamera();
                else Toast.makeText(getContext(), "需要相机权限才能拍照", Toast.LENGTH_SHORT).show();
            });

    private final ActivityResultLauncher<Uri> takePictureLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), isSuccess -> {
                if (isSuccess && imageUri != null) {
                    Glide.with(this).load(imageUri).into(ivFoodPreview);
                    tvCalorieResult.setText("照片已获取，正在识别中...");
                    layoutManualRecord.setVisibility(View.GONE);
                    recognizeCalories(imageUri);
                }
            });

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    this.imageUri = uri;
                    Glide.with(this).load(this.imageUri).into(ivFoodPreview);
                    tvCalorieResult.setText("照片已获取，正在识别中...");
                    layoutManualRecord.setVisibility(View.GONE);
                    recognizeCalories(this.imageUri);
                }
            });


    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            imageUri = savedInstanceState.getParcelable(KEY_IMAGE_URI);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // --- 初始化API服务和本地数据库 ---
        // 使用正确的单例方法和参数
        apiService = RetrofitClient.getClient(requireContext()).create(UserApiService.class);
        db = AppDatabase.getDatabase(requireContext());

        return inflater.inflate(R.layout.fragment_calorie, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        initializeViews(view);
        setupListeners();
        setupRecyclerView();
        if (imageUri != null) {
            Glide.with(this).load(imageUri).into(ivFoodPreview);
        }
        observeLocalHistory();
        fetchHistoryFromServer();
    }

    private void initializeViews(View view) {
        ivFoodPreview = view.findViewById(R.id.iv_food_preview);
        btnTakePhoto = view.findViewById(R.id.btn_take_photo);
        btnManualRecord = view.findViewById(R.id.btn_manual_record);
        tvCalorieResult = view.findViewById(R.id.tv_calorie_result);
        layoutManualRecord = view.findViewById(R.id.layout_manual_record);
        etFoodName = view.findViewById(R.id.et_food_name);
        etCalories = view.findViewById(R.id.et_calories);
        btnSaveCalorie = view.findViewById(R.id.btn_save_calorie);
        rvHistory = view.findViewById(R.id.rv_calorie_history);
        tvSelectedTime = view.findViewById(R.id.tv_selected_time);
        btnChangeTime = view.findViewById(R.id.btn_change_time);
    }

    private void setupListeners() {
        btnTakePhoto.setOnClickListener(v -> showImageSourceDialog());
        btnManualRecord.setOnClickListener(v -> prepareForCreate());
        btnSaveCalorie.setOnClickListener(v -> saveOrUpdateRecordToServer());
        btnChangeTime.setOnClickListener(v -> showDateTimePicker());
    }

    private void setupRecyclerView() {
        rvHistory.setLayoutManager(new LinearLayoutManager(getContext()));
        calorieAdapter = new CalorieRecordAdapter();
        calorieAdapter.setOnItemLongClickListener(this);
        rvHistory.setAdapter(calorieAdapter);
        rvHistory.setNestedScrollingEnabled(false);
    }

    // --- 数据同步与展示 ---

    private void fetchHistoryFromServer() {
        tvCalorieResult.setText("正在从服务器同步记录...");
        apiService.getAllCalorieRecords().enqueue(new Callback<List<CalorieRecord>>() {
            @Override
            public void onResponse(@NonNull Call<List<CalorieRecord>> call, @NonNull Response<List<CalorieRecord>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    Toast.makeText(getContext(), "记录同步成功", Toast.LENGTH_SHORT).show();
                    updateLocalDatabase(response.body());
                } else {
                    Toast.makeText(getContext(), "同步失败: " + response.message(), Toast.LENGTH_LONG).show();
                }
                tvCalorieResult.setText("请选择操作");
            }
            @Override
            public void onFailure(@NonNull Call<List<CalorieRecord>> call, @NonNull Throwable t) {
                Toast.makeText(getContext(), "网络错误: " + t.getMessage(), Toast.LENGTH_LONG).show();
                tvCalorieResult.setText("请选择操作");
            }
        });
    }

    private void updateLocalDatabase(List<CalorieRecord> records) {
        databaseExecutor.execute(() -> {
            db.calorieDao().clearAll();
            db.calorieDao().insertAll(records);
        });
    }

    private void observeLocalHistory() {
        db.calorieDao().getAllRecords().observe(getViewLifecycleOwner(), records -> {
            if (records != null) {
                calorieAdapter.setRecords(records);
            }
        });
    }


    // --- 处理用户操作 (增/改/删) ---

    private void saveOrUpdateRecordToServer() {
        String foodName = etFoodName.getText().toString().trim();
        String calorieStr = etCalories.getText().toString().trim();

        if (TextUtils.isEmpty(foodName) || TextUtils.isEmpty(calorieStr)) {
            Toast.makeText(getContext(), "请填写食物名称和热量", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            int calories = Integer.parseInt(calorieStr);
            CalorieRecord record = new CalorieRecord();
            record.foodName = foodName;
            record.calories = calories;
            record.recordDate = selectedCalendar.getTime();

            Call<CalorieRecord> apiCall;

            if (recordToUpdate != null) {
                record.id = recordToUpdate.id;
                apiCall = apiService.updateCalorieRecord(record.id, record);
            } else {
                apiCall = apiService.saveCalorieRecord(record);
            }

            btnSaveCalorie.setEnabled(false);
            btnSaveCalorie.setText("保存中...");

            apiCall.enqueue(new Callback<CalorieRecord>() {
                @Override
                public void onResponse(@NonNull Call<CalorieRecord> call, @NonNull Response<CalorieRecord> response) {
                    btnSaveCalorie.setEnabled(true);
                    if (response.isSuccessful()) {
                        Toast.makeText(getContext(), "操作成功！正在刷新...", Toast.LENGTH_SHORT).show();
                        fetchHistoryFromServer();
                        resetInputArea();
                    } else {
                        Toast.makeText(getContext(), "操作失败: " + response.code(), Toast.LENGTH_SHORT).show();
                    }
                }
                @Override
                public void onFailure(@NonNull Call<CalorieRecord> call, @NonNull Throwable t) {
                    btnSaveCalorie.setEnabled(true);
                    Toast.makeText(getContext(), "网络错误: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });

        } catch (NumberFormatException e) {
            Toast.makeText(getContext(), "请输入一个有效的热量数值", Toast.LENGTH_SHORT).show();
        }
    }

    private void deleteRecordFromServer(CalorieRecord record) {
        apiService.deleteCalorieRecord(record.id).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(getContext(), "删除成功！正在刷新...", Toast.LENGTH_SHORT).show();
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

    // --- UI辅助方法 ---

    @Override
    public void onItemLongClick(CalorieRecord record) {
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

    private void showDeleteConfirmationDialog(CalorieRecord record) {
        new AlertDialog.Builder(requireContext())
                .setTitle("确认删除")
                .setMessage("您确定要删除这条记录吗？此操作将同步到服务器。")
                .setPositiveButton("确定", (dialog, which) -> deleteRecordFromServer(record))
                .setNegativeButton("取消", null)
                .show();
    }

    private void prepareForCreate() {
        recordToUpdate = null;
        tvCalorieResult.setText("请手动输入热量记录");
        btnSaveCalorie.setText("保存此条记录");
        etFoodName.setText("");
        etCalories.setText("");
        selectedCalendar.setTimeInMillis(System.currentTimeMillis());
        updateSelectedTimeUI();
        layoutManualRecord.setVisibility(View.VISIBLE);
        etFoodName.requestFocus();
    }

    private void prepareForUpdate(CalorieRecord record) {
        recordToUpdate = record;
        etFoodName.setText(record.foodName);
        etCalories.setText(String.valueOf(record.calories));
        // 【修正】使用 recordDate 字段
        selectedCalendar.setTime(record.recordDate);
        updateSelectedTimeUI();

        btnSaveCalorie.setText("确认修改");
        layoutManualRecord.setVisibility(View.VISIBLE);
        tvCalorieResult.setText("您正在修改一条历史记录");
    }

    private void resetInputArea() {
        layoutManualRecord.setVisibility(View.GONE);
        ivFoodPreview.setImageResource(R.drawable.ic_placeholder_image);
        etFoodName.setText("");
        etCalories.setText("");
        recordToUpdate = null;
        btnSaveCalorie.setText("保存此条记录");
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
        SimpleDateFormat dateTimeFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        tvSelectedTime.setText("记录时间: " + dateTimeFormat.format(selectedCalendar.getTime()));
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (imageUri != null) {
            outState.putParcelable(KEY_IMAGE_URI, imageUri);
        }
    }


    // --- 【整合部分】以下是恢复的AI识别和图片处理相关方法 ---

    private void showImageSourceDialog() {
        final CharSequence[] options = {"拍照", "从相册选择", "取消"};
        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setTitle("选择图片来源");
        builder.setItems(options, (dialog, item) -> {
            if (options[item].equals("拍照")) {
                checkCameraPermissionAndLaunch();
            } else if (options[item].equals("从相册选择")) {
                pickImageLauncher.launch("image/*");
            } else if (options[item].equals("取消")) {
                dialog.dismiss();
            }
        });
        builder.show();
    }

    private void recognizeCalories(Uri uri) {
        Context context = getContext();
        if (context == null) return;
        String base64Image = uriToBase64(context, uri);
        if (base64Image == null) {
            tvCalorieResult.setText("识别失败：无法处理图片");
            return;
        }
        String prompt = "请识别这张图片中的主要食物是什么，并以'食物名称：[识别出的名称], 估算热量：[热量数值]大卡'的格式给出估算的热量。如果无法识别，请直接回答'无法识别'。";
        DoubaoRequest request = new DoubaoRequest(prompt, base64Image);
        DoubaoApiService apiService = DoubaoRetrofitClient.getApiService();
        Call<DoubaoResponse> call = apiService.createChatCompletion(request);
        call.enqueue(new Callback<DoubaoResponse>() {
            @Override
            public void onResponse(@NonNull Call<DoubaoResponse> call, @NonNull Response<DoubaoResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    String resultText = response.body().getResponseText();
                    if (resultText != null && !resultText.isEmpty() && !resultText.contains("无法识别")) {
                        tvCalorieResult.setText(resultText);
                        parseAndShowRecordUI(resultText);
                    } else {
                        tvCalorieResult.setText("AI未能识别出食物，您可以手动输入。");
                        prepareForCreate();
                    }
                } else {
                    tvCalorieResult.setText("识别失败，错误码：" + response.code());
                }
            }
            @Override
            public void onFailure(@NonNull Call<DoubaoResponse> call, @NonNull Throwable t) {
                tvCalorieResult.setText("识别失败，网络错误：" + t.getMessage());
            }
        });
    }

    private void parseAndShowRecordUI(String resultText) {
        try {
            String foodName = "";
            String calorieStr = "";
            if (resultText.contains("食物名称：") && resultText.contains(", 估算热量：")) {
                foodName = resultText.split("食物名称：")[1].split(", 估算热量：")[0];
                calorieStr = resultText.split("估算热量：")[1].split("大卡")[0];
            }
            etFoodName.setText(foodName.trim());
            etCalories.setText(calorieStr.trim());
            layoutManualRecord.setVisibility(View.VISIBLE);
        } catch (Exception e) {
            tvCalorieResult.setText(resultText + "\n(无法自动填充，请手动输入)");
            prepareForCreate();
        }
    }

    private String uriToBase64(Context context, Uri uri) {
        try (InputStream inputStream = context.getContentResolver().openInputStream(uri)) {
            if (inputStream == null) return null;
            // 降低图片采样率，避免OOM
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = 2; // 可根据需要调整
            Bitmap bitmap = BitmapFactory.decodeStream(inputStream, null, options);
            if (bitmap == null) return null;
            ByteArrayOutputStream byteBuffer = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 80, byteBuffer);
            byte[] imageData = byteBuffer.toByteArray();
            return Base64.encodeToString(imageData, Base64.NO_WRAP);
        } catch (Exception e) {
            e.printStackTrace();
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> tvCalorieResult.setText("图片处理失败: " + e.getMessage()));
            }
            return null;
        }
    }

    private void checkCameraPermissionAndLaunch() {
        Context context = getContext();
        if (context == null) return;
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCamera();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCamera() {
        Context context = getContext();
        if (context == null) return;
        imageUri = createImageUri();
        if (imageUri != null) {
            takePictureLauncher.launch(imageUri);
        }
    }

    private Uri createImageUri() {
        Context context = getContext();
        if (context == null) return null;
        File imageFile = new File(context.getCacheDir(), "food_photo.jpg");
        return FileProvider.getUriForFile(
                context,
                "com.example.healthassistant.fileprovider",
                imageFile
        );
    }
}