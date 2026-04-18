package com.example.voiceassistant.strategy;

/**
 * 输出模式策略：直接执行指令（策略模式）。
 */
public class OutModeStrategy implements DisplayStrategy {

    @Override
    public void display(String text) {
        System.out.println("[OutMode] 直接执行指令: " + text);
    }

    @Override
    public String getModeName() {
        return "OUTMODE";
    }
}
