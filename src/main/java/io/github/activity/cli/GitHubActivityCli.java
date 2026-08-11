package io.github.activity.cli;

import io.github.activity.config.AppConfig;
import io.github.activity.config.AppFactory;
import io.github.activity.exception.UserFacingException;
import io.github.activity.formatter.TerminalFormatter;
import io.github.activity.model.ActivityReport;
import io.github.activity.service.GitHubActivityService;
import io.github.activity.web.ActivityWebServer;

import java.io.IOException;

public final class GitHubActivityCli {
    private GitHubActivityCli() {
    }

    public static void main(String[] args) {
        int exitCode = run(args);
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    public static int run(String[] args) {
        try {
            CliArguments arguments = CliArguments.parse(args);
            if (arguments.command() == CliArguments.Command.HELP) {
                System.out.print(helpText());
                return 0;
            }

            AppConfig config = AppConfig.fromEnvironment();
            GitHubActivityService service = AppFactory.activityService(config);
            if (arguments.command() == CliArguments.Command.WEB) {
                int port = arguments.port() == 0 ? config.webPort() : arguments.port();
                ActivityWebServer server = new ActivityWebServer(service, AppFactory.objectMapper(), port);
                server.start();
                System.out.println("GitHub Activity Explorer running at http://localhost:" + port);
                System.out.println("Press Ctrl+C to stop.");
                server.awaitShutdown();
                return 0;
            }

            ActivityReport report = service.getActivity(arguments.username());
            System.out.print(new TerminalFormatter().format(report));
            return 0;
        } catch (UserFacingException e) {
            System.err.println(e.getMessage());
            return e.statusCode() >= 500 ? 2 : 1;
        } catch (IOException e) {
            System.err.println("Unable to start the web server: " + e.getMessage());
            return 2;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Web server interrupted.");
            return 2;
        }
    }

    public static String helpText() {
        return """
                GitHub Activity Explorer

                Usage:
                  github-activity <username>
                  github-activity web [--port 8080]
                  github-activity --help

                Examples:
                  github-activity Anushka-chaurasia-prog
                  github-activity web --port 8080

                Options:
                  --help, -h       Show this help message.
                  web              Start the local web dashboard.
                  --port <port>    Port for the local web dashboard.
                """;
    }
}
