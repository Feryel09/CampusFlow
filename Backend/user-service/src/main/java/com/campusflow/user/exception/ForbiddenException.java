package com.campusflow.user.exception;

/** Action interdite (compte suspendu, auto-modification interdite...) -> 403. */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
