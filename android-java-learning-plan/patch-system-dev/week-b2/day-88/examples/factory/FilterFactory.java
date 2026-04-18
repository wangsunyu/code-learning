package factory;

import filter.RecognizeFilter;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Filter 工厂：配置驱动创建 Filter 实例。
 * 对应 aiuiassistant2.0 中的 RecognizeFilterFactory。
 */
public class FilterFactory {
    private static final Map<String, RecognizeFilter> cache = new HashMap<>();

    public static void loadConfig(String resourcePath) {
        try (InputStream is = FilterFactory.class.getClassLoader().getResourceAsStream(resourcePath)) {
            if (is == null) {
                throw new RuntimeException("找不到配置文件: " + resourcePath);
            }
            Properties props = new Properties();
            props.load(is);

            for (String key : props.stringPropertyNames()) {
                String className = props.getProperty(key).trim();
                Class<?> clazz = Class.forName(className);
                if (!RecognizeFilter.class.isAssignableFrom(clazz)) {
                    throw new IllegalArgumentException(className + " 未实现 RecognizeFilter");
                }
                RecognizeFilter filter = (RecognizeFilter) clazz.getDeclaredConstructor().newInstance();
                cache.put(key, filter);
                System.out.println("[FilterFactory] 注册 Filter: " + key + " -> " + className);
            }
        } catch (Exception e) {
            throw new RuntimeException("加载 Filter 配置失败", e);
        }
    }

    public static RecognizeFilter getFilter(String key) {
        return cache.get(key);
    }
}
