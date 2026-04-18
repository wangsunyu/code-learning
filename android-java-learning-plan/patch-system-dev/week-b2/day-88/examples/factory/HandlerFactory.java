package factory;

import handler.ResultHandler;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Handler 工厂：配置驱动创建 Handler 实例。
 * 对应 aiuiassistant2.0 中的 ResultHandlerFactory。
 */
public class HandlerFactory {
    private static final Map<String, ResultHandler> cache = new HashMap<>();

    public static void loadConfig(String resourcePath) {
        try (InputStream is = HandlerFactory.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new RuntimeException("找不到配置文件: " + resourcePath);
            }
            Properties props = new Properties();
            props.load(is);

            for (String key : props.stringPropertyNames()) {
                String className = props.getProperty(key).trim();
                Class<?> clazz = Class.forName(className);
                if (!ResultHandler.class.isAssignableFrom(clazz)) {
                    throw new IllegalArgumentException(className + " 未实现 ResultHandler");
                }
                ResultHandler handler = (ResultHandler) clazz.getDeclaredConstructor().newInstance();
                cache.put(key, handler);
                System.out.println("[HandlerFactory] 注册 Handler: " + key + " -> " + className);
            }
        } catch (Exception e) {
            throw new RuntimeException("加载 Handler 配置失败", e);
        }
    }

    public static ResultHandler getHandler(String key) {
        return cache.get(key);
    }
}
