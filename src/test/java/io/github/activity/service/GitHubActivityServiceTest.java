package io.github.activity.service;

import io.github.activity.api.ApiResponse;
import io.github.activity.api.GitHubApiClient;
import io.github.activity.config.AppFactory;
import io.github.activity.exception.GitHubApiException;
import io.github.activity.exception.UserFacingException;
import io.github.activity.formatter.EventProcessorRegistry;
import io.github.activity.model.ActivityReport;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class GitHubActivityServiceTest {
    @Test
    void buildsReportForValidUsername() throws Exception {
        FakeClient client = new FakeClient();
        client.events = ok("""
                [
                  {"id":"1","type":"WatchEvent","repo":{"name":"owner/repo"},"payload":{},"created_at":"2026-01-01T00:00:00Z"}
                ]
                """);
        GitHubActivityService service = service(client);

        ActivityReport report = service.getActivity("octocat");

        assertEquals("octocat", report.username());
        assertEquals(1, report.summary().totalActivities());
        assertEquals("Starred owner/repo", report.activities().getFirst().description());
    }

    @Test
    void rejectsInvalidUsernameBeforeCallingApi() {
        FakeClient client = new FakeClient();
        GitHubActivityService service = service(client);

        assertThrows(UserFacingException.class, () -> service.getActivity("-bad"));
        assertEquals(0, client.eventCalls);
    }

    @Test
    void mapsNotFoundAndRateLimitResponses() {
        FakeClient notFound = new FakeClient();
        notFound.events = new ApiResponse(404, "{}", Map.of());
        FakeClient rateLimit = new FakeClient();
        rateLimit.events = new ApiResponse(403, "{}", Map.of("x-ratelimit-reset", List.of("1780000000")));

        assertEquals(404, assertThrows(UserFacingException.class, () -> service(notFound).getActivity("missing")).statusCode());
        assertEquals(429, assertThrows(UserFacingException.class, () -> service(rateLimit).getActivity("octocat")).statusCode());
    }

    @Test
    void handlesMalformedResponse() {
        FakeClient client = new FakeClient();
        client.events = ok("{not-json");

        UserFacingException error = assertThrows(UserFacingException.class, () -> service(client).getActivity("octocat"));

        assertEquals(502, error.statusCode());
    }

    @Test
    void handlesNetworkFailure() {
        FakeClient client = new FakeClient();
        client.failEvents = true;

        UserFacingException error = assertThrows(UserFacingException.class, () -> service(client).getActivity("octocat"));

        assertEquals(503, error.statusCode());
    }

    @Test
    void resolvesCommitCountFromCompareApi() {
        FakeClient client = new FakeClient();
        client.compare = ok("{\"total_commits\":7}");
        GitHubActivityService service = service(client);

        Integer count = service.resolveCommitCount("owner/repo", "abc", "def");

        assertEquals(7, count);
        assertEquals(1, client.compareCalls);
    }

    @Test
    void skipsCompareForInvalidPushRange() {
        FakeClient client = new FakeClient();
        GitHubActivityService service = service(client);

        Integer count = service.resolveCommitCount("owner/repo", "000000", "def");

        assertEquals(null, count);
        assertEquals(0, client.compareCalls);
    }

    @Test
    void returnsEmptyActivityCleanly() throws Exception {
        FakeClient client = new FakeClient();
        client.events = ok("[]");

        ActivityReport report = service(client).getActivity("octocat");

        assertFalse(report.fromCache());
        assertEquals(0, report.activities().size());
    }

    private static GitHubActivityService service(FakeClient client) {
        EventProcessorRegistry registry = AppFactory.registry((repo, before, head) -> {
            String[] parts = repo.split("/", 2);
            try {
                ApiResponse response = client.compareCommits(parts[0], parts[1], before, head);
                return AppFactory.objectMapper().readTree(response.body()).path("total_commits").asInt();
            } catch (Exception e) {
                return null;
            }
        });
        return new GitHubActivityService(client, AppFactory.objectMapper(), registry, new ActivityCache(Duration.ofSeconds(30)));
    }

    private static ApiResponse ok(String body) {
        return new ApiResponse(200, body, Map.of());
    }

    private static final class FakeClient implements GitHubApiClient {
        ApiResponse events = ok("[]");
        ApiResponse compare = ok("{}");
        boolean failEvents;
        int eventCalls;
        int compareCalls;

        @Override
        public ApiResponse getUserEvents(String username) throws GitHubApiException {
            eventCalls++;
            if (failEvents) {
                throw new GitHubApiException("Unable to reach GitHub. Check your internet connection and try again.");
            }
            return events;
        }

        @Override
        public ApiResponse compareCommits(String owner, String repo, String beforeSha, String headSha) {
            compareCalls++;
            return compare;
        }
    }
}
