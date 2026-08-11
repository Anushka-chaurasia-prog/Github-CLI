package io.github.activity.formatter;

import io.github.activity.model.ActivityEvent;
import io.github.activity.model.ActivityItem;

public final class GenericActionEventProcessor implements EventProcessor {
    private final String eventType;
    private final String category;
    private final String icon;
    private final String noun;

    public GenericActionEventProcessor(String eventType, String category, String icon, String noun) {
        this.eventType = eventType;
        this.category = category;
        this.icon = icon;
        this.noun = noun;
    }

    @Override
    public boolean supports(String eventType) {
        return this.eventType.equals(eventType);
    }

    @Override
    public ActivityItem process(ActivityEvent event) {
        String action = EventSupport.capitalize(EventSupport.action(event));
        String title = action + " " + noun;
        return EventSupport.item(
                event,
                category,
                icon,
                title,
                title + " in " + event.repoName(),
                EventSupport.details(
                        "Repository", event.repoName(),
                        "Action", action,
                        "Title", EventSupport.nestedText(event.payload(), detailObject(), "title", "")
                )
        );
    }

    private String detailObject() {
        return switch (eventType) {
            case "IssuesEvent", "IssueCommentEvent" -> "issue";
            case "PullRequestEvent", "PullRequestReviewEvent", "PullRequestReviewCommentEvent" -> "pull_request";
            case "ReleaseEvent" -> "release";
            default -> "";
        };
    }
}
