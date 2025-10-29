package com.example.healthassistant.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.healthassistant.R;
import com.example.healthassistant.activity.ArticleDetailActivity;
import com.example.healthassistant.activity.WebViewActivity;
import com.example.healthassistant.adapter.ContentAdapter;
import com.example.healthassistant.data.model.Content;
import com.example.healthassistant.data.network.AppDatabase;
import com.example.healthassistant.data.network.RetrofitClient;
import com.example.healthassistant.data.network.UserApiService;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class HomeFragment extends Fragment {

    private ContentAdapter contentAdapter;
    private SwipeRefreshLayout swipeRefreshLayout;
    private AppDatabase db;
    private UserApiService apiService;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        db = AppDatabase.getDatabase(requireContext());
        apiService = RetrofitClient.getUserApiService(requireContext());
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        RecyclerView recyclerView = view.findViewById(R.id.rv_recommendations);
        swipeRefreshLayout = view.findViewById(R.id.swipe_refresh_layout);
        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        contentAdapter = new ContentAdapter();
        recyclerView.setAdapter(contentAdapter);

        setupListeners();

        db.contentDao().getAllContent().observe(getViewLifecycleOwner(), contents -> {
            contentAdapter.setContentList(contents);
            if (swipeRefreshLayout.isRefreshing()) {
                swipeRefreshLayout.setRefreshing(false);
            }
        });

        fetchContentFromServer();
    }

    private void setupListeners() {
        contentAdapter.setOnItemClickListener(content -> {
            if (content.contentUrl != null && !content.contentUrl.isEmpty()) {
                Intent intent = new Intent(getActivity(), WebViewActivity.class);
                intent.putExtra("url", content.contentUrl);
                startActivity(intent);
            } else {
                Intent intent = new Intent(getActivity(), ArticleDetailActivity.class);
                intent.putExtra("title", content.title);
                intent.putExtra("content", content.description);
                startActivity(intent);
            }
        });

        // 收藏按钮的监听器现在会将position也传过来
        contentAdapter.setOnFavoriteClickListener((content, position) -> {
            toggleFavoriteStatus(content, position);
        });

        // 下拉刷新
        swipeRefreshLayout.setOnRefreshListener(() -> {
            fetchContentFromServer();
            triggerContentDiscovery();
        });
    }

    private void fetchContentFromServer() {
        if (!swipeRefreshLayout.isRefreshing()) {
            swipeRefreshLayout.setRefreshing(true);
        }
        apiService.getAllContent().enqueue(new Callback<List<Content>>() {
            @Override
            public void onResponse(@NonNull Call<List<Content>> call, @NonNull Response<List<Content>> response) {
                if(isAdded() && response.isSuccessful() && response.body() != null) {
                    executor.execute(() -> {
                        db.contentDao().clearAll();
                        db.contentDao().insertAll(response.body());
                    });
                } else if (isAdded()) {
                    Toast.makeText(getContext(), "加载内容失败", Toast.LENGTH_SHORT).show();
                    swipeRefreshLayout.setRefreshing(false);
                }
            }
            @Override
            public void onFailure(@NonNull Call<List<Content>> call, @NonNull Throwable t) {
                if (isAdded()) {
                    Toast.makeText(getContext(), "网络错误", Toast.LENGTH_SHORT).show();
                    swipeRefreshLayout.setRefreshing(false);
                }
            }
        });
    }

    // --- 【【【 核心修改：实现乐观更新 】】】 ---
    private void toggleFavoriteStatus(Content content, int position) {
        // 1. 立即更新UI，不等网络响应
        final boolean newFavoriteState = !content.isFavorited;
        contentAdapter.updateItemFavoriteStatus(position, newFavoriteState);

        // 2. 在后台发送网络请求
        Call<Void> apiCall = newFavoriteState ?
                apiService.addFavorite(content.id) :
                apiService.removeFavorite(content.id);

        apiCall.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(@NonNull Call<Void> call, @NonNull Response<Void> response) {
                if(isAdded() && response.isSuccessful()) {
                    // 请求成功，默默在后台更新本地数据库的这一条记录，以保证状态持久化
                    executor.execute(() -> {
                        // content 对象的 isFavorited 状态已在内存中被更新，直接插入即可
                        // Room的OnConflictStrategy.REPLACE会覆盖旧记录
                        db.contentDao().insert(content);
                    });
                    Toast.makeText(getContext(), newFavoriteState ? "已收藏" : "已取消收藏", Toast.LENGTH_SHORT).show();
                } else if (isAdded()) {
                    // 3. 如果请求失败，把UI状态恢复原状
                    Toast.makeText(getContext(), "操作失败，请重试", Toast.LENGTH_SHORT).show();
                    contentAdapter.updateItemFavoriteStatus(position, !newFavoriteState); // 恢复旧状态
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> call, @NonNull Throwable t) {
                if (isAdded()) {
                    // 4. 如果网络错误，也把UI状态恢复原状
                    Toast.makeText(getContext(), "网络错误", Toast.LENGTH_SHORT).show();
                    contentAdapter.updateItemFavoriteStatus(position, !newFavoriteState); // 恢复旧状态
                }
            }
        });
    }

    private void triggerContentDiscovery() {
        Toast.makeText(getContext(), "正在为您发现新内容...", Toast.LENGTH_SHORT).show();
        swipeRefreshLayout.postDelayed(() -> apiService.discoverNewContent().enqueue(new Callback<Content>() {
            @Override
            public void onResponse(@NonNull Call<Content> call, @NonNull Response<Content> response) {
                if(isAdded() && response.isSuccessful()) {
                    Toast.makeText(getContext(), response.body() != null ? "为您发现一篇新文章！" : "暂时没有更多新发现了", Toast.LENGTH_SHORT).show();
                    fetchContentFromServer();
                } else if (isAdded()) {
                    Toast.makeText(getContext(), "发现新内容失败", Toast.LENGTH_SHORT).show();
                }
                if (swipeRefreshLayout.isRefreshing()) {
                    swipeRefreshLayout.setRefreshing(false);
                }
            }

            @Override
            public void onFailure(@NonNull Call<Content> call, @NonNull Throwable t) {
                if (isAdded()) {
                    Toast.makeText(getContext(), "网络错误", Toast.LENGTH_SHORT).show();
                }
                if (swipeRefreshLayout.isRefreshing()) {
                    swipeRefreshLayout.setRefreshing(false);
                }
            }
        }), 1000);
    }
}

//package com.example.healthassistant.fragment;
//
//import android.content.Intent;
//import android.content.SharedPreferences;
//import android.os.Bundle;
//import android.util.Log;
//import android.view.LayoutInflater;
//import android.view.View;
//import android.view.ViewGroup;
//import android.widget.Toast;
//import androidx.annotation.NonNull;
//import androidx.annotation.Nullable;
//import androidx.fragment.app.Fragment;
//import androidx.lifecycle.Observer;
//import androidx.recyclerview.widget.LinearLayoutManager;
//import androidx.recyclerview.widget.RecyclerView;
//import androidx.room.Room;
//import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
//
//import com.example.healthassistant.R;
//import com.example.healthassistant.activity.ArticleDetailActivity;
//import com.example.healthassistant.activity.PersonalInfoActivity;
//import com.example.healthassistant.activity.WebViewActivity;
//import com.example.healthassistant.adapter.ContentAdapter;
//import com.example.healthassistant.data.model.CalorieRecord;
//import com.example.healthassistant.data.model.Content;
//import com.example.healthassistant.data.model.ai.DeepseekRequest;
//import com.example.healthassistant.data.model.ai.DeepseekResponse;
//import com.example.healthassistant.data.model.ExerciseRecord;
//import com.example.healthassistant.data.model.SleepRecord;
//import com.example.healthassistant.data.model.search.OrganicResult;
//import com.example.healthassistant.data.model.search.SerpApiResponse;
//import com.example.healthassistant.data.network.AppDatabase;
//import com.example.healthassistant.data.network.ai.DeepseekApiService;
//import com.example.healthassistant.data.network.ai.DeepseekRetrofitClient;
//import com.example.healthassistant.data.network.search.SearchApiService;
//import com.example.healthassistant.data.network.search.SearchRetrofitClient;
//
//import java.util.ArrayList;
//import java.util.Calendar;
//import java.util.List;
//import java.util.concurrent.ExecutorService;
//import java.util.concurrent.Executors;
//
//import retrofit2.Call;
//import retrofit2.Callback;
//import retrofit2.Response;
//
//import static android.content.Context.MODE_PRIVATE;
//
//public class HomeFragment extends Fragment {
//
//    private static final String TAG = "HomeFragment";
//    private static final String DEEPSEEK_API_KEY = "sk-6eaa7d8e39ff455b9916d2ec6186c0f4";
//
//    private RecyclerView recyclerView;
//    private ContentAdapter contentAdapter;
//    private SwipeRefreshLayout swipeRefreshLayout;
//    private AppDatabase db;
//    private SharedPreferences sharedPreferences;
//    private final ExecutorService executor = Executors.newSingleThreadExecutor();
//
//    @Nullable
//    @Override
//    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
//        db = Room.databaseBuilder(requireActivity().getApplicationContext(),
//                        AppDatabase.class, "health_assistant_db")
//                .fallbackToDestructiveMigration()
//                .build();
//        sharedPreferences = requireActivity().getSharedPreferences(PersonalInfoActivity.PREFS_NAME, MODE_PRIVATE);
//        return inflater.inflate(R.layout.fragment_home, container, false);
//    }
//
//    @Override
//    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
//        super.onViewCreated(view, savedInstanceState);
//        recyclerView = view.findViewById(R.id.rv_recommendations);
//        swipeRefreshLayout = view.findViewById(R.id.swipe_refresh_layout);
//        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
//
//        // 初始化Adapter
//        contentAdapter = new ContentAdapter();
//        recyclerView.setAdapter(contentAdapter);
//
//        // 设置监听器
//        setupListeners();
//
//        // 观察数据库变化
//        db.contentDao().getAllContent().observe(getViewLifecycleOwner(), contents -> {
//            contentAdapter.setContentList(contents);
//            if (swipeRefreshLayout.isRefreshing()) {
//                swipeRefreshLayout.setRefreshing(false);
//            }
//        });
//
//        // 填充初始数据
//        populateInitialDataIfNeeded();
//    }
//
//    /**
//     * 设置所有监听器
//     */
//    private void setupListeners() {
//        // 1. 设置列表项点击监听
//        contentAdapter.setOnItemClickListener(content -> {
//            if (content.contentUrl != null && !content.contentUrl.isEmpty()) {
//                Intent intent = new Intent(getActivity(), WebViewActivity.class);
//                intent.putExtra("url", content.contentUrl);
//                startActivity(intent);
//            } else {
//                Intent intent = new Intent(getActivity(), ArticleDetailActivity.class);
//                intent.putExtra("title", content.title);
//                intent.putExtra("content", content.description);
//                startActivity(intent);
//            }
//        });
//
//        // 2.【核心修改】设置收藏按钮点击监听
//        contentAdapter.setOnFavoriteClickListener((content, position) -> {
//            // 计算新的收藏状态
//            final boolean newFavoriteState = !content.isFavorited;
//
//            // 在后台线程执行数据库更新操作
//            executor.execute(() -> {
//                db.contentDao().updateFavoriteStatus(content.id, newFavoriteState);
//            });
//
//            // 在UI线程给出用户反馈 (由于使用了LiveData，UI会自动刷新，无需手动调用notify)
//            if (getActivity() != null) {
//                getActivity().runOnUiThread(() -> {
//                    if (newFavoriteState) {
//                        Toast.makeText(getContext(), "已收藏", Toast.LENGTH_SHORT).show();
//                    } else {
//                        Toast.makeText(getContext(), "已取消收藏", Toast.LENGTH_SHORT).show();
//                    }
//                });
//            }
//        });
//
//        // 3. 设置下拉刷新监听
//        swipeRefreshLayout.setOnRefreshListener(() -> {
//            Toast.makeText(getContext(), "正在为您发现新内容...", Toast.LENGTH_SHORT).show();
//            triggerAiContentGeneration();
//        });
//    }
//
//    private void populateInitialDataIfNeeded() {
//        executor.execute(() -> {
//            if (db.contentDao().getContentCount() == 0) {
//                db.contentDao().insertAll(createSampleContent());
//            }
//        });
//    }
//
//    private void triggerAiContentGeneration() {
//        if (!swipeRefreshLayout.isRefreshing()) {
//            swipeRefreshLayout.setRefreshing(true);
//        }
//        executor.execute(() -> {
//            String userInfo = getUserInfoAsString();
//            List<CalorieRecord> calorieRecords = db.calorieDao().getAllRecordsOnce();
//            List<ExerciseRecord> exerciseRecords = db.exerciseDao().getAllRecordsOnce();
//            List<SleepRecord> sleepRecords = db.sleepDao().getAllRecordsOnce();
//            String prompt = buildPromptForSearchQuery(userInfo, calorieRecords, exerciseRecords, sleepRecords);
//
//            if (getActivity() != null) {
//                getActivity().runOnUiThread(() -> callApiForSearchQuery(prompt));
//            }
//        });
//    }
//
//    private String buildPromptForSearchQuery(String userInfo, List<CalorieRecord> calorieRecords, List<ExerciseRecord> exerciseRecords, List<SleepRecord> sleepRecords) {
//        StringBuilder sb = new StringBuilder();
//        sb.append("你是一个健康数据分析师。请基于以下用户个人信息和最近的健康数据，分析他/她当前最需要关注的健康问题，并返回一个最适合用于网络搜索的关键词。");
//        sb.append("例如：如何改善睡眠质量, 科学的减脂食谱, 增加肌肉的训练方法。 \n\n");
//        sb.append("用户信息：").append(userInfo).append("\n\n");
//        sb.append("近期数据摘要：\n");
//        sb.append("- 饮食记录数: ").append(calorieRecords.size()).append("\n");
//        sb.append("- 运动记录数: ").append(exerciseRecords.size()).append("\n");
//        sb.append("- 睡眠记录数: ").append(sleepRecords.size()).append("\n");
//        sb.append("\n请只返回一个最核心的搜索关键词，不要任何多余的解释。");
//        return sb.toString();
//    }
//
//    private void callApiForSearchQuery(String prompt) {
//        if (DEEPSEEK_API_KEY.contains("xxxx")) {
//            Toast.makeText(getContext(), "请先设置API密钥", Toast.LENGTH_SHORT).show();
//            swipeRefreshLayout.setRefreshing(false);
//            return;
//        }
//        DeepseekApiService apiService = DeepseekRetrofitClient.getApiService();
//        List<DeepseekRequest.Message> messages = new ArrayList<>();
//        messages.add(new DeepseekRequest.Message("user", prompt));
//        DeepseekRequest request = new DeepseekRequest();
//        request.model = "deepseek-chat";
//        request.messages = messages;
//
//        apiService.createChatCompletion("Bearer " + DEEPSEEK_API_KEY, request).enqueue(new Callback<DeepseekResponse>() {
//            @Override
//            public void onResponse(@NonNull Call<DeepseekResponse> call, @NonNull Response<DeepseekResponse> response) {
//                if (response.isSuccessful() && response.body() != null) {
//                    String searchQuery = response.body().getResponseText();
//                    if (searchQuery != null && !searchQuery.isEmpty()) {
//                        Toast.makeText(getContext(), "AI分析方向：" + searchQuery.trim(), Toast.LENGTH_SHORT).show();
//                        performWebSearchAndSaveArticle(searchQuery.trim());
//                    } else {
//                        swipeRefreshLayout.setRefreshing(false);
//                    }
//                } else {
//                    swipeRefreshLayout.setRefreshing(false);
//                }
//            }
//            @Override
//            public void onFailure(@NonNull Call<DeepseekResponse> call, @NonNull Throwable t) {
//                swipeRefreshLayout.setRefreshing(false);
//            }
//        });
//    }
//
//    private void performWebSearchAndSaveArticle(String searchQuery) {
//        Toast.makeText(getContext(), "正在为您搜索网络文章...", Toast.LENGTH_SHORT).show();
//        SearchApiService searchApiService = SearchRetrofitClient.getApiService();
//
//        String serpApiKey = "014ddd753d380f28dddea47a25134457b4d6011d745a35df3d2527e98370109c";
//
//        searchApiService.searchGoogle(searchQuery, "google", "cn", "zh-cn", serpApiKey)
//                .enqueue(new Callback<SerpApiResponse>() {
//                    @Override
//                    public void onResponse(@NonNull Call<SerpApiResponse> call, @NonNull Response<SerpApiResponse> response) {
//                        if (response.isSuccessful() && response.body() != null && response.body().organicResults != null && !response.body().organicResults.isEmpty()) {
//
//                            executor.execute(() -> {
//                                boolean newArticleAdded = false;
//
//                                for (OrganicResult result : response.body().organicResults) {
//                                    if (result.link != null && !result.link.isEmpty()) {
//
//                                        if (db.contentDao().countByUrl(result.link) == 0) {
//                                            Content newArticle = new Content();
//                                            newArticle.title = result.title;
//                                            newArticle.description = result.snippet;
//                                            newArticle.contentUrl = result.link;
//                                            newArticle.type = "article";
//                                            newArticle.tags = "网络发现," + searchQuery;
//                                            newArticle.coverImageUrl = "https://images.pexels.com/photos/1591447/pexels-photo-1591447.jpeg?auto=compress&cs=tinysrgb&w=1260&h=750&dpr=2";
//
//                                            db.contentDao().insert(newArticle);
//
//                                            newArticleAdded = true;
//                                            break;
//                                        }
//                                    }
//                                }
//
//                                final boolean finalNewArticleAdded = newArticleAdded;
//                                if (getActivity() != null) {
//                                    getActivity().runOnUiThread(() -> {
//                                        if (finalNewArticleAdded) {
//                                            Toast.makeText(getContext(), "为您发现一篇新文章！", Toast.LENGTH_SHORT).show();
//                                        } else {
//                                            Toast.makeText(getContext(), "没有发现更多新文章", Toast.LENGTH_SHORT).show();
//                                            if (swipeRefreshLayout.isRefreshing()) {
//                                                swipeRefreshLayout.setRefreshing(false);
//                                            }
//                                        }
//                                    });
//                                }
//                            });
//
//                        } else {
//                            Log.e(TAG, "Search API Error or no results: " + response.code() + " - " + response.message());
//                            if(getContext() != null) {
//                                Toast.makeText(getContext(), "未能找到相关的网络文章", Toast.LENGTH_SHORT).show();
//                            }
//                            swipeRefreshLayout.setRefreshing(false);
//                        }
//                    }
//
//                    @Override
//                    public void onFailure(@NonNull Call<SerpApiResponse> call, @NonNull Throwable t) {
//                        Log.e(TAG, "Search API Failure: " + t.getMessage());
//                        if(getContext() != null) {
//                            Toast.makeText(getContext(), "网络搜索请求失败", Toast.LENGTH_SHORT).show();
//                        }
//                        swipeRefreshLayout.setRefreshing(false);
//                    }
//                });
//    }
//
//    private String getUserInfoAsString() {
//        String nickname = sharedPreferences.getString(PersonalInfoActivity.KEY_NICKNAME, "未知");
//        String gender = sharedPreferences.getString(PersonalInfoActivity.KEY_GENDER, "未知");
//        String age = sharedPreferences.getString(PersonalInfoActivity.KEY_AGE, "未知");
//        String height = sharedPreferences.getString(PersonalInfoActivity.KEY_HEIGHT, "未知");
//        String weight = sharedPreferences.getString(PersonalInfoActivity.KEY_WEIGHT, "未知");
//        return String.format("用户昵称%s, 性别%s, 年龄%s, 身高%scm, 体重%skg。", nickname, gender, age, height, weight);
//    }
//
//    private long getSevenDaysAgoTimestamp() {
//        Calendar calendar = Calendar.getInstance();
//        calendar.add(Calendar.DAY_OF_YEAR, -7);
//        return calendar.getTimeInMillis();
//    }
//
//    private List<Content> createSampleContent() {
//        List<Content> sampleList = new ArrayList<>();
//        Content tip1 = new Content();
//        tip1.title = "科学减脂：如何计算你的热量缺口？";
//        tip1.description = "了解基础代谢和每日总消耗，是制定有效减脂计划的第一步。";
//        tip1.type = "article";
//        tip1.coverImageUrl = "https://images.pexels.com/photos/1640777/pexels-photo-1640777.jpeg?auto=compress&cs=tinysrgb&dpr=2&h=750&w=1260";
//        tip1.contentUrl = "https://www.zhihu.com/question/40496904";
//        tip1.tags = "减脂,饮食,科普";
//        sampleList.add(tip1);
//        Content tip2 = new Content();
//        tip2.title = "15分钟HIIT燃脂训练";
//        tip2.description = "高强度间歇训练（HIIT）是最高效的燃脂运动之一，适合没有太多时间运动的你。";
//        tip2.type = "video";
//        tip2.coverImageUrl = "https://images.pexels.com/photos/3768916/pexels-photo-3768916.jpeg?auto=compress&cs=tinysrgb&dpr=2&h=750&w=1260";
//        tip2.contentUrl = "https://www.bilibili.com/video/BV15L411H7qK";
//        tip2.tags = "减脂,运动,HIIT";
//        sampleList.add(tip2);
//        Content tip3 = new Content();
//        tip3.title = "改善睡眠质量的7个小习惯";
//        tip3.description = "睡得好，才能瘦得快。了解如何通过改变小习惯来提升你的睡眠质量。";
//        tip3.type = "article";
//        tip3.coverImageUrl = "https://images.pexels.com/photos/3771045/pexels-photo-3771045.jpeg?auto=compress&cs=tinysrgb&dpr=2&h=750&w=1260";
//        tip3.contentUrl = "https://www.zhihu.com/question/28025333";
//        tip3.tags = "助眠,健康习惯";
//        sampleList.add(tip3);
//        Content tip4 = new Content();
//        tip4.title = "新手健身房力量训练计划";
//        tip4.description = "不知道进健身房该练什么？这份详细的计划表带你入门。";
//        tip4.type = "article";
//        tip4.coverImageUrl = "https://images.pexels.com/photos/1954524/pexels-photo-1954524.jpeg?auto=compress&cs=tinysrgb&dpr=2&h=750&w=1260";
//        tip4.contentUrl = "https://www.zhihu.com/question/35485453";
//        tip4.tags = "增肌,运动,力量训练";
//        sampleList.add(tip4);
//        Content tip5 = new Content();
//        tip5.title = "推广全民运动，健康是财富之本";
//        tip5.description = "文章强调运动对提升个人健康、工作效率乃至国家竞争力的重要性，倡导将健走等简单运动融入日常生活，塑造全民运动文化。";
//        tip5.type = "article";
//        tip5.coverImageUrl = "https://images.pexels.com/photos/3757942/pexels-photo-3757942.jpeg?auto=compress&cs=tinysrgb&w=1260&h=750&dpr=2";
//        tip5.contentUrl = "https://www.mohw.gov.tw/cp-3204-21761-1.html";
//        tip5.tags = "全民运动,健康,健走,公共卫生,生活方式";
//        sampleList.add(tip5);
//        Content tip6 = new Content();
//        tip6.title = "运动：定期身体活动的7 大好处";
//        tip6.description = "本文详细介绍了定期进行身体活动的七大益处，包括控制体重、对抗疾病、改善情绪、增强精力、改善睡眠等。";
//        tip6.type = "article";
//        tip6.coverImageUrl = "https://images.pexels.com/photos/2294361/pexels-photo-2294361.jpeg?auto=compress&cs=tinysrgb&w=1260&h=750&dpr=2";
//        tip6.contentUrl = "https://www.mayoclinic.org/zh-hans/healthy-lifestyle/fitness/in-depth/exercise/art-20048389";
//        tip6.tags = "运动好处,身体活动,健康管理,疾病预防,精力提升";
//        sampleList.add(tip6);
//        Content tip7 = new Content();
//        tip7.title = "专家给你一份精准健康饮食指南";
//        tip7.description = "该指南提供了精准的日常饮食建议，强调食物多样化、三减（减油、减盐、减糖）、适量摄入坚果和限制饮酒，以促进健康。";
//        tip7.type = "article";
//        tip7.coverImageUrl = "https://images.pexels.com/photos/1640777/pexels-photo-1640777.jpeg?auto=compress&cs=tinysrgb&w=1260&h=750&dpr=2";
//        tip7.contentUrl = "https://www.gov.cn/fuwu/2018-01/30/content_5262302.htm";
//        tip7.tags = "健康饮食,饮食指南,营养,三减,平衡膳食";
//        sampleList.add(tip7);
//        Content tip8 = new Content();
//        tip8.title = "怎么运动更健康？10招教你科学健身";
//        tip8.description = "本文提供了10个科学健身的实用技巧，包括运动规划、热身、补水和合理饮食，帮助你更健康、更有效地进行锻炼。";
//        tip8.type = "article";
//        tip8.coverImageUrl = "https://images.pexels.com/photos/416809/pexels-photo-416809.jpeg?auto=compress&cs=tinysrgb&w=1260&h=750&dpr=2";
//        tip8.contentUrl = "https://cn.chinadaily.com.cn/a/202408/15/WS66bd4a6ca310054d254ece7d.html";
//        tip8.tags = "科学健身,运动,健康,健身技巧,运动损伤";
//        sampleList.add(tip8);
//        Content tip9 = new Content();
//        tip9.title = "心理健康素养核心信息10条";
//        tip9.description = "文章阐述了心理健康作为整体健康重要组成部分的核心信息，强调身心健康的相互影响，并指出适量运动对改善情绪有益。";
//        tip9.type = "article";
//        tip9.coverImageUrl = "https://images.pexels.com/photos/3822623/pexels-photo-3822623.jpeg?auto=compress&cs=tinysrgb&w=1260&h=750&dpr=2";
//        tip9.contentUrl = "https://www.cqstl.gov.cn/bm/qwsjkw_71116/zwgk_70831/jkkp/202112/t20211231_10265168.html";
//        tip9.tags = "心理健康,身心健康,情绪管理,焦虑,运动";
//        sampleList.add(tip9);
//        return sampleList;
//    }
//}