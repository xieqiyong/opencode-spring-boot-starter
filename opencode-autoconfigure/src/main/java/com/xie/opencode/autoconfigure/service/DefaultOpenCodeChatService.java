package com.xie.opencode.autoconfigure.service;

import com.xie.opencode.core.EventStreamAdapter;
import com.xie.opencode.core.OpenCodeChatService;
import com.xie.opencode.core.OpenCodeClient;
import com.xie.opencode.core.OpenCodeServerProbe;
import com.xie.opencode.core.chat.ChatAuthCommand;
import com.xie.opencode.core.chat.ChatAuthRemovalView;
import com.xie.opencode.core.chat.ChatAuthView;
import com.xie.opencode.core.chat.ChatBootstrapView;
import com.xie.opencode.core.chat.ChatConversationCreateCommand;
import com.xie.opencode.core.chat.ChatConversationRenameCommand;
import com.xie.opencode.core.chat.ChatConversationSummaryView;
import com.xie.opencode.core.chat.ChatConversationStatusView;
import com.xie.opencode.core.chat.ChatConversationView;
import com.xie.opencode.core.chat.ChatMessageAsyncView;
import com.xie.opencode.core.chat.ChatMessageCommand;
import com.xie.opencode.core.chat.ChatMessageView;
import com.xie.opencode.core.chat.ChatPreferencesCommand;
import com.xie.opencode.core.model.CreateSessionRequest;
import com.xie.opencode.core.model.ModelRef;
import com.xie.opencode.core.model.OpenCodeEvent;
import com.xie.opencode.core.model.OpenCodeServerStatus;
import com.xie.opencode.core.model.ProviderCatalog;
import com.xie.opencode.core.model.ProviderModelSummary;
import com.xie.opencode.core.model.ProviderSummary;
import com.xie.opencode.core.model.SendMessageRequest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import reactor.core.publisher.Flux;

public class DefaultOpenCodeChatService implements OpenCodeChatService {

    private static final int DEFAULT_CONVERSATION_LIMIT = 30;

    private static final int DEFAULT_MESSAGE_LIMIT = 200;

    private final OpenCodeClient openCodeClient;

    private final OpenCodeServerProbe serverProbe;

    private final EventStreamAdapter eventStreamAdapter;

    public DefaultOpenCodeChatService(OpenCodeClient openCodeClient, OpenCodeServerProbe serverProbe,
        EventStreamAdapter eventStreamAdapter) {
        this.openCodeClient = openCodeClient;
        this.serverProbe = serverProbe;
        this.eventStreamAdapter = eventStreamAdapter;
    }

    @Override
    public ChatBootstrapView bootstrap() {
        OpenCodeServerStatus status = this.serverProbe.inspect();
        ChatBootstrapView view = new ChatBootstrapView();
        view.setServer(status);
        view.setProviders(new ProviderCatalog());
        view.setConversations(Collections.<ChatConversationSummaryView>emptyList());
        if (!status.isReachable()) {
            return view;
        }
        ProviderCatalog providers = this.serverProbe.getProviderCatalog();
        Map<String, Object> projectConfig = this.serverProbe.getProjectConfig();
        view.setProviders(providers);
        view.setConversations(toConversationSummaries(this.openCodeClient.listSessions(Boolean.TRUE, DEFAULT_CONVERSATION_LIMIT, null)));
        populateSelections(view, projectConfig);
        applyFallbackSelection(view, providers);
        return view;
    }

    @Override
    public List<ChatConversationSummaryView> listConversations() {
        return toConversationSummaries(this.openCodeClient.listSessions(Boolean.TRUE, DEFAULT_CONVERSATION_LIMIT, null));
    }

    @Override
    public ChatConversationView createConversation(ChatConversationCreateCommand command) {
        String title = command == null ? null : command.getTitle();
        if (!hasText(title)) {
            title = "New chat";
        }
        Map<String, Object> created = this.openCodeClient.createSession(new CreateSessionRequest(title));
        String conversationId = stringValue(created.get("id"));
        if (!hasText(conversationId)) {
            throw new IllegalStateException("OpenCode did not return a conversation id");
        }
        return loadConversation(conversationId);
    }

