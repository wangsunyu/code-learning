package com.example.voiceassistant.command;

import com.example.voiceassistant.context.SpeechContext;
import com.example.voiceassistant.facade.VoiceFacade;
import com.example.voiceassistant.factory.StrategyFactory;
import com.example.voiceassistant.strategy.DisplayStrategy;

/**
 * 命令解析器：解析用户输入的命令并执行相应操作。
 */
public class CommandParser {
    private final SpeechContext context;
    private final VoiceFacade facade;

    public CommandParser(SpeechContext context, VoiceFacade facade) {
        this.context = context;
        this.facade = facade;
    }

    public void parse(String line) {
        String[] parts = line.split(" ", 2);
        String command = parts[0].toLowerCase();

        switch (command) {
            case "start":
                context.start();
                break;

            case "stop":
                String text = parts.length > 1 ? parts[1] : "";
                context.stop(text);
                break;

            case "mode":
                if (parts.length > 1) {
                    String mode = parts[1].toLowerCase();
                    try {
                        DisplayStrategy strategy = StrategyFactory.getStrategy(mode);
                        facade.setDisplayStrategy(strategy);
                        System.out.println("切换展示模式为: " + strategy.getModeName());
                    } catch (IllegalArgumentException e) {
                        System.out.println("未知模式: " + mode + "，可用模式: dialog, out");
                    }
                } else {
                    System.out.println("用法: mode <dialog|out>");
                }
                break;

            case "status":
                System.out.println("当前状态: " + context.getCurrentStateName());
                if (facade.getCurrentStrategy() != null) {
                    System.out.println("当前模式: " + facade.getCurrentStrategy().getModeName());
                }
                break;

            case "help":
                printHelp();
                break;

            default:
                System.out.println("未知命令: " + command);
                printHelp();
        }
    }

    private void printHelp() {
        System.out.println("支持命令:");
        System.out.println("  start              - 开始录音");
        System.out.println("  stop <文本>        - 停止录音并处理");
        System.out.println("  mode <dialog|out>  - 切换展示模式");
        System.out.println("  status             - 查看当前状态");
        System.out.println("  help               - 显示帮助");
        System.out.println("  quit               - 退出程序");
    }
}
