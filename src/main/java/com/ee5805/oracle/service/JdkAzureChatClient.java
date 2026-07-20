package com.ee5805.oracle.service;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class JdkAzureChatClient implements AzureChatClient {
    private static final Logger LOGGER = Logger.getLogger(JdkAzureChatClient.class.getName());
    private final AzureOpenAiConfig config;
    private final HttpClient client;

    public JdkAzureChatClient(AzureOpenAiConfig config) {
        this(config, HttpClient.newBuilder().connectTimeout(config.getConnectTimeout()).build());
    }
    JdkAzureChatClient(AzureOpenAiConfig config, HttpClient client) { this.config = config; this.client = client; }

    @Override public String complete(String systemPrompt, String userPrompt, double temperature, int maxTokens) {
        JSONObject body = new JSONObject().put("messages", new JSONArray()
                .put(new JSONObject().put("role", "system").put("content", systemPrompt))
                .put(new JSONObject().put("role", "user").put("content", userPrompt)))
                .put("temperature", temperature).put("max_tokens", maxTokens);
        HttpRequest request = HttpRequest.newBuilder(config.getEndpoint()).timeout(config.getRequestTimeout())
                .header("Content-Type", "application/json; charset=UTF-8").header("api-key", config.getApiKey())
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8)).build();
        for (int attempt = 0; attempt < 2; attempt++) {
            long started = System.nanoTime();
            try {
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                int status = response.statusCode();
                LOGGER.log(Level.INFO, "Azure request completed: status={0}, elapsedMs={1}", new Object[]{status, Duration.ofNanos(System.nanoTime()-started).toMillis()});
                if (status >= 200 && status < 300) return content(response.body());
                if (attempt == 0 && (status == 429 || status == 502 || status == 503 || status == 504)) continue;
                throw new AzureAiException("Azure request failed with HTTP status " + status);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AzureAiException("Azure request was interrupted", e);
            } catch (IOException e) { throw new AzureAiException("Azure request failed", e); }
        }
        throw new AzureAiException("Azure request failed after retry");
    }
    private static String content(String body) {
        if (body == null || body.trim().isEmpty()) throw new AzureAiException("Azure returned an empty response");
        try {
            JSONArray choices = new JSONObject(body).optJSONArray("choices");
            if (choices == null || choices.length() == 0) throw new AzureAiException("Azure response has no choices");
            JSONObject message = choices.getJSONObject(0).optJSONObject("message");
            if (message == null) throw new AzureAiException("Azure response has no message");
            String content = message.optString("content", "").trim();
            if (content.isEmpty()) throw new AzureAiException("Azure response has no content");
            return content;
        } catch (JSONException e) { throw new AzureAiException("Azure returned invalid JSON", e); }
    }
}
