package com.example.healthassistant.data.network.ai;

import android.content.Context;

import com.example.healthassistant.BuildConfig;
import java.io.IOException;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import com.example.healthassistant.data.network.AuthInterceptor;
import com.example.healthassistant.data.network.UserApiService;

public class DoubaoRetrofitClient {

    // 【修改】豆包方舟平台的BASE URL
    private static final String DOUBAO_BASE_URL = "https://ark.cn-beijing.volces.com/api/";

    private static Retrofit retrofit = null;

    public static Retrofit getClient() {
        if (retrofit == null) {
            // 创建一个日志拦截器
            HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor();
            if (BuildConfig.DEBUG) {
                loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY);
            } else {
                loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.NONE);
            }

            // 创建认证拦截器，自动添加Authorization请求头
            Interceptor authInterceptor = new Interceptor() {
                @Override
                public Response intercept(Chain chain) throws IOException {
                    String apiKey = BuildConfig.DOUBAO_API_KEY;
                    Request originalRequest = chain.request();
                    Request newRequest = originalRequest.newBuilder()
                            .header("Authorization", "Bearer " + apiKey)
                            .build();
                    return chain.proceed(newRequest);
                }
            };

            // 创建OkHttp客户端，同时添加日志和认证拦截器
            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(loggingInterceptor)
                    .addInterceptor(authInterceptor) // 添加认证拦截器
                    .build();

            // 创建Retrofit实例
            retrofit = new Retrofit.Builder()
                    .baseUrl(DOUBAO_BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }

    // 返回新的ApiService实例
    public static DoubaoApiService getApiService() {
        return getClient().create(DoubaoApiService.class);
    }
    private static UserApiService userApiService;

    public static UserApiService getUserApiService() {
        if (userApiService == null) {
            userApiService = getClient().create(UserApiService.class);
        }
        return userApiService;
    }

    public static Retrofit getClient(Context context) {
        if (retrofit == null) {
            // 1. 创建 OkHttpClient 并添加拦截器
            OkHttpClient okHttpClient = new OkHttpClient.Builder()
                    .addInterceptor(new AuthInterceptor(context))
                    .build();

            // 2. 创建 Retrofit 实例时使用我们自定义的 OkHttpClient
            retrofit = new Retrofit.Builder()
                    .baseUrl("YOUR_BASE_URL") // 替换为您的API基础URL
                    .client(okHttpClient) // 使用带有拦截器的 client
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }

    // 相应的，您获取 ApiService 的方法也需要 Context
    public static UserApiService getUserApiService(Context context) {
        return getClient(context).create(UserApiService.class);
    }
}