package io.github.activity.exception;

public class UserFacingException extends Exception {
    private final int statusCode;

    public UserFacingException(String message, int statusCode) {
        super(message);
        this.statusCode = statusCode;
    }

    public int statusCode() {
        return statusCode;
    }
}
