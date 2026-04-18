package com.example.habit;

import java.util.LinkedHashMap;
import java.util.Map;

public class IconUtils {
    private static final Map<String, String> ICONS = new LinkedHashMap<>();

    static {
        ICONS.put("check", "\u2713");
        ICONS.put("pencil", "\u270F");
        ICONS.put("run", "\uD83C\uDFC3");
        ICONS.put("book", "\uD83D\uDCDA");
        ICONS.put("water", "\uD83D\uDCA7");
        ICONS.put("sleep", "\uD83D\uDE34");
        ICONS.put("meditate", "\uD83E\uDDD8");
        ICONS.put("gym", "\uD83D\uDCAA");
    }

    public static Map<String, String> getIcons() {
        return ICONS;
    }

    public static String getIconUnicode(String name) {
        String u = ICONS.get(name);
        return u != null ? u : "\u2713";
    }
}
