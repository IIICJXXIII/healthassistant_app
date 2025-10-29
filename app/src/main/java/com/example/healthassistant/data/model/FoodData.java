package com.example.healthassistant.data.model; // 确保这是你的包名

public class FoodData {
    private String foodName;
    private double calories;

    public String getFoodName() {
        return foodName;
    }

    public void setFoodName(String foodName) {
        this.foodName = foodName;
    }

    public double getCalories() {
        return calories;
    }

    public void setCalories(double calories) {
        this.calories = calories;
    }
}