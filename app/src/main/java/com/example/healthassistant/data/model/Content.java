package com.example.healthassistant.data.model;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * 内容模型 (文章或视频)
 */
@Entity(tableName = "content_library")
public class Content {
    @PrimaryKey(autoGenerate = true)
    public Long id;

    public String title; // 标题
    public String description; // 简介
    public String type; // 类型: "article" 或 "video"
    public String coverImageUrl; // 封面图片URL
    public String contentUrl; // 内容链接URL (文章或视频)
    public String tags; // 标签, 用逗号分隔, 例如: "减脂,高蛋白,HIIT"

    @ColumnInfo(name = "is_favorited", defaultValue = "0")
    public boolean isFavorited = false;
}

