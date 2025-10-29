package com.example.healthassistant.data.network.ai;

import com.example.healthassistant.data.model.ai.DeepseekRequest;
import com.example.healthassistant.data.model.ai.DeepseekResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;

/**
 * 定义与DeepSeek API交互的Retrofit接口
 */
public interface DeepseekApiService {
    @POST("chat/completions")
    Call<DeepseekResponse> createChatCompletion(
            // API密钥需要通过请求头传递
            @Header("Authorization") String authorization,
            @Body DeepseekRequest request
    );
}
