package com.example.stats;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stats.databinding.ItemSalesBinding;

import java.util.List;

public class SalesAdapter extends RecyclerView.Adapter<SalesAdapter.SalesViewHolder> {

    private final List<SalesData> salesList;

    public SalesAdapter(List<SalesData> salesList) {
        this.salesList = salesList;
    }

    @NonNull
    @Override
    public SalesViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemSalesBinding binding = ItemSalesBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new SalesViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull SalesViewHolder holder, int position) {
        SalesData data = salesList.get(position);
        holder.binding.tvDay.setText(data.getDay());
        holder.binding.tvDate.setText(data.getDate());
        holder.binding.tvAmount.setText(String.format("¥%,d", data.getAmount()));
    }

    @Override
    public int getItemCount() {
        return salesList.size();
    }

    static class SalesViewHolder extends RecyclerView.ViewHolder {
        final ItemSalesBinding binding;

        SalesViewHolder(@NonNull ItemSalesBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
