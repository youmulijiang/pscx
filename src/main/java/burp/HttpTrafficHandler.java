package burp;

import burp.api.montoya.core.ToolType;
import burp.api.montoya.http.handler.HttpHandler;
import burp.api.montoya.http.handler.HttpRequestToBeSent;
import burp.api.montoya.http.handler.HttpResponseReceived;
import burp.api.montoya.http.handler.RequestToBeSentAction;
import burp.api.montoya.http.handler.ResponseReceivedAction;
import burp.api.montoya.http.message.requests.HttpRequest;
import controller.MainController;
import utils.LogUtil;

/**
 * HTTP traffic handler that intercepts traffic from Proxy, Repeater, Intruder, and Scanner.
 * Implements the observer pattern to forward traffic to the main controller.
 */
public class HttpTrafficHandler implements HttpHandler {
    // Supported tool types for traffic mirroring
    private static final ToolType[] SUPPORTED_TOOLS = {
            ToolType.PROXY,
            ToolType.REPEATER,
            ToolType.INTRUDER,
            ToolType.SCANNER
    };

    private final MainController mainController;

    public HttpTrafficHandler(MainController mainController) {
        this.mainController = mainController;
    }

    @Override
    public RequestToBeSentAction handleHttpRequestToBeSent(HttpRequestToBeSent requestToBeSent) {
        // Don't modify requests, just pass through
        return RequestToBeSentAction.continueWith(requestToBeSent);
    }

    @Override
    public ResponseReceivedAction handleHttpResponseReceived(HttpResponseReceived responseReceived) {
        try {
            // Check if traffic is from supported tools
            if (!responseReceived.toolSource().isFromTool(SUPPORTED_TOOLS)) {
                return ResponseReceivedAction.continueWith(responseReceived);
            }

            // Get request and response info
            HttpRequest request = responseReceived.initiatingRequest();
            int statusCode = responseReceived.statusCode();
            int bodyLength = responseReceived.body().length();

            LogUtil.debug("Traffic received: " + request.method() + " " + request.url() + 
                    " from " + responseReceived.toolSource().toolType());

            // Forward to main controller for distribution to all tabs
            mainController.onTraffic(request, statusCode, bodyLength);

        } catch (Exception e) {
            LogUtil.error("Error handling HTTP response", e);
        }

        // Don't modify response, just pass through
        return ResponseReceivedAction.continueWith(responseReceived);
    }
}

