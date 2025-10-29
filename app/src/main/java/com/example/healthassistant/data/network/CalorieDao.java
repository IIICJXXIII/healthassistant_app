package com.example.healthassistant.data.network;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.example.healthassistant.data.model.CalorieRecord;
import java.util.List;

@Dao
public interface CalorieDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<CalorieRecord> records);

    @Query("SELECT * FROM calorie_records ORDER BY recordDate DESC")
    LiveData<List<CalorieRecord>> getAllRecords();

    // 【新增】一个同步（非LiveData）获取所有记录的方法，供后台任务使用
    @Query("SELECT * FROM calorie_records ORDER BY recordDate DESC")
    List<CalorieRecord> getAllRecordsOnce();

    @Query("DELETE FROM calorie_records")
    void clearAll();
}