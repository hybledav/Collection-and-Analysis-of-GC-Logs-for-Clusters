package cz.cvut.fit.hybledav.utils;

import com.google.common.base.Stopwatch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Utility class for logging the duration of method execution using a stopwatch.
 */
public class LoggingStopwatch {
    private final Stopwatch stopwatch;
    private final Logger logger;
    private final String methodName;

    /**
     * Constructs a LoggingStopwatch instance and starts the stopwatch.
     *
     * @param logger the logger to be used for logging; if null, a default logger is created
     */
    public LoggingStopwatch(Logger logger) {
        if (logger == null) {
            this.logger = LoggerFactory.getLogger(LoggingStopwatch.class);
        } else {
            this.logger = logger;
        }
        StackTraceElement[] stackTrace = Thread.currentThread().getStackTrace();
        StackTraceElement currentMethodElement = stackTrace[2];
        methodName = currentMethodElement.getMethodName();
        this.stopwatch = Stopwatch.createStarted();
        this.logger.info("{} started", methodName);
    }

    /**
     * Stops the stopwatch and logs the duration of the method execution.
     */
    public void stop() {
        this.stopwatch.stop();
        this.logger.info("{} took {}", methodName, this.stopwatch);
    }
}