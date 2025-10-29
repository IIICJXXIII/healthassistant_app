package com.example.healthassistant.data.network;

import android.content.Context;
import com.example.healthassistant.BuildConfig;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class RetrofitClient {
    // 【关键】这里必须是您自己后端服务器的地址！
    // 例如: "http://10.0.2.2:8080/" (这是Android模拟器访问电脑本地服务器的地址)
    // 例如: "http://your_server_ip:port/"
    //usb连接安卓设备运行： cd "C:\Users\CHENJUNYU\AppData\Local\Android\Sdk\platform-tools"
    // .\adb reverse tcp:8080 tcp:8080 "http://127.0.0.1:8080/"
    //    public static final String BASE_URL = "http://10.0.2.2:8080/";
    public static final String BASE_URL = "http://10.68.157.30:8080/"; // 请确保这里是您电脑的局域网IP

    // 移除静态变量，确保每次调用都生成新的实例，避免因Context不同导致的问题
    // private static Retrofit retrofit = null;

    public static Retrofit getClient(Context context) {

        HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor();
        loggingInterceptor.setLevel(BuildConfig.DEBUG ? HttpLoggingInterceptor.Level.BODY : HttpLoggingInterceptor.Level.NONE);

        OkHttpClient okHttpClient = new OkHttpClient.Builder()
                .addInterceptor(new AuthInterceptor(context.getApplicationContext()))
                .addInterceptor(loggingInterceptor)
                .build();

        // 【核心】创建一个自定义的Gson实例，强制所有Date对象都序列化为ISO 8601 UTC格式
        Gson gson = new GsonBuilder()
                .setDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
                .create();

        // 【核心】每次都创建一个新的Retrofit实例，确保使用了最新的配置
        return new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(okHttpClient)
                .addConverterFactory(GsonConverterFactory.create(gson)) // <-- 确保使用的是这个自定义的gson
                .build();
    }

    public static UserApiService getUserApiService(Context context) {
        return getClient(context).create(UserApiService.class);
    }
}

//package com.example.healthassistant.data.network;
//
//import android.content.Context;
//import com.example.healthassistant.data.network.UserApiService;
//import com.example.healthassistant.BuildConfig;
//import com.example.healthassistant.data.network.AuthInterceptor;
//import okhttp3.OkHttpClient;
//import okhttp3.logging.HttpLoggingInterceptor;
//import retrofit2.Retrofit;
//import retrofit2.converter.gson.GsonConverterFactory;
//
//public class RetrofitClient {
//
//    // 【关键】这里必须是您自己后端服务器的地址！
//    // 例如: "http://10.0.2.2:8080/" (这是Android模拟器访问电脑本地服务器的地址)
//    // 例如: "http://your_server_ip:port/"
//    //usb连接安卓设备运行： cd "C:\Users\CHENJUNYU\AppData\Local\Android\Sdk\platform-tools"
//    // .\adb reverse tcp:8080 tcp:8080 "http://127.0.0.1:8080/"
//    public static final String BASE_URL = "http://10.0.2.2:8080/";
//
//    private static Retrofit retrofit = null;
//
//    /**
//     * 获取用于您自己后端API的Retrofit客户端实例
//     * @param context Context对象，用于初始化拦截器
//     * @return Retrofit实例
//     */
//    public static Retrofit getClient(Context context) {
//        // 为了确保每次都能正确处理Context和URL，我们不使用静态单例retrofit变量
//        // 或者，您可以设计更复杂的单例模式，但目前这样最清晰、最不易出错
//
//        // 创建一个日志拦截器，方便调试
//        HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor();
//        if (BuildConfig.DEBUG) {
//            loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY);
//        } else {
//            loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.NONE);
//        }
//
//        // 创建OkHttp客户端，并添加处理Token的AuthInterceptor
//        OkHttpClient okHttpClient = new OkHttpClient.Builder()
//                .addInterceptor(new AuthInterceptor(context.getApplicationContext())) // 自动添加登录Token
//                .addInterceptor(loggingInterceptor) // 添加日志，方便看请求和响应
//                .build();
//
//        // 创建Retrofit实例
//        return new Retrofit.Builder()
//                .baseUrl(BASE_URL) // 【关键】使用您自己的后端URL
//                .client(okHttpClient)
//                .addConverterFactory(GsonConverterFactory.create())
//                .build();
//    }
//
//    /**
//     * 获取UserApiService的实例
//     * @param context Context对象
//     * @return UserApiService实例
//     */
//    public static UserApiService getUserApiService(Context context) {
//        return getClient(context).create(UserApiService.class);
//    }
//}
