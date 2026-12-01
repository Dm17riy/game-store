package com.ua.gamestore.exception;

public class ReviewNotFoundException extends RuntimeException {
    public ReviewNotFoundException(String id) {
        super("Review with id " + id + " was not found");
    }
}
