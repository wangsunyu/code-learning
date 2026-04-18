package com.example.voiceassistant.filter;

/**
 * Filter 接口：判断文本是否匹配某个业务类型。
 * 对应 aiuiassistant2.0 中的 RecognizeFilter。
 */
public interface RecognizeFilter {
    boolean match(String text);
    String getFilterName();
}
