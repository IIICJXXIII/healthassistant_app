package com.example.healthassistant.data.model; // 确保这是你的包名

public class FoodResponse {
    private int code;
    private String message;
    private FoodData data;

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public FoodData getData() {
        return data;
    }

    public void setData(FoodData data) {
        this.data = data;
    }
}