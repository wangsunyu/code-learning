package com.example.day03;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public class ListBenchmark {
    public static void main(String[] args) {
        int n = 100000;
        
        List<Integer> arrayList = new ArrayList<>();
        long t1 = System.currentTimeMillis();
        for (int i = 0; i < n; i++) arrayList.add(i);
        long arrayAddCost = System.currentTimeMillis() - t1;
        
        List<Integer> linkedList = new LinkedList<>();
        long t2 = System.currentTimeMillis();
        for (int i = 0; i < n; i++) linkedList.add(0, i);
        long linkedAddCost = System.currentTimeMillis() - t2;
        
        System.out.println("ArrayList tail add: " + arrayAddCost + "ms");
        System.out.println("LinkedList head add: " + linkedAddCost + "ms");
    }
}
