package com.example.healthassistant.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import com.google.gson.annotations.SerializedName;
import java.util.Date;

@Entity(tableName = "calorie_records")
public class CalorieRecord {

    @PrimaryKey
    @SerializedName("id") // 对应后端JSON的 "id" 字段
    public Long id;

    @SerializedName("recordDate") // 对应后端JSON的 "recordDate" 字段
    public Date recordDate;

    @SerializedName("foodName") // 对应后端JSON的 "foodName" 字段
    public String foodName;

    @SerializedName("calories") // 对应后端JSON的 "calories" 字段
    public int calories;

    // Room 需要一个无参构造函数
    public CalorieRecord() {}
}