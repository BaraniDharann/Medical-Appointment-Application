package com.medical.util;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ApiResponse {

    private ApiResponse() {}

    public static Map<String, Object> success(String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", true);
        if (message != null) body.put("message", message);
        return body;
    }

    public static Map<String, Object> success(String message, String key, Object value) {
        Map<String, Object> body = success(message);
        body.put(key, value);
        return body;
    }

    public static Map<String, Object> success(String key, Object value) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", true);
        body.put(key, value);
        return body;
    }

    public static Map<String, Object> failure(String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", false);
        body.put("message", message);
        return body;
    }
}