    @Override
    public ChatConversationSummaryView renameConversation(ChatConversationRenameCommand command) {
        if (command == null) {
            throw new IllegalArgumentException("conversationId is required");
        }
        String conversationId = requireText(command.getConversationId(), "conversationId is required");
        String title = requireText(command.getTitle(), "title is required");
        Map<String, Object> updated = this.openCodeClient.updateSessionTitle(conversationId, title);
        if (updated.isEmpty()) {
            updated = this.openCodeClient.getSession(conversationId);
        }
        return toConversationSummary(updated);
    }

    @Override
    public ChatConversationSummaryView findConversationByTitle(String title) {
        String expectedTitle = requireText(title, "title is required");
        List<Map<String, Object>> sessions = this.openCodeClient.listSessions(Boolean.TRUE, DEFAULT_CONVERSATION_LIMIT, expectedTitle);
        ChatConversationSummaryView fuzzyMatch = null;
        for (Map<String, Object> session : sessions) {
            ChatConversationSummaryView summary = toConversationSummary(session);
            if (expectedTitle.equals(summary.getTitle())) {
                return summary;
            }
            if (fuzzyMatch == null && hasText(summary.getTitle()) && summary.getTitle().contains(expectedTitle)) {
                fuzzyMatch = summary;
            }
        }
        return fuzzyMatch;
    }

    @Override
    public ChatConversationStatusView getConversationStatus(String conversationId) {
        String id = requireText(conversationId, "conversationId is required");
        return toConversationStatus(id, this.openCodeClient.getSession(id));
    }

    @Override
    public boolean isConversationFinished(String conversationId) {
        return getConversationStatus(conversationId).isFinished();
    }

    @Override
    public ChatConversationView getConversation(String conversationId) {
        return loadConversation(requireText(conversationId, "conversationId is required"));
    }

    @Override
    public ChatConversationView pollConversation(String conversationId) {
        return getConversation(conversationId);
    }

    @Override
    public void deleteConversation(String conversationId) {
        this.openCodeClient.deleteSession(requireText(conversationId, "conversationId is required"));
    }

    @Override
    public ChatMessageAsyncView submitMessage(String conversationId, ChatMessageCommand command) {
        return sendMessageAsync(conversationId, command);
    }

    @Override
    public ChatConversationView sendMessage(String conversationId, ChatMessageCommand command) {
        validateMessageCommand(command);
        String id = requireText(conversationId, "conversationId is required");
        this.openCodeClient.sendMessage(id, buildSendMessageRequest(command));
        return loadConversation(id);
    }

    @Override
    public ChatMessageAsyncView sendMessageAsync(String conversationId, ChatMessageCommand command) {
        validateMessageCommand(command);
        String id = requireText(conversationId, "conversationId is required");
        this.openCodeClient.sendMessageAsync(id, buildSendMessageRequest(command));
        ChatMessageAsyncView view = new ChatMessageAsyncView();
        view.setAccepted(true);
        view.setConversationId(id);
        view.setPollAfterMillis(Long.valueOf(1200L));
        return view;
    }

    @Override
    public void abortConversation(String conversationId) {
        this.openCodeClient.abortSession(requireText(conversationId, "conversationId is required"));
    }

    @Override
    public Flux<OpenCodeEvent> streamConversation(String conversationId) {
        return this.eventStreamAdapter.stream(requireText(conversationId, "conversationId is required"))
            .takeUntil(this::isTerminalEvent);
    }

    @Override
    public ChatAuthView configureAuth(ChatAuthCommand command) {
        if (command == null || !hasText(command.getProviderId()) || !hasText(command.getApiKey())) {
            throw new IllegalArgumentException("providerId and apiKey are required");
        }
        String providerId = command.getProviderId().trim();
        boolean configured = this.openCodeClient.setApiKey(providerId, command.getApiKey().trim());
        ChatAuthView view = new ChatAuthView();
        view.setProviderId(providerId);
        view.setConfigured(configured);
        return view;
    }

    @Override
    public ChatAuthRemovalView removeAuth(String providerId) {
        String id = requireText(providerId, "providerId is required");
        boolean removed = this.openCodeClient.removeApiKey(id);
        ChatAuthRemovalView view = new ChatAuthRemovalView();
        view.setProviderId(id);
        view.setRemoved(removed);
        return view;
    }

    @Override
    public ChatBootstrapView updatePreferences(ChatPreferencesCommand command) {
        Map<String, Object> patch = buildConfigPatch(command);
        if (!patch.isEmpty()) {
            this.openCodeClient.updateProjectConfig(patch);
        }
        return bootstrap();
    }

