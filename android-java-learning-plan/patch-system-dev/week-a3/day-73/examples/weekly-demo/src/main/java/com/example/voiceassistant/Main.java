package com.example.voiceassistant;

import com.example.voiceassistant.command.CommandParser;
import com.example.voiceassistant.context.SpeechContext;
import com.example.voiceassistant.facade.VoiceFacade;
import com.example.voiceassistant.factory.FilterFactory;
import com.example.voiceassistant.factory.HandlerFactory;
import com.example.voiceassistant.factory.StrategyFactory;
import com.example.voiceassistant.strategy.DialogModeStrategy;

import java.util.Scanner;

/**
 * 简易语音助手状态机 —— 程序入口。
 *
 * 综合运用 5 种设计模式：
 * - 状态模式：管理 Idle / Recording / Processing / Error 状态流转
 * - 模板方法模式：ResultHandler 定义处理骨架
 * - 工厂 + 反射：从 properties 配置动态创建 Filter / Handler / Strategy
 * - 门面模式：VoiceFacade 封装复杂子系统调用
 * - 策略模式：运行时切换 DialogMode / OutMode 展示方式
 */
public class Main {

    public static void main(String[] args) {
        // 1. 加载配置（工厂 + 反射）
        System.out.println("=== 正在加载配置 ===");
        FilterFactory.loadConfig("filters.properties");
        HandlerFactory.loadConfig("handlers.properties");
        StrategyFactory.loadConfig("strategies.properties");

        // 2. 初始化核心组件
        SpeechContext context = new SpeechContext();
        VoiceFacade facade = new VoiceFacade();
        facade.setDisplayStrategy(new DialogModeStrategy());
        context.setVoiceFacade(facade);

        CommandParser parser = new CommandParser(context, facade);

        // 3. 交互循环
        System.out.println("\n=== 简易语音助手 ===");
        System.out.println("支持命令: start | stop <文本> | mode <dialog|out> | status | help | quit");
        System.out.println("当前状态: " + context.getCurrentStateName() + " | 当前模式: DIALOGMODE");

        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.print("\n> ");
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) continue;

            if ("quit".equalsIgnoreCase(line)) {
                System.out.println("再见！");
                break;
            }

            parser.parse(line);
        }
    }
}
