package com.ambition.bbo.query;

public class QueryTimeoutException extends RuntimeException {
    public QueryTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}