    private ChatConversationView loadConversation(String conversationId) {
        Map<String, Object> session = this.openCodeClient.getSession(conversationId);
        List<Map<String, Object>> messages = this.openCodeClient.listMessages(conversationId, DEFAULT_MESSAGE_LIMIT);
        ChatConversationView view = new ChatConversationView();
        view.setConversation(toConversationSummary(session));
        view.setMessages(toMessageViews(messages));
        return view;
    }

    private void validateMessageCommand(ChatMessageCommand command) {
        if (command == null || !hasText(command.getContent())) {
            throw new IllegalArgumentException("content is required");
        }
    }

    private SendMessageRequest buildSendMessageRequest(ChatMessageCommand command) {
        validateModelSelection(command.getProviderId(), command.getModelId());
        SendMessageRequest request = SendMessageRequest.text(command.getContent().trim());
        if (hasText(command.getProviderId()) && hasText(command.getModelId())) {
            ModelRef model = new ModelRef();
            model.setProviderId(command.getProviderId().trim());
            model.setModelId(command.getModelId().trim());
            request.setModel(model);
        }
        if (hasText(command.getAgent())) {
            request.setAgent(command.getAgent().trim());
        }
        if (hasText(command.getSystem())) {
            request.setSystem(command.getSystem().trim());
        }
        if (hasText(command.getVariant())) {
            request.setVariant(command.getVariant().trim());
        }
        return request;
    }

    private Map<String, Object> buildConfigPatch(ChatPreferencesCommand command) {
        if (command == null) {
            return Collections.emptyMap();
        }
        validateConfigSelection(command);
        Map<String, Object> patch = new LinkedHashMap<String, Object>();
        if (hasText(command.getProviderId()) && hasText(command.getModelId())) {
            patch.put("model", command.getProviderId().trim() + "/" + command.getModelId().trim());
        }
        if (hasText(command.getDefaultAgent())) {
            patch.put("default_agent", command.getDefaultAgent().trim());
        }
        if (hasText(command.getUsername())) {
            patch.put("username", command.getUsername().trim());
        }
        if (hasText(command.getProviderId()) && hasText(command.getApiBaseUrl())) {
            Map<String, Object> providerEntry = new LinkedHashMap<String, Object>();
            providerEntry.put("api", command.getApiBaseUrl().trim());
            Map<String, Object> providers = new LinkedHashMap<String, Object>();
            providers.put(command.getProviderId().trim(), providerEntry);
            patch.put("provider", providers);
        }
        return patch;
    }

    private void validateConfigSelection(ChatPreferencesCommand command) {
        boolean hasProvider = hasText(command.getProviderId());
        boolean hasModel = hasText(command.getModelId());
        boolean hasApiBaseUrl = hasText(command.getApiBaseUrl());
        if (hasModel && !hasProvider) {
            throw new IllegalArgumentException("providerId is required when modelId is provided");
        }
        if (hasProvider && !hasModel && !hasApiBaseUrl) {
            throw new IllegalArgumentException("modelId is required when providerId is provided without apiBaseUrl");
        }
        if (!hasProvider && hasApiBaseUrl) {
            throw new IllegalArgumentException("providerId is required when apiBaseUrl is provided");
        }
    }

    private void populateSelections(ChatBootstrapView view, Map<String, Object> projectConfig) {
        String model = stringValue(projectConfig.get("model"));
        String[] selectedModel = splitModel(model);
        view.setSelectedProviderId(selectedModel[0]);
        view.setSelectedModelId(selectedModel[1]);
        view.setDefaultAgent(stringValue(projectConfig.get("default_agent")));
        view.setUsername(stringValue(projectConfig.get("username")));
        view.setProviderApis(readProviderApis(projectConfig.get("provider")));
    }

    private void applyFallbackSelection(ChatBootstrapView view, ProviderCatalog providers) {
        if (hasText(view.getSelectedProviderId()) && hasText(view.getSelectedModelId())) {
            return;
        }
        ProviderSummary provider = findPreferredProvider(providers);
        if (provider == null) {
            return;
        }
        if (!hasText(view.getSelectedProviderId())) {
            view.setSelectedProviderId(provider.getId());
        }
        if (!hasText(view.getSelectedModelId())) {
            ProviderModelSummary model = findPreferredModel(provider, providers.getDefaults().get(provider.getId()));
            if (model != null) {
                view.setSelectedModelId(model.getId());
            }
        }
    }

