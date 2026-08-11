package io.github.activity.cli;

import io.github.activity.exception.UserFacingException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CliArgumentsTest {
    @Test
    void parsesHelpCommand() throws Exception {
        CliArguments arguments = CliArguments.parse(new String[]{"--help"});

        assertEquals(CliArguments.Command.HELP, arguments.command());
    }

    @Test
    void parsesUsernameCommand() throws Exception {
        CliArguments arguments = CliArguments.parse(new String[]{"octocat"});

        assertEquals(CliArguments.Command.ACTIVITY, arguments.command());
        assertEquals("octocat", arguments.username());
    }

    @Test
    void rejectsTooManyArguments() {
        assertThrows(UserFacingException.class, () -> CliArguments.parse(new String[]{"octocat", "extra"}));
    }

    @Test
    void parsesWebPort() throws Exception {
        CliArguments arguments = CliArguments.parse(new String[]{"web", "--port", "9090"});

        assertEquals(CliArguments.Command.WEB, arguments.command());
        assertEquals(9090, arguments.port());
    }
}
