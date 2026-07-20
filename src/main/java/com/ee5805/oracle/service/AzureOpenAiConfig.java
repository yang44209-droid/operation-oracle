package com.ee5805.oracle.service;

import java.net.URI;
import java.time.Duration;
import java.util.Map;

public final class AzureOpenAiConfig {
    private final URI endpoint;
    private final String apiKey;
    private final Duration connectTimeout;
    private final Duration requestTimeout;

    public AzureOpenAiConfig(String endpoint, String apiKey, Duration connectTimeout, Duration requestTimeout) {
        if (endpoint == null || endpoint.trim().isEmpty()) throw new IllegalArgumentException("Azure endpoint is required");
        URI parsed;
        try { parsed = URI.create(endpoint.trim()); }
        catch (IllegalArgumentException e) { throw new IllegalArgumentException("Azure endpoint must be a valid HTTPS URI", e); }
        if (!"https".equalsIgnoreCase(parsed.getScheme()) || parsed.getHost() == null)
            throw new IllegalArgumentException("Azure endpoint must be a valid HTTPS URI");
        if (apiKey == null || apiKey.trim().isEmpty()) throw new IllegalArgumentException("Azure API key is required");
        this.endpoint = parsed; this.apiKey = apiKey.trim();
        this.connectTimeout = positive(connectTimeout, "Connect timeout");
        this.requestTimeout = positive(requestTimeout, "Request timeout");
    }

    public static AzureOpenAiConfig fromEnvironment(Map<String, String> env) {
        return new AzureOpenAiConfig(env.get("ORACLE_AZURE_ENDPOINT"), env.get("ORACLE_AZURE_API_KEY"),
                seconds(env.get("ORACLE_AZURE_CONNECT_TIMEOUT_SECONDS"), 10),
                seconds(env.get("ORACLE_AZURE_REQUEST_TIMEOUT_SECONDS"), 30));
    }
    private static Duration seconds(String value, long fallback) {
        try { return Duration.ofSeconds(value == null || value.trim().isEmpty() ? fallback : Long.parseLong(value.trim())); }
        catch (RuntimeException e) { throw new IllegalArgumentException("Azure timeout must be a positive integer", e); }
    }
    private static Duration positive(Duration value, String name) {
        if (value == null || value.isZero() || value.isNegative()) throw new IllegalArgumentException(name + " must be positive");
        return value;
    }
    public URI getEndpoint() { return endpoint; }
    public String getApiKey() { return apiKey; }
    public Duration getConnectTimeout() { return connectTimeout; }
    public Duration getRequestTimeout() { return requestTimeout; }
    @Override public String toString() { return "AzureOpenAiConfig{endpoint=" + endpoint + ", apiKey=<redacted>, connectTimeout=" + connectTimeout + ", requestTimeout=" + requestTimeout + "}"; }
}
