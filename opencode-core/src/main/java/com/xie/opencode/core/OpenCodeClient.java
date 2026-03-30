package com.xie.opencode.core;

import com.xie.opencode.core.model.CreateSessionRequest;
import com.xie.opencode.core.model.SendMessageRequest;
import java.util.List;
import java.util.Map;

public interface OpenCodeClient {

    List<Map<String, Object>> listSessions(Boolean rootsOnly, Integer limit, String search);

    Map<String, Object> createSession(CreateSessionRequest request);

    List<Map<String, Object>> listMessages(String sessionId, Integer limit);

    Map<String, Object> sendMessage(String sessionId, SendMessageRequest request);

    void sendMessageAsync(String sessionId, SendMessageRequest request);

    void abortSession(String sessionId);

    Map<String, Object> getSession(String sessionId);

    Map<String, Object> updateSessionTitle(String sessionId, String title);

    void deleteSession(String sessionId);

    Map<String, Object> updateProjectConfig(Map<String, Object> request);

    boolean setApiKey(String providerId, String apiKey);

    boolean removeApiKey(String providerId);
}
