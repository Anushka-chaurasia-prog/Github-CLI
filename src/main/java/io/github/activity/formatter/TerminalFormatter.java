package io.github.activity.formatter;

import io.github.activity.model.ActivityItem;
import io.github.activity.model.ActivityReport;

import java.time.Duration;
import java.time.Instant;

public final class TerminalFormatter {
    public String format(ActivityReport report) {
        StringBuilder output = new StringBuilder();
        output.append("GitHub Activity for ").append(report.username()).append(System.lineSeparator()).append(System.lineSeparator());
        if (report.activities().isEmpty()) {
            output.append("No recent public activity found.").append(System.lineSeparator());
            return output.toString();
        }
        for (ActivityItem item : report.activities()) {
            output.append("-> ")
                    .append(item.description())
                    .append(" (")
                    .append(relativeTime(item.createdAt(), report.fetchedAt()))
                    .append(")")
                    .append(System.lineSeparator());
        }
        if (report.fromCache()) {
            output.append(System.lineSeparator()).append("Served from local cache.").append(System.lineSeparator());
        }
        return output.toString();
    }

    private static String relativeTime(Instant timestamp, Instant now) {
        if (timestamp == null || timestamp.equals(Instant.EPOCH)) {
            return "unknown time";
        }
        Duration duration = Duration.between(timestamp, now).abs();
        if (duration.toMinutes() < 1) {
            return "just now";
        }
        if (duration.toHours() < 1) {
            return duration.toMinutes() + " min ago";
        }
        if (duration.toDays() < 1) {
            return duration.toHours() + " hr ago";
        }
        return duration.toDays() == 1 ? "yesterday" : duration.toDays() + " days ago";
    }
}
