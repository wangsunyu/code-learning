package com.example.weather;

import java.util.ArrayList;
import java.util.List;

public class MockWeatherData {

    public static List<WeatherData> getAllCities() {
        List<WeatherData> list = new ArrayList<>();
        list.add(new WeatherData("北京", 22, "晴", "北风3级"));
        list.add(new WeatherData("上海", 25, "多云", "东南风2级"));
        list.add(new WeatherData("广州", 30, "雨", "南风3级"));
        list.add(new WeatherData("深圳", 29, "多云", "南风2级"));
        list.add(new WeatherData("成都", 20, "阴", "北风1级"));
        list.add(new WeatherData("杭州", 24, "晴", "东风2级"));
        list.add(new WeatherData("武汉", 26, "雨", "南风3级"));
        list.add(new WeatherData("西安", 21, "多云", "西北风2级"));
        return list;
    }

    public static List<WeatherData> searchCities(String keyword) {
        List<WeatherData> result = new ArrayList<>();
        if (keyword == null || keyword.trim().isEmpty()) {
            return result;
        }
        String lowerKeyword = keyword.toLowerCase();
        for (WeatherData data : getAllCities()) {
            if (data.getCityName().toLowerCase().contains(lowerKeyword)) {
                result.add(data);
            }
        }
        return result;
    }
}
