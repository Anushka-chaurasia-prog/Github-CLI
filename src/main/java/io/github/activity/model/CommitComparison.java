package io.github.activity.model;

public record CommitComparison(Integer totalCommits, boolean available, String note) {
    public static CommitComparison unavailable(String note) {
        return new CommitComparison(null, false, note);
    }
}
