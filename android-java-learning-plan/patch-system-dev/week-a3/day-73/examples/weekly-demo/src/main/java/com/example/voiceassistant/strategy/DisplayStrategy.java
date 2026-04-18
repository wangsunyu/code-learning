package com.example.voiceassistant.strategy;

/**
 * 展示策略接口（策略模式）。
 * 对应 aiuiassistant2.0 中的 DialogStrategy。
 */
public interface DisplayStrategy {
    void display(String text);
    String getModeName();
}
