// com.example.healthassistant.data.network.ContentDao.java
package com.example.healthassistant.data.network;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import com.example.healthassistant.data.model.Content;
import java.util.List;

@Dao
public interface ContentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<Content> contents);

    // OnConflictStrategy.REPLACE 策略意味着如果记录已存在，则会替换它，正好适合更新操作
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(Content content);

    @Query("SELECT * FROM content_library ORDER BY id DESC")
    LiveData<List<Content>> getAllContent();

    @Query("DELETE FROM content_library")
    void clearAll();
}