package com.example.healthassistant.data.network; // 确保这个包名和您的AppDatabase所在包一致

import androidx.room.TypeConverter;
import java.util.Date;

public class Converters {
    /**
     * 将 Long 类型的时间戳转换为 Date 对象
     * Room 从数据库读取数据时会调用此方法
     * @param value 从数据库读取到的 Long 值
     * @return 转换后的 Date 对象
     */
    @TypeConverter
    public static Date fromTimestamp(Long value) {
        return value == null ? null : new Date(value);
    }

    /**
     * 将 Date 对象转换为 Long 类型的时间戳
     * Room 向数据库写入数据时会调用此方法
     * @param date 要写入的 Date 对象
     * @return 转换后的 Long 时间戳
     */
    @TypeConverter
    public static Long dateToTimestamp(Date date) {
        return date == null ? null : date.getTime();
    }
}
