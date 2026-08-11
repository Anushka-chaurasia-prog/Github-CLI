package io.github.activity.formatter;

import io.github.activity.model.ActivityEvent;
import io.github.activity.model.ActivityItem;

public final class SimpleEventProcessor implements EventProcessor {
    private final String eventType;
    private final String category;
    private final String icon;
    private final String title;
    private final String verb;

    public SimpleEventProcessor(String eventType, String category, String icon, String title, String verb) {
        this.eventType = eventType;
        this.category = category;
        this.icon = icon;
        this.title = title;
        this.verb = verb;
    }

    @Override
    public boolean supports(String eventType) {
        return this.eventType.equals(eventType);
    }

    @Override
    public ActivityItem process(ActivityEvent event) {
        return EventSupport.item(
                event,
                category,
                icon,
                title,
                verb + " " + event.repoName(),
                EventSupport.details("Repository", event.repoName())
        );
    }
}
