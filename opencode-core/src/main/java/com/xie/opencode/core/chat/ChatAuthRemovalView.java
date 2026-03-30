package com.xie.opencode.core.chat;

public class ChatAuthRemovalView {

    private String providerId;

    private boolean removed;

    public String getProviderId() {
        return this.providerId;
    }

    public void setProviderId(String providerId) {
        this.providerId = providerId;
    }

    public boolean isRemoved() {
        return this.removed;
    }

    public void setRemoved(boolean removed) {
        this.removed = removed;
    }
}
