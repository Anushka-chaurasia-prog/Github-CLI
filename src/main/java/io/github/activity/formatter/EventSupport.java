package io.github.activity.formatter;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.activity.model.ActivityEvent;
import io.github.activity.model.ActivityItem;

import java.util.LinkedHashMap;
import java.util.Map;

final class EventSupport {
    private EventSupport() {
    }

    static ActivityItem item(ActivityEvent event, String category, String icon, String title, String description, Map<String, String> details) {
        return new ActivityItem(
                event.id(),
                event.type(),
                category,
                icon,
                title,
                description,
                event.repoName(),
                event.createdAt(),
                details,
                event.raw()
        );
    }

    static String action(ActivityEvent event) {
        return text(event.payload(), "action", "Updated");
    }

    static String text(JsonNode node, String field, String fallback) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() || value.asText().isBlank() ? fallback : value.asText();
    }

    static String nestedText(JsonNode node, String object, String field, String fallback) {
        return text(node.path(object), field, fallback);
    }

    static Map<String, String> details(String... pairs) {
        Map<String, String> values = new LinkedHashMap<>();
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            if (pairs[i + 1] != null && !pairs[i + 1].isBlank()) {
                values.put(pairs[i], pairs[i + 1]);
            }
        }
        return values;
    }

    static String capitalize(String value) {
        if (value == null || value.isBlank()) {
            return "Updated";
        }
        return Character.toUpperCase(value.charAt(0)) + value.substring(1).replace('_', ' ');
    }
}
