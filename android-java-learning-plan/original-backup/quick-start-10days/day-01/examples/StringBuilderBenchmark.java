package com.example.day01;

public class StringBuilderBenchmark {
    public static void main(String[] args) {
        int count = 100000;
        
        long t1 = System.currentTimeMillis();
        String s = "";
        for (int i = 0; i < count; i++) {
            s += "a";
        }
        long costString = System.currentTimeMillis() - t1;
        
        long t2 = System.currentTimeMillis();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            sb.append("a");
        }
        long costBuilder = System.currentTimeMillis() - t2;
        
        System.out.println("String += cost: " + costString + "ms");
        System.out.println("StringBuilder cost: " + costBuilder + "ms");
        System.out.println("Ratio: " + (costString / Math.max(costBuilder, 1)) + "x");
    }
}
