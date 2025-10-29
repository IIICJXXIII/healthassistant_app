package com.example.healthassistant.data.network;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.example.healthassistant.data.model.SleepRecord;
import java.util.List;

@Dao
public interface SleepDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<SleepRecord> records);

    @Query("SELECT * FROM sleep_records ORDER BY recordDate DESC")
    LiveData<List<SleepRecord>> getAllRecords();

    // 【新增】一个同步（非LiveData）获取所有记录的方法，供后台任务使用
    @Query("SELECT * FROM sleep_records ORDER BY recordDate DESC")
    List<SleepRecord> getAllRecordsOnce();

    @Query("DELETE FROM sleep_records")
    void clearAll();
}