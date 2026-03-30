package com.xie.opencode.core.model;

import java.util.ArrayList;
import java.util.List;

public class ProviderSummary {

    private String id;

    private String name;

    private String source;

    private List<String> env = new ArrayList<String>();

    private boolean authenticated;

    private int modelCount;

    private List<ProviderModelSummary> models = new ArrayList<ProviderModelSummary>();

    public String getId() {
        return this.id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return this.name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSource() {
        return this.source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public List<String> getEnv() {
        return this.env;
    }

    public void setEnv(List<String> env) {
        this.env = env;
    }

    public boolean isAuthenticated() {
        return this.authenticated;
    }

    public void setAuthenticated(boolean authenticated) {
        this.authenticated = authenticated;
    }

    public int getModelCount() {
        return this.modelCount;
    }

    public void setModelCount(int modelCount) {
        this.modelCount = modelCount;
    }

    public List<ProviderModelSummary> getModels() {
        return this.models;
    }

    public void setModels(List<ProviderModelSummary> models) {
        this.models = models;
    }
}
