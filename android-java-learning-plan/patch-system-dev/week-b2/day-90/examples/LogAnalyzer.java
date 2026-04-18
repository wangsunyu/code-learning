import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 简单的日志分析工具：解析 VoiceTrace 标签的日志。
 *
 * 编译与运行：
 *   javac LogAnalyzer.java
 *   java LogAnalyzer < logcat.txt
 */
public class LogAnalyzer {

    // 匹配格式: MM-DD HH:MM:SS.mmm D/Tag( PID): [Label] Class.method() - message
    private static final Pattern LOG_PATTERN = Pattern.compile(
        "\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\.\\d{3} \\w/\\w+\\(\\s*\\d+\\): (.*)"
    );

    static class LogEntry {
        String rawLine;
        String label;
        String className;
        String methodName;
        String message;
        String stage;

        LogEntry(String rawLine, String label, String className, String methodName, String message) {
            this.rawLine = rawLine;
            this.label = label;
            this.className = className;
            this.methodName = methodName;
            this.message = message;
            this.stage = inferStage(label, className);
        }

        private String inferStage(String label, String className) {
            if (className.contains("Idle")) return "空闲态";
            if (className.contains("RecordingInit")) return "录音初始化";
            if (className.contains("Recording")) return "录音中";
            if (className.contains("Recognizing")) return "识别中";
            if (className.contains("Dispatching")) return "语义分发";
            if (className.contains("Processing")) return "业务处理";
            if (className.contains("ResultDisplay")) return "结果展示";
            if (className.contains("Error")) return "错误处理";
            if (className.contains("Cancel")) return "取消处理";
            if (label.equals("[AIDL]")) return "跨进程通信";
            if (label.equals("[Filter]")) return "Filter匹配";
            if (label.equals("[Handler]")) return "Handler执行";
            if (label.equals("[Blackboard]")) return "数据黑板";
            if (label.equals("[HMI]")) return "HMI通信";
            return "未知";
        }
    }

    public static void main(String[] args) throws Exception {
        List<LogEntry> entries = new ArrayList<>();

        java.io.BufferedReader reader = new java.io.BufferedReader(
            new java.io.InputStreamReader(System.in)
        );

        String line;
        while ((line = reader.readLine()) != null) {
            if (!line.contains("VoiceTrace")) continue;

            String label = extractLabel(line);
            String className = extractClassName(line);
            String methodName = extractMethodName(line);
            String message = extractMessage(line);

            entries.add(new LogEntry(line, label, className, methodName, message));
        }

        System.out.println("=== 语音交互链路日志分析 ===\n");
        System.out.printf("%-4s %-12s %-20s %-25s %-15s %s%n",
            "#", "标签", "类名", "方法名", "业务阶段", "日志内容");
        System.out.println("-".repeat(120));

        int index = 1;
        for (LogEntry entry : entries) {
            System.out.printf("%-4d %-12s %-20s %-25s %-15s %s%n",
                index++,
                entry.label,
                truncate(entry.className, 20),
                truncate(entry.methodName, 25),
                entry.stage,
                truncate(entry.message, 40)
            );
        }

        System.out.println("\n=== 统计 ===");
        System.out.println("总日志条数: " + entries.size());

        java.util.Map<String, Integer> stageCount = new java.util.HashMap<>();
        for (LogEntry entry : entries) {
            stageCount.merge(entry.stage, 1, Integer::sum);
        }
        System.out.println("\n按阶段分布:");
        stageCount.entrySet().stream()
            .sorted((a, b) -> b.getValue().compareTo(a.getValue()))
            .forEach(e -> System.out.println("  " + e.getKey() + ": " + e.getValue() + " 条"));
    }

    private static String extractLabel(String line) {
        int start = line.indexOf('[');
        int end = line.indexOf(']', start);
        return (start >= 0 && end > start) ? line.substring(start, end + 1) : "";
    }

    private static String extractClassName(String line) {
        Pattern p = Pattern.compile("([A-Za-z0-9_]+)\\.([A-Za-z0-9_]+)\\(");
        Matcher m = p.matcher(line);
        return m.find() ? m.group(1) : "";
    }

    private static String extractMethodName(String line) {
        Pattern p = Pattern.compile("([A-Za-z0-9_]+)\\.([A-Za-z0-9_]+)\\(");
        Matcher m = p.matcher(line);
        return m.find() ? m.group(2) + "()" : "";
    }

    private static String extractMessage(String line) {
        int dash = line.indexOf(" - ");
        return dash >= 0 ? line.substring(dash + 3) : line;
    }

    private static String truncate(String s, int maxLen) {
        if (s.length() <= maxLen) return s;
        return s.substring(0, maxLen - 3) + "...";
    }
}
