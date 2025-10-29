package com.example.healthassistant.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import com.google.gson.annotations.SerializedName;
import java.util.Date;

@Entity(tableName = "sleep_records")
public class SleepRecord {

    @PrimaryKey
    @SerializedName("id")
    public Long id;

    @SerializedName("recordDate")
    public Date recordDate;

    @SerializedName("durationHours")
    public float durationHours;

    @SerializedName("quality")
    public String quality;

    public SleepRecord() {}
}