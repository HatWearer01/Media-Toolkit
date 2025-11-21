package com.mediatoolkit.config;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/**
 * Application configuration constants and settings.
 */
public class AppConfig {
    
    private static final ConfigManager configManager = ConfigManager.getInstance();
    
    /** Base paths to search for media files - loaded from configuration */
    public static List<Path> getMediaBasePaths() {
        return configManager.getBasePaths();
    }
    
    /** Text file extensions that should have content preview */
    public static final Set<String> TEXT_EXTENSIONS = Set.of(".TXT", ".txt");
    
    /** Maximum number of lines to preview in text files */
    public static final int MAX_PREVIEW_LINES = 20;
    
    /** Default analysis depth - loaded from configuration */
    public static int getDefaultAnalysisDepth() {
        return configManager.getDefaultAnalysisDepth();
    }
    
    /** Application title */
    public static final String APP_TITLE = "Media Toolkit";
    
    /** Preferred application window dimensions */
    public static final double DEFAULT_WINDOW_WIDTH = 1280;
    public static final double DEFAULT_WINDOW_HEIGHT = 820;
    public static final double MIN_WINDOW_WIDTH = 1100;
    public static final double MIN_WINDOW_HEIGHT = 720;
    
    private AppConfig() {
        // Utility class - prevent instantiation
    }
}