    private List<ChatConversationSummaryView> toConversationSummaries(List<Map<String, Object>> sessions) {
        List<ChatConversationSummaryView> result = new ArrayList<ChatConversationSummaryView>();
        for (Map<String, Object> session : sessions) {
            result.add(toConversationSummary(session));
        }
        return result;
    }

    private ChatConversationSummaryView toConversationSummary(Map<String, Object> session) {
        Map<String, Object> source = session == null ? Collections.<String, Object>emptyMap() : session;
        Map<String, Object> time = mapValue(source.get("time"));
        ChatConversationSummaryView view = new ChatConversationSummaryView();
        view.setId(stringValue(source.get("id")));
        view.setTitle(defaultIfBlank(stringValue(source.get("title")), "New chat"));
        view.setDirectory(stringValue(source.get("directory")));
        view.setCreatedAt(longValue(firstValue(time, "created", "start")));
        view.setUpdatedAt(longValue(firstValue(time, "updated", "end", "start")));
        return view;
    }

    private ChatConversationStatusView toConversationStatus(String conversationId, Map<String, Object> session) {
        Map<String, Object> source = session == null ? Collections.<String, Object>emptyMap() : session;
        Map<String, Object> time = mapValue(source.get("time"));
        Map<String, Object> status = mapValue(source.get("status"));
        Map<String, Object> state = mapValue(source.get("state"));
        Map<String, Object> info = mapValue(source.get("info"));

        String error = firstNonBlank(
            extractError(source.get("error")),
            extractError(status.get("error")),
            extractError(state.get("error")),
            extractError(info.get("error"))
        );
        String rawStatus = firstNonBlank(
            stringValue(status.get("type")),
            stringValue(status.get("status")),
            stringValue(state.get("type")),
            stringValue(state.get("status")),
            stringValue(source.get("status")),
            stringValue(source.get("state")),
            stringValue(info.get("status"))
        );
        String normalizedStatus = normalizeConversationStatus(rawStatus, error, time);
        boolean finished = isTerminalStatus(normalizedStatus)
            || hasText(error)
            || firstValue(time, "end", "completed", "closed") != null;

        ChatConversationStatusView view = new ChatConversationStatusView();
        view.setConversationId(conversationId);
        view.setFinished(finished);
        view.setStatus(normalizedStatus);
        view.setFinishReason(resolveFinishReason(normalizedStatus, error, time));
        view.setError(error);
        view.setUpdatedAt(longValue(firstValue(time, "updated", "end", "completed", "start")));
        view.setCompletedAt(longValue(firstValue(time, "end", "completed", "closed")));
        return view;
    }

    private List<ChatMessageView> toMessageViews(List<Map<String, Object>> messages) {
        List<ChatMessageView> result = new ArrayList<ChatMessageView>();
        for (Map<String, Object> item : messages) {
            Map<String, Object> source = item == null ? Collections.<String, Object>emptyMap() : item;
            Map<String, Object> info = mapValue(source.get("info"));
            Map<String, Object> time = mapValue(info.get("time"));
            Map<String, Object> model = mapValue(info.get("model"));

            ChatMessageView view = new ChatMessageView();
            view.setId(stringValue(info.get("id")));
            view.setRole(defaultIfBlank(stringValue(info.get("role")), "assistant"));
            view.setCreatedAt(longValue(firstValue(time, "start", "created", "updated", "end")));
            view.setAgent(stringValue(info.get("agent")));
            view.setProviderId(firstNonBlank(stringValue(info.get("providerID")), stringValue(model.get("providerID"))));
            view.setModelId(firstNonBlank(stringValue(info.get("modelID")), stringValue(model.get("modelID"))));
            view.setError(extractError(info.get("error")));
            view.setContent(defaultIfBlank(extractText(source.get("parts")), view.getError()));
            view.setReasoningContent(extractTrace(source.get("parts")));
            result.add(view);
        }
        return result;
    }

    private Map<String, String> readProviderApis(Object value) {
        Map<String, String> result = new LinkedHashMap<String, String>();
        Map<String, Object> providers = mapValue(value);
        for (Map.Entry<String, Object> entry : providers.entrySet()) {
            Map<String, Object> provider = mapValue(entry.getValue());
            String api = stringValue(provider.get("api"));
            if (hasText(api)) {
                result.put(entry.getKey(), api);
            }
        }
        return result;
    }

