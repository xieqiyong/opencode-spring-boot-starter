package com.xie.opencode.autoconfigure.endpoint;

import com.xie.opencode.core.OpenCodeServerProbe;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;

@Endpoint(id = "opencode")
public class OpenCodeEndpoint {

    private final OpenCodeServerProbe serverProbe;

    public OpenCodeEndpoint(OpenCodeServerProbe serverProbe) {
        this.serverProbe = serverProbe;
    }

    @ReadOperation
    public Map<String, Object> describe() {
        Map<String, Object> body = new LinkedHashMap<String, Object>();
        body.put("status", this.serverProbe.inspect());
        body.put("globalConfig", this.serverProbe.getGlobalConfig());
        body.put("projectConfig", this.serverProbe.getProjectConfig());
        body.put("providers", this.serverProbe.getProviderCatalog());
        return body;
    }
}
