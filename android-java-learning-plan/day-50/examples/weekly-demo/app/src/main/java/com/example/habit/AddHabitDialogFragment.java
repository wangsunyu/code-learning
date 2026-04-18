package com.example.habit;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.habit.databinding.DialogAddHabitBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class AddHabitDialogFragment extends DialogFragment {

    private DialogAddHabitBinding binding;
    private HabitViewModel viewModel;
    private final List<String> iconKeys = new ArrayList<>();
    private final List<Integer> colorValues = new ArrayList<>();
    private String selectedIcon = "check";
    private int selectedColor;

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(HabitViewModel.class);

        binding = DialogAddHabitBinding.inflate(requireActivity().getLayoutInflater());
        View view = binding.getRoot();

        EditText etName = binding.etHabitName;
        RadioGroup rgIcons = binding.rgIcons;
        RadioGroup rgColors = binding.rgColors;

        // Setup icon radio buttons
        Map<String, String> icons = IconUtils.getIcons();
        for (Map.Entry<String, String> entry : icons.entrySet()) {
            String key = entry.getKey();
            iconKeys.add(key);
            RadioButton rb = new RadioButton(requireContext());
            rb.setText(entry.getValue() + " " + key);
            rb.setId(View.generateViewId());
            rgIcons.addView(rb);
            if (iconKeys.size() == 1) {
                rb.setChecked(true);
                selectedIcon = key;
            }
        }

        rgIcons.setOnCheckedChangeListener((group, checkedId) -> {
            for (int i = 0; i < group.getChildCount(); i++) {
                RadioButton rb = (RadioButton) group.getChildAt(i);
                if (rb.getId() == checkedId) {
                    selectedIcon = iconKeys.get(i);
                    break;
                }
            }
        });

        // Setup color radio buttons
        int[] colors = {
            0xFFE53935, 0xFFD81B60, 0xFF8E24AA, 0xFF5E35B1,
            0xFF1E88E5, 0xFF00897B, 0xFF43A047, 0xFFFDD835
        };
        for (int color : colors) {
            colorValues.add(color);
            RadioButton rb = new RadioButton(requireContext());
            rb.setButtonDrawable(android.R.color.transparent);
            rb.setBackgroundColor(color);
            rb.setWidth(80);
            rb.setHeight(80);
            rb.setId(View.generateViewId());
            rgColors.addView(rb);
            if (colorValues.size() == 1) {
                rb.setChecked(true);
                selectedColor = color;
            }
        }

        rgColors.setOnCheckedChangeListener((group, checkedId) -> {
            for (int i = 0; i < group.getChildCount(); i++) {
                RadioButton rb = (RadioButton) group.getChildAt(i);
                if (rb.getId() == checkedId) {
                    selectedColor = colorValues.get(i);
                    break;
                }
            }
        });

        return new AlertDialog.Builder(requireContext())
            .setTitle("Add Habit")
            .setView(view)
            .setPositiveButton("Save", (dialog, which) -> {
                String name = etName.getText().toString().trim();
                if (!name.isEmpty()) {
                    Habit habit = new Habit(name, selectedIcon, selectedColor, System.currentTimeMillis());
                    viewModel.insertHabit(habit);
                }
            })
            .setNegativeButton("Cancel", null)
            .create();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
