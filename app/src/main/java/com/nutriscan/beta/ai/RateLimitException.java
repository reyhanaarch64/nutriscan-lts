package com.nutriscan.beta.ai;


public class RateLimitException extends Exception {

    public RateLimitException(String message) {
        super(message);
    }
}
