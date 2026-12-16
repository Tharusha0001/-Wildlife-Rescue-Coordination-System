package wildliferescue.util;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class AppLogger {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static String logFile = "data/system.log";

    private AppLogger() {
    }

    public static synchronized void setLogFile(String path) {
        logFile = path;
    }

    public static void info(String message) {
        write("INFO", message);
    }

    public static void warning(String message) {
        write("WARNING", message);
    }

    public static void error(String message) {
        write("ERROR", message);
    }

    private static synchronized void write(String level, String message) {
        String line = LocalDateTime.now().format(TIME_FORMAT) + " [" + level + "] ["
                + Thread.currentThread().getName() + "] " + message;
        File file = new File(logFile);
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file, true))) {   // true = append
            writer.write(line);
            writer.newLine();
        } catch (IOException e) {
            // logging must never stop the application, so the error is only shown
            System.err.println("Could not write to log file: " + e.getMessage());
        }
    }
}