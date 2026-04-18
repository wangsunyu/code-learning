package com.example.jsonparser;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SimpleJsonParser {

    public static Map<String, Object> parse(String json) {
        json = json.trim();
        if (!json.startsWith("{") || !json.endsWith("}")) {
            throw new IllegalArgumentException("Invalid JSON object");
        }
        json = json.substring(1, json.length() - 1).trim();
        return parseObjectContent(json);
    }

    private static Map<String, Object> parseObjectContent(String content) {
        Map<String, Object> result = new HashMap<>();
        if (content.isEmpty()) return result;

        List<String> pairs = splitTopLevel(content, ',');
        for (String pair : pairs) {
            pair = pair.trim();
            int colonIndex = pair.indexOf(':');
            if (colonIndex == -1) continue;

            String key = extractString(pair.substring(0, colonIndex).trim());
            String valueStr = pair.substring(colonIndex + 1).trim();
            result.put(key, parseValue(valueStr));
        }
        return result;
    }

    private static Object parseValue(String value) {
        value = value.trim();
        if (value.startsWith("\"") && value.endsWith("\"")) {
            return extractString(value);
        }
        if (value.startsWith("{") && value.endsWith("}")) {
            return parseObjectContent(value.substring(1, value.length() - 1).trim());
        }
        if (value.startsWith("[") && value.endsWith("]")) {
            return parseArray(value.substring(1, value.length() - 1).trim());
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return value;
        }
    }

    private static List<Object> parseArray(String content) {
        List<Object> result = new ArrayList<>();
        if (content.isEmpty()) return result;

        List<String> items = splitTopLevel(content, ',');
        for (String item : items) {
            result.add(parseValue(item.trim()));
        }
        return result;
    }

    private static String extractString(String str) {
        if (str.startsWith("\"") && str.endsWith("\"")) {
            return str.substring(1, str.length() - 1);
        }
        return str;
    }

    private static List<String> splitTopLevel(String content, char delimiter) {
        List<String> result = new ArrayList<>();
        int depth = 0;
        boolean inString = false;
        StringBuilder current = new StringBuilder();

        for (char c : content.toCharArray()) {
            if (c == '"') {
                inString = !inString;
            }
            if (!inString) {
                if (c == '{' || c == '[') depth++;
                if (c == '}' || c == ']') depth--;
                if (c == delimiter && depth == 0) {
                    result.add(current.toString());
                    current = new StringBuilder();
                    continue;
                }
            }
            current.append(c);
        }
        if (current.length() > 0) {
            result.add(current.toString());
        }
        return result;
    }

    public static <T> T toObject(Map<String, Object> map, Class<T> clazz) {
        try {
            T instance = clazz.getDeclaredConstructor().newInstance();
            for (Field field : clazz.getDeclaredFields()) {
                field.setAccessible(true);
                if (map.containsKey(field.getName())) {
                    Object value = map.get(field.getName());
                    if (field.getType() == int.class || field.getType() == Integer.class) {
                        field.set(instance, Integer.parseInt(String.valueOf(value)));
                    } else {
                        field.set(instance, value);
                    }
                }
            }
            return instance;
        } catch (Exception e) {
            throw new RuntimeException("Failed to convert map to object", e);
        }
    }
}
