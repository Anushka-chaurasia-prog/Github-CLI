const form = document.querySelector("#activityForm");
const input = document.querySelector("#username");
const button = document.querySelector("#analyzeButton");
const emptyState = document.querySelector("#emptyState");
const errorState = document.querySelector("#errorState");
const errorTitle = document.querySelector("#errorTitle");
const errorMessage = document.querySelector("#errorMessage");
const loadingState = document.querySelector("#loadingState");
const dashboard = document.querySelector("#dashboard");
const summary = document.querySelector("#summary");
const timeline = document.querySelector("#timeline");
const fetchedAt = document.querySelector("#fetchedAt");
const activityHeading = document.querySelector("#activityHeading");
const cacheStatus = document.querySelector("#cacheStatus");

const metricLabels = [
    ["totalActivities", "Total Activities"],
    ["pushes", "Pushes"],
    ["pullRequests", "Pull Requests"],
    ["issues", "Issues"],
    ["repositories", "Repositories"]
];

form.addEventListener("submit", async (event) => {
    event.preventDefault();
    const username = input.value.trim();
    if (!username) {
        showError("Missing username", "Enter a GitHub username and try again.");
        return;
    }
    setLoading(true);
    try {
        const response = await fetch(`/api/activity/${encodeURIComponent(username)}`);
        const payload = await response.json();
        if (!response.ok) {
            throw new Error(payload.message || "Unable to load activity.");
        }
        renderDashboard(payload);
    } catch (error) {
        showError(errorTitleFor(error.message), error.message);
    } finally {
        setLoading(false);
    }
});

function setLoading(isLoading) {
    button.disabled = isLoading;
    button.classList.toggle("loading", isLoading);
    loadingState.classList.toggle("hidden", !isLoading);
    if (isLoading) {
        emptyState.classList.add("hidden");
        errorState.classList.add("hidden");
        dashboard.classList.add("hidden");
    }
}

function showError(title, message) {
    errorTitle.textContent = title;
    errorMessage.textContent = message;
    errorState.classList.remove("hidden");
    emptyState.classList.add("hidden");
    dashboard.classList.add("hidden");
    cacheStatus.textContent = "Needs attention";
}

function renderDashboard(report) {
    emptyState.classList.add("hidden");
    errorState.classList.add("hidden");
    dashboard.classList.remove("hidden");
    cacheStatus.textContent = report.fromCache ? "Local cache" : "Live API";
    activityHeading.textContent = `${report.username}'s recent activity`;
    fetchedAt.textContent = `Fetched ${relativeTime(report.fetchedAt)}`;
    renderSummary(report.summary);
    renderTimeline(report.activities, report.fetchedAt);
}

function renderSummary(data) {
    summary.innerHTML = "";
    for (const [key, label] of metricLabels) {
        const card = document.createElement("article");
        card.className = "metric";
        card.innerHTML = `<span>${label}</span><strong>${data[key] ?? 0}</strong>`;
        summary.appendChild(card);
    }
}

function renderTimeline(items, fetchedAtValue) {
    timeline.innerHTML = "";
    if (!items.length) {
        const empty = document.createElement("li");
        empty.className = "state-panel";
        empty.innerHTML = "<h2>No recent public activity</h2><p>This user has no public events in the current GitHub activity window.</p>";
        timeline.appendChild(empty);
        return;
    }
    items.forEach((item, index) => {
        const row = document.createElement("li");
        row.className = "timeline-item";
        row.style.animationDelay = `${Math.min(index * 45, 420)}ms`;
        row.innerHTML = `
            <div class="event-icon">${iconLabel(item.icon)}</div>
            <div class="item-main">
                <div class="item-top">
                    <h3>${escapeHtml(item.title)}</h3>
                    <span class="time">${relativeTime(item.createdAt, fetchedAtValue)}</span>
                </div>
                <p class="repo">${escapeHtml(item.repository || "unknown/repository")}</p>
                <details>
                    <summary>Details</summary>
                    <div class="detail-grid">${renderDetails(item.details || {})}</div>
                    <details>
                        <summary>View raw event</summary>
                        <pre>${escapeHtml(JSON.stringify(item.rawEvent, null, 2))}</pre>
                    </details>
                </details>
            </div>
        `;
        timeline.appendChild(row);
    });
}

function renderDetails(details) {
    return Object.entries(details)
        .map(([label, value]) => `<div class="detail"><span>${escapeHtml(label)}</span><strong>${escapeHtml(value)}</strong></div>`)
        .join("");
}

function relativeTime(value, baseValue = new Date().toISOString()) {
    const date = new Date(value);
    const base = new Date(baseValue);
    if (Number.isNaN(date.getTime())) {
        return "unknown time";
    }
    const seconds = Math.max(0, Math.floor((base.getTime() - date.getTime()) / 1000));
    if (seconds < 60) return "just now";
    const minutes = Math.floor(seconds / 60);
    if (minutes < 60) return `${minutes} min ago`;
    const hours = Math.floor(minutes / 60);
    if (hours < 24) return `${hours} hr ago`;
    const days = Math.floor(hours / 24);
    return days === 1 ? "yesterday" : `${days} days ago`;
}

function errorTitleFor(message) {
    if (message.toLowerCase().includes("not found")) return "GitHub user not found";
    if (message.toLowerCase().includes("rate limit")) return "GitHub API rate limit reached";
    if (message.toLowerCase().includes("reach github")) return "Unable to reach GitHub";
    return "Unable to load activity";
}

function iconLabel(icon) {
    const labels = {
        GitCommit: "PU",
        CircleDot: "IS",
        MessageSquare: "CM",
        GitPullRequest: "PR",
        ScanEye: "RV",
        MessagesSquare: "RC",
        Plus: "CR",
        Trash2: "DL",
        GitFork: "FK",
        Star: "ST",
        Tag: "RL"
    };
    return labels[icon] || "EV";
}

function escapeHtml(value) {
    return String(value)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll('"', "&quot;")
        .replaceAll("'", "&#039;");
}
