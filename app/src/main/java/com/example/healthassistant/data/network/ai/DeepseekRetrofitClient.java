package com.example.healthassistant.data.network.ai;

import java.util.concurrent.TimeUnit; // 导入时间单位类
import okhttp3.OkHttpClient; // 导入OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor; // 导入日志拦截器
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * 用于创建DeepSeek API服务的Retrofit客户端
 */
public class DeepseekRetrofitClient {
    private static final String BASE_URL = "https://api.deepseek.com/v1/";
    private static Retrofit retrofit = null;

    public static DeepseekApiService getApiService() {
        if (retrofit == null) {
            // 【新增】创建一个日志拦截器，用于在Logcat中打印详细的网络请求和响应信息
            HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor();
            loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY);

            // 【修改】创建一个自定义的OkHttpClient，并设置更长的超时时间
            OkHttpClient okHttpClient = new OkHttpClient.Builder()
                    .connectTimeout(60, TimeUnit.SECONDS) // 连接超时时间：60秒
                    .readTimeout(60, TimeUnit.SECONDS)    // 读取超时时间：60秒
                    .writeTimeout(60, TimeUnit.SECONDS)   // 写入超时时间：60秒
                    .addInterceptor(loggingInterceptor)   // 添加日志拦截器
                    .build();

            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(okHttpClient) // 【修改】将自定义的OkHttpClient设置给Retrofit
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit.create(DeepseekApiService.class);
    }
}
