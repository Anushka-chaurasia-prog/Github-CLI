package io.github.activity.cli;

import io.github.activity.exception.UserFacingException;

public record CliArguments(Command command, String username, int port) {
    public enum Command {
        ACTIVITY,
        WEB,
        HELP
    }

    public static CliArguments parse(String[] args) throws UserFacingException {
        if (args.length == 0 || "--help".equals(args[0]) || "-h".equals(args[0])) {
            return new CliArguments(Command.HELP, null, 0);
        }
        if ("web".equalsIgnoreCase(args[0]) || "--web".equalsIgnoreCase(args[0])) {
            int port = 8080;
            for (int i = 1; i < args.length; i++) {
                if ("--port".equals(args[i]) && i + 1 < args.length) {
                    port = parsePort(args[++i]);
                } else {
                    throw new UserFacingException("Unknown web option: " + args[i], 400);
                }
            }
            return new CliArguments(Command.WEB, null, port);
        }
        if (args.length > 1) {
            throw new UserFacingException("Too many arguments. Run github-activity --help for usage.", 400);
        }
        return new CliArguments(Command.ACTIVITY, args[0], 0);
    }

    private static int parsePort(String value) throws UserFacingException {
        try {
            int port = Integer.parseInt(value);
            if (port < 1 || port > 65_535) {
                throw new NumberFormatException("out of range");
            }
            return port;
        } catch (NumberFormatException e) {
            throw new UserFacingException("Port must be a number between 1 and 65535.", 400);
        }
    }
}
