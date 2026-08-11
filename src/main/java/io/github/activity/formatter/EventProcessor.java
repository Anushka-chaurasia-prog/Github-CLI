package io.github.activity.formatter;

import io.github.activity.model.ActivityEvent;
import io.github.activity.model.ActivityItem;

public interface EventProcessor {
    boolean supports(String eventType);

    ActivityItem process(ActivityEvent event);
}
