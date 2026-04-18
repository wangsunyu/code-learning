package com.example.stats;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stats.databinding.ActivityMainBinding;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private SalesBarChartView barChartView;
    private RecyclerView recyclerView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        barChartView = binding.barChart;
        recyclerView = binding.recyclerView;

        List<SalesData> salesData = MockSalesData.getWeeklySales();

        barChartView.setData(salesData);

        SalesAdapter adapter = new SalesAdapter(salesData);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        int total = MockSalesData.getTotalSales(salesData);
        int average = MockSalesData.getAverageSales(salesData);

        binding.tvTotal.setText(String.format("¥%,d", total));
        binding.tvAverage.setText(String.format("¥%,d", average));
    }
}
