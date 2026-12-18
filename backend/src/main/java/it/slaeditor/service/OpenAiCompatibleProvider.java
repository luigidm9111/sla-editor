package it.slaeditor.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Client minimale per qualsiasi endpoint compatibile OpenAI (POST {base}/chat/completions). Usato per "openai" e "hermes". */
public class OpenAiCompatibleProvider implements AiProvider {
    private final String name, base, key, model;
    private final int maxTokens;
    private final HttpClient http;
    private final Duration timeout;
    private final ObjectMapper om = new ObjectMapper();

    public OpenAiCompatibleProvider(String name, String base, String key, String model, int maxTokens, int timeoutSec) {
        this.name = name;
        this.base = base == null ? "" : base.replaceAll("/+$", "");
        this.key = key == null ? "" : key;
        this.model = model == null ? "" : model;
        this.maxTokens = maxTokens;
        this.timeout = Duration.ofSeconds(timeoutSec);
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    }

    public String name() { return name; }
    public boolean configured() { return !base.isBlank() && !key.isBlank() && !model.isBlank(); }
    public String model() { return model; }

    @Override
    public String chat(List<Msg> messages) throws AiException {
        if (!configured()) throw new AiException("assistant not configured");
        try {
            List<Map<String, String>> ms = new ArrayList<>();
            for (Msg m : messages) ms.add(Map.of("role", m.role(), "content", m.content()));
            String body = om.writeValueAsString(Map.of("model", model, "messages", ms, "temperature", 0.3, "max_tokens", maxTokens, "stream", false));
            HttpRequest rq = HttpRequest.newBuilder(URI.create(base + "/chat/completions")).timeout(timeout)
                    .header("Content-Type", "application/json").header("Authorization", "Bearer " + key)
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build();
            HttpResponse<String> rs = http.send(rq, HttpResponse.BodyHandlers.ofString());
            if (rs.statusCode() / 100 != 2) throw new AiException("provider returned HTTP " + rs.statusCode());
            JsonNode t = om.readTree(rs.body()).at("/choices/0/message/content");
            if (t.isMissingNode() || t.asText().isBlank()) throw new AiException("empty provider response");
            return t.asText();
        } catch (IOException e) {
            throw new AiException("provider unreachable", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AiException("interrupted", e);
        }
    }
}
