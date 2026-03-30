package com.xie.opencode.core.model;

public class MessagePart {

    private String type;

    private String text;

    public MessagePart() {
    }

    public MessagePart(String type, String text) {
        this.type = type;
        this.text = text;
    }

    public String getType() {
        return this.type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getText() {
        return this.text;
    }

    public void setText(String text) {
        this.text = text;
    }
}
