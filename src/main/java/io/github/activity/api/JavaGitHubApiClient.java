package io.github.activity.api;

import io.github.activity.config.AppConfig;
import io.github.activity.exception.GitHubApiException;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public final class JavaGitHubApiClient implements GitHubApiClient {
    private final HttpClient client;
    private final AppConfig config;

    public JavaGitHubApiClient(AppConfig config) {
        this(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build(), config);
    }

    JavaGitHubApiClient(HttpClient client, AppConfig config) {
        this.client = client;
        this.config = config;
    }

    @Override
    public ApiResponse getUserEvents(String username) throws GitHubApiException {
        String encodedUsername = encodePath(username);
        return send(URI.create(config.githubApiBaseUrl() + "/users/" + encodedUsername + "/events"));
    }

    @Override
    public ApiResponse compareCommits(String owner, String repo, String beforeSha, String headSha) throws GitHubApiException {
        String basehead = encodePath(beforeSha + "..." + headSha);
        return send(URI.create(config.githubApiBaseUrl() + "/repos/" + encodePath(owner) + "/" + encodePath(repo) + "/compare/" + basehead));
    }

    private ApiResponse send(URI uri) throws GitHubApiException {
        HttpRequest request = HttpRequest.newBuilder(uri)
                .timeout(config.requestTimeout())
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "github-activity-explorer")
                .GET()
                .build();

        try {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return new ApiResponse(response.statusCode(), response.body(), response.headers().map());
        } catch (IOException e) {
            throw new GitHubApiException("Unable to reach GitHub. Check your internet connection and try again.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GitHubApiException("GitHub request was interrupted.", e);
        } catch (IllegalArgumentException e) {
            throw new GitHubApiException("GitHub request could not be created.", e);
        }
    }

    private static String encodePath(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20").replace("%2F", "/");
    }
}
