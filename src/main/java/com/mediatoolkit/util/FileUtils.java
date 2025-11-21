package com.mediatoolkit.util;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Utility class for file operations.
 */
public class FileUtils {
    
    /**
     * Formats a file size in bytes into a human-readable string.
     */
    public static String formatFileSize(long numBytes) {
        if (numBytes == 0) {
            return "0 B";
        }
        
        long power = 1024;
        int n = 0;
        String[] powerLabels = {"B", "KB", "MB", "GB", "TB"};
        double size = numBytes;
        
        while (size >= power && n < powerLabels.length - 1) {
            size /= power;
            n++;
        }
        
        return String.format("%.2f %s", size, powerLabels[n]);
    }
    
    /**
     * Opens the given file or folder in the system's file explorer.
     * On Windows, selects the file/folder in Explorer.
     */
    public static void openFileLocation(Path path) throws IOException {
        String os = System.getProperty("os.name").toLowerCase();
        
        if (os.contains("win")) {
            Path absolutePath = path.toAbsolutePath().normalize();
            
            // Check if path exists
            if (!java.nio.file.Files.exists(absolutePath)) {
                throw new IOException("Path does not exist: " + absolutePath);
            }
            
            String pathStr = absolutePath.toString();
            
            try {
                // Use cmd.exe to properly handle path quoting for explorer /select,
                // This ensures paths with spaces are handled correctly
                // The /select, must be followed directly by the quoted path
                String command = "explorer /select,\"" + pathStr.replace("\"", "\"\"") + "\"";
                Runtime.getRuntime().exec(new String[]{"cmd.exe", "/c", command});
            } catch (IOException e) {
                // If explorer command fails, try opening the parent directory
                Path parent = absolutePath.getParent();
                if (parent != null && java.nio.file.Files.exists(parent)) {
                    Desktop.getDesktop().open(parent.toFile());
                } else {
                    throw new IOException("Failed to open location: " + e.getMessage(), e);
                }
            }
        } else if (os.contains("mac")) {
            // macOS: use open command with -R to reveal in Finder
            Runtime.getRuntime().exec(new String[]{"open", "-R", path.toAbsolutePath().toString()});
        } else {
            // Linux: use xdg-open on parent directory
            Path parent = path.getParent();
            if (parent != null) {
                Desktop.getDesktop().open(parent.toFile());
            } else {
                throw new IOException("Cannot open location: file has no parent directory");
            }
        }
    }
    
    /**
     * Copies text to the system clipboard using JavaFX Clipboard API.
     * Note: Must be called from JavaFX Application Thread.
     */
    public static void copyToClipboard(String text) {
        javafx.scene.input.Clipboard clipboard = javafx.scene.input.Clipboard.getSystemClipboard();
        javafx.scene.input.ClipboardContent content = new javafx.scene.input.ClipboardContent();
        content.putString(text);
        clipboard.setContent(content);
    }
    
    private FileUtils() {
        // Utility class - prevent instantiation
    }
}

