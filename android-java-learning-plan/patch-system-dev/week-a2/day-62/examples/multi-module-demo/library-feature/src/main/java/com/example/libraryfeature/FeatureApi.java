package com.example.libraryfeature;

import com.example.librarycore.StringUtils;

public class FeatureApi {
    public static String processText(String input) {
        return "Processed: " + StringUtils.reverse(input);
    }
}