    private ProviderSummary findPreferredProvider(ProviderCatalog catalog) {
        if (catalog == null || catalog.getProviders() == null || catalog.getProviders().isEmpty()) {
            return null;
        }
        ProviderSummary opencode = findProviderById(catalog.getProviders(), "opencode");
        if (opencode != null) {
            return opencode;
        }
        for (ProviderSummary provider : catalog.getProviders()) {
            if (provider != null && provider.getModels() != null) {
                for (ProviderModelSummary model : provider.getModels()) {
                    if (model != null && model.isFree()) {
                        return provider;
                    }
                }
            }
        }
        return catalog.getProviders().get(0);
    }

    private ProviderSummary findProviderById(List<ProviderSummary> providers, String id) {
        for (ProviderSummary provider : providers) {
            if (provider != null && id.equals(provider.getId())) {
                return provider;
            }
        }
        return null;
    }

    private ProviderModelSummary findPreferredModel(ProviderSummary provider, String defaultModelId) {
        if (provider == null || provider.getModels() == null || provider.getModels().isEmpty()) {
            return null;
        }
        for (ProviderModelSummary model : provider.getModels()) {
            if (model != null && model.isFree()) {
                return model;
            }
        }
        for (ProviderModelSummary model : provider.getModels()) {
            if (model != null && defaultModelId != null && defaultModelId.equals(model.getId())) {
                return model;
            }
        }
        return provider.getModels().get(0);
    }

    @SuppressWarnings("unchecked")
    private String extractText(Object partsValue) {
        return extractPartText(partsValue, "text");
    }

    @SuppressWarnings("unchecked")
    private String extractTrace(Object partsValue) {
        if (!(partsValue instanceof List)) {
            return null;
        }
        List<Object> parts = (List<Object>) partsValue;
        StringBuilder builder = new StringBuilder();
        for (Object partValue : parts) {
            if (!(partValue instanceof Map)) {
                continue;
            }
            Map<String, Object> part = (Map<String, Object>) partValue;
            appendTraceBlock(builder, part);
        }
        return builder.length() == 0 ? null : builder.toString();
    }

    @SuppressWarnings("unchecked")
    private String extractPartText(Object partsValue, String expectedType) {
        if (!(partsValue instanceof List)) {
            return null;
        }
        List<Object> parts = (List<Object>) partsValue;
        StringBuilder builder = new StringBuilder();
        for (Object partValue : parts) {
            if (!(partValue instanceof Map)) {
                continue;
            }
            Map<String, Object> part = (Map<String, Object>) partValue;
            String partType = stringValue(part.get("type"));
            if (!matchesPartType(partType, expectedType)) {
                continue;
            }
            String text = stringValue(part.get("text"));
            if (!hasText(text)) {
                continue;
            }
            if (builder.length() > 0) {
                builder.append(System.lineSeparator()).append(System.lineSeparator());
            }
            builder.append(text.trim());
        }
        return builder.toString();
    }

    private void appendTraceBlock(StringBuilder builder, Map<String, Object> part) {
        String partType = stringValue(part.get("type"));
        if (matchesPartType(partType, "reasoning")) {
            String text = stringValue(part.get("text"));
            if (hasText(text)) {
                appendTraceSection(builder, "Thinking", text.trim());
            }
            return;
        }
        if (!"tool".equals(partType)) {
            return;
        }
        String toolLine = formatToolTrace(part);
        if (hasText(toolLine)) {
            appendTraceSection(builder, null, toolLine);
        }
    }

    private void appendTraceSection(StringBuilder builder, String label, String content) {
        if (!hasText(content)) {
            return;
        }
        if (builder.length() > 0) {
            builder.append(System.lineSeparator()).append(System.lineSeparator());
        }
        if (hasText(label)) {
            builder.append(label).append(": ");
        }
        builder.append(content);
    }

    private String formatToolTrace(Map<String, Object> part) {
        String toolName = stringValue(part.get("tool"));
        Map<String, Object> state = mapValue(part.get("state"));
        Map<String, Object> input = mapValue(state.get("input"));
        String detail = firstNonBlank(
            stringValue(input.get("filePath")),
            stringValue(input.get("command")),
            stringValue(input.get("pattern")),
            stringValue(input.get("path")),
            stringValue(input.get("description")),
            stringValue(state.get("title")),
            stringValue(state.get("description"))
        );
        StringBuilder builder = new StringBuilder();
        builder.append("-> ");
        builder.append(formatToolName(toolName));
        if (hasText(detail)) {
            builder.append(" `").append(normalizeInlineText(detail)).append("`");
        }
        return builder.toString();
    }

