package com.xie.opencode.core.model;

public enum SessionStatus {

    ACTIVE,
    PROCESSING,
    IDLE,
    CLOSED,
    ERROR,
    UNKNOWN;

    public static SessionStatus fromValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            return UNKNOWN;
        }
        String normalized = value.trim().toUpperCase();
        if ("SESSION.IDLE".equals(normalized) || "IDLE".equals(normalized)
            || "DONE".equals(normalized) || "COMPLETED".equals(normalized) || "COMPLETE".equals(normalized)) {
            return IDLE;
        }
        if ("RUNNING".equals(normalized) || "PROCESSING".equals(normalized) || "BUSY".equals(normalized)) {
            return PROCESSING;
        }
        if ("RETRY".equals(normalized)) {
            return PROCESSING;
        }
        if ("ERROR".equals(normalized) || "FAILED".equals(normalized)) {
            return ERROR;
        }
        if ("ACTIVE".equals(normalized) || "OPEN".equals(normalized) || "READY".equals(normalized) || "PENDING".equals(normalized)) {
            return ACTIVE;
        }
        try {
            return SessionStatus.valueOf(normalized);
        }
        catch (IllegalArgumentException ex) {
            return UNKNOWN;
        }
    }
}
