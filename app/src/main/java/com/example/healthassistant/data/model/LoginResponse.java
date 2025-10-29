package com.example.healthassistant.data.model;

import com.google.gson.annotations.SerializedName;

public class LoginResponse {
    @SerializedName("code") // 状态码，例如 200 表示成功
    private int code;

    @SerializedName("message") // 提示信息，例如 "登录成功"
    private String message;

    @SerializedName("data") // 具体数据
    private UserData data;


    public static class UserData {
        @SerializedName("token") // 这是最重要的，用于后续身份验证
        private String token;

        @SerializedName("username")
        private String username;
        // 可以包含更多用户信息，如昵称、头像URL等

        // getters and setters...
        public String getToken() { return token; }
        public String getUsername() { return username; }
    }

    public int getCode() { return code; }
    public String getMessage() { return message; }
    public UserData getData() { return data; }

}
