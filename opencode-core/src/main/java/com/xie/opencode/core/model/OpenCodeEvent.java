package com.xie.opencode.core.model;

import java.util.LinkedHashMap;
import java.util.Map;

public class OpenCodeEvent {

    private String type;

    private String content;

    private String sessionId;

    private String messageId;

    private String partId;

    private String field;

    private String delta;

    private Map<String, Object> properties = new LinkedHashMap<String, Object>();

    private Map<String, Object> attributes = new LinkedHashMap<String, Object>();

    public String getType() {
        return this.type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getContent() {
        return this.content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getSessionId() {
        return this.sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getMessageId() {
        return this.messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public String getPartId() {
        return this.partId;
    }

    public void setPartId(String partId) {
        this.partId = partId;
    }

    public String getField() {
        return this.field;
    }

    public void setField(String field) {
        this.field = field;
    }

    public String getDelta() {
        return this.delta;
    }

    public void setDelta(String delta) {
        this.delta = delta;
    }

    public Map<String, Object> getProperties() {
        return this.properties;
    }

    public void setProperties(Map<String, Object> properties) {
        this.properties = properties;
    }

    public Map<String, Object> getAttributes() {
        return this.attributes;
    }

    public void setAttributes(Map<String, Object> attributes) {
        this.attributes = attributes;
    }
}
