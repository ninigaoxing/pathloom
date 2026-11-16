package com.pathloom.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * 模型常把 JSON 包在 ``` 或解释性文字里，这里做一次宽容抽取。
 */
public final class JsonExtractor {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonExtractor() {
    }

    public static JsonNode extract(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String text = raw.trim();
        int fence = text.indexOf("```");
        if (fence >= 0) {
            text = text.substring(fence + 3);
            if (text.startsWith("json")) {
                text = text.substring(4);
            }
            int end = text.indexOf("```");
            if (end >= 0) {
                text = text.substring(0, end);
            }
        }
        int start = text.indexOf('{');
        int stop = text.lastIndexOf('}');
        if (start < 0 || stop <= start) {
            return null;
        }
        String json = text.substring(start, stop + 1);
        try {
            return MAPPER.readTree(json);
        } catch (Exception e) {
            return null;
        }
    }

    public static String trim(String text, int max) {
        if (text == null) {
            return "";
        }
        String cleaned = text.replace("\u0000", "").trim();
        return cleaned.length() <= max ? cleaned : cleaned.substring(0, max);
    }
}
