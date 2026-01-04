package controller;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.message.requests.HttpRequest;
import utils.LogUtil;
import view.MainView;
import view.ProxyTabView;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Main controller managing all proxy tabs and traffic distribution.
 */
public class MainController {
    private final MontoyaApi api;
    private final MainView mainView;
    private final List<ProxyTabController> tabControllers = new ArrayList<>();

    public MainController(MontoyaApi api, MainView mainView) {
        this.api = api;
        this.mainView = mainView;
        
        bindEvents();
        
        // Create initial tab
        createNewTab();
    }

    private void bindEvents() {
        // Handle user request to add new tab (from "+" button or clicking "+" tab)
        mainView.setOnAddTabRequested(this::createNewTab);

        // Handle new tab creation
        mainView.setOnTabAdded(index -> {
            // Tab already created by MainView, controller created in createNewTab
        });

        // Handle tab close
        mainView.setOnTabClosed(index -> {
            if (index >= 0 && index < tabControllers.size()) {
                ProxyTabController controller = tabControllers.remove(index);
                controller.dispose();
                LogUtil.info("Tab closed at index: " + index);
            }
        });
    }

    /**
     * Create a new proxy tab with its controller.
     */
    public void createNewTab() {
        ProxyTabView tabView = mainView.addNewTab();
        ProxyTabController controller = new ProxyTabController(tabView);
        tabControllers.add(controller);
        LogUtil.info("New proxy tab created. Total tabs: " + tabControllers.size());
    }

    /**
     * Distribute traffic to all enabled tabs.
     * Called by HttpTrafficHandler when traffic is received.
     */
    public void onTraffic(HttpRequest request, int responseStatus, int responseLength) {
        for (ProxyTabController controller : tabControllers) {
            try {
                controller.handleTraffic(request, responseStatus, responseLength);
            } catch (Exception e) {
                LogUtil.error("Error handling traffic in tab", e);
            }
        }
    }

    /**
     * Get the main view component.
     */
    public MainView getMainView() {
        return mainView;
    }

    /**
     * Get all tab names with their indices.
     * @return Map of tab index to tab name
     */
    public Map<Integer, String> getTabNames() {
        Map<Integer, String> tabNames = new LinkedHashMap<>();
        for (int i = 0; i < tabControllers.size(); i++) {
            String name = mainView.getTabName(i);
            if (name != null) {
                tabNames.put(i, name);
            }
        }
        return tabNames;
    }

    /**
     * Send traffic to a specific tab by index.
     * This is used by the context menu to send selected requests to a specific tab.
     */
    public void sendToTab(int tabIndex, HttpRequest request, int responseStatus, int responseLength) {
        if (tabIndex >= 0 && tabIndex < tabControllers.size()) {
            ProxyTabController controller = tabControllers.get(tabIndex);
            controller.forceHandleTraffic(request, responseStatus, responseLength);
        }
    }

    /**
     * Cleanup all resources.
     */
    public void dispose() {
        for (ProxyTabController controller : tabControllers) {
            controller.dispose();
        }
        tabControllers.clear();
        LogUtil.info("MainController disposed");
    }
}

