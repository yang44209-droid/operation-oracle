package com.ee5805.oracle.service;

public interface AzureChatClient {
    String complete(String systemPrompt, String userPrompt, double temperature, int maxTokens);
}
