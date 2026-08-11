package io.github.activity.formatter;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.activity.config.AppFactory;
import io.github.activity.model.ActivityEvent;
import io.github.activity.model.ActivityItem;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventProcessorRegistryTest {
    @Test
    void formatsPushEventWithPayloadCommitCount() throws Exception {
        EventProcessorRegistry registry = AppFactory.registry((repo, before, head) -> 9);
        JsonNode payload = AppFactory.objectMapper().readTree("""
                {"size":3,"ref":"refs/heads/main","before":"abc","head":"def"}
                """);

        ActivityItem item = registry.process(event("PushEvent", payload));

        assertEquals("Pushed 3 commits to owner/repo", item.description());
        assertEquals("3", item.details().get("Commit count"));
    }

    @Test
    void resolvesPushCommitCountWhenPayloadSizeIsMissing() throws Exception {
        EventProcessorRegistry registry = AppFactory.registry((repo, before, head) -> 4);
        JsonNode payload = AppFactory.objectMapper().readTree("""
                {"ref":"refs/heads/main","before":"abc","head":"def"}
                """);

        ActivityItem item = registry.process(event("PushEvent", payload));

        assertEquals("Pushed 4 commits to owner/repo", item.description());
    }

    @Test
    void formatsWatchIssuesPullRequestAndUnknownEvents() throws Exception {
        EventProcessorRegistry registry = AppFactory.registry((repo, before, head) -> null);
        JsonNode empty = AppFactory.objectMapper().readTree("{}");

        assertEquals("Starred owner/repo", registry.process(event("WatchEvent", empty)).description());
        assertEquals("Opened issue in owner/repo", registry.process(event("IssuesEvent", action("opened"))).description());
        assertEquals("Opened pull request in owner/repo", registry.process(event("PullRequestEvent", action("opened"))).description());
        assertTrue(registry.process(event("NewGitHubEvent", empty)).description().contains("Activity: NewGitHubEvent"));
    }

    private static JsonNode action(String action) throws Exception {
        return AppFactory.objectMapper().readTree("{\"action\":\"" + action + "\"}");
    }

    private static ActivityEvent event(String type, JsonNode payload) {
        return new ActivityEvent("1", type, "owner/repo", Instant.parse("2026-01-01T00:00:00Z"), payload, payload);
    }
}
