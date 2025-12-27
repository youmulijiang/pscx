package controller;

import burp.api.montoya.http.message.requests.HttpRequest;
import model.DedupStrategy;
import model.FilterConfig;
import model.MirrorProfile;
import model.ProxyConfig;
import model.TrafficEntry;
import service.DedupService;
import service.FilterService;
import service.MirrorService;
import utils.LogUtil;
import view.ProxyTabView;

import javax.swing.*;
import java.beans.PropertyChangeEvent;

/**
 * Controller for a single proxy tab.
 * Binds view events to model updates and manages services.
 */
public class ProxyTabController {
    private final MirrorProfile profile;
    private final ProxyTabView view;
    private final FilterService filterService;
    private final DedupService dedupService;
    private final MirrorService mirrorService;

    public ProxyTabController(ProxyTabView view) {
        this.view = view;
        this.profile = new MirrorProfile();
        this.filterService = new FilterService(profile.getFilterConfig());
        this.dedupService = new DedupService(profile.getDedupStrategy());
        this.mirrorService = new MirrorService(profile);

        bindEvents();
        bindModelObservers();
    }

    private void bindEvents() {
        // Toggle button - start/stop mirroring
        view.getToggleButton().addItemListener(e -> {
            boolean enabled = view.getToggleButton().isSelected();
            updateConfigFromView();
            profile.setEnabled(enabled);
            if (enabled) {
                mirrorService.start();
                LogUtil.info("Mirroring started for " + profile.getProxyConfig().getProxyAddress());
            } else {
                mirrorService.stop();
                LogUtil.info("Mirroring stopped");
            }
        });

        // Clean button - clear traffic and stats
        view.getCleanButton().addActionListener(e -> {
            view.getTableModel().clear();
            dedupService.clear();
            mirrorService.clearQueue();
            profile.resetStats();
            LogUtil.debug("Traffic cleared");
        });

        // Dedup strategy change
        view.getDedupComboBox().addActionListener(e -> {
            DedupStrategy strategy = (DedupStrategy) view.getDedupComboBox().getSelectedItem();
            profile.setDedupStrategy(strategy);
            dedupService.setStrategy(strategy);
        });

        // Mirror service callback - update table when entry completes
        mirrorService.setOnEntryComplete(entry -> {
            SwingUtilities.invokeLater(() -> view.getTableModel().addEntry(entry));
        });
    }

    private void bindModelObservers() {
        // Observe profile changes to update stats labels
        profile.addPropertyChangeListener(this::onProfileChange);
    }

    private void onProfileChange(PropertyChangeEvent evt) {
        SwingUtilities.invokeLater(() -> {
            // Update statistics labels
            view.getSuccessLabel().setText(String.valueOf(profile.getSuccessCount()));
            view.getFailureLabel().setText(String.valueOf(profile.getFailureCount()));
            view.getTotalLabel().setText(String.valueOf(profile.getTotalCount()));

            // Handle enabled state change - disable/enable config fields
            if ("enabled".equals(evt.getPropertyName())) {
                boolean enabled = (Boolean) evt.getNewValue();
                // When mirroring is enabled, config fields should NOT be editable
                view.setConfigEditable(!enabled);
            }
        });
    }

    /**
     * Update model from view fields.
     */
    private void updateConfigFromView() {
        ProxyConfig proxyConfig = profile.getProxyConfig();
        proxyConfig.setHost(view.getProxyHostField().getText().trim());
        proxyConfig.setPort(parseIntSafe(view.getProxyPortField().getText(), 8080));
        proxyConfig.setUsername(view.getUsernameField().getText().trim());
        proxyConfig.setPassword(new String(view.getPasswordField().getPassword()));
        proxyConfig.setTimeout(parseIntSafe(view.getTimeoutField().getText(), 30000));
        proxyConfig.setIntervalTime(parseIntSafe(view.getIntervalField().getText(), 100));

        FilterConfig filterConfig = profile.getFilterConfig();
        filterConfig.setDomainWhitelist(FilterConfig.parseTextToSet(view.getDomainWhitelistArea().getText()));
        filterConfig.setDomainBlacklist(FilterConfig.parseTextToSet(view.getDomainBlacklistArea().getText()));
        filterConfig.setSuffixWhitelist(FilterConfig.parseTextToSet(view.getSuffixWhitelistArea().getText()));
        filterConfig.setSuffixBlacklist(FilterConfig.parseTextToSet(view.getSuffixBlacklistArea().getText()));
    }

    private int parseIntSafe(String value, int defaultValue) {
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /**
     * Handle incoming HTTP traffic.
     * Called by MainController when traffic is received.
     */
    public void handleTraffic(HttpRequest request, int responseStatus, int responseLength) {
        if (!profile.isEnabled()) return;

        String host = request.httpService().host();
        String path = request.pathWithoutQuery();
        String url = request.url();
        String method = request.method();

        // Apply filters
        if (!filterService.shouldProcess(host, path)) {
            return;
        }

        // Apply deduplication
        if (dedupService.isDuplicate(method, url, null)) {
            return;
        }

        // Enqueue for mirroring
        mirrorService.enqueue(request, responseStatus, responseLength);
    }

    /**
     * Cleanup resources when tab is closed.
     */
    public void dispose() {
        mirrorService.stop();
        mirrorService.clearQueue();
        profile.removePropertyChangeListener(this::onProfileChange);
        LogUtil.debug("ProxyTabController disposed");
    }

    public MirrorProfile getProfile() {
        return profile;
    }
}

