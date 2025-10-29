package com.example.healthassistant.data.model;

import com.google.gson.annotations.SerializedName;

/**
 * 用于在前端接收和发送用户信息的 数据传输对象 (DTO)
 * 这个类由 Retrofit/Gson 用来解析来自服务器的JSON响应
 */
public class UserDTO {

    @SerializedName("username")
    private String username;

    @SerializedName("avatarUrl")
    private String avatarUrl;

    // 与后端DTO完全匹配的字段
    @SerializedName("nickname")
    private String nickname;

    @SerializedName("gender")
    private String gender;

    @SerializedName("age")
    private Integer age;

    @SerializedName("heightCm")
    private Float heightCm;

    @SerializedName("weightKg")
    private Float weightKg;

    // --- Getters and Setters ---
    // PersonalInfoActivity 需要调用这些方法来填充和读取数据

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public void setAvatarUrl(String avatarUrl) {
        this.avatarUrl = avatarUrl;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public Float getHeightCm() {
        return heightCm;
    }

    public void setHeightCm(Float heightCm) {
        this.heightCm = heightCm;
    }

    public Float getWeightKg() {
        return weightKg;
    }

    public void setWeightKg(Float weightKg) {
        this.weightKg = weightKg;
    }
}