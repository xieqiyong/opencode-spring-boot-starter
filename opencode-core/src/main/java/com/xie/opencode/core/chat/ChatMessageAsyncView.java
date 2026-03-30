package com.xie.opencode.core.chat;

public class ChatMessageAsyncView {

    private boolean accepted;

    private String conversationId;

    private Long pollAfterMillis;

    public boolean isAccepted() {
        return this.accepted;
    }

    public void setAccepted(boolean accepted) {
        this.accepted = accepted;
    }

    public String getConversationId() {
        return this.conversationId;
    }

    public void setConversationId(String conversationId) {
        this.conversationId = conversationId;
    }

    public Long getPollAfterMillis() {
        return this.pollAfterMillis;
    }

    public void setPollAfterMillis(Long pollAfterMillis) {
        this.pollAfterMillis = pollAfterMillis;
    }
}
