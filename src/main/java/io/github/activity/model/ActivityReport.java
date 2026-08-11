package io.github.activity.model;

import java.time.Instant;
import java.util.List;

public record ActivityReport(
        String username,
        Instant fetchedAt,
        ActivitySummary summary,
        List<ActivityItem> activities,
        boolean fromCache
) {
    public ActivityReport withCacheFlag(boolean cached) {
        return new ActivityReport(username, fetchedAt, summary, activities, cached);
    }
}
