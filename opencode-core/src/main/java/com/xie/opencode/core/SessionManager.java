package com.xie.opencode.core;

import com.xie.opencode.core.model.CreateSessionRequest;
import com.xie.opencode.core.model.OpenCodeEvent;
import com.xie.opencode.core.model.SendMessageRequest;
import com.xie.opencode.core.model.SessionStatus;
import java.util.Map;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface SessionManager {

    String createSession(String title);

    String createSession(CreateSessionRequest request);

    Map<String, Object> sendMessage(String sessionId, String prompt);

    Map<String, Object> sendMessage(String sessionId, SendMessageRequest request);

    void sendMessageAsync(String sessionId, String prompt);

    void sendMessageAsync(String sessionId, SendMessageRequest request);

    Flux<OpenCodeEvent> streamEvents(String sessionId);

    Map<String, Object> getSession(String sessionId);

    SessionStatus getSessionStatus(String sessionId);

    boolean isSessionFinished(String sessionId);

    void deleteSession(String sessionId);

    Mono<String> runAndCollect(String prompt);

    Mono<String> runAndCollect(String title, String prompt);
}
