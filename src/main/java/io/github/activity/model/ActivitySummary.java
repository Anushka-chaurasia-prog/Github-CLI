package io.github.activity.model;

public record ActivitySummary(
        int totalActivities,
        int pushes,
        int pullRequests,
        int issues,
        int repositories
) {
}
