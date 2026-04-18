package com.example.voiceassistant.filter;

/**
 * 天气过滤器：匹配天气相关文本。
 */
public class WeatherFilter implements RecognizeFilter {

    @Override
    public boolean match(String text) {
        return text != null && text.contains("天气");
    }

    @Override
    public String getFilterName() {
        return "WeatherFilter";
    }
}
