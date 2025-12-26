package service;

import model.DedupStrategy;
import utils.LogUtil;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for deduplicating traffic based on configured strategy.
 * Uses Strategy pattern for different deduplication algorithms.
 */
public class DedupService {
    private final Set<String> seenKeys = ConcurrentHashMap.newKeySet();
    private DedupStrategy strategy;

    public DedupService(DedupStrategy strategy) {
        this.strategy = strategy;
    }

    public void setStrategy(DedupStrategy strategy) {
        this.strategy = strategy;
    }

    /**
     * Check if the request is a duplicate.
     * @return true if duplicate (should skip), false if new (should process)
     */
    public boolean isDuplicate(String method, String url, String params) {
        if (strategy == DedupStrategy.NONE) {
            return false;
        }

        String key = buildKey(method, url, params);
        if (key == null) {
            return false;
        }

        boolean isDup = !seenKeys.add(key);
        if (isDup) {
            LogUtil.debug("Duplicate request: " + key);
        }
        return isDup;
    }

    private String buildKey(String method, String url, String params) {
        switch (strategy) {
            case NONE:
                return null;
            case URL:
                return normalizeUrl(url);
            case URL_AND_METHOD:
                return method + "|" + normalizeUrl(url);
            case URL_METHOD_PARAMS:
                return method + "|" + normalizeUrl(url) + "|" + (params != null ? params : "");
            default:
                return null;
        }
    }

    /**
     * Normalize URL by removing query string for basic dedup.
     */
    private String normalizeUrl(String url) {
        if (url == null) return "";
        int queryIndex = url.indexOf('?');
        return queryIndex > 0 ? url.substring(0, queryIndex) : url;
    }

    /**
     * Clear all seen keys.
     */
    public void clear() {
        seenKeys.clear();
        LogUtil.debug("Dedup cache cleared");
    }
}

