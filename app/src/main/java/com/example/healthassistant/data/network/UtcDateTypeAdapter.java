package com.example.healthassistant.data.network;

import com.google.gson.JsonParseException;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * 一个更健壮的Gson TypeAdapter，用于强制将Date对象与ISO 8601 UTC格式的字符串进行转换。
 * 它能同时处理包含毫秒和不含毫秒的日期格式。
 */
public class UtcDateTypeAdapter extends TypeAdapter<Date> {

    // 【修改】我们准备两个格式化工具，一个带毫秒，一个不带
    private final SimpleDateFormat formatWithMillis;
    private final SimpleDateFormat formatWithoutMillis;

    public UtcDateTypeAdapter() {
        // 带毫秒的格式
        formatWithMillis = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US);
        formatWithMillis.setTimeZone(TimeZone.getTimeZone("UTC"));

        // 不带毫KSS'Z'的格式
        formatWithoutMillis = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US);
        formatWithoutMillis.setTimeZone(TimeZone.getTimeZone("UTC"));
    }

    @Override
    public void write(JsonWriter out, Date value) throws IOException {
        if (value == null) {
            out.nullValue();
            return;
        }
        // 写入时，我们始终使用带毫秒的精确格式
        String formatted = formatWithMillis.format(value);
        out.value(formatted);
    }

    @Override
    public Date read(JsonReader in) throws IOException {
        if (in.peek() == JsonToken.NULL) {
            in.nextNull();
            return null;
        }
        String dateStr = in.nextString();

        // 【核心修改】让解析更健壮
        try {
            // 优先尝试用带毫秒的格式解析
            return formatWithMillis.parse(dateStr);
        } catch (ParseException e) {
            try {
                // 如果失败，再尝试用不带毫秒的格式解析
                return formatWithoutMillis.parse(dateStr);
            } catch (ParseException e2) {
                // 如果两种格式都失败，才抛出异常
                throw new JsonParseException("Unparseable date: \"" + dateStr + "\". Supported formats are yyyy-MM-dd'T'HH:mm:ss.SSS'Z' or yyyy-MM-dd'T'HH:mm:ss'Z'", e2);
            }
        }
    }
}