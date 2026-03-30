package com.xie.opencode.core.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ProviderCatalog {

    private List<ProviderSummary> providers = new ArrayList<ProviderSummary>();

    private Map<String, String> defaults = new LinkedHashMap<String, String>();

    public List<ProviderSummary> getProviders() {
        return this.providers;
    }

    public void setProviders(List<ProviderSummary> providers) {
        this.providers = providers;
    }

    public Map<String, String> getDefaults() {
        return this.defaults;
    }

    public void setDefaults(Map<String, String> defaults) {
        this.defaults = defaults;
    }
}
