package com.xie.opencode.autoconfigure.service;

import com.xie.opencode.core.EventStreamAdapter;
import com.xie.opencode.core.OpenCodeClient;
import com.xie.opencode.core.SessionManager;
import com.xie.opencode.core.model.CreateSessionRequest;
import com.xie.opencode.core.model.OpenCodeEvent;
import com.xie.opencode.core.model.SendMessageRequest;
import com.xie.opencode.core.model.SessionStatus;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public class DefaultSessionManager implements SessionManager {

    private final OpenCodeClient openCodeClient;

    private final EventStreamAdapter eventStreamAdapter;

    public DefaultSessionManager(OpenCodeClient openCodeClient, EventStreamAdapter eventStreamAdapter) {
        this.openCodeClient = openCodeClient;
        this.eventStreamAdapter = eventStreamAdapter;
    }

    @Override
    public String createSession(String title) {
        return createSession(new CreateSessionRequest(title));
    }

    @Override
    public String createSession(CreateSessionRequest request) {
        Map<String, Object> session = this.openCodeClient.createSession(request);
        return stringValue(session == null ? null : session.get("id"));
    }

    @Override
    public Map<String, Object> sendMessage(String sessionId, String prompt) {
        return sendMessage(sessionId, SendMessageRequest.text(prompt));
    }

    @Override
    public Map<String, Object> sendMessage(String sessionId, SendMessageRequest request) {
        return this.openCodeClient.sendMessage(sessionId, request);
    }

    @Override
    public void sendMessageAsync(String sessionId, String prompt) {
        sendMessageAsync(sessionId, SendMessageRequest.text(prompt));
    }

    @Override
    public void sendMessageAsync(String sessionId, SendMessageRequest request) {
        this.openCodeClient.sendMessageAsync(sessionId, request);
    }

    @Override
    public Flux<OpenCodeEvent> streamEvents(String sessionId) {
        return this.eventStreamAdapter.stream(sessionId);
    }

    @Override
    public Map<String, Object> getSession(String sessionId) {
        return this.openCodeClient.getSession(sessionId);
    }

    @Override
    public SessionStatus getSessionStatus(String sessionId) {
        Map<String, Object> session = this.openCodeClient.getSession(sessionId);
        List<Map<String, Object>> messages = loadMessages(sessionId);
        return resolveSessionStatus(session, messages);
    }

    @Override
    public boolean isSessionFinished(String sessionId) {
        SessionStatus status = getSessionStatus(sessionId);
        return SessionStatus.IDLE == status
            || SessionStatus.CLOSED == status
            || SessionStatus.ERROR == status;
    }

    @Override
    public void deleteSession(String sessionId) {
        this.openCodeClient.deleteSession(sessionId);
    }

    @Override
    public Mono<String> runAndCollect(String prompt) {
        return runAndCollect("default", prompt);
    }

    @Override
    public Mono<String> runAndCollect(String title, String prompt) {
        return Mono.fromCallable(() -> createSession(title))
            .flatMap(sessionId -> collectPromptResult(sessionId, prompt)
                .doFinally(signalType -> deleteQuietly(sessionId)));
    }

    private Mono<String> collectPromptResult(String sessionId, String prompt) {
        return Mono.fromCallable(() -> sendMessage(sessionId, prompt))
            .map(this::extractText);
    }

    @SuppressWarnings("unchecked")
    private String extractText(Map<String, Object> message) {
        if (message == null) {
            return "";
        }
        Object value = message.get("parts");
        if (!(value instanceof List)) {
            return "";
        }
        List<Object> parts = (List<Object>) value;
        List<String> texts = new ArrayList<String>();
        for (Object part : parts) {
            if (!(part instanceof Map)) {
                continue;
            }
            Map<String, Object> source = (Map<String, Object>) part;
            if (!"text".equals(String.valueOf(source.get("type")))) {
                continue;
            }
            String text = stringValue(source.get("text"));
            if (text != null && text.trim().length() > 0) {
                texts.add(text);
            }
        }
        return joinContents(texts);
    }

    private String joinContents(List<String> parts) {
        StringBuilder builder = new StringBuilder();
        for (String part : parts) {
            if (part == null || part.trim().length() == 0) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(System.lineSeparator());
            }
            builder.append(part);
        }
        return builder.toString();
    }

    private void deleteQuietly(String sessionId) {
        try {
            deleteSession(sessionId);
        }
        catch (RuntimeException ex) {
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
        return Collections.emptyMap();
    }

    private List<Map<String, Object>> loadMessages(String sessionId) {
        try {
            return this.openCodeClient.listMessages(sessionId, Integer.valueOf(20));
        }
        catch (RuntimeException ex) {
            return Collections.emptyList();
        }
    }

    private SessionStatus resolveSessionStatus(Map<String, Object> session, List<Map<String, Object>> messages) {
        Map<String, Object> source = session == null ? Collections.<String, Object>emptyMap() : session;
        Map<String, Object> time = mapValue(source.get("time"));
        Map<String, Object> status = mapValue(source.get("status"));
        Map<String, Object> state = mapValue(source.get("state"));
        Map<String, Object> info = mapValue(source.get("info"));
        if (hasText(firstNonBlank(
            extractError(source.get("error")),
            extractError(status.get("error")),
            extractError(state.get("error")),
            extractError(info.get("error"))
        ))) {
            return SessionStatus.ERROR;
        }
        String rawStatus = firstNonBlank(
            stringValue(status.get("type")),
            stringValue(status.get("status")),
            stringValue(state.get("type")),
            stringValue(state.get("status")),
            stringValue(source.get("status")),
            stringValue(source.get("state")),
            stringValue(info.get("status"))
        );
        SessionStatus resolved = SessionStatus.fromValue(rawStatus);
        if (resolved != SessionStatus.UNKNOWN) {
            return resolved;
        }
        SessionStatus messageStatus = resolveMessageStatus(messages);
        if (messageStatus != SessionStatus.UNKNOWN) {
            return messageStatus;
        }
        if (firstValue(time, "end", "completed", "closed") != null) {
            return SessionStatus.IDLE;
        }
        return SessionStatus.ACTIVE;
    }

    private SessionStatus resolveMessageStatus(List<Map<String, Object>> messages) {
        if (messages == null || messages.isEmpty()) {
            return SessionStatus.UNKNOWN;
        }
        Map<String, Object> latestUser = null;
        Map<String, Object> latestAssistant = null;
        for (Map<String, Object> message : messages) {
            Map<String, Object> info = mapValue(message == null ? null : message.get("info"));
            String role = stringValue(info.get("role"));
            if ("user".equals(role)) {
                latestUser = message;
            }
            if ("assistant".equals(role)) {
                latestAssistant = message;
            }
        }
        if (latestUser != null) {
            String latestUserId = stringValue(mapValue(latestUser.get("info")).get("id"));
            Map<String, Object> matchedAssistant = findAssistantForParent(messages, latestUserId);
            if (matchedAssistant == null) {
                return SessionStatus.PROCESSING;
            }
            return resolveAssistantStatus(matchedAssistant);
        }
        if (latestAssistant != null) {
            return resolveAssistantStatus(latestAssistant);
        }
        return SessionStatus.UNKNOWN;
    }

    private Map<String, Object> findAssistantForParent(List<Map<String, Object>> messages, String parentId) {
        if (!hasText(parentId)) {
            return null;
        }
        Map<String, Object> matchedAssistant = null;
        for (Map<String, Object> message : messages) {
            Map<String, Object> info = mapValue(message == null ? null : message.get("info"));
            String role = stringValue(info.get("role"));
            if (!"assistant".equals(role)) {
                continue;
            }
            if (!parentId.equals(stringValue(info.get("parentID")))) {
                continue;
            }
            matchedAssistant = message;
        }
        return matchedAssistant;
    }

    private SessionStatus resolveAssistantStatus(Map<String, Object> assistantMessage) {
        Map<String, Object> source = assistantMessage == null
            ? Collections.<String, Object>emptyMap()
            : assistantMessage;
        Map<String, Object> info = mapValue(source.get("info"));
        if (hasText(extractError(info.get("error")))) {
            return SessionStatus.ERROR;
        }
        if (isAssistantCompleted(info, source.get("parts"))) {
            return SessionStatus.IDLE;
        }
        return SessionStatus.PROCESSING;
    }

    private boolean isAssistantCompleted(Map<String, Object> info, Object partsValue) {
        Map<String, Object> time = mapValue(info.get("time"));
        if (firstValue(time, "completed", "end", "closed") != null) {
            return true;
        }
        if (hasText(stringValue(info.get("finish")))) {
            return true;
        }
        return hasStepFinishPart(partsValue);
    }

    @SuppressWarnings("unchecked")
    private boolean hasStepFinishPart(Object partsValue) {
        if (!(partsValue instanceof List)) {
            return false;
        }
        List<Object> parts = (List<Object>) partsValue;
        for (Object partValue : parts) {
            if (!(partValue instanceof Map)) {
                continue;
            }
            Map<String, Object> part = (Map<String, Object>) partValue;
            String type = stringValue(part.get("type"));
            if ("step-finish".equals(type) || "step_finish".equals(type)) {
                return true;
            }
        }
        return false;
    }

    private String extractError(Object value) {
        Map<String, Object> error = mapValue(value);
        String message = stringValue(error.get("message"));
        if (hasText(message)) {
            return message;
        }
        Map<String, Object> data = mapValue(error.get("data"));
        return stringValue(firstValue(data, "message", "reason"));
    }

    private Object firstValue(Map<String, Object> source, String... keys) {
        for (String key : keys) {
            if (source.containsKey(key)) {
                return source.get(key);
            }
        }
        return null;
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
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
