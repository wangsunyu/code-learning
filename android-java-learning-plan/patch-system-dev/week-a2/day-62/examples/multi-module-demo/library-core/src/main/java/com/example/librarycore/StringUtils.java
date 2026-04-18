package com.example.librarycore;

public class StringUtils {
    public static String reverse(String input) {
        if (input == null) return "";
        return new StringBuilder(input).reverse().toString();
    }
}
