package com.xie.opencode.core.model;

public class OpenCodeServerStatus {

    private String baseUrl;

    private boolean reachable;

    private boolean healthy;

    private String version;

    private boolean configured;

    private boolean globalConfigPresent;

    private boolean projectConfigPresent;

    private int providerCount;

    private int defaultModelCount;

    private String username;

    private String directory;

    private String workspace;

    public String getBaseUrl() {
        return this.baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public boolean isReachable() {
        return this.reachable;
    }

    public void setReachable(boolean reachable) {
        this.reachable = reachable;
    }

    public boolean isHealthy() {
        return this.healthy;
    }

    public void setHealthy(boolean healthy) {
        this.healthy = healthy;
    }

    public String getVersion() {
        return this.version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public boolean isConfigured() {
        return this.configured;
    }

    public void setConfigured(boolean configured) {
        this.configured = configured;
    }

    public boolean isGlobalConfigPresent() {
        return this.globalConfigPresent;
    }

    public void setGlobalConfigPresent(boolean globalConfigPresent) {
        this.globalConfigPresent = globalConfigPresent;
    }

    public boolean isProjectConfigPresent() {
        return this.projectConfigPresent;
    }

    public void setProjectConfigPresent(boolean projectConfigPresent) {
        this.projectConfigPresent = projectConfigPresent;
    }

    public int getProviderCount() {
        return this.providerCount;
    }

    public void setProviderCount(int providerCount) {
        this.providerCount = providerCount;
    }

    public int getDefaultModelCount() {
        return this.defaultModelCount;
    }

    public void setDefaultModelCount(int defaultModelCount) {
        this.defaultModelCount = defaultModelCount;
    }

    public String getUsername() {
        return this.username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getDirectory() {
        return this.directory;
    }

    public void setDirectory(String directory) {
        this.directory = directory;
    }

    public String getWorkspace() {
        return this.workspace;
    }

    public void setWorkspace(String workspace) {
        this.workspace = workspace;
    }
}
