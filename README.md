# GitHub Activity Explorer

GitHub Activity Explorer is a Java 21 developer tool that fetches a user's recent public GitHub activity, interprets GitHub Events API responses, and presents the result through both a clean command-line interface and a polished local web dashboard.

<img width="944" height="473" alt="image" src="https://github.com/user-attachments/assets/9a345d29-f8a3-41ad-9ad1-65af24cac82d" />
<img width="1885" height="952" alt="image" src="https://github.com/user-attachments/assets/1c1c2645-d207-4b6f-92e2-8e4cc2f3b662" />



## Features

- CLI command that accepts a GitHub username and prints human-readable activity.
- Local web UI with summary metrics, loading states, error states, and an expandable activity timeline.
- Java `HttpClient` integration with the GitHub REST API.
- Event-processing architecture for supported GitHub event types.
- PushEvent commit count handling with a safe Compare Commits API fallback.
- Graceful handling for invalid usernames, not found users, rate limits, network failures, malformed responses, empty activity, missing fields, and unknown event types.
- Lightweight in-memory cache to reduce unnecessary API calls.
- Offline test suite with mocked GitHub API responses.

## Why I Built This

This project expands a beginner CLI exercise into a portfolio-quality developer tool. The goal was to learn by consuming a real-world REST API directly, handling imperfect API responses, and shaping raw event data into useful product experiences instead of following a narrowly scripted tutorial.

## Architecture

```mermaid
flowchart TD
    CLI["CLI"]
    Web["Web UI"]
    Rest["Local REST endpoint"]
    Service["Activity Service"]
    Cache["In-memory cache"]
    Client["GitHub API Client"]
    GitHub["GitHub REST API"]
    Processors["Event Processors"]
    Output["Human-readable activity"]

    CLI --> Service
    Web --> Rest
    Rest --> Service
    Service --> Cache
    Service --> Client
    Client --> GitHub
    Service --> Processors
    Processors --> Output
```

The CLI does not know how HTTP requests are made. The API client does not know how terminal or browser output is formatted. Event-specific formatting lives behind small processors so new GitHub event types can be added without expanding `main()`.

## APIs Used

- User Events API: `GET /users/{username}/events`
- Compare Commits API: `GET /repos/{owner}/{repo}/compare/{before}...{head}`

The Compare Commits API is used only for PushEvent commit counts when the event payload does not already contain a reliable count.

## What I Learned

- CLI argument handling
- Java 21 records and modern language features
- HTTP requests with Java `HttpClient`
- REST API response handling
- JSON parsing with a minimal dependency footprint
- GitHub event-driven data modeling
- API error handling and rate-limit awareness
- Commit comparison for push activity
- Clean package boundaries
- Offline testing with mocked API responses
- Responsive frontend UI design

## Getting Started

Requirements:

- Java 21+
- Maven 3.9+

Build the project:

```bash
mvn package
```

If your Maven installation points at a protected local repository, use an explicit local cache:

```bash
mvn "-Dmaven.repo.local=.m2/repository" package
```

## CLI Usage

Run with Maven:

```bash
mvn exec:java -Dexec.mainClass=io.github.activity.cli.GitHubActivityCli -Dexec.args="octocat"
```

Run the packaged jar:

```bash
java -jar target/github-activity-explorer-1.0.0.jar octocat
```

Show help:

```bash
java -jar target/github-activity-explorer-1.0.0.jar --help
```

Example output:

```text
GitHub Activity for octocat

-> Pushed 3 commits to owner/repository (2 hr ago)
-> Opened issue in owner/repository (yesterday)
-> Starred owner/repository (2 days ago)
```

To install a convenient local command, create a shell alias or wrapper named `github-activity` that runs the jar.

## Web UI

Start the local dashboard:

```bash
java -jar target/github-activity-explorer-1.0.0.jar web --port 8080
```

Then open:

```text
http://localhost:8080
```

The browser calls the local backend endpoint:

```text
GET /api/activity/{username}
```

The browser does not call GitHub directly.

## Testing

Run the offline test suite:

```bash
mvn test
```

The tests use fake API responses and do not depend on live GitHub availability.

## Project Structure

```text
src/
  main/
    java/io/github/activity/
      api/          GitHub API client contracts and Java HttpClient implementation
      cli/          CLI argument parsing and command entry point
      config/       application configuration and object wiring
      exception/    user-facing and API exceptions
      formatter/    event processors and terminal formatting
      model/        immutable activity records
      service/      activity orchestration and cache
      web/          local REST/static web server
    resources/web/  dashboard HTML, CSS, and JavaScript
  test/
    java/           offline unit tests
```

## Configuration

Environment variables:

- `GITHUB_API_BASE_URL`: override GitHub API base URL, mainly useful for testing.
- `GITHUB_ACTIVITY_PORT`: default web server port.
- `GITHUB_ACTIVITY_CACHE_SECONDS`: in-memory cache duration. Defaults to 60 seconds.
- `GITHUB_ACTIVITY_TIMEOUT_SECONDS`: GitHub request timeout. Defaults to 15 seconds.

No GitHub token is required for public activity.

## Supported Events

- PushEvent
- IssuesEvent
- IssueCommentEvent
- PullRequestEvent
- PullRequestReviewEvent
- PullRequestReviewCommentEvent
- CreateEvent
- DeleteEvent
- ForkEvent
- WatchEvent
- ReleaseEvent

Unknown event types are shown as generic activity instead of crashing the application.

## Future Improvements

- Pagination beyond GitHub's first activity page
- Event filtering by repository or event type
- Optional authenticated mode via environment variable token
- Persistent caching
- GitHub GraphQL API exploration
- Activity trend analytics
- Export to JSON or Markdown

## Suggested Repository Metadata

Repository name:

```text
github-activity-explorer
```

Repository description:

```text
A Java CLI and local web dashboard for exploring recent GitHub user activity through the GitHub REST API.
```

Suggested topics:

```text
java, github-api, rest-api, cli, api-consumption, developer-tools, github-events
```
