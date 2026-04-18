package data;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 数据黑板：跨阶段数据共享。
 * 对应 aiuiassistant2.0 中的 HandleBlackboard。
 *
 * 注意：实际项目中 HandleBlackboard 是单线程访问的（所有操作都在主线程 / SDK 主线程），
 * 但为了演示线程安全，这里使用 ConcurrentHashMap。
 */
public class HandleBlackboard {
    private static final Map<String, Object> board = new ConcurrentHashMap<>();

    public static void putString(String key, String value) {
        board.put(key, value);
    }

    public static String getString(String key) {
        return (String) board.get(key);
    }

    public static void putObject(String key, Object value) {
        board.put(key, value);
    }

    @SuppressWarnings("unchecked")
    public static <T> T getObject(String key) {
        return (T) board.get(key);
    }

    public static void clear() {
        board.clear();
    }

    public static void printAll() {
        System.out.println("[Blackboard] 当前数据: " + board);
    }
}
