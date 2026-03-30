package com.xie.opencode.autoconfigure.client;

import com.xie.opencode.core.OpenCodeClient;
import com.xie.opencode.core.exception.OpenCodeException;
import com.xie.opencode.core.model.CreateSessionRequest;
import com.xie.opencode.core.model.SendMessageRequest;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriBuilder;

public class DefaultOpenCodeClient implements OpenCodeClient {

    private final RestClient restClient;

    private final com.xie.opencode.autoconfigure.properties.OpenCodeProperties properties;

    public DefaultOpenCodeClient(RestClient restClient,
        com.xie.opencode.autoconfigure.properties.OpenCodeProperties properties) {
        this.restClient = restClient;
        this.properties = properties;
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> listSessions(Boolean rootsOnly, Integer limit, String search) {
        try {
            List<Map<String, Object>> body = this.restClient.get()
                .uri(uriBuilder -> {
                    uriBuilder.path("/session");
                    if (rootsOnly != null) {
                        uriBuilder.queryParam("roots", rootsOnly);
                    }
                    if (limit != null) {
                        uriBuilder.queryParam("limit", limit);
                    }
                    if (hasText(search)) {
                        uriBuilder.queryParam("search", search);
                    }
                    return scopedUri(uriBuilder);
                })
                .retrieve()
                .body(List.class);
            return body == null ? Collections.<Map<String, Object>>emptyList() : body;
        }
        catch (RuntimeException ex) {
            throw new OpenCodeException("Failed to list OpenCode sessions", ex);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> createSession(CreateSessionRequest request) {
        try {
            return this.restClient.post()
                .uri(uriBuilder -> scopedUri(uriBuilder.path("/session")))
                .body(request)
                .retrieve()
                .body(Map.class);
        }
        catch (RuntimeException ex) {
            throw new OpenCodeException("Failed to create OpenCode session", ex);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> listMessages(String sessionId, Integer limit) {
        try {
            List<Map<String, Object>> body = this.restClient.get()
                .uri(uriBuilder -> {
                    uriBuilder.path("/session/{id}/message");
                    if (limit != null) {
                        uriBuilder.queryParam("limit", limit);
                    }
                    return scopedUri(uriBuilder, sessionId);
                })
                .retrieve()
                .body(List.class);
            return body == null ? Collections.<Map<String, Object>>emptyList() : body;
        }
        catch (RuntimeException ex) {
            throw new OpenCodeException("Failed to load messages for OpenCode session " + sessionId, ex);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> sendMessage(String sessionId, SendMessageRequest request) {
        try {
            return this.restClient.post()
                .uri(uriBuilder -> scopedUri(uriBuilder.path("/session/{id}/message"), sessionId))
                .body(request)
                .retrieve()
                .body(Map.class);
        }
        catch (RuntimeException ex) {
            throw new OpenCodeException("Failed to send OpenCode message to session " + sessionId, ex);
        }
    }

    @Override
    public void sendMessageAsync(String sessionId, SendMessageRequest request) {
        try {
            this.restClient.post()
                .uri(uriBuilder -> scopedUri(uriBuilder.path("/session/{id}/prompt_async"), sessionId))
                .body(request)
                .retrieve()
                .toBodilessEntity();
        }
        catch (RuntimeException ex) {
            throw new OpenCodeException("Failed to asynchronously send OpenCode message to session " + sessionId, ex);
        }
    }

    @Override
    public void abortSession(String sessionId) {
        try {
            this.restClient.post()
                .uri(uriBuilder -> scopedUri(uriBuilder.path("/session/{id}/abort"), sessionId))
                .retrieve()
                .toBodilessEntity();
        }
        catch (RuntimeException ex) {
            throw new OpenCodeException("Failed to abort OpenCode session " + sessionId, ex);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> getSession(String sessionId) {
        try {
            return this.restClient.get()
                .uri(uriBuilder -> scopedUri(uriBuilder.path("/session/{id}"), sessionId))
                .retrieve()
                .body(Map.class);
        }
        catch (RuntimeException ex) {
            throw new OpenCodeException("Failed to load OpenCode session " + sessionId, ex);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> updateSessionTitle(String sessionId, String title) {
        try {
            Map<String, String> request = new LinkedHashMap<String, String>();
            request.put("title", title);
            Map<String, Object> body = this.restClient.patch()
                .uri(uriBuilder -> scopedUri(uriBuilder.path("/session/{id}"), sessionId))
                .body(request)
                .retrieve()
                .body(Map.class);
            return body == null ? Collections.<String, Object>emptyMap() : body;
        }
        catch (RuntimeException ex) {
            throw new OpenCodeException("Failed to update OpenCode session title for " + sessionId, ex);
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public Map<String, Object> updateProjectConfig(Map<String, Object> request) {
        try {
            Map<String, Object> body = this.restClient.patch()
                .uri(uriBuilder -> scopedUri(uriBuilder.path("/config")))
                .body(request)
                .retrieve()
                .body(Map.class);
            return body == null ? Collections.<String, Object>emptyMap() : body;
        }
        catch (RuntimeException ex) {
            throw new OpenCodeException("Failed to update OpenCode project config", ex);
        }
    }

    @Override
    public boolean setApiKey(String providerId, String apiKey) {
        try {
            Map<String, String> body = new LinkedHashMap<String, String>();
            body.put("type", "api");
            body.put("key", apiKey);
            Boolean result = this.restClient.put()
                .uri("/auth/{providerId}", providerId)
                .body(body)
                .retrieve()
                .body(Boolean.class);
            return Boolean.TRUE.equals(result);
        }
        catch (RuntimeException ex) {
            throw new OpenCodeException("Failed to configure OpenCode auth for provider " + providerId, ex);
        }
    }

    @Override
    public boolean removeApiKey(String providerId) {
        try {
            Boolean result = this.restClient.delete()
                .uri("/auth/{providerId}", providerId)
                .retrieve()
                .body(Boolean.class);
            return Boolean.TRUE.equals(result);
        }
        catch (RuntimeException ex) {
            throw new OpenCodeException("Failed to remove OpenCode auth for provider " + providerId, ex);
        }
    }

    @Override
    public void deleteSession(String sessionId) {
        try {
            this.restClient.delete()
                .uri(uriBuilder -> scopedUri(uriBuilder.path("/session/{id}"), sessionId))
                .retrieve()
                .toBodilessEntity();
        }
        catch (RuntimeException ex) {
            throw new OpenCodeException("Failed to delete OpenCode session " + sessionId, ex);
        }
    }

    private java.net.URI scopedUri(UriBuilder uriBuilder, Object... uriVariables) {
        if (hasText(this.properties.getDirectory())) {
            uriBuilder.queryParam("directory", this.properties.getDirectory());
        }
        if (hasText(this.properties.getWorkspace())) {
            uriBuilder.queryParam("workspace", this.properties.getWorkspace());
        }
        return uriBuilder.build(uriVariables);
    }

    private boolean hasText(String value) {
        return value != null && value.trim().length() > 0;
    }
}
