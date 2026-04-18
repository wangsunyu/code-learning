package com.example.habit;

import android.graphics.PorterDuff;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.habit.databinding.ItemHabitBinding;

public class HabitAdapter extends ListAdapter<Habit, HabitAdapter.ViewHolder> {

    private final OnHabitClickListener listener;

    public HabitAdapter(OnHabitClickListener listener) {
        super(new DiffUtil.ItemCallback<Habit>() {
            @Override
            public boolean areItemsTheSame(@NonNull Habit oldItem, @NonNull Habit newItem) {
                return oldItem.getId() == newItem.getId();
            }

            @Override
            public boolean areContentsTheSame(@NonNull Habit oldItem, @NonNull Habit newItem) {
                return oldItem.getName().equals(newItem.getName())
                        && oldItem.getIconName().equals(newItem.getIconName())
                        && oldItem.getColor() == newItem.getColor();
            }
        });
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemHabitBinding binding = ItemHabitBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Habit habit = getItem(position);
        holder.binding.tvName.setText(habit.getName());
        holder.binding.tvIcon.setText(IconUtils.getIconUnicode(habit.getIconName()));
        holder.binding.tvIcon.getBackground().setColorFilter(habit.getColor(), PorterDuff.Mode.SRC_IN);
        holder.itemView.setOnClickListener(v -> listener.onHabitClick(habit));
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        final ItemHabitBinding binding;

        public ViewHolder(@NonNull ItemHabitBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    public interface OnHabitClickListener {
        void onHabitClick(Habit habit);
    }
}
