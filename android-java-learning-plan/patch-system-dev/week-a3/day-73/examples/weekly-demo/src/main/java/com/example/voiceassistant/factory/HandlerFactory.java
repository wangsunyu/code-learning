package com.example.voiceassistant.factory;

import com.example.voiceassistant.handler.ResultHandler;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Handler 工厂（工厂模式 + 反射）。
 * 从 properties 配置文件动态创建 Handler 实例。
 * 对应 aiuiassistant2.0 中的 ResultHandlerFactory。
 */
public class HandlerFactory {
    private static final Map<String, Class<? extends ResultHandler>> registry = new HashMap<>();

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
                    throw new IllegalArgumentException("类 " + className + " 未继承 ResultHandler");
                }
                @SuppressWarnings("unchecked")
                Class<? extends ResultHandler> handlerClass = (Class<? extends ResultHandler>) clazz;
                registry.put(key, handlerClass);
                System.out.println("[Factory] 注册 Handler: " + key + " -> " + className);
            }
        } catch (Exception e) {
            throw new RuntimeException("加载 Handler 配置失败", e);
        }
    }

    public static ResultHandler createHandler(String name) {
        Class<? extends ResultHandler> clazz = registry.get(name);
        if (clazz == null) {
            return null;
        }
        try {
            return clazz.getDeclaredConstructor().newInstance();
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("创建 Handler 实例失败: " + name, e);
        }
    }

    public static Set<String> getKeys() {
        return registry.keySet();
    }
}
