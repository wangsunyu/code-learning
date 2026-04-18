package com.example.day38;

/**
 * 原始计算器类，用于热修复测试。
 * 补丁 DEX 中应包含同名类，且 add 方法返回 a + b + 1，
 * 以验证 HotFixLoader 是否成功优先加载补丁类。
 */
public class Calculator {

    public int add(int a, int b) {
        return a + b; // 补丁版本可能改为 return a + b + 1;
    }
}
