package com.example.healthassistant.activity;

import android.os.Bundle;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.example.healthassistant.R;

public class ArticleDetailActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_article_detail);

        TextView tvTitle = findViewById(R.id.tv_article_title_detail);
        TextView tvContent = findViewById(R.id.tv_article_content_detail);

        // 从Intent中获取传递过来的文章标题和内容
        String title = getIntent().getStringExtra("title");
        String content = getIntent().getStringExtra("content");

        // 设置标题和内容到对应的TextView上
        if (title != null) {
            tvTitle.setText(title);
        }
        if (content != null) {
            tvContent.setText(content);
        }
    }
}

