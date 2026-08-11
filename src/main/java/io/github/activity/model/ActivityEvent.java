package io.github.activity.model;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;

public record ActivityEvent(
        String id,
        String type,
        String repoName,
        Instant createdAt,
        JsonNode payload,
        JsonNode raw
) {
}
