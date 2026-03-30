package com.xie.opencode.core;

import com.xie.opencode.core.model.OpenCodeServerStatus;
import com.xie.opencode.core.model.ProviderCatalog;
import java.util.Map;

public interface OpenCodeServerProbe {

    OpenCodeServerStatus inspect();

    Map<String, Object> getGlobalConfig();

    Map<String, Object> getProjectConfig();

    ProviderCatalog getProviderCatalog();
}
