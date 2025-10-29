package com.example.healthassistant.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.healthassistant.R;
import com.example.healthassistant.adapter.ContentAdapter;
import com.example.healthassistant.data.model.Content;
import com.example.healthassistant.data.network.RetrofitClient;
import com.example.healthassistant.data.network.UserApiService;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class FavoritesActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private ContentAdapter contentAdapter;
    private TextView tvNoFavorites;
    private UserApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_favorites);

        //初始化网络服务
        apiService = RetrofitClient.getUserApiService(this);

        // 绑定视图
        Toolbar toolbar = findViewById(R.id.toolbar_favorites);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(v -> onBackPressed());

        recyclerView = findViewById(R.id.rv_favorites);
        tvNoFavorites = findViewById(R.id.tv_no_favorites);

        // 设置RecyclerView
        setupRecyclerView();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 每次进入页面时，都从服务器获取最新的收藏列表
        fetchFavoritesFromServer();
    }

    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        contentAdapter = new ContentAdapter();
        recyclerView.setAdapter(contentAdapter);

        // 设置列表项点击事件
        contentAdapter.setOnItemClickListener(content -> {
            if (content.contentUrl != null && !content.contentUrl.isEmpty()) {
                Intent intent = new Intent(this, WebViewActivity.class);
                intent.putExtra("url", content.contentUrl);
                startActivity(intent);
            } else {
                Toast.makeText(this, "该内容没有详情页", Toast.LENGTH_SHORT).show();
            }
        });

        // 设置收藏按钮点击事件，改为调用API
        contentAdapter.setOnFavoriteClickListener((content, position) -> {
            // 在收藏页面，点击收藏按钮的唯一功能就是“取消收藏”
            unfavoriteItem(content);
        });
    }

    private void fetchFavoritesFromServer() {
        Toast.makeText(this, "正在加载收藏...", Toast.LENGTH_SHORT).show();
        apiService.getFavoritedContent().enqueue(new Callback<List<Content>>() {
            @Override
            public void onResponse(@NonNull Call<List<Content>> call, @NonNull Response<List<Content>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Content> favorites = response.body();
                    if (favorites.isEmpty()) {
                        recyclerView.setVisibility(View.GONE);
                        tvNoFavorites.setVisibility(View.VISIBLE);
                    } else {
                        recyclerView.setVisibility(View.VISIBLE);
                        tvNoFavorites.setVisibility(View.GONE);
                        contentAdapter.setContentList(favorites);
                    }
                } else {
                    Toast.makeText(FavoritesActivity.this, "加载失败", Toast.LENGTH_SHORT).show();
                    recyclerView.setVisibility(View.GONE);
                    tvNoFavorites.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Content>> call, @NonNull Throwable t) {
                Toast.makeText(FavoritesActivity.this, "网络错误: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                recyclerView.setVisibility(View.GONE);
                tvNoFavorites.setVisibility(View.VISIBLE);
            }
        });
    }

    // 取消收藏的网络请求方法
    private void unfavoriteItem(Content content) {
        apiService.removeFavorite(content.id).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    Toast.makeText(FavoritesActivity.this, "已取消收藏", Toast.LENGTH_SHORT).show();
                    // 取消收藏成功后，立即刷新列表
                    fetchFavoritesFromServer();
                } else {
                    Toast.makeText(FavoritesActivity.this, "操作失败", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                Toast.makeText(FavoritesActivity.this, "网络错误: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}