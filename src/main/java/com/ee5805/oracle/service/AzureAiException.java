package com.ee5805.oracle.service;

public final class AzureAiException extends RuntimeException {
    public AzureAiException(String message) { super(message); }
    public AzureAiException(String message, Throwable cause) { super(message, cause); }
}
