package com.ee5805.oracle.service;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

public final class AiServiceFactory {
    private AiServiceFactory() {}
    public static AiService fromEnvironment() { return fromEnvironmentAndClasspath(System.getenv(), AiServiceFactory.class.getClassLoader()); }
    public static AiService fromEnvironment(Map<String,String> env) {
        return create(env);
    }
    static AiService fromEnvironmentAndClasspath(Map<String,String> env, ClassLoader loader) {
        Map<String,String> merged = loadProperties(loader);
        for (String key : new String[]{"ORACLE_AI_PROVIDER", "ORACLE_AZURE_ENDPOINT", "ORACLE_AZURE_API_KEY",
                "ORACLE_AZURE_CONNECT_TIMEOUT_SECONDS", "ORACLE_AZURE_REQUEST_TIMEOUT_SECONDS"}) {
            String value = env.get(key); if (value != null && !value.trim().isEmpty()) merged.put(key, value);
        }
        return create(merged);
    }
    private static AiService create(Map<String,String> values) {
        String provider = values.get("ORACLE_AI_PROVIDER");
        provider = provider == null || provider.trim().isEmpty() ? "mock" : provider.trim().toLowerCase(Locale.ROOT);
        if ("mock".equals(provider)) return new MockAiService();
        if ("azure".equals(provider)) return new AzureOpenAiService(new JdkAzureChatClient(AzureOpenAiConfig.fromEnvironment(values)));
        throw new IllegalArgumentException("Unknown ORACLE_AI_PROVIDER: " + provider);
    }
    private static Map<String,String> loadProperties(ClassLoader loader) {
        Properties properties = new Properties();
        try (InputStream input = loader.getResourceAsStream("azure.properties")) {
            if (input == null) return new HashMap<>();
            properties.load(input);
        } catch (IOException e) { throw new IllegalStateException("Could not read azure.properties", e); }
        Map<String,String> result = new HashMap<>();
        for (String name : properties.stringPropertyNames()) result.put(name, properties.getProperty(name));
        return result;
    }
}
