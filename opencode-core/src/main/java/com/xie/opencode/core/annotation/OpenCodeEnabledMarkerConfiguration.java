package com.xie.opencode.core.annotation;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class OpenCodeEnabledMarkerConfiguration {

    @Bean
    OpenCodeEnabledMarker openCodeEnabledMarker() {
        return new OpenCodeEnabledMarker();
    }
}
