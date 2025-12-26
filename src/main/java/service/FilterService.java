package service;

import model.FilterConfig;
import utils.LogUtil;

/**
 * Service for filtering traffic based on domain and suffix rules.
 */
public class FilterService {
    private final FilterConfig config;

    public FilterService(FilterConfig config) {
        this.config = config;
    }

    /**
     * Check if the request should be processed based on filter rules.
     */
    public boolean shouldProcess(String host, String path) {
        return matchesDomainFilter(host) && matchesSuffixFilter(path);
    }

    private boolean matchesDomainFilter(String host) {
        if (host == null) return false;
        final String hostLower = host.toLowerCase();

        // If whitelist is not empty, host must match whitelist
        if (!config.getDomainWhitelist().isEmpty()) {
            boolean inWhitelist = config.getDomainWhitelist().stream()
                    .anyMatch(pattern -> matchesPattern(hostLower, pattern));
            if (!inWhitelist) {
                LogUtil.debug("Domain not in whitelist: " + hostLower);
                return false;
            }
        }

        // Check blacklist
        boolean inBlacklist = config.getDomainBlacklist().stream()
                .anyMatch(pattern -> matchesPattern(hostLower, pattern));
        if (inBlacklist) {
            LogUtil.debug("Domain in blacklist: " + hostLower);
            return false;
        }

        return true;
    }

    private boolean matchesSuffixFilter(String path) {
        if (path == null) return true;
        path = path.toLowerCase();
        
        // Extract suffix from path
        String suffix = extractSuffix(path);
        if (suffix.isEmpty()) return true;

        // If whitelist is not empty, suffix must match whitelist
        if (!config.getSuffixWhitelist().isEmpty()) {
            if (!config.getSuffixWhitelist().contains(suffix)) {
                LogUtil.debug("Suffix not in whitelist: " + suffix);
                return false;
            }
        }

        // Check blacklist
        if (config.getSuffixBlacklist().contains(suffix)) {
            LogUtil.debug("Suffix in blacklist: " + suffix);
            return false;
        }

        return true;
    }

    private String extractSuffix(String path) {
        // Remove query string
        int queryIndex = path.indexOf('?');
        if (queryIndex > 0) {
            path = path.substring(0, queryIndex);
        }
        
        int lastDot = path.lastIndexOf('.');
        int lastSlash = path.lastIndexOf('/');
        
        if (lastDot > lastSlash && lastDot < path.length() - 1) {
            return path.substring(lastDot + 1);
        }
        return "";
    }

    /**
     * Simple pattern matching supporting wildcard (*).
     */
    private boolean matchesPattern(String value, String pattern) {
        if (pattern.startsWith("*")) {
            return value.endsWith(pattern.substring(1));
        } else if (pattern.endsWith("*")) {
            return value.startsWith(pattern.substring(0, pattern.length() - 1));
        } else {
            return value.equals(pattern) || value.contains(pattern);
        }
    }
}

