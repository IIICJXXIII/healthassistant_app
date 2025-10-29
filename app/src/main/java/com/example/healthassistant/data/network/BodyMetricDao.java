package com.example.healthassistant.data.network;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.example.healthassistant.data.model.BodyMetricRecord;
import java.util.List;

@Dao
public interface BodyMetricDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<BodyMetricRecord> records);

    @Query("SELECT * FROM body_metric_records ORDER BY recordDate DESC")
    LiveData<List<BodyMetricRecord>> getAllRecords();

    // 同步获取数据的版本，用于后台线程（如AI分析）
    @Query("SELECT * FROM body_metric_records ORDER BY recordDate ASC")
    List<BodyMetricRecord> getAllRecordsOnce();

    @Query("DELETE FROM body_metric_records")
    void clearAll();
}