package com.xie.opencode.autoconfigure.client;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xie.opencode.core.EventStreamAdapter;
import com.xie.opencode.core.exception.OpenCodeException;
import com.xie.opencode.core.model.OpenCodeEvent;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

public class DefaultEventStreamAdapter implements EventStreamAdapter {

    private static final ParameterizedTypeReference<ServerSentEvent<String>> SSE_TYPE =
        new ParameterizedTypeReference<ServerSentEvent<String>>() {
        };

    private static final TypeReference<LinkedHashMap<String, Object>> MAP_TYPE =
        new TypeReference<LinkedHashMap<String, Object>>() {
        };

    private final WebClient webClient;

    private final ObjectMapper objectMapper;

    private final com.xie.opencode.autoconfigure.properties.OpenCodeProperties properties;

    public DefaultEventStreamAdapter(WebClient webClient, ObjectMapper objectMapper,
        com.xie.opencode.autoconfigure.properties.OpenCodeProperties properties) {
        this.webClient = webClient;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @Override
    public Flux<OpenCodeEvent> stream(String sessionId) {
        return this.webClient.get()
            .uri(uriBuilder -> scopedEventUri(uriBuilder))
            .accept(MediaType.TEXT_EVENT_STREAM)
            .retrieve()
            .bodyToFlux(SSE_TYPE)
            .map(serverSentEvent -> toEvent(serverSentEvent, sessionId))
            .filter(event -> event != null)
            .filter(event -> !hasText(sessionId) || !hasText(event.getSessionId()) || sessionId.equals(event.getSessionId()));
    }

    private java.net.URI scopedEventUri(org.springframework.web.util.UriBuilder uriBuilder) {
        uriBuilder.path("/event");
        if (hasText(this.properties.getDirectory())) {
            uriBuilder.queryParam("directory", this.properties.getDirectory());
        }
        if (hasText(this.properties.getWorkspace())) {
            uriBuilder.queryParam("workspace", this.properties.getWorkspace());
        }
        return uriBuilder.build();
    }

    private OpenCodeEvent toEvent(ServerSentEvent<String> serverSentEvent, String sessionId) {
        String payload = serverSentEvent.data();
        if (payload == null || payload.trim().length() == 0) {
            return null;
        }
        try {
            Map<String, Object> data = this.objectMapper.readValue(payload, MAP_TYPE);
            Map<String, Object> properties = mapValue(data.get("properties"));
            OpenCodeEvent event = new OpenCodeEvent();
            event.setType(stringValue(data.get("type")));
            event.setProperties(properties);
            event.setSessionId(hasText(extractSessionId(properties)) ? extractSessionId(properties) : sessionId);
            event.setMessageId(firstText(properties, "messageID", "messageId"));
            event.setPartId(firstText(properties, "partID", "partId"));
            event.setField(firstText(properties, "field"));
            event.setDelta(firstText(properties, "delta"));
            event.setContent(extractContent(properties));
            event.setAttributes(data);
            return event;
        }
        catch (IOException ex) {
            throw new OpenCodeException("Failed to parse OpenCode SSE payload: " + payload, ex);
        }
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> mapValue(Object value) {
        if (value instanceof Map) {
            return (Map<String, Object>) value;
        }
        return new LinkedHashMap<String, Object>();
    }

    private String extractSessionId(Map<String, Object> properties) {
        String sessionId = firstText(properties, "sessionID", "sessionId");
        if (sessionId != null) {
            return sessionId;
        }
        Map<String, Object> info = mapValue(properties.get("info"));
        sessionId = firstText(info, "sessionID", "sessionId");
        if (sessionId != null) {
            return sessionId;
        }
        if (hasText(firstText(properties, "type"))) {
            return firstText(info, "id");
        }
        Map<String, Object> part = mapValue(properties.get("part"));
        return firstText(part, "sessionID", "sessionId");
    }

    private String extractContent(Map<String, Object> properties) {
        String delta = firstText(properties, "delta");
        if (delta != null) {
            return delta;
        }
        Map<String, Object> part = mapValue(properties.get("part"));
        String text = firstText(part, "text");
        if (text != null) {
            return text;
        }
        Map<String, Object> info = mapValue(properties.get("info"));
        return firstText(info, "title");
    }

    private String firstText(Map<String, Object> source, String... keys) {
        for (String key : keys) {
            String value = stringValue(source.get(key));
            if (hasText(value)) {
                return value;
            }
        }
        return null;
    }

    private boolean hasText(String value) {
        return value != null && value.trim().length() > 0;
    }
}
