package service.dedup;

import burp.api.montoya.http.message.requests.HttpRequest;

/**
 * Strategy interface for request deduplication.
 * Implementations define different algorithms for determining if a request is a duplicate.
 */
public interface DeduplicationStrategy {
    
    /**
     * Get the display name of this strategy.
     * @return Human-readable name for UI display
     */
    String getDisplayName();
    
    /**
     * Get the unique identifier of this strategy.
     * @return Strategy identifier
     */
    String getId();
    
    /**
     * Check if the given request is a duplicate.
     * @param request The HTTP request to check
     * @param method HTTP method (GET, POST, etc.)
     * @param url Full URL including query string
     * @param bodyHash MD5 hash of request body (null for GET requests)
     * @return true if this request is a duplicate and should be skipped, false otherwise
     */
    boolean isDuplicate(HttpRequest request, String method, String url, String bodyHash);
    
    /**
     * Clear all cached deduplication data.
     */
    void clear();
    
    /**
     * Get the current cache size.
     * @return Number of entries in the deduplication cache
     */
    int getCacheSize();
    
    /**
     * Set the maximum cache size. When exceeded, the cache should be cleared.
     * @param maxSize Maximum number of entries to keep
     */
    void setMaxCacheSize(int maxSize);
}

