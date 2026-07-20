package com.ee5805.oracle.service;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Duration;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AzureOpenAiConfigTest {
    @Test void validatesAndRedactsConfiguration() {
        AzureOpenAiConfig config = new AzureOpenAiConfig("https://example.test/chat", "top-secret", Duration.ofSeconds(2), Duration.ofSeconds(3));
        assertFalse(config.toString().contains("top-secret"));
        assertTrue(config.toString().contains("<redacted>"));
        assertThrows(IllegalArgumentException.class, () -> new AzureOpenAiConfig("http://example.test", "key", Duration.ofSeconds(1), Duration.ofSeconds(1)));
    }
    @Test void providerDefaultsToMockAndRejectsUnknownOrIncompleteAzure() {
        assertInstanceOf(MockAiService.class, AiServiceFactory.fromEnvironment(new HashMap<>()));
        Map<String,String> unknown = new HashMap<>(); unknown.put("ORACLE_AI_PROVIDER", "other");
        assertThrows(IllegalArgumentException.class, () -> AiServiceFactory.fromEnvironment(unknown));
        Map<String,String> azure = new HashMap<>(); azure.put("ORACLE_AI_PROVIDER", "azure");
        assertThrows(IllegalArgumentException.class, () -> AiServiceFactory.fromEnvironment(azure));
    }
    @Test void classpathPropertiesAreUsedAndEnvironmentTakesPrecedence() {
        String body = "ORACLE_AI_PROVIDER=azure\nORACLE_AZURE_ENDPOINT=https://file.example/chat\nORACLE_AZURE_API_KEY=file-key\n";
        ClassLoader loader = new ClassLoader() {
            @Override public InputStream getResourceAsStream(String name) {
                return "azure.properties".equals(name) ? new ByteArrayInputStream(body.getBytes(StandardCharsets.ISO_8859_1)) : null;
            }
        };
        assertInstanceOf(AzureOpenAiService.class, AiServiceFactory.fromEnvironmentAndClasspath(new HashMap<>(), loader));
        Map<String,String> env = new HashMap<>(); env.put("ORACLE_AI_PROVIDER", "mock");
        assertInstanceOf(MockAiService.class, AiServiceFactory.fromEnvironmentAndClasspath(env, loader));
    }
}
