package com.xie.opencode.core;

import java.net.URI;

public interface OpenCodeProcessManager {

    void start();

    void stop();

    void restart();

    boolean isRunning();

    URI getBaseUri();
}
