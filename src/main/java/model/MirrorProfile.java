package model;

import service.dedup.DeduplicationStrategy;
import service.dedup.DeduplicationStrategyFactory;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Mirror profile model containing all configuration and statistics for a single tab.
 * Uses Observer pattern for UI updates.
 */
public class MirrorProfile {
    private final PropertyChangeSupport pcs = new PropertyChangeSupport(this);

    private boolean enabled = false;
    private ProxyConfig proxyConfig = new ProxyConfig();
    private FilterConfig filterConfig = new FilterConfig();
    private DeduplicationStrategy dedupStrategy = DeduplicationStrategyFactory.getDefaultStrategy();
    
    // Statistics (thread-safe)
    private final AtomicInteger successCount = new AtomicInteger(0);
    private final AtomicInteger failureCount = new AtomicInteger(0);
    private final AtomicInteger totalCount = new AtomicInteger(0);

    // Getters and Setters
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) {
        boolean old = this.enabled;
        this.enabled = enabled;
        pcs.firePropertyChange("enabled", old, enabled);
    }

    public ProxyConfig getProxyConfig() { return proxyConfig; }
    public void setProxyConfig(ProxyConfig proxyConfig) { this.proxyConfig = proxyConfig; }

    public FilterConfig getFilterConfig() { return filterConfig; }
    public void setFilterConfig(FilterConfig filterConfig) { this.filterConfig = filterConfig; }

    public DeduplicationStrategy getDedupStrategy() { return dedupStrategy; }
    public void setDedupStrategy(DeduplicationStrategy dedupStrategy) { this.dedupStrategy = dedupStrategy; }

    // Statistics methods
    public int getSuccessCount() { return successCount.get(); }
    public int getFailureCount() { return failureCount.get(); }
    public int getTotalCount() { return totalCount.get(); }

    public void incrementSuccess() {
        int newVal = successCount.incrementAndGet();
        totalCount.incrementAndGet();
        pcs.firePropertyChange("successCount", newVal - 1, newVal);
    }

    public void incrementFailure() {
        int newVal = failureCount.incrementAndGet();
        totalCount.incrementAndGet();
        pcs.firePropertyChange("failureCount", newVal - 1, newVal);
    }

    public void resetStats() {
        successCount.set(0);
        failureCount.set(0);
        totalCount.set(0);
        pcs.firePropertyChange("statsReset", null, null);
    }

    // Observer pattern support
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        pcs.addPropertyChangeListener(listener);
    }

    public void removePropertyChangeListener(PropertyChangeListener listener) {
        pcs.removePropertyChangeListener(listener);
    }
}