    private String formatToolName(String toolName) {
        if (!hasText(toolName)) {
            return "Tool";
        }
        String value = toolName.trim();
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private String normalizeInlineText(String value) {
        return value == null ? null : value.replace('\r', ' ').replace('\n', ' ').trim();
    }

    private boolean matchesPartType(String actualType, String expectedType) {
        if (expectedType.equals(actualType)) {
            return true;
        }
        if (!"reasoning".equals(expectedType)) {
            return false;
        }
        return "reasoning_content".equals(actualType)
            || "reasoning-content".equals(actualType)
            || "reasoning_details".equals(actualType)
            || "reasoning-details".equals(actualType);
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

    @SuppressWarnings("unchecked")
    private Map<String, Object> mapValue(Object value) {
        if (value instanceof Map) {
            return (Map<String, Object>) value;
        }
        return Collections.emptyMap();
    }

    private String[] splitModel(String value) {
        String[] result = new String[] {null, null};
        if (!hasText(value)) {
            return result;
        }
        int index = value.indexOf('/');
        if (index < 0 || index == value.length() - 1) {
            return result;
        }
        result[0] = value.substring(0, index);
        result[1] = value.substring(index + 1);
        return result;
    }

    private void validateModelSelection(String providerId, String modelId) {
        boolean hasProvider = hasText(providerId);
        boolean hasModel = hasText(modelId);
        if (hasProvider != hasModel) {
            throw new IllegalArgumentException("providerId and modelId must be provided together");
        }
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

    private Long longValue(Object value) {
        if (value instanceof Number) {
            return Long.valueOf(((Number) value).longValue());
        }
        if (value instanceof String) {
            try {
                return Long.valueOf(Long.parseLong((String) value));
            }
            catch (NumberFormatException ex) {
                return null;
            }
        }
        return null;
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String defaultIfBlank(String value, String fallback) {
        return hasText(value) ? value : fallback;
    }

    private boolean hasText(String value) {
        return value != null && value.trim().length() > 0;
    }

    private String requireText(String value, String message) {
        if (!hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private boolean isTerminalEvent(OpenCodeEvent event) {
        if (event == null || !hasText(event.getType())) {
            return false;
        }
        if ("session.idle".equals(event.getType())) {
            return true;
        }
        if ("error".equals(event.getType()) || "session.error".equals(event.getType())) {
            return true;
        }
        if (!"session.status".equals(event.getType())) {
            return false;
        }
        Map<String, Object> status = mapValue(event.getProperties().get("status"));
        String statusType = firstNonBlank(stringValue(status.get("type")), stringValue(event.getProperties().get("type")));
        return isTerminalStatus(normalizeConversationStatus(statusType, null, Collections.<String, Object>emptyMap()));
    }

    private String normalizeConversationStatus(String value, String error, Map<String, Object> time) {
        String normalized = value == null ? null : value.trim().toLowerCase();
        if (hasText(error)) {
            return "error";
        }
        if ("session.idle".equals(normalized) || "idle".equals(normalized)) {
            return "idle";
        }
        if ("done".equals(normalized) || "completed".equals(normalized) || "complete".equals(normalized)) {
            return "completed";
        }
        if ("closed".equals(normalized)) {
            return "closed";
        }
        if ("error".equals(normalized) || "failed".equals(normalized)) {
            return "error";
        }
        if ("running".equals(normalized) || "processing".equals(normalized) || "busy".equals(normalized)) {
            return "processing";
        }
        if ("active".equals(normalized) || "pending".equals(normalized)) {
            return normalized;
        }
        if (firstValue(time, "end", "completed", "closed") != null) {
            return "completed";
        }
        return hasText(normalized) ? normalized : "active";
    }

    private boolean isTerminalStatus(String value) {
        return "idle".equals(value)
            || "completed".equals(value)
            || "closed".equals(value)
            || "error".equals(value);
    }

    private String resolveFinishReason(String status, String error, Map<String, Object> time) {
        if (hasText(error)) {
            return "session.error";
        }
        if ("idle".equals(status)) {
            return "session.idle";
        }
        if ("closed".equals(status)) {
            return "session.closed";
        }
        if ("completed".equals(status) && firstValue(time, "end", "completed", "closed") != null) {
            return "session.completed";
        }
        if ("error".equals(status)) {
            return "session.error";
        }
        return null;
    }
}
