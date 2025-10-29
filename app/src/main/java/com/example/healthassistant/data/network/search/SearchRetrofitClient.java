package com.example.healthassistant.data.network.search;

import java.util.concurrent.TimeUnit; // 引入时间单位类

import okhttp3.OkHttpClient; // 引入OkHttpClient
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

// 为搜索API创建一个专用的Retrofit客户端
public class SearchRetrofitClient {
    private static final String BASE_URL = "https://serpapi.com/";

    private static Retrofit retrofit = null;

    public static SearchApiService getApiService() {
        if (retrofit == null) {

            // 1. 创建一个自定义的 OkHttpClient.Builder
            OkHttpClient.Builder httpClientBuilder = new OkHttpClient.Builder();

            // 2. 设置超时时间（这里设置为30秒）
            httpClientBuilder.connectTimeout(30, TimeUnit.SECONDS); // 连接超时
            httpClientBuilder.readTimeout(30, TimeUnit.SECONDS);    // 读取超时
            httpClientBuilder.writeTimeout(30, TimeUnit.SECONDS);   // 写入超时

            // 3. 构建 OkHttpClient
            OkHttpClient okHttpClient = httpClientBuilder.build();

            // 4. 构建 Retrofit 实例时，使用我们自定义的 OkHttpClient
            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .addConverterFactory(GsonConverterFactory.create())
                    .client(okHttpClient) // <-- 使用配置好的客户端
                    .build();
        }
        return retrofit.create(SearchApiService.class);
    }
}