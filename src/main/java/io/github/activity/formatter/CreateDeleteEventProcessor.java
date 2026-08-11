package io.github.activity.formatter;

import io.github.activity.model.ActivityEvent;
import io.github.activity.model.ActivityItem;

public final class CreateDeleteEventProcessor implements EventProcessor {
    private final String eventType;
    private final String verb;
    private final String icon;

    public CreateDeleteEventProcessor(String eventType, String verb, String icon) {
        this.eventType = eventType;
        this.verb = verb;
        this.icon = icon;
    }

    @Override
    public boolean supports(String eventType) {
        return this.eventType.equals(eventType);
    }

    @Override
    public ActivityItem process(ActivityEvent event) {
        String refType = EventSupport.text(event.payload(), "ref_type", "resource");
        String ref = EventSupport.text(event.payload(), "ref", "");
        String target = "repository".equals(refType) ? event.repoName() : refType + (ref.isBlank() ? "" : " " + ref);
        String title = verb + " " + target;
        return EventSupport.item(
                event,
                verb.toLowerCase(),
                icon,
                title,
                title + " in " + event.repoName(),
                EventSupport.details("Repository", event.repoName(), "Reference type", refType, "Reference", ref)
        );
    }
}
