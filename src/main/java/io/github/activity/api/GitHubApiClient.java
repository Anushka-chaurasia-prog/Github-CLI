package io.github.activity.api;

import io.github.activity.exception.GitHubApiException;

public interface GitHubApiClient {
    ApiResponse getUserEvents(String username) throws GitHubApiException;

    ApiResponse compareCommits(String owner, String repo, String beforeSha, String headSha) throws GitHubApiException;
}
