package com.xie.opencode.autoconfigure;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.xie.opencode.autoconfigure.client.DefaultEventStreamAdapter;
import com.xie.opencode.autoconfigure.client.DefaultOpenCodeClient;
import com.xie.opencode.autoconfigure.endpoint.OpenCodeEndpoint;
import com.xie.opencode.autoconfigure.properties.OpenCodeProperties;
import com.xie.opencode.autoconfigure.service.DefaultOpenCodeChatService;
import com.xie.opencode.autoconfigure.service.DefaultOpenCodeServerProbe;
import com.xie.opencode.autoconfigure.service.DefaultSessionManager;
import com.xie.opencode.core.EventStreamAdapter;
import com.xie.opencode.core.OpenCodeChatService;
import com.xie.opencode.core.OpenCodeClient;
import com.xie.opencode.core.OpenCodeServerProbe;
import com.xie.opencode.core.SessionManager;
import com.xie.opencode.core.annotation.OpenCodeEnabledMarker;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;

@AutoConfiguration
@ConditionalOnBean(OpenCodeEnabledMarker.class)
@ConditionalOnClass({RestClient.class, WebClient.class})
@ConditionalOnProperty(prefix = "opencode", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(OpenCodeProperties.class)
public class OpenCodeAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    ObjectMapper openCodeObjectMapper() {
        return new ObjectMapper();
    }

    @Bean
    @ConditionalOnMissingBean
    OpenCodeServerProbe openCodeServerProbe(RestClient openCodeRestClient, OpenCodeProperties properties) {
        return new DefaultOpenCodeServerProbe(openCodeRestClient, properties);
    }

    @Bean
    @ConditionalOnMissingBean
    RestClient openCodeRestClient(OpenCodeProperties properties) {
        RestClient.Builder builder = RestClient.builder()
            .baseUrl("http://" + properties.getHost() + ":" + properties.getPort())
            .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
            .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE);
        return builder.build();
    }

    @Bean
    @ConditionalOnMissingBean
    WebClient openCodeWebClient(OpenCodeProperties properties) {
        WebClient.Builder builder = WebClient.builder()
            .baseUrl("http://" + properties.getHost() + ":" + properties.getPort())
            .exchangeStrategies(ExchangeStrategies.builder()
                .codecs(configurer -> configurer.defaultCodecs().maxInMemorySize(1024 * 1024))
                .build());
        return builder.build();
    }

    @Bean
    @ConditionalOnMissingBean
    OpenCodeClient openCodeClient(RestClient openCodeRestClient, OpenCodeProperties properties) {
        return new DefaultOpenCodeClient(openCodeRestClient, properties);
    }

    @Bean
    @ConditionalOnMissingBean
    OpenCodeChatService openCodeChatService(OpenCodeClient openCodeClient, OpenCodeServerProbe openCodeServerProbe,
        EventStreamAdapter eventStreamAdapter) {
        return new DefaultOpenCodeChatService(openCodeClient, openCodeServerProbe, eventStreamAdapter);
    }

    @Bean
    @ConditionalOnMissingBean
    EventStreamAdapter eventStreamAdapter(WebClient openCodeWebClient, ObjectProvider<ObjectMapper> objectMapper,
        OpenCodeProperties properties) {
        ObjectMapper mapper = objectMapper.getIfAvailable();
        if (mapper == null) {
            mapper = new ObjectMapper();
        }
        return new DefaultEventStreamAdapter(openCodeWebClient, mapper, properties);
    }

    @Bean
    @ConditionalOnMissingBean
    SessionManager sessionManager(OpenCodeClient openCodeClient, EventStreamAdapter eventStreamAdapter) {
        return new DefaultSessionManager(openCodeClient, eventStreamAdapter);
    }

    @Bean
    @ConditionalOnMissingBean
    OpenCodeEndpoint openCodeEndpoint(OpenCodeServerProbe openCodeServerProbe) {
        return new OpenCodeEndpoint(openCodeServerProbe);
    }
}
