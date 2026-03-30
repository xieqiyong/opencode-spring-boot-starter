package com.xie.opencode.core.model;

public enum EventType {

    ASSISTANT,
    TOOL_USE,
    TOOL_RESULT,
    DONE,
    ERROR,
    UNKNOWN;

    public static EventType fromValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            return UNKNOWN;
        }
        String normalized = value.trim().replace('-', '_').toUpperCase();
        try {
            return EventType.valueOf(normalized);
        }
        catch (IllegalArgumentException ex) {
            return UNKNOWN;
        }
    }
}
