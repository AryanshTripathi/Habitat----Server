package com.habitat.server.exception;

public class EmailAlreadyRegisteredException extends DuplicateException {
    public EmailAlreadyRegisteredException(String email) {
        super("An account with email " + email + " already exists");
    }
}
