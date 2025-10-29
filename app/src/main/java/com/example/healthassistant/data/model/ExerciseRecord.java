package com.example.healthassistant.data.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import com.google.gson.annotations.SerializedName;
import java.util.Date;

@Entity(tableName = "exercise_records")
public class ExerciseRecord {

    @PrimaryKey
    @SerializedName("id")
    public Long id;

    @SerializedName("recordDate")
    public Date recordDate;

    @SerializedName("durationMinutes")
    public int durationMinutes;

    @SerializedName("type")
    public String type;

    @SerializedName("caloriesBurned")
    public float caloriesBurned;

    public ExerciseRecord() {}
}