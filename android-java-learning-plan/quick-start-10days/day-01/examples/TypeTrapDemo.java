package com.example.day01;

public class TypeTrapDemo {
    public static void main(String[] args) {
        Integer a = 100, b = 100;
        Integer c = 200, d = 200;
        System.out.println("a == b: " + (a == b));     // true
        System.out.println("c == d: " + (c == d));     // false
        System.out.println("c equals d: " + c.equals(d)); // true
    }
}
