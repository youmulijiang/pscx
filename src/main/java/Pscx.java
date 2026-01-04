import burp.ContextMenuProvider;
import burp.HttpTrafficHandler;
import burp.api.montoya.BurpExtension;
import burp.api.montoya.MontoyaApi;
import controller.MainController;
import utils.LogUtil;
import view.MainView;

/**
 * PSCX - Passive Scan Client X
 * A traffic mirroring proxy extension for Burp Suite.
 * Mirrors HTTP traffic to multiple proxy scanners simultaneously.
 */
public class Pscx implements BurpExtension {
    private static final String EXTENSION_NAME = "PSCX";

    private MainController mainController;

    @Override
    public void initialize(MontoyaApi api) {
        // Initialize logging
        LogUtil.init(api.logging());
        LogUtil.info(EXTENSION_NAME + " initializing...");

        // Set extension name
        api.extension().setName(EXTENSION_NAME);

        // Create main view
        MainView mainView = new MainView();

        // Create main controller
        mainController = new MainController(api, mainView);

        // Register HTTP handler for traffic interception
        HttpTrafficHandler trafficHandler = new HttpTrafficHandler(mainController);
        api.http().registerHttpHandler(trafficHandler);

        // Register context menu provider for right-click "Send to PSCX" functionality
        ContextMenuProvider contextMenuProvider = new ContextMenuProvider(mainController);
        api.userInterface().registerContextMenuItemsProvider(contextMenuProvider);

        // Register UI tab
        api.userInterface().registerSuiteTab(EXTENSION_NAME, mainView);

        // Register unload handler
        api.extension().registerUnloadingHandler(() -> {
            LogUtil.info(EXTENSION_NAME + " unloading...");
            if (mainController != null) {
                mainController.dispose();
            }
        });

        LogUtil.info(EXTENSION_NAME + " loaded successfully!");
    }
}
