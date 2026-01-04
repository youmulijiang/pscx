package service.dedup;

import burp.api.montoya.http.message.requests.HttpRequest;
import utils.LogUtil;

import java.security.MessageDigest;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Abstract base class for deduplication strategies.
 * Provides common functionality like cache management and MD5 hashing.
 */
public abstract class AbstractDeduplicationStrategy implements DeduplicationStrategy {
    
    protected final Set<String> seenKeys = ConcurrentHashMap.newKeySet();
    protected int maxCacheSize = 10000;
    
    @Override
    public void clear() {
        seenKeys.clear();
        LogUtil.debug("Dedup cache cleared for strategy: " + getId());
    }
    
    @Override
    public int getCacheSize() {
        return seenKeys.size();
    }
    
    @Override
    public void setMaxCacheSize(int maxSize) {
        this.maxCacheSize = maxSize;
    }
    
    /**
     * Check if cache size exceeds limit and clear if necessary.
     */
    protected void checkCacheSize() {
        if (seenKeys.size() >= maxCacheSize) {
            LogUtil.info("Cache size exceeded " + maxCacheSize + ", clearing cache for strategy: " + getId());
            seenKeys.clear();
        }
    }
    
    /**
     * Add a key to the seen set.
     * @return true if the key was already present (duplicate), false if new
     */
    protected boolean addToCache(String key) {
        checkCacheSize();
        boolean isDuplicate = !seenKeys.add(key);
        if (isDuplicate) {
            LogUtil.debug("Duplicate request detected by " + getId() + ": " + key);
        }
        return isDuplicate;
    }
    
    /**
     * Calculate MD5 hash of a string.
     */
    protected static String md5(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            LogUtil.error("MD5 calculation failed", e);
            return input;
        }
    }
    
    /**
     * Calculate MD5 hash of byte array.
     */
    protected static String md5(byte[] input) {
        if (input == null || input.length == 0) {
            return "";
        }
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input);
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            LogUtil.error("MD5 calculation failed", e);
            return "";
        }
    }
    
    /**
     * Extract URL without query string.
     */
    protected static String getUrlWithoutQuery(String url) {
        if (url == null) return "";
        int queryIndex = url.indexOf('?');
        return queryIndex > 0 ? url.substring(0, queryIndex) : url;
    }
    
    /**
     * Extract query string from URL.
     */
    protected static String getQueryString(String url) {
        if (url == null) return "";
        int queryIndex = url.indexOf('?');
        return queryIndex > 0 ? url.substring(queryIndex + 1) : "";
    }
    
    @Override
    public String toString() {
        return getDisplayName();
    }
}

