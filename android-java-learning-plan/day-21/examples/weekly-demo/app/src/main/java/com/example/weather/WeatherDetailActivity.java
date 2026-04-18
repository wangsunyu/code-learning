package com.example.weather;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.weather.databinding.ActivityWeatherDetailBinding;

public class WeatherDetailActivity extends AppCompatActivity {

    public static final String EXTRA_WEATHER_DATA = "extra_weather_data";

    private ActivityWeatherDetailBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityWeatherDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        WeatherData data = (WeatherData) getIntent().getSerializableExtra(EXTRA_WEATHER_DATA);
        if (data != null) {
            binding.tvCityDetail.setText(data.getCityName());
            binding.tvTempDetail.setText(data.getTemperature() + "°C");
            binding.tvConditionDetail.setText("天气状况：" + data.getCondition());
            binding.tvWindDetail.setText("风向风力：" + data.getWindDirection());
        }

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("天气详情");
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
