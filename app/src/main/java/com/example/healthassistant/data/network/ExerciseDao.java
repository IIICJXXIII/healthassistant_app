package com.example.healthassistant.data.network;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.example.healthassistant.data.model.ExerciseRecord;
import java.util.List;

@Dao
public interface ExerciseDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<ExerciseRecord> records);

    @Query("SELECT * FROM exercise_records ORDER BY recordDate DESC")
    LiveData<List<ExerciseRecord>> getAllRecords();

    // 【新增】一个同步（非LiveData）获取所有记录的方法，供后台任务使用
    @Query("SELECT * FROM exercise_records ORDER BY recordDate DESC")
    List<ExerciseRecord> getAllRecordsOnce();

    @Query("DELETE FROM exercise_records")
    void clearAll();
}