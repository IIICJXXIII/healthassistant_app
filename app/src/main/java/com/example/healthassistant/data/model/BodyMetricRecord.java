package com.example.healthassistant.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import com.google.gson.annotations.SerializedName;
import java.util.Date;

@Entity(tableName = "body_metric_records")
public class BodyMetricRecord {
    @PrimaryKey
    @SerializedName("id")
    public Long id;

    @SerializedName("recordDate")
    public Date recordDate;

    @SerializedName("heightCm")
    public float heightCm;

    @SerializedName("weightKg")
    public float weightKg;

    @SerializedName("bmi")
    public Float bmi; // 使用Float对象类型以允许为null

    public BodyMetricRecord() {}
}