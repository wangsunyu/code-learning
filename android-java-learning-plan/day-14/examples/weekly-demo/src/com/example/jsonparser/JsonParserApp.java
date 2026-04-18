package com.example.jsonparser;

import java.util.Map;

public class JsonParserApp {
    public static void main(String[] args) {
        System.out.println("=== 简化版 JSON 解析器测试 ===\n");

        // 测试1：简单对象
        String json1 = "{\"name\":\"Tom\",\"age\":20}";
        System.out.println("Test 1 - 简单对象: " + json1);
        Map<String, Object> map1 = SimpleJsonParser.parse(json1);
        System.out.println("  解析结果: " + map1);
        Person person = SimpleJsonParser.toObject(map1, Person.class);
        System.out.println("  转对象: " + person + "\n");

        // 测试2：嵌套对象
        String json2 = "{\"user\":{\"name\":\"Tom\",\"age\":20}}";
        System.out.println("Test 2 - 嵌套对象: " + json2);
        Map<String, Object> map2 = SimpleJsonParser.parse(json2);
        System.out.println("  解析结果: " + map2 + "\n");

        // 测试3：数组
        String json3 = "{\"hobbies\":[\"reading\",\"coding\"]}";
        System.out.println("Test 3 - 数组: " + json3);
        Map<String, Object> map3 = SimpleJsonParser.parse(json3);
        System.out.println("  解析结果: " + map3 + "\n");

        // 测试4：空对象
        String json4 = "{}";
        System.out.println("Test 4 - 空对象: " + json4);
        Map<String, Object> map4 = SimpleJsonParser.parse(json4);
        System.out.println("  解析结果: " + map4 + "\n");

        System.out.println("=== 测试完成 ===");
    }
}
