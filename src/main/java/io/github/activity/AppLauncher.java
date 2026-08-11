package io.github.activity;

import io.github.activity.cli.GitHubActivityCli;

public final class AppLauncher {
    private AppLauncher() {
    }

    public static void main(String[] args) {
        GitHubActivityCli.main(args);
    }
}
