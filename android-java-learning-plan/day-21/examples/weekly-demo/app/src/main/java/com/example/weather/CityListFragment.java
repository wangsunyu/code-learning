package com.example.weather;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.weather.databinding.FragmentCityListBinding;

import java.util.List;

public class CityListFragment extends Fragment {

    private FragmentCityListBinding binding;
    private WeatherAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentCityListBinding.inflate(inflater, container, false);

        binding.recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        adapter = new WeatherAdapter();
        adapter.setOnItemClickListener(new WeatherAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(WeatherData data) {
                Intent intent = new Intent(getActivity(), WeatherDetailActivity.class);
                intent.putExtra(WeatherDetailActivity.EXTRA_WEATHER_DATA, data);
                startActivity(intent);
            }
        });
        binding.recyclerView.setAdapter(adapter);

        List<WeatherData> list = MockWeatherData.getAllCities();
        adapter.setData(list);

        return binding.getRoot();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
