package com.xie.opencode.autoconfigure.process;

import com.xie.opencode.autoconfigure.properties.OpenCodeProperties;
import com.xie.opencode.core.OpenCodeProcessManager;
import java.net.Socket;
import java.net.URI;
import org.springframework.beans.factory.DisposableBean;

public class DefaultOpenCodeProcessManager implements OpenCodeProcessManager, DisposableBean {

    private final OpenCodeProperties properties;

    public DefaultOpenCodeProcessManager(OpenCodeProperties properties) {
        this.properties = properties;
    }

    @Override
    public void start() {
    }

    @Override
    public void stop() {
    }

    @Override
    public void restart() {
    }

    @Override
    public boolean isRunning() {
        Socket socket = new Socket();
        try {
            socket.connect(new java.net.InetSocketAddress(this.properties.getHost(), this.properties.getPort()),
                (int) this.properties.getConnectTimeout().toMillis());
            return true;
        }
        catch (Exception ex) {
            return false;
        }
        finally {
            try {
                socket.close();
            }
            catch (Exception ex) {
            }
        }
    }

    @Override
    public URI getBaseUri() {
        return URI.create("http://" + this.properties.getHost() + ":" + this.properties.getPort());
    }

    @Override
    public void destroy() {
        stop();
    }
}
