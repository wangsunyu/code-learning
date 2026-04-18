package com.example.voiceassistant.handler;

import com.example.voiceassistant.context.SpeechContext;

/**
 * 音乐处理器（模板方法模式）。
 */
public class MusicHandler extends ResultHandler {

    @Override
    protected void onInit() {
        System.out.println("[MusicHandler] 初始化音乐服务");
    }

    @Override
    protected boolean onFilterResult(String result) {
        return result != null && (result.contains("播放") || result.contains("音乐") || result.contains("歌"));
    }

    @Override
    protected void onHandleFilterResultLegal(String result, SpeechContext ctx) {
        String song = result.replace("播放", "").replace("音乐", "").trim();
        System.out.println("[MusicHandler] 搜索歌曲: " + song);
    }

    @Override
    protected void onFinally() {
        System.out.println("[MusicHandler] 音乐处理完成");
    }
}
