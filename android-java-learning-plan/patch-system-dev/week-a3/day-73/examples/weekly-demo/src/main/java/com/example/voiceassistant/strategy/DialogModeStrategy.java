package com.example.voiceassistant.strategy;

/**
 * 对话模式策略：展示对话气泡（策略模式）。
 */
public class DialogModeStrategy implements DisplayStrategy {

    @Override
    public void display(String text) {
        System.out.println("[DialogMode] 展示对话气泡: 「" + text + "」");
        System.out.println("[DialogMode] 显示\"确认\"和\"取消\"按钮");
    }

    @Override
    public String getModeName() {
        return "DIALOGMODE";
    }
}
