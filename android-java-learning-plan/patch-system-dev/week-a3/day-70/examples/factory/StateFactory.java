package factory;

import state.SpeechState;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * 状态工厂：从配置文件加载状态类，通过反射创建实例。
 * 对应 aiuiassistant2.0 中的 RecognizeFilterFactory / ResultHandlerFactory。
 */
public class StateFactory {
    private static final Map<String, Class<? extends SpeechState>> registry = new HashMap<>();

    /**
     * 从 classpath 加载配置文件，注册所有状态类。
     */
    public static void loadConfig(String resourcePath) {
        try (InputStream is = StateFactory.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new RuntimeException("找不到配置文件: " + resourcePath);
            }
            Properties props = new Properties();
            props.load(is);

            for (String key : props.stringPropertyNames()) {
                String className = props.getProperty(key).trim();
                Class<?> clazz = Class.forName(className);
                if (!SpeechState.class.isAssignableFrom(clazz)) {
                    throw new IllegalArgumentException("类 " + className + " 未实现 SpeechState 接口");
                }
                @SuppressWarnings("unchecked")
                Class<? extends SpeechState> stateClass = (Class<? extends SpeechState>) clazz;
                registry.put(key, stateClass);
                System.out.println("[Factory] 注册状态: " + key + " -> " + className);
            }
        } catch (Exception e) {
            throw new RuntimeException("加载工厂配置失败", e);
        }
    }

    /**
     * 根据名称创建状态实例。
     */
    public static SpeechState createState(String name) {
        Class<? extends SpeechState> clazz = registry.get(name);
        if (clazz == null) {
            throw new IllegalArgumentException("未知状态: " + name);
        }
        try {
            return clazz.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("创建状态实例失败: " + name, e);
        }
    }

    public static boolean hasState(String name) {
        return registry.containsKey(name);
    }
}
