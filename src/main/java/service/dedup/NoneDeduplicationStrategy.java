package service.dedup;

import burp.api.montoya.http.message.requests.HttpRequest;

/**
 * No deduplication strategy - all requests pass through.
 * This is the simplest strategy that doesn't filter any requests.
 *
 * 【不去重】所有请求都会通过，不进行任何去重处理
 */
public class NoneDeduplicationStrategy implements DeduplicationStrategy {

    public static final String ID = "NONE";
    public static final String DISPLAY_NAME = "不去重";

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
        // Never treat any request as duplicate
        return false;
    }

    @Override
    public void clear() {
        // Nothing to clear - no cache
    }

    @Override
    public int getCacheSize() {
        return 0;
    }

    @Override
    public void setMaxCacheSize(int maxSize) {
        // No cache to limit
    }

    @Override
    public String toString() {
        return DISPLAY_NAME;
    }
}

