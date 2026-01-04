package service.dedup;

import burp.api.montoya.http.message.requests.HttpRequest;

/**
 * HASH deduplication strategy - exact request matching.
 * Deduplicates requests where URL and body are completely identical.
 * Uses MD5 hash of the full request (URL + body) for comparison.
 * 
 * Based on passive-scan-client-plus HASH strategy:
 * 【HASH】按钮 实现 (URL及参数)完全相同请求去重(记录请求hashset去重)
 */
public class HashDeduplicationStrategy extends AbstractDeduplicationStrategy {
    
    public static final String ID = "HASH";
    public static final String DISPLAY_NAME = "完全去重(HASH)";
    
    @Override
    public String getDisplayName() {
        return DISPLAY_NAME;
    }
    
    @Override
    public String getId() {
        return ID;
    }
    
    @Override
    public boolean isDuplicate(HttpRequest request, String method, String url, String bodyHash) {
        // Build unique key: method + url + body hash
        StringBuilder keyBuilder = new StringBuilder();
        keyBuilder.append(method).append("|");
        keyBuilder.append(url);
        
        // Include body hash if present
        if (bodyHash != null && !bodyHash.isEmpty()) {
            keyBuilder.append("|").append(bodyHash);
        } else if (request.body() != null && request.body().length() > 0) {
            // Calculate body hash if not provided
            keyBuilder.append("|").append(md5(request.body().getBytes()));
        }
        
        String key = keyBuilder.toString();
        return addToCache(key);
    }
}

