package io.github.activity.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.github.activity.api.JavaGitHubApiClient;
import io.github.activity.formatter.CreateDeleteEventProcessor;
import io.github.activity.formatter.DefaultEventProcessor;
import io.github.activity.formatter.EventProcessor;
import io.github.activity.formatter.EventProcessorRegistry;
import io.github.activity.formatter.GenericActionEventProcessor;
import io.github.activity.formatter.PushEventProcessor;
import io.github.activity.formatter.SimpleEventProcessor;
import io.github.activity.service.ActivityCache;
import io.github.activity.service.GitHubActivityService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

public final class AppFactory {
    private AppFactory() {
    }

    public static ObjectMapper objectMapper() {
        return new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    public static GitHubActivityService activityService(AppConfig config) {
        JavaGitHubApiClient client = new JavaGitHubApiClient(config);
        ObjectMapper mapper = objectMapper();
        ActivityCache cache = new ActivityCache(config.cacheTtl());
        AtomicReference<GitHubActivityService> serviceRef = new AtomicReference<>();
        EventProcessorRegistry registry = new EventProcessorRegistry(processors((repository, before, head) ->
                serviceRef.get().resolveCommitCount(repository, before, head)), new DefaultEventProcessor());
        GitHubActivityService service = new GitHubActivityService(client, mapper, registry, cache);
        serviceRef.set(service);
        return service;
    }

    public static EventProcessorRegistry registry(PushEventProcessor.CommitCountResolver resolver) {
        return new EventProcessorRegistry(processors(resolver), new DefaultEventProcessor());
    }

    private static List<EventProcessor> processors(PushEventProcessor.CommitCountResolver resolver) {
        List<EventProcessor> processors = new ArrayList<>();
        processors.add(new PushEventProcessor(resolver));
        processors.add(new GenericActionEventProcessor("IssuesEvent", "issue", "CircleDot", "issue"));
        processors.add(new GenericActionEventProcessor("IssueCommentEvent", "comment", "MessageSquare", "issue comment"));
        processors.add(new GenericActionEventProcessor("PullRequestEvent", "pull-request", "GitPullRequest", "pull request"));
        processors.add(new GenericActionEventProcessor("PullRequestReviewEvent", "review", "ScanEye", "pull request review"));
        processors.add(new GenericActionEventProcessor("PullRequestReviewCommentEvent", "review-comment", "MessagesSquare", "review comment"));
        processors.add(new CreateDeleteEventProcessor("CreateEvent", "Created", "Plus"));
        processors.add(new CreateDeleteEventProcessor("DeleteEvent", "Deleted", "Trash2"));
        processors.add(new SimpleEventProcessor("ForkEvent", "fork", "GitFork", "Forked repository", "Forked"));
        processors.add(new SimpleEventProcessor("WatchEvent", "star", "Star", "Starred repository", "Starred"));
        processors.add(new GenericActionEventProcessor("ReleaseEvent", "release", "Tag", "release"));
        return processors;
    }
}
