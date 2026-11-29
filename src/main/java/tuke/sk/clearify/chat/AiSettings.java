package tuke.sk.clearify.chat;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("clearify.ai")
public record AiSettings(String baseUrl, String apiKey, String model, long timeoutSeconds, int maxTokens) {
    boolean configured() {
        return baseUrl != null && !baseUrl.isBlank() && apiKey != null && !apiKey.isBlank()
                && model != null && !model.isBlank();
    }
    long boundedTimeoutSeconds() { return Math.clamp(timeoutSeconds, 2, 90); }
    int boundedMaxTokens() { return Math.clamp(maxTokens, 64, 1500); }
}
