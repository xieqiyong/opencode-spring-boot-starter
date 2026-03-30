package com.xie.opencode.core;

import com.xie.opencode.core.model.OpenCodeEvent;
import reactor.core.publisher.Flux;

public interface EventStreamAdapter {

    Flux<OpenCodeEvent> stream(String sessionId);
}
