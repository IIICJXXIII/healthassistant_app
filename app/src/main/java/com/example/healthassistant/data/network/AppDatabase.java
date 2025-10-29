package com.example.healthassistant.data.network;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.TypeConverters;

import com.example.healthassistant.data.model.BodyMetricRecord;
import com.example.healthassistant.data.model.CalorieRecord;
import com.example.healthassistant.data.model.Content;
import com.example.healthassistant.data.model.ExerciseRecord;
import com.example.healthassistant.data.model.SleepRecord;

@Database(entities = {
        BodyMetricRecord.class,
        CalorieRecord.class,
        ExerciseRecord.class,
        SleepRecord.class,
        Content.class
}, version = 19, exportSchema = false)
@TypeConverters({Converters.class})
public abstract class AppDatabase extends RoomDatabase {

    public abstract BodyMetricDao bodyMetricDao();
    public abstract CalorieDao calorieDao();
    public abstract ExerciseDao exerciseDao();
    public abstract SleepDao sleepDao();
    public abstract ContentDao contentDao();

    private static volatile AppDatabase INSTANCE;

    public static AppDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "health_assistant_db")
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}