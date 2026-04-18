package com.example.habit;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.habit.databinding.FragmentStatisticsBinding;

import java.util.List;

public class StatisticsFragment extends Fragment {

    private FragmentStatisticsBinding binding;
    private HabitViewModel viewModel;
    private WeeklyChartView weeklyChart;
    private TextView tvStreak;
    private TextView tvTotal;
    private TextView tvRate;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentStatisticsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        weeklyChart = binding.weeklyChart;
        tvStreak = binding.tvStreak;
        tvTotal = binding.tvTotal;
        tvRate = binding.tvRate;

        viewModel = new ViewModelProvider(requireActivity()).get(HabitViewModel.class);
        viewModel.getWeeklyRecords().observe(getViewLifecycleOwner(), this::updateStats);
    }

    private void updateStats(List<HabitRecord> records) {
        if (records == null) return;

        long weekStart = HabitViewModel.getWeekStartTimestamp();
        long dayMillis = 24L * 60 * 60 * 1000;
        float[] rates = new float[7];
        int totalHabits = 0;
        if (viewModel.getAllHabits().getValue() != null) {
            totalHabits = viewModel.getAllHabits().getValue().size();
        }

        int totalCompleted = 0;
        int maxStreak = 0;
        int currentStreak = 0;

        for (int i = 0; i < 7; i++) {
            long dayStart = weekStart + i * dayMillis;
            int completed = 0;
            for (HabitRecord r : records) {
                if (r.getDate() == dayStart && r.isCompleted()) {
                    completed++;
                    totalCompleted++;
                }
            }
            if (totalHabits > 0) {
                rates[i] = (float) completed / totalHabits;
            } else {
                rates[i] = 0f;
            }
            if (rates[i] > 0) {
                currentStreak++;
                maxStreak = Math.max(maxStreak, currentStreak);
            } else {
                currentStreak = 0;
            }
        }

        weeklyChart.setData(rates);

        tvStreak.setText("Weekly Streak: " + maxStreak + " days");
        tvTotal.setText("Total Completions: " + totalCompleted);
        int totalPossible = totalHabits * 7;
        int rate = totalPossible > 0 ? (totalCompleted * 100 / totalPossible) : 0;
        tvRate.setText("Completion Rate: " + rate + "%");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
