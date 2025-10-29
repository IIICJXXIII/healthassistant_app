package com.example.healthassistant.data.network;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import java.io.IOException;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

public class AuthInterceptor implements Interceptor {

    private Context context;
    private static final String TAG = "AuthInterceptor"; // 日志标签

    public AuthInterceptor(Context context) {
        this.context = context.getApplicationContext();
    }

    @Override
    public Response intercept(Chain chain) throws IOException {
        SharedPreferences sp = context.getSharedPreferences("user_info", Context.MODE_PRIVATE);
        String token = sp.getString("auth_token", null);

        if (token == null || token.isEmpty()) {
            Log.w(TAG, "Auth Token is NULL or EMPTY. Request will be sent without Authorization header.");
        } else {
            Log.d(TAG, "Auth Token found. Adding to header for URL: " + chain.request().url());
        }
        // --- 日志结束 ---

        Request.Builder requestBuilder = chain.request().newBuilder();

        if (token != null && !token.isEmpty()) {
            requestBuilder.addHeader("Authorization", "Bearer " + token);
        }

        return chain.proceed(requestBuilder.build());
    }
}