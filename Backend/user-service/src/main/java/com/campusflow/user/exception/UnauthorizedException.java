package com.campusflow.user.exception;

/** Identifiants invalides -> 401. */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException(String message) {
        super(message);
    }
}
