package io.github.activity.formatter;

import io.github.activity.model.ActivityEvent;
import io.github.activity.model.ActivityItem;

import java.util.Map;

public final class DefaultEventProcessor implements EventProcessor {
    @Override
    public boolean supports(String eventType) {
        return true;
    }

    @Override
    public ActivityItem process(ActivityEvent event) {
        String type = event.type() == null ? "Activity" : event.type();
        return EventSupport.item(
                event,
                "activity",
                "Activity",
                "Activity: " + type,
                "Activity: " + type + " in " + event.repoName(),
                Map.of("Event type", type)
        );
    }
}
