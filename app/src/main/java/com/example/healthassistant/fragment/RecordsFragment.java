package com.example.healthassistant.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.healthassistant.R;

public class RecordsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_records, container, false);

        // 找到布局中的三个卡片
        CardView dietCard = view.findViewById(R.id.card_diet_record);
        CardView exerciseCard = view.findViewById(R.id.card_exercise_record);
        CardView sleepCard = view.findViewById(R.id.card_sleep_record);
        CardView bodyInfoCard = view.findViewById(R.id.card_body_info);


        // 为“饮食拍照”卡片设置点击事件
        dietCard.setOnClickListener(v -> {
            // 跳转到 CalorieFragment
            navigateToFragment(new CalorieFragment());
        });

        // 为“运动记录”卡片设置点击事件
        exerciseCard.setOnClickListener(v -> {
            // 跳转到 ExerciseFragment
            navigateToFragment(new ExerciseFragment());
        });

        // 为“睡眠记录”卡片设置点击事件
        sleepCard.setOnClickListener(v -> {
            // 跳转到 SleepFragment
            navigateToFragment(new SleepFragment());
        });

        bodyInfoCard.setOnClickListener(v -> {
            // 跳转到 BodyInfoFragment (请确保你已创建这个Fragment)
            navigateToFragment(new BodyMetricFragment());
        });

        return view;
    }

    /**
     * 封装一个通用的Fragment跳转方法
     * @param fragment 要跳转的目标Fragment
     */
    private void navigateToFragment(Fragment fragment) {
        if (getActivity() != null) {
            FragmentManager fragmentManager = getActivity().getSupportFragmentManager();
            FragmentTransaction transaction = fragmentManager.beginTransaction();
            transaction.replace(R.id.fragment_container, fragment);
            transaction.addToBackStack(null); // 将事务添加到返回栈，这样用户可以按返回键回到此页面
            transaction.commit();
        }
    }
}
