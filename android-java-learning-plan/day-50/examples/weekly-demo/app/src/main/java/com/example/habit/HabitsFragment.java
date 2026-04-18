package com.example.habit;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habit.databinding.FragmentHabitsBinding;

public class HabitsFragment extends Fragment {

    private FragmentHabitsBinding binding;
    private HabitViewModel viewModel;
    private HabitAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHabitsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView recyclerView = binding.recyclerHabits;
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new HabitAdapter(habit -> {
            long today = HabitViewModel.getTodayTimestamp();
            viewModel.toggleHabitCompletion(habit.getId(), today);
        });
        recyclerView.setAdapter(adapter);

        binding.fabAdd.setOnClickListener(v -> {
            AddHabitDialogFragment dialog = new AddHabitDialogFragment();
            dialog.show(getParentFragmentManager(), "AddHabitDialog");
        });

        viewModel = new ViewModelProvider(requireActivity()).get(HabitViewModel.class);
        viewModel.getAllHabits().observe(getViewLifecycleOwner(), habits -> adapter.submitList(habits));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
