package com.example.healthassistant.activity;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.healthassistant.R;
import com.example.healthassistant.fragment.MeFragment;

// 设置为全屏无标题栏样式
@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // 使用 Handler 延迟一小段时间（例如1.5秒），让闪屏页显示一会儿，提升体验
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            // 检查 SharedPreferences 中是否存在 Token
            SharedPreferences sp = getSharedPreferences(MeFragment.PREFS_NAME, Context.MODE_PRIVATE);
            String token = sp.getString(MeFragment.KEY_AUTH_TOKEN, null);

            Intent intent;
            if (token != null && !token.isEmpty()) {
                // 如果 Token 存在，直接跳转到主界面
                intent = new Intent(SplashActivity.this, MainActivity.class);
            } else {
                // 如果 Token 不存在，跳转到登录界面
                intent = new Intent(SplashActivity.this, LoginActivity.class);
            }

            startActivity(intent);
            finish(); // 销毁当前的 SplashActivity，防止用户按返回键回到这里

        }, 1500); // 1500毫秒的延迟
    }
}