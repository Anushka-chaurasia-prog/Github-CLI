package io.github.activity.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.activity.api.ApiResponse;
import io.github.activity.api.GitHubApiClient;
import io.github.activity.exception.GitHubApiException;
import io.github.activity.exception.UserFacingException;
import io.github.activity.formatter.EventProcessorRegistry;
import io.github.activity.model.ActivityEvent;
import io.github.activity.model.ActivityItem;
import io.github.activity.model.ActivityReport;
import io.github.activity.model.ActivitySummary;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

public final class GitHubActivityService {
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9](?:[A-Za-z0-9-]{0,37}[A-Za-z0-9])?$");

    private final GitHubApiClient apiClient;
    private final ObjectMapper objectMapper;
    private final EventProcessorRegistry processorRegistry;
    private final ActivityCache cache;
    private final Clock clock;

    public GitHubActivityService(
            GitHubApiClient apiClient,
            ObjectMapper objectMapper,
            EventProcessorRegistry processorRegistry,
            ActivityCache cache
    ) {
        this(apiClient, objectMapper, processorRegistry, cache, Clock.systemUTC());
    }

    GitHubActivityService(
            GitHubApiClient apiClient,
            ObjectMapper objectMapper,
            EventProcessorRegistry processorRegistry,
            ActivityCache cache,
            Clock clock
    ) {
        this.apiClient = apiClient;
        this.objectMapper = objectMapper;
        this.processorRegistry = processorRegistry;
        this.cache = cache;
        this.clock = clock;
    }

    public ActivityReport getActivity(String username) throws UserFacingException {
        String normalized = validateUsername(username);
        Optional<ActivityReport> cached = cache.get(normalized);
        if (cached.isPresent()) {
            return cached.get();
        }

        ApiResponse response;
        try {
            response = apiClient.getUserEvents(normalized);
        } catch (GitHubApiException e) {
            throw new UserFacingException(e.getMessage(), 503);
        }

        handleStatus(response, "GitHub user not found. Check the username and try again.");
        List<ActivityEvent> events = parseEvents(response.body());
        List<ActivityItem> items = new ArrayList<>();
        for (ActivityEvent event : events) {
            items.add(processorRegistry.process(event));
        }

        ActivityReport report = new ActivityReport(normalized, Instant.now(clock), summarize(items), List.copyOf(items), false);
        cache.put(normalized, report);
        return report;
    }

    public Integer resolveCommitCount(String repository, String beforeSha, String headSha) {
        if (repository == null || beforeSha == null || headSha == null || beforeSha.isBlank() || headSha.isBlank()) {
            return null;
        }
        String[] parts = repository.split("/", 2);
        if (parts.length != 2 || beforeSha.matches("0+")) {
            return null;
        }
        try {
            ApiResponse response = apiClient.compareCommits(parts[0], parts[1], beforeSha, headSha);
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return null;
            }
            JsonNode root = objectMapper.readTree(response.body());
            return root.path("total_commits").isInt() ? root.path("total_commits").asInt() : null;
        } catch (GitHubApiException | JsonProcessingException e) {
            return null;
        }
    }

    private String validateUsername(String username) throws UserFacingException {
        if (username == null || username.isBlank()) {
            throw new UserFacingException("Missing username. Run github-activity --help for usage.", 400);
        }
        String normalized = username.trim();
        if (!USERNAME_PATTERN.matcher(normalized).matches()) {
            throw new UserFacingException("Invalid GitHub username. Usernames may contain letters, numbers, and hyphens.", 400);
        }
        return normalized;
    }

    private List<ActivityEvent> parseEvents(String body) throws UserFacingException {
        try {
            JsonNode root = objectMapper.readTree(body);
            if (!root.isArray()) {
                throw new UserFacingException("GitHub returned an unexpected activity response.", 502);
            }
            List<ActivityEvent> events = new ArrayList<>();
            for (JsonNode node : root) {
                events.add(new ActivityEvent(
                        text(node, "id"),
                        text(node, "type"),
                        node.path("repo").path("name").asText("unknown/repository"),
                        parseInstant(text(node, "created_at")),
                        node.path("payload"),
                        node
                ));
            }
            return events;
        } catch (JsonProcessingException e) {
            throw new UserFacingException("GitHub returned malformed activity data.", 502);
        }
    }

    private static Instant parseInstant(String value) {
        try {
            return value == null ? Instant.EPOCH : Instant.parse(value);
        } catch (RuntimeException e) {
            return Instant.EPOCH;
        }
    }

    private static String text(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isMissingNode() || value.isNull() ? null : value.asText();
    }

    private static void handleStatus(ApiResponse response, String notFoundMessage) throws UserFacingException {
        if (response.statusCode() >= 200 && response.statusCode() < 300) {
            return;
        }
        if (response.statusCode() == 404) {
            throw new UserFacingException(notFoundMessage, 404);
        }
        if (response.statusCode() == 403 || response.statusCode() == 429) {
            String reset = response.firstHeader("x-ratelimit-reset");
            String suffix = reset == null ? "" : " Reset time is provided by GitHub in the response headers.";
            throw new UserFacingException("GitHub API rate limit reached. Please try again later." + suffix, 429);
        }
        throw new UserFacingException("GitHub API request failed with status " + response.statusCode() + ".", 502);
    }

    private static ActivitySummary summarize(List<ActivityItem> items) {
        int pushes = 0;
        int pullRequests = 0;
        int issues = 0;
        Set<String> repos = new HashSet<>();
        for (ActivityItem item : items) {
            if (item.repository() != null && !item.repository().isBlank()) {
                repos.add(item.repository());
            }
            switch (item.eventType()) {
                case "PushEvent" -> pushes++;
                case "PullRequestEvent" -> pullRequests++;
                case "IssuesEvent" -> issues++;
                default -> {
                }
            }
        }
        return new ActivitySummary(items.size(), pushes, pullRequests, issues, repos.size());
    }
}
