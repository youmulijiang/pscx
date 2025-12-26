package model;

/**
 * Traffic entry model representing a single HTTP request/response pair.
 */
public class TrafficEntry {
    private final String proxyHost;
    private final String method;
    private final String url;
    private final int originalStatus;
    private final int originalLength;
    
    // Mirror response fields (updated after mirroring)
    private int mirrorStatus = -1;
    private int mirrorLength = -1;
    private long requestTime = 0;
    private boolean success = false;
    private String errorMessage;

    public TrafficEntry(String proxyHost, String method, String url, int originalStatus, int originalLength) {
        this.proxyHost = proxyHost;
        this.method = method;
        this.url = url;
        this.originalStatus = originalStatus;
        this.originalLength = originalLength;
    }

    // Getters
    public String getProxyHost() { return proxyHost; }
    public String getMethod() { return method; }
    public String getUrl() { return url; }
    public int getOriginalStatus() { return originalStatus; }
    public int getOriginalLength() { return originalLength; }
    public int getMirrorStatus() { return mirrorStatus; }
    public int getMirrorLength() { return mirrorLength; }
    public long getRequestTime() { return requestTime; }
    public boolean isSuccess() { return success; }
    public String getErrorMessage() { return errorMessage; }

    // Setters for mirror response
    public void setMirrorResult(int status, int length, long time) {
        this.mirrorStatus = status;
        this.mirrorLength = length;
        this.requestTime = time;
        this.success = true;
    }

    public void setError(String errorMessage, long time) {
        this.errorMessage = errorMessage;
        this.requestTime = time;
        this.success = false;
    }

    // Comparison methods
    public boolean isStatusEqual() {
        return success && originalStatus == mirrorStatus;
    }

    public boolean isLengthEqual() {
        return success && originalLength == mirrorLength;
    }
}

