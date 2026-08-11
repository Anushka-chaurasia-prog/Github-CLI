package io.github.activity.api;

import java.util.List;
import java.util.Map;

public record ApiResponse(int statusCode, String body, Map<String, List<String>> headers) {
    public String firstHeader(String name) {
        return headers.entrySet().stream()
                .filter(entry -> entry.getKey().equalsIgnoreCase(name))
                .flatMap(entry -> entry.getValue().stream())
                .findFirst()
                .orElse(null);
    }
}
