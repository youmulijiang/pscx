package utils;

import burp.api.montoya.logging.Logging;

/**
 * Logging utility class for the extension.
 * Developers can enable/disable debug logging via DEV_MODE flag.
 */
public class LogUtil {
    // Set to true during development, false for production
    private static final boolean DEV_MODE = true;
    private static Logging logging;

    public static void init(Logging logging) {
        LogUtil.logging = logging;
    }

    public static void debug(String message) {
        if (DEV_MODE && logging != null) {
            logging.logToOutput("[DEBUG] " + message);
        }
    }

    public static void info(String message) {
        if (logging != null) {
            logging.logToOutput("[INFO] " + message);
        }
    }

    public static void error(String message) {
        if (logging != null) {
            logging.logToError("[ERROR] " + message);
        }
    }

    public static void error(String message, Throwable e) {
        if (logging != null) {
            logging.logToError("[ERROR] " + message + ": " + e.getMessage());
        }
    }
}
