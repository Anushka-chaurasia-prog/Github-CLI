package io.github.activity.config;

import java.time.Duration;

public record AppConfig(String githubApiBaseUrl, Duration requestTimeout, Duration cacheTtl, int webPort) {
    public static AppConfig fromEnvironment() {
        String apiBase = env("GITHUB_API_BASE_URL", "https://api.github.com");
        int port = parseInt(env("GITHUB_ACTIVITY_PORT", "8080"), 8080);
        int cacheSeconds = parseInt(env("GITHUB_ACTIVITY_CACHE_SECONDS", "60"), 60);
        int timeoutSeconds = parseInt(env("GITHUB_ACTIVITY_TIMEOUT_SECONDS", "15"), 15);
        return new AppConfig(apiBase, Duration.ofSeconds(timeoutSeconds), Duration.ofSeconds(cacheSeconds), port);
    }

    private static String env(String key, String fallback) {
        String value = System.getenv(key);
        return value == null || value.isBlank() ? fallback : value;
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
