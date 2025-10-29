package com.example.healthassistant.activity;

import android.app.ProgressDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.healthassistant.R;
import com.example.healthassistant.data.model.LoginRequest;
import com.example.healthassistant.data.model.LoginResponse;
import com.example.healthassistant.data.network.RetrofitClient;
import com.example.healthassistant.data.network.UserApiService;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";

    // --- UI 控件 ---
    private EditText etUsername, etPassword;
    private Button btnLogin;
    private TextView tvRegister;
    private ProgressDialog progressDialog;

    // --- SharedPreferences 常量 ---
    public static final String PREFS_NAME = "user_info";
    // 全局统一使用 "auth_token"
    public static final String KEY_AUTH_TOKEN = "auth_token";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        etUsername = findViewById(R.id.et_username);
        etPassword = findViewById(R.id.et_password);
        btnLogin = findViewById(R.id.btn_login);
        tvRegister = findViewById(R.id.tv_register);

        btnLogin.setOnClickListener(v -> login());
        tvRegister.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
    }

    private void login() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (TextUtils.isEmpty(username) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, "用户名和密码不能为空", Toast.LENGTH_SHORT).show();
            return;
        }

        showProgressDialog();

        // 准备请求体
        LoginRequest loginRequest = new LoginRequest(username, password);

        // 创建API服务实例并发起请求
        UserApiService apiService = RetrofitClient.getClient(this).create(UserApiService.class);
        Call<LoginResponse> call = apiService.login(loginRequest);

        call.enqueue(new Callback<LoginResponse>() {
            @Override
            public void onResponse(@NonNull Call<LoginResponse> call, @NonNull Response<LoginResponse> response) {
                dismissProgressDialog();
                // 检查HTTP响应是否成功 (200-299)
                if (response.isSuccessful() && response.body() != null) {
                    LoginResponse loginResponse = response.body();

                    // 检查业务逻辑是否成功 (根据你定义的 code)
                    if (loginResponse.getCode() == 200 && loginResponse.getData() != null) {
                        String token = loginResponse.getData().getToken();

                        if (token != null && !token.isEmpty()) {
                            Log.d(TAG, "登录成功，获取到Token: " + token);
                            Toast.makeText(LoginActivity.this, loginResponse.getMessage(), Toast.LENGTH_SHORT).show();

                            saveAuthToken(token); // 调用保存方法

                            // 跳转到主界面
                            Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                            startActivity(intent);
                            finish(); // 销毁登录页
                        } else {
                            Log.e(TAG, "登录请求成功，但返回的Token为空。");
                            Toast.makeText(LoginActivity.this, "登录失败：无法获取有效凭证", Toast.LENGTH_LONG).show();
                        }
                    } else {
                        // 业务逻辑失败，例如密码错误
                        Log.e(TAG, "业务逻辑失败: " + loginResponse.getMessage());
                        Toast.makeText(LoginActivity.this, "登录失败: " + loginResponse.getMessage(), Toast.LENGTH_LONG).show();
                    }
                } else {
                    // HTTP响应失败，例如 404, 500
                    Log.e(TAG, "HTTP请求失败，响应码: " + response.code());
                    Toast.makeText(LoginActivity.this, "登录失败，请检查服务是否正常", Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<LoginResponse> call, @NonNull Throwable t) {
                dismissProgressDialog();
                Log.e(TAG, "网络请求失败", t);
                Toast.makeText(LoginActivity.this, "网络错误: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void saveAuthToken(String token) {
        SharedPreferences sp = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        SharedPreferences.Editor editor = sp.edit();

        // 使用全局统一的键名 "auth_token" 保存
        editor.putString(KEY_AUTH_TOKEN, token);

        editor.apply();
        Log.d(TAG, "Token已使用键名 '"+ KEY_AUTH_TOKEN +"' 成功保存!");
    }

    private void showProgressDialog() {
        if (progressDialog == null) {
            progressDialog = new ProgressDialog(this);
            progressDialog.setMessage("正在登录...");
            progressDialog.setCancelable(false);
        }
        progressDialog.show();
    }

    private void dismissProgressDialog() {
        if (progressDialog != null && progressDialog.isShowing()) {
            progressDialog.dismiss();
        }
    }
}