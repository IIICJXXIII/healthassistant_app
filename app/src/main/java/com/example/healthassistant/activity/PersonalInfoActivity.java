package com.example.healthassistant.activity;

import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;
import androidx.appcompat.widget.Toolbar;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.healthassistant.R;
import com.example.healthassistant.data.model.BodyMetricRecord;
import com.example.healthassistant.data.model.UserDTO;
import com.example.healthassistant.data.network.RetrofitClient;
import com.example.healthassistant.data.network.UserApiService;
import com.google.android.material.textfield.TextInputEditText;

import java.text.DecimalFormat;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PersonalInfoActivity extends AppCompatActivity {

    private TextInputEditText etNickname, etAge, etHeight, etWeight;
    private RadioGroup rgGender;
    private RadioButton rbMale, rbFemale;
    private Button btnSave;

    private UserApiService apiService;
    private UserDTO currentUserData = null; // 用于保存当前加载的数据

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_personal_info);

        // 设置 Toolbar
        Toolbar toolbar = findViewById(R.id.toolbar_personal_info);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }
        // 设置返回按钮的点击事件
        toolbar.setNavigationOnClickListener(v -> onBackPressed());

        apiService = RetrofitClient.getUserApiService(this);
        initializeViews();
        loadInitialData();
        btnSave.setOnClickListener(v -> saveData());
    }

    private void initializeViews() {
        etNickname = findViewById(R.id.et_nickname);
        etAge = findViewById(R.id.et_age);
        etHeight = findViewById(R.id.et_height);
        etWeight = findViewById(R.id.et_weight);
        rgGender = findViewById(R.id.rg_gender);
        rbMale = findViewById(R.id.rb_male);
        rbFemale = findViewById(R.id.rb_female);
        btnSave = findViewById(R.id.btn_save_user_info);
    }

    private void loadInitialData() {
        Toast.makeText(this, "正在加载您的信息...", Toast.LENGTH_SHORT).show();
        apiService.getUserProfile().enqueue(new Callback<UserDTO>() {
            @Override
            public void onResponse(@NonNull Call<UserDTO> call, @NonNull Response<UserDTO> response) {
                if (response.isSuccessful() && response.body() != null) {
                    currentUserData = response.body();
                    populateForm(currentUserData);
                } else {
                    Toast.makeText(PersonalInfoActivity.this, "加载信息失败", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<UserDTO> call, @NonNull Throwable t) {
                Toast.makeText(PersonalInfoActivity.this, "网络错误", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void populateForm(UserDTO user) {
        etNickname.setText(user.getNickname());
        etAge.setText(user.getAge() != null ? String.valueOf(user.getAge()) : "");

        if ("男".equals(user.getGender())) {
            rbMale.setChecked(true);
        } else if ("女".equals(user.getGender())) {
            rbFemale.setChecked(true);
        }

        DecimalFormat df = new DecimalFormat("#.#");
        etHeight.setText(user.getHeightCm() != null ? df.format(user.getHeightCm()) : "");
        etWeight.setText(user.getWeightKg() != null ? df.format(user.getWeightKg()) : "");
    }

    private void saveData() {
        if (!validateInput()) return;

        // 1. 先更新用户信息
        updateUserProfile();
    }

    private boolean validateInput() {
        if (TextUtils.isEmpty(etNickname.getText()) || TextUtils.isEmpty(etAge.getText()) || TextUtils.isEmpty(etHeight.getText()) || TextUtils.isEmpty(etWeight.getText())) {
            Toast.makeText(this, "请填写所有信息", Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    private void updateUserProfile() {
        btnSave.setEnabled(false);
        btnSave.setText("保存中...");

        UserDTO updatedDto = new UserDTO();
        updatedDto.setNickname(etNickname.getText().toString());
        updatedDto.setAge(Integer.parseInt(etAge.getText().toString()));
        updatedDto.setHeightCm(Float.parseFloat(etHeight.getText().toString()));
        updatedDto.setWeightKg(Float.parseFloat(etWeight.getText().toString()));

        int selectedGenderId = rgGender.getCheckedRadioButtonId();
        if (selectedGenderId == R.id.rb_male) {
            updatedDto.setGender("男");
        } else if (selectedGenderId == R.id.rb_female) {
            updatedDto.setGender("女");
        }

        apiService.updateUserProfile(updatedDto).enqueue(new Callback<UserDTO>() {
            @Override
            public void onResponse(@NonNull Call<UserDTO> call, @NonNull Response<UserDTO> response) {
                if (response.isSuccessful()) {
                    // 用户信息更新成功后，接着保存一条身体指标历史记录
                    saveBodyMetricRecord(response.body().getHeightCm(), response.body().getWeightKg());
                } else {
                    Toast.makeText(PersonalInfoActivity.this, "更新信息失败", Toast.LENGTH_SHORT).show();
                    btnSave.setEnabled(true);
                    btnSave.setText("保存信息");
                }
            }
            @Override
            public void onFailure(@NonNull Call<UserDTO> call, @NonNull Throwable t) {
                Toast.makeText(PersonalInfoActivity.this, "网络错误", Toast.LENGTH_SHORT).show();
                btnSave.setEnabled(true);
                btnSave.setText("保存信息");
            }
        });
    }

    private void saveBodyMetricRecord(float height, float weight) {
        BodyMetricRecord metricRecord = new BodyMetricRecord();
        metricRecord.heightCm = height;
        metricRecord.weightKg = weight;

        apiService.saveBodyMetric(metricRecord).enqueue(new Callback<BodyMetricRecord>() {
            @Override
            public void onResponse(@NonNull Call<BodyMetricRecord> call, @NonNull Response<BodyMetricRecord> response) {
                // 不论这步成功与否，都结束流程
                if (response.isSuccessful()) {
                    Toast.makeText(PersonalInfoActivity.this, "信息已保存，身体数据已记录", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(PersonalInfoActivity.this, "信息已保存，但身体数据记录失败", Toast.LENGTH_LONG).show();
                }
                btnSave.setEnabled(true);
                btnSave.setText("保存信息");
                finish(); // 操作完成后关闭页面
            }
            @Override
            public void onFailure(@NonNull Call<BodyMetricRecord> call, @NonNull Throwable t) {
                Toast.makeText(PersonalInfoActivity.this, "信息已保存，但身体数据记录时网络出错", Toast.LENGTH_LONG).show();
                btnSave.setEnabled(true);
                btnSave.setText("保存信息");
                finish();
            }
        });
    }
}