package io.github.activity.model;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.Map;

public record ActivityItem(
        String id,
        String eventType,
        String category,
        String icon,
        String title,
        String description,
        String repository,
        Instant createdAt,
        Map<String, String> details,
        JsonNode rawEvent
) {
}
