package com.xie.opencode.autoconfigure.service;

import com.xie.opencode.autoconfigure.properties.OpenCodeProperties;
import com.xie.opencode.core.OpenCodeServerProbe;
import com.xie.opencode.core.exception.OpenCodeException;
import com.xie.opencode.core.model.ProviderModelSummary;
import com.xie.opencode.core.model.OpenCodeServerStatus;
import com.xie.opencode.core.model.ProviderCatalog;
import com.xie.opencode.core.model.ProviderSummary;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriBuilder;

public class DefaultOpenCodeServerProbe implements OpenCodeServerProbe {

    private final RestClient restClient;

    private final OpenCodeProperties properties;

    public DefaultOpenCodeServerProbe(RestClient restClient, OpenCodeProperties properties) {
        this.restClient = restClient;
        this.properties = properties;
    }

    @Override
    public OpenCodeServerStatus inspect() {
        OpenCodeServerStatus status = new OpenCodeServerStatus();
        status.setBaseUrl("http://" + this.properties.getHost() + ":" + this.properties.getPort());
        status.setDirectory(this.properties.getDirectory());
        status.setWorkspace(this.properties.getWorkspace());

        boolean reachable = isReachable();
        status.setReachable(reachable);
        if (!reachable) {
            return status;
        }

        Map<String, Object> health = getMap("/global/health", false);
        Map<String, Object> globalConfig = getGlobalConfig();
        Map<String, Object> projectConfig = getProjectConfig();
        ProviderCatalog providerCatalog = getProviderCatalog();

        status.setHealthy(Boolean.TRUE.equals(health.get("healthy")));
        status.setVersion(stringValue(health.get("version")));
        status.setGlobalConfigPresent(!globalConfig.isEmpty());
        status.setProjectConfigPresent(!projectConfig.isEmpty());
        status.setProviderCount(providerCatalog.getProviders().size());
        status.setDefaultModelCount(providerCatalog.getDefaults().size());
        status.setUsername(stringValue(projectConfig.get("username")));
        status.setConfigured(status.getProviderCount() > 0
            || status.getDefaultModelCount() > 0
            || status.isGlobalConfigPresent()
            || status.isProjectConfigPresent());
        return status;
    }

    @Override
    public Map<String, Object> getGlobalConfig() {
        return getMap("/global/config", true);
    }

    @Override
    public Map<String, Object> getProjectConfig() {
        return getMap("/config", true);
    }

    @Override
    public ProviderCatalog getProviderCatalog() {
        Map<String, Object> response = getMap("/config/providers", true);
        ProviderCatalog catalog = new ProviderCatalog();
        catalog.setDefaults(readDefaults(response.get("default")));
        catalog.setProviders(readProviders(response.get("providers")));
        return catalog;
    }

    private boolean isReachable() {
        try {
            this.restClient.get()
                .uri("/")
                .retrieve()
                .toBodilessEntity();
            return true;
        }
        catch (RuntimeException ex) {
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> getMap(String path, boolean tolerate404) {
        try {
            Map<String, Object> body = this.restClient.get()
                .uri(uriBuilder -> scopedUri(uriBuilder.path(path)))
                .retrieve()
                .body(Map.class);
            return body == null ? Collections.<String, Object>emptyMap() : body;
        }
        catch (RuntimeException ex) {
            if (tolerate404) {
                return Collections.emptyMap();
            }
            throw new OpenCodeException("Failed to call OpenCode endpoint " + path, ex);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> readDefaults(Object value) {
        if (!(value instanceof Map)) {
            return Collections.emptyMap();
        }
        Map<String, Object> source = (Map<String, Object>) value;
        Map<String, String> result = new LinkedHashMap<String, String>();
        for (Map.Entry<String, Object> entry : source.entrySet()) {
            result.put(entry.getKey(), stringValue(entry.getValue()));
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private List<ProviderSummary> readProviders(Object value) {
        if (!(value instanceof List)) {
            return Collections.emptyList();
        }
        List<Object> source = (List<Object>) value;
        List<ProviderSummary> result = new ArrayList<ProviderSummary>();
        for (Object item : source) {
            if (!(item instanceof Map)) {
                continue;
            }
            Map<String, Object> provider = (Map<String, Object>) item;
            ProviderSummary summary = new ProviderSummary();
            summary.setId(stringValue(provider.get("id")));
            summary.setName(stringValue(provider.get("name")));
            summary.setSource(stringValue(provider.get("source")));
            summary.setEnv(readStringList(provider.get("env")));
            summary.setAuthenticated(hasText(stringValue(provider.get("key"))));
            summary.setModelCount(readMapSize(provider.get("models")));
            summary.setModels(readModels(provider.get("models")));
            result.add(summary);
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private List<ProviderModelSummary> readModels(Object value) {
        if (!(value instanceof Map)) {
            return Collections.emptyList();
        }
        Map<String, Object> source = (Map<String, Object>) value;
        List<ProviderModelSummary> result = new ArrayList<ProviderModelSummary>();
        for (Map.Entry<String, Object> entry : source.entrySet()) {
            ProviderModelSummary summary = new ProviderModelSummary();
            summary.setId(entry.getKey());
            if (entry.getValue() instanceof Map) {
                Map<String, Object> model = (Map<String, Object>) entry.getValue();
                summary.setName(stringValue(model.get("name")));
                summary.setStatus(stringValue(model.get("status")));
                summary.setFree(isFreeModel(model));
            }
            result.add(summary);
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private boolean isFreeModel(Map<String, Object> model) {
        Map<String, Object> cost = model.get("cost") instanceof Map
            ? (Map<String, Object>) model.get("cost")
            : Collections.<String, Object>emptyMap();
        double input = numericValue(cost.get("input"));
        double output = numericValue(cost.get("output"));
        if (input == 0D && output == 0D) {
            return true;
        }
        String id = stringValue(model.get("id"));
        String name = stringValue(model.get("name"));
        return containsFreeText(id) || containsFreeText(name);
    }

    @SuppressWarnings("unchecked")
    private List<String> readStringList(Object value) {
        if (!(value instanceof List)) {
            return Collections.emptyList();
        }
        List<Object> source = (List<Object>) value;
        List<String> result = new ArrayList<String>();
        for (Object item : source) {
            if (item != null) {
                result.add(String.valueOf(item));
            }
        }
        return result;
    }

    @SuppressWarnings("unchecked")
    private int readMapSize(Object value) {
        if (value instanceof Map) {
            return ((Map<String, Object>) value).size();
        }
        return 0;
    }

    private double numericValue(Object value) {
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value instanceof String) {
            try {
                return Double.parseDouble((String) value);
            }
            catch (NumberFormatException ex) {
                return -1D;
            }
        }
        return -1D;
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private boolean containsFreeText(String value) {
        return value != null && value.toLowerCase().contains("free");
    }

    private java.net.URI scopedUri(UriBuilder uriBuilder) {
        if (hasText(this.properties.getDirectory())) {
            uriBuilder.queryParam("directory", this.properties.getDirectory());
        }
        if (hasText(this.properties.getWorkspace())) {
            uriBuilder.queryParam("workspace", this.properties.getWorkspace());
        }
        return uriBuilder.build();
    }

    private boolean hasText(String value) {
        return value != null && value.trim().length() > 0;
    }
}
