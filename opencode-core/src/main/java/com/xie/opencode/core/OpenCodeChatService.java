package com.xie.opencode.core;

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
import com.xie.opencode.core.chat.ChatPreferencesCommand;
import com.xie.opencode.core.model.OpenCodeEvent;
import java.util.List;
import reactor.core.publisher.Flux;

public interface OpenCodeChatService {

    ChatBootstrapView bootstrap();

    List<ChatConversationSummaryView> listConversations();

    ChatConversationView createConversation(ChatConversationCreateCommand command);

    ChatConversationSummaryView renameConversation(ChatConversationRenameCommand command);

    ChatConversationSummaryView findConversationByTitle(String title);

    ChatConversationStatusView getConversationStatus(String conversationId);

    boolean isConversationFinished(String conversationId);

    default ChatConversationStatusView getSessionStatus(String sessionId) {
        return getConversationStatus(sessionId);
    }

    default boolean isSessionFinished(String sessionId) {
        return isConversationFinished(sessionId);
    }

    ChatConversationView getConversation(String conversationId);

    ChatConversationView pollConversation(String conversationId);

    default ChatConversationView getSession(String sessionId) {
        return getConversation(sessionId);
    }

    default ChatConversationView pollSession(String sessionId) {
        return pollConversation(sessionId);
    }

    void deleteConversation(String conversationId);

    default void deleteSession(String sessionId) {
        deleteConversation(sessionId);
    }

    ChatMessageAsyncView submitMessage(String conversationId, ChatMessageCommand command);

    ChatConversationView sendMessage(String conversationId, ChatMessageCommand command);

    ChatMessageAsyncView sendMessageAsync(String conversationId, ChatMessageCommand command);

    default ChatMessageAsyncView submitSessionMessage(String sessionId, ChatMessageCommand command) {
        return submitMessage(sessionId, command);
    }

    default ChatConversationView sendSessionMessage(String sessionId, ChatMessageCommand command) {
        return sendMessage(sessionId, command);
    }

    default ChatMessageAsyncView sendSessionMessageAsync(String sessionId, ChatMessageCommand command) {
        return sendMessageAsync(sessionId, command);
    }

    void abortConversation(String conversationId);

    default void abortSession(String sessionId) {
        abortConversation(sessionId);
    }

    Flux<OpenCodeEvent> streamConversation(String conversationId);

    default Flux<OpenCodeEvent> streamSession(String sessionId) {
        return streamConversation(sessionId);
    }

    ChatAuthView configureAuth(ChatAuthCommand command);

    ChatAuthRemovalView removeAuth(String providerId);

    ChatBootstrapView updatePreferences(ChatPreferencesCommand command);
}
