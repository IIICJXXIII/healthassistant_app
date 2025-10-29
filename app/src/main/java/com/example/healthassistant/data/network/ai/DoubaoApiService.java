package com.example.healthassistant.data.network.ai;

import com.example.healthassistant.data.model.ai.DoubaoRequest;
import com.example.healthassistant.data.model.ai.DoubaoResponse;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface DoubaoApiService {
    /**
     * 调用豆包模型
     * 认证信息通过Header拦截器添加，这里不需要传入
     * @param requestBody 包含提示和图片数据的请求体
     * @return 返回一个包含DoubaoResponse的Call对象
     */
    @POST("v3/chat/completions")
    Call<DoubaoResponse> createChatCompletion(@Body DoubaoRequest requestBody);
}