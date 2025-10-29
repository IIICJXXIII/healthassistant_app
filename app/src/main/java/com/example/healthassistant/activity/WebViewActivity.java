package com.example.healthassistant.activity;

import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ProgressBar;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.example.healthassistant.R;

public class WebViewActivity extends AppCompatActivity {

    private WebView webView;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_webview);

        webView = findViewById(R.id.webview);
        progressBar = findViewById(R.id.progress_bar);

        // 从Intent中获取要加载的URL
        String url = getIntent().getStringExtra("url");
        if (url == null || url.isEmpty()) {
            finish(); // 如果没有URL，则直接关闭页面
            return;
        }

        setupWebView();
        webView.loadUrl(url);
    }

    private void setupWebView() {
        // 启用JavaScript
        webView.getSettings().setJavaScriptEnabled(true);

        // 设置WebViewClient，用于处理页面加载事件
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageStarted(WebView view, String url, Bitmap favicon) {
                super.onPageStarted(view, url, favicon);
                progressBar.setVisibility(View.VISIBLE); // 页面开始加载时显示进度条
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                progressBar.setVisibility(View.GONE); // 页面加载完成时隐藏进度条
            }
        });

        // 设置WebChromeClient，用于处理加载进度
        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                super.onProgressChanged(view, newProgress);
                progressBar.setProgress(newProgress); // 更新进度条进度
            }
        });
    }

    // 处理返回键逻辑：如果WebView可以后退，则后退；否则，关闭当前Activity
    @Override
    public void onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}

