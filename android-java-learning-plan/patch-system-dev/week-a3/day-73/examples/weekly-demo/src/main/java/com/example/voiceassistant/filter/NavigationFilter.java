package com.example.voiceassistant.filter;

/**
 * 导航过滤器：匹配导航相关文本。
 */
public class NavigationFilter implements RecognizeFilter {

    @Override
    public boolean match(String text) {
        return text != null && text.contains("导航");
    }

    @Override
    public String getFilterName() {
        return "NavigationFilter";
    }
}
