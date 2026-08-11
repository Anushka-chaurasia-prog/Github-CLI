package io.github.activity.formatter;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.activity.model.ActivityEvent;
import io.github.activity.model.ActivityItem;
import io.github.activity.service.GitHubActivityService;

import java.util.Map;

public final class PushEventProcessor implements EventProcessor {
    private final CommitCountResolver commitCountResolver;

    public PushEventProcessor(CommitCountResolver commitCountResolver) {
        this.commitCountResolver = commitCountResolver;
    }

    @Override
    public boolean supports(String eventType) {
        return "PushEvent".equals(eventType);
    }

    @Override
    public ActivityItem process(ActivityEvent event) {
        JsonNode payload = event.payload();
        Integer count = payload.path("size").isInt() ? payload.path("size").asInt() : null;
        String before = EventSupport.text(payload, "before", "");
        String head = EventSupport.text(payload, "head", "");
        if (count == null) {
            count = commitCountResolver.resolve(event.repoName(), before, head);
        }
        String branch = EventSupport.text(payload, "ref", "").replace("refs/heads/", "");
        String commitText = count == null ? "commits" : count + " " + (count == 1 ? "commit" : "commits");
        return EventSupport.item(
                event,
                "push",
                "GitCommit",
                "Pushed " + commitText,
                "Pushed " + commitText + " to " + event.repoName(),
                EventSupport.details(
                        "Repository", event.repoName(),
                        "Branch", branch,
                        "Commit count", count == null ? "Unavailable" : count.toString(),
                        "Before SHA", before,
                        "Head SHA", head
                )
        );
    }

    @FunctionalInterface
    public interface CommitCountResolver {
        Integer resolve(String repository, String beforeSha, String headSha);

        static CommitCountResolver from(GitHubActivityService service) {
            return service::resolveCommitCount;
        }
    }
}
