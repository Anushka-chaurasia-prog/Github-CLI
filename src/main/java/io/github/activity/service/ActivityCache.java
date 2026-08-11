package io.github.activity.service;

import io.github.activity.model.ActivityReport;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class ActivityCache {
    private final Map<String, CacheEntry> entries = new ConcurrentHashMap<>();
    private final Duration ttl;
    private final Clock clock;

    public ActivityCache(Duration ttl) {
        this(ttl, Clock.systemUTC());
    }

    ActivityCache(Duration ttl, Clock clock) {
        this.ttl = ttl;
        this.clock = clock;
    }

    public Optional<ActivityReport> get(String username) {
        CacheEntry entry = entries.get(key(username));
        if (entry == null || Instant.now(clock).isAfter(entry.expiresAt())) {
            entries.remove(key(username));
            return Optional.empty();
        }
        return Optional.of(entry.report().withCacheFlag(true));
    }

    public void put(String username, ActivityReport report) {
        entries.put(key(username), new CacheEntry(report.withCacheFlag(false), Instant.now(clock).plus(ttl)));
    }

    private static String key(String username) {
        return username.toLowerCase();
    }

    private record CacheEntry(ActivityReport report, Instant expiresAt) {
    }
}
