package burp;

import burp.api.montoya.http.message.HttpRequestResponse;
import burp.api.montoya.ui.contextmenu.ContextMenuEvent;
import burp.api.montoya.ui.contextmenu.ContextMenuItemsProvider;
import controller.MainController;
import utils.LogUtil;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Provides context menu items for sending selected requests to PSCX tabs.
 */
public class ContextMenuProvider implements ContextMenuItemsProvider {
    private final MainController mainController;

    public ContextMenuProvider(MainController mainController) {
        this.mainController = mainController;
    }

    @Override
    public List<Component> provideMenuItems(ContextMenuEvent event) {
        List<Component> menuItems = new ArrayList<>();

        // Get selected requests
        List<HttpRequestResponse> selectedItems = event.selectedRequestResponses();
        
        // Also check message editor
        if (selectedItems.isEmpty() && event.messageEditorRequestResponse().isPresent()) {
            selectedItems = List.of(event.messageEditorRequestResponse().get().requestResponse());
        }

        if (selectedItems.isEmpty()) {
            return menuItems;
        }

        // Get tab names from MainController
        Map<Integer, String> tabNames = mainController.getTabNames();
        
        if (tabNames.isEmpty()) {
            return menuItems;
        }

        // Create submenu "Send to PSCX"
        JMenu pscxMenu = new JMenu("Send to PSCX");

        final List<HttpRequestResponse> finalSelectedItems = selectedItems;

        // Add menu item for each tab
        for (Map.Entry<Integer, String> entry : tabNames.entrySet()) {
            int tabIndex = entry.getKey();
            String tabName = entry.getValue();

            JMenuItem tabMenuItem = new JMenuItem(tabName);
            tabMenuItem.addActionListener(e -> {
                sendToTab(tabIndex, finalSelectedItems);
            });
            pscxMenu.add(tabMenuItem);
        }

        // Add separator and "Send to All" option if multiple tabs
        if (tabNames.size() > 1) {
            pscxMenu.addSeparator();
            JMenuItem sendToAllItem = new JMenuItem("Send to All Tabs");
            sendToAllItem.addActionListener(e -> {
                for (int tabIndex : tabNames.keySet()) {
                    sendToTab(tabIndex, finalSelectedItems);
                }
            });
            pscxMenu.add(sendToAllItem);
        }

        menuItems.add(pscxMenu);
        return menuItems;
    }

    /**
     * Send selected requests to a specific tab for mirroring.
     */
    private void sendToTab(int tabIndex, List<HttpRequestResponse> requests) {
        int count = 0;
        for (HttpRequestResponse reqRes : requests) {
            try {
                if (reqRes.request() != null) {
                    int statusCode = reqRes.response() != null ? reqRes.response().statusCode() : 0;
                    int bodyLength = reqRes.response() != null ? reqRes.response().body().length() : 0;
                    
                    mainController.sendToTab(tabIndex, reqRes.request(), statusCode, bodyLength);
                    count++;
                }
            } catch (Exception e) {
                LogUtil.error("Error sending request to tab " + tabIndex, e);
            }
        }
        LogUtil.info("Sent " + count + " request(s) to tab index " + tabIndex);
    }
}

