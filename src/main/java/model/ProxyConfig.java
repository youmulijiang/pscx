package model;

/**
 * Proxy server configuration model.
 */
public class ProxyConfig {
    private String host = "127.0.0.1";
    private int port = 8080;
    private String username = "";
    private String password = "";
    private int timeout = 30000;      // Connection timeout in milliseconds
    private int intervalTime = 100;   // Request interval in milliseconds

    // Getters and Setters
    public String getHost() { return host; }
    public void setHost(String host) { this.host = host; }

    public int getPort() { return port; }
    public void setPort(int port) { this.port = port; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public int getTimeout() { return timeout; }
    public void setTimeout(int timeout) { this.timeout = timeout; }

    public int getIntervalTime() { return intervalTime; }
    public void setIntervalTime(int intervalTime) { this.intervalTime = intervalTime; }

    public boolean hasAuth() {
        return username != null && !username.isEmpty();
    }

    public String getProxyAddress() {
        return host + ":" + port;
    }
}

