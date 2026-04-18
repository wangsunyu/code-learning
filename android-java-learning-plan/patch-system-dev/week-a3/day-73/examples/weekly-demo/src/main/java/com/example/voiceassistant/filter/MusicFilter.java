package com.example.voiceassistant.filter;

/**
 * 音乐过滤器：匹配音乐相关文本。
 */
public class MusicFilter implements RecognizeFilter {

    @Override
    public boolean match(String text) {
        return text != null && (text.contains("播放") || text.contains("音乐") || text.contains("歌"));
    }

    @Override
    public String getFilterName() {
        return "MusicFilter";
    }
}
