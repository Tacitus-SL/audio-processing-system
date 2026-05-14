package audiosystem.util;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Logger;
import java.util.logging.Level;

/**
 * SystemLogger
 * Provides logging capabilities for the system.
 */
public class SystemLogger {

    private static final Logger LOGGER = Logger.getLogger(SystemLogger.class.getName());
    private static final List<Consumer<String>> listeners = new ArrayList<>();

    public static synchronized void addListener(Consumer<String> listener) {
        listeners.add(listener);
    }

    private static synchronized void notifyListeners(String message) {
        for (Consumer<String> listener : listeners) {
            listener.accept(message);
        }
    }

    public static void logInfo(String message) {
        LOGGER.log(Level.INFO, message);
        notifyListeners("[INFO] " + message);
    }

    public static void logError(String message, Throwable thrown) {
        LOGGER.log(Level.SEVERE, message, thrown);
        notifyListeners("[ERROR] " + message + (thrown != null ? ": " + thrown.getMessage() : ""));
    }
}
