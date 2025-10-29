package com.example.healthassistant.activity;

import android.app.ProgressDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.healthassistant.R;
import com.example.healthassistant.data.model.RegisterRequest;
import com.example.healthassistant.data.model.RegisterResponse;
import com.example.healthassistant.data.network.RetrofitClient;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class RegisterActivity extends AppCompatActivity {
    private EditText etUsername, etPassword, etConfirmPassword;
    private Button btnRegister;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        etUsername = findViewById(R.id.et_register_username);
        etPassword = findViewById(R.id.et_register_password);
        etConfirmPassword = findViewById(R.id.et_register_confirm_password);
        btnRegister = findViewById(R.id.btn_register);

        btnRegister.setOnClickListener(v -> register());
    }

    private void register() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String confirmPassword = etConfirmPassword.getText().toString().trim();

        // 表单验证
        if (TextUtils.isEmpty(username)) {
            etUsername.setError("用户名不能为空");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            etPassword.setError("密码不能为空");
            return;
        }
        if (password.length() < 6) {
            etPassword.setError("密码长度不能少于6位");
            return;
        }
        if (!password.equals(confirmPassword)) {
            etConfirmPassword.setError("两次输入的密码不一致");
            return;
        }

        showProgressDialog();

        RegisterRequest registerRequest = new RegisterRequest(username, password);

        // 调用时传入Context (this)
        Call<RegisterResponse> call = RetrofitClient.getUserApiService(this).register(registerRequest);

        call.enqueue(new Callback<RegisterResponse>() {
            @Override
            public void onResponse(Call<RegisterResponse> call, Response<RegisterResponse> response) {
                dismissProgressDialog();
                if (response.isSuccessful()) {
                    RegisterResponse registerResponse = response.body();
                    if (registerResponse != null) {
                        Toast.makeText(RegisterActivity.this, registerResponse.getMessage(), Toast.LENGTH_SHORT).show();
                        if (registerResponse.getCode() == 200) {
                            finish();
                        }
                    } else {
                        Log.e("RegisterError", "Response body is null. Check RegisterResponse model and server's JSON structure.");
                        Toast.makeText(RegisterActivity.this, "注册失败：无法解析服务器响应", Toast.LENGTH_LONG).show();
                    }
                } else {
                    String errorBody = "";
                    try {
                        errorBody = response.errorBody().string();
                    } catch (Exception e) { e.printStackTrace(); }
                    Log.e("RegisterError", "Response not successful. Code: " + response.code() + ", Body: " + errorBody);
                    Toast.makeText(RegisterActivity.this, "注册失败，错误码: " + response.code(), Toast.LENGTH_LONG).show();
                }
            }

            @Override
            public void onFailure(Call<RegisterResponse> call, Throwable t) {
                dismissProgressDialog();
                Log.e("RegisterError", "API Call Failed", t);
                Toast.makeText(RegisterActivity.this, "网络错误: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private ProgressDialog progressDialog;
    private void showProgressDialog() {
        if (progressDialog == null) {
            progressDialog = new ProgressDialog(this);
            progressDialog.setMessage("正在注册...");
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