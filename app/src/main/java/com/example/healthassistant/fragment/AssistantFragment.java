package com.example.healthassistant.fragment;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import com.example.healthassistant.R;
import com.example.healthassistant.data.model.BodyMetricRecord;
import com.example.healthassistant.data.model.CalorieRecord;
import com.example.healthassistant.data.model.ExerciseRecord;
import com.example.healthassistant.data.model.SleepRecord;
import com.example.healthassistant.data.model.ai.DeepseekRequest;
import com.example.healthassistant.data.model.ai.DeepseekResponse;
import com.example.healthassistant.data.network.AppDatabase;
import com.example.healthassistant.data.network.ai.DeepseekApiService;
import com.example.healthassistant.data.network.ai.DeepseekRetrofitClient;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.interfaces.datasets.IBarDataSet;
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AssistantFragment extends Fragment {

    // 请在这里填入你自己的DeepSeek API密钥
    private static final String DEEPSEEK_API_KEY = "sk-6eaa7d8e39ff455b9916d2ec6186c0f4";

    // UI控件
    private BarChart barChartCalories, barChartExercise;
    private LineChart lineChartSleep, lineChartWeight;
    private Button btnGenerateAssessment;
    private CardView cardAssessmentResult;
    private TextView tvAssessmentResult;

    private AppDatabase db;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // AppDatabase的初始化需要改为单例模式，以保证多处使用时是同一个实例
        db = AppDatabase.getDatabase(requireContext());
        return inflater.inflate(R.layout.fragment_assistant, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // 绑定所有UI控件
        barChartCalories = view.findViewById(R.id.bar_chart_calories);
        barChartExercise = view.findViewById(R.id.bar_chart_exercise);
        lineChartSleep = view.findViewById(R.id.line_chart_sleep);
        lineChartWeight = view.findViewById(R.id.line_chart_weight);
        btnGenerateAssessment = view.findViewById(R.id.btn_generate_assessment);
        cardAssessmentResult = view.findViewById(R.id.card_assessment_result);
        tvAssessmentResult = view.findViewById(R.id.tv_assessment_result);

        btnGenerateAssessment.setOnClickListener(v -> generateHealthAssessment());

        // 设置并加载所有图表
        setupBarChart(barChartCalories);
        setupBarChart(barChartExercise);
        setupLineChart(lineChartSleep);
        setupLineChart(lineChartWeight);

        loadAllChartData();
    }

    private void loadAllChartData() {
        // 加载热量摄入图表
        db.calorieDao().getAllRecords().observe(getViewLifecycleOwner(), this::processCalorieData);
        // 加载运动消耗图表
        db.exerciseDao().getAllRecords().observe(getViewLifecycleOwner(), this::processExerciseData);
        // 加载睡眠时长图表
        db.sleepDao().getAllRecords().observe(getViewLifecycleOwner(), this::processSleepData);
        // 【新增】加载体重历史图表
        db.bodyMetricDao().getAllRecords().observe(getViewLifecycleOwner(), this::processWeightData);
    }

    // --- 图表数据处理 ---

    private void processCalorieData(List<CalorieRecord> records) {
        if (records == null || records.isEmpty()) {
            barChartCalories.clear();
            barChartCalories.setNoDataText("无热量记录");
            barChartCalories.invalidate();
            return;
        }
        Map<String, Float> dailyTotals = groupDataByDay(records, record -> (float) record.calories);
        updateBarChart(barChartCalories, dailyTotals, "热量摄入 (大卡)", Color.parseColor("#FFA726"));
    }

    private void processExerciseData(List<ExerciseRecord> records) {
        if (records == null || records.isEmpty()) {
            barChartExercise.clear();
            barChartExercise.setNoDataText("无运动记录");
            barChartExercise.invalidate();
            return;
        }
        Map<String, Float> dailyTotals = groupDataByDay(records, record ->
                record.caloriesBurned > 0 ? record.caloriesBurned : calculateExerciseCalories(record)
        );
        updateBarChart(barChartExercise, dailyTotals, "运动消耗 (大卡)", Color.parseColor("#66BB6A"));
    }

    private void processSleepData(List<SleepRecord> records) {
        if (records == null || records.isEmpty()) {
            lineChartSleep.clear();
            lineChartSleep.setNoDataText("无睡眠记录");
            lineChartSleep.invalidate();
            return;
        }
        Map<String, Float> dailyTotals = groupDataByDay(records, record -> record.durationHours);
        updateLineChart(lineChartSleep, dailyTotals, "睡眠时长 (小时)", Color.parseColor("#42A5F5"));
    }

    // 体重图表的数据处理方法
    private void processWeightData(List<BodyMetricRecord> records) {
        if (records == null || records.isEmpty()) {
            lineChartWeight.clear();
            lineChartWeight.setNoDataText("无体重记录");
            lineChartWeight.invalidate();
            return;
        }
        // 复用通用的 groupDataByDay 和 updateLineChart 方法
        Map<String, Float> dailyData = groupDataByDay(records, record -> record.weightKg);
        updateLineChart(lineChartWeight, dailyData, "体重 (kg)", Color.parseColor("#EF5350")); // 红色
    }

    // --- AI 分析相关 ---

    private void generateHealthAssessment() {
        btnGenerateAssessment.setEnabled(false);
        btnGenerateAssessment.setText("正在分析中...");
        cardAssessmentResult.setVisibility(View.VISIBLE);
        tvAssessmentResult.setText("正在从数据库提取数据...");

        executor.execute(() -> {
            List<CalorieRecord> calorieRecords = db.calorieDao().getAllRecordsOnce();
            List<ExerciseRecord> exerciseRecords = db.exerciseDao().getAllRecordsOnce();
            List<SleepRecord> sleepRecords = db.sleepDao().getAllRecordsOnce();

            String prompt = buildPrompt(calorieRecords, exerciseRecords, sleepRecords);
            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    tvAssessmentResult.setText("数据提取完毕，正在请求AI分析...");
                    callDeepseekApi(prompt);
                });
            }
        });
    }

    private String buildPrompt(List<CalorieRecord> calorieRecords, List<ExerciseRecord> exerciseRecords, List<SleepRecord> sleepRecords) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一位专业的健康顾问。请根据我过去7天的健康数据，给出一个综合的健康评估和一些具体的、可执行的建议。请分点叙述，重点突出，语言亲切。数据如下：\n\n");

        sb.append("=== 饮食记录 (食物: 热量/大卡) ===\n");
        if (calorieRecords.isEmpty()) sb.append("无记录。\n");
        else for (CalorieRecord r : calorieRecords) sb.append(String.format("- %s: %d\n", r.foodName, r.calories));
        sb.append("\n");

        sb.append("=== 运动记录 (项目: 时长/分钟, 消耗/大卡) ===\n");
        if (exerciseRecords.isEmpty()) sb.append("无记录。\n");
        else for (ExerciseRecord r : exerciseRecords) {
            float calories = r.caloriesBurned > 0 ? r.caloriesBurned : calculateExerciseCalories(r);
            sb.append(String.format("- %s: %d, %.1f\n", r.type, r.durationMinutes, calories));
        }
        sb.append("\n");

        sb.append("=== 睡眠记录 (时长/小时, 质量) ===\n");
        if (sleepRecords.isEmpty()) sb.append("无记录。\n");
        else for (SleepRecord r : sleepRecords) sb.append(String.format("- %.1f, %s\n", r.durationHours, r.quality));

        sb.append("\n请开始你的分析和建议：");
        return sb.toString();
    }

    private void callDeepseekApi(String prompt) {
        if (DEEPSEEK_API_KEY.contains("xxxx") || DEEPSEEK_API_KEY.isEmpty()) {
            tvAssessmentResult.setText("错误：请在AssistantFragment.java文件中填入你自己的DeepSeek API密钥。");
            btnGenerateAssessment.setEnabled(true);
            btnGenerateAssessment.setText("生成健康评估和建议");
            return;
        }
        DeepseekApiService apiService = DeepseekRetrofitClient.getApiService();
        List<DeepseekRequest.Message> messages = new ArrayList<>();
        messages.add(new DeepseekRequest.Message("user", prompt));
        DeepseekRequest request = new DeepseekRequest();
        request.model = "deepseek-chat";
        request.messages = messages;

        apiService.createChatCompletion("Bearer " + DEEPSEEK_API_KEY, request).enqueue(new Callback<DeepseekResponse>() {
            @Override
            public void onResponse(@NonNull Call<DeepseekResponse> call, @NonNull Response<DeepseekResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    String rawResult = response.body().getResponseText(); // 获取到原始结果
                    if (rawResult != null) {
                        String formattedResult = rawResult.replaceAll("[*#]", "").trim();
                        tvAssessmentResult.setText(formattedResult); // 显示格式化后的结果
                    } else {
                        tvAssessmentResult.setText("AI未能返回有效建议，请稍后重试。");
                    }
                } else {
                    tvAssessmentResult.setText("请求失败，错误码: " + response.code() + "\n" + response.message());
                }
                btnGenerateAssessment.setEnabled(true);
                btnGenerateAssessment.setText("生成健康评估和建议");
            }

            @Override
            public void onFailure(@NonNull Call<DeepseekResponse> call, @NonNull Throwable t) {
                if(isAdded()) {
                    tvAssessmentResult.setText("请求失败，网络错误: " + t.getMessage());
                    btnGenerateAssessment.setEnabled(true);
                    btnGenerateAssessment.setText("生成健康评估和建议");
                }
            }
        });
    }

    // --- 图表UI设置 ---

    private void setupBarChart(BarChart chart) {
        chart.getDescription().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.setDrawBarShadow(false);
        chart.getAxisLeft().setAxisMinimum(0f);
        chart.getAxisRight().setEnabled(false);
        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
    }

    private void setupLineChart(LineChart chart) {
        chart.getDescription().setEnabled(false);
        chart.setDrawGridBackground(false);
        chart.getAxisLeft().setAxisMinimum(0f);
        chart.getAxisRight().setEnabled(false);
        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
    }

    // --- 通用数据处理和图表更新 ---

    private <T> Map<String, Float> groupDataByDay(List<T> records, Function<T, Float> valueExtractor) {
        Map<String, Float> dailyTotals = new LinkedHashMap<>();
        SimpleDateFormat dayFormat = new SimpleDateFormat("MM-dd", Locale.getDefault());
        Calendar cal = Calendar.getInstance();

        // 初始化过去7天的Map
        List<String> dateLabels = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            dateLabels.add(dayFormat.format(cal.getTime()));
            cal.add(Calendar.DAY_OF_YEAR, -1);
        }
        Collections.reverse(dateLabels); // 从最早的一天开始
        for(String label : dateLabels) {
            dailyTotals.put(label, 0f);
        }

        for (T record : records) {
            long timestamp = 0;
            if (record instanceof CalorieRecord) timestamp = ((CalorieRecord) record).recordDate.getTime();
            else if (record instanceof ExerciseRecord) timestamp = ((ExerciseRecord) record).recordDate.getTime();
            else if (record instanceof SleepRecord) timestamp = ((SleepRecord) record).recordDate.getTime();
            else if (record instanceof BodyMetricRecord) timestamp = ((BodyMetricRecord) record).recordDate.getTime();

            if (timestamp > 0) {
                String dayKey = dayFormat.format(timestamp);
                Float currentTotal = dailyTotals.get(dayKey);
                if (currentTotal != null) { // 只处理过去7天内的数据
                    // 对于体重，我们不希望累加，而是显示当天的最后一条记录
                    if (record instanceof BodyMetricRecord) {
                        dailyTotals.put(dayKey, valueExtractor.apply(record));
                    } else {
                        dailyTotals.put(dayKey, currentTotal + valueExtractor.apply(record));
                    }
                }
            }
        }
        return dailyTotals;
    }

    private void updateBarChart(BarChart chart, Map<String, Float> dailyData, String label, int color) {
        ArrayList<BarEntry> entries = new ArrayList<>();
        ArrayList<String> xAxisLabels = new ArrayList<>(dailyData.keySet()); // 直接使用Map的key作为标签
        int index = 0;
        for (String day : xAxisLabels) {
            entries.add(new BarEntry(index, dailyData.get(day)));
            index++;
        }

        chart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(xAxisLabels));
        BarDataSet dataSet = new BarDataSet(entries, label);
        dataSet.setColor(color);
        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.6f);
        chart.setData(barData);
        chart.animateY(1000);
        chart.invalidate();
    }

    private void updateLineChart(LineChart chart, Map<String, Float> dailyData, String label, int color) {
        ArrayList<Entry> entries = new ArrayList<>();
        ArrayList<String> xAxisLabels = new ArrayList<>(dailyData.keySet());
        int index = 0;
        for (String day : xAxisLabels) {
            Float value = dailyData.get(day);
            // 如果某天没有体重记录（值为0），我们不希望在图上画一个0，而是让线断开
            if(chart.getId() == R.id.line_chart_weight && value == 0f) {
                // 不添加这个点
            } else {
                entries.add(new Entry(index, value));
            }
            index++;
        }

        chart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(xAxisLabels));
        LineDataSet dataSet = new LineDataSet(entries, label);
        dataSet.setColor(color);
        dataSet.setCircleColor(color);
        dataSet.setLineWidth(2f);
        dataSet.setCircleRadius(4f);
        dataSet.setDrawCircleHole(false);
        dataSet.setValueTextSize(9f);
        LineData lineData = new LineData(dataSet);
        chart.setData(lineData);
        chart.animateX(1000);
        chart.invalidate();
    }

    private float calculateExerciseCalories(ExerciseRecord record) {
        float metValue;
        switch (record.type.toLowerCase()) {
            case "跑步": case "jogging": metValue = 7.0f; break;
            case "游泳": case "swimming": metValue = 8.0f; break;
            case "骑行": case "cycling": metValue = 7.5f; break;
            case "步行": case "walking": metValue = 3.5f; break;
            default: metValue = 5.0f;
        }
        float bodyWeightKg = 65.0f; // 假设用户体重为65公斤
        return metValue * 3.5f * bodyWeightKg / 200f * record.durationMinutes;
    }
}