package com.xie.opencode.core.chat;

public class ChatConversationRenameCommand {

    private String conversationId;

    private String title;

    public String getConversationId() {
        return this.conversationId;
    }

    public void setConversationId(String conversationId) {
        this.conversationId = conversationId;
    }

    public String getTitle() {
        return this.title;
    }

    public void setTitle(String title) {
        this.title = title;
    }
}
