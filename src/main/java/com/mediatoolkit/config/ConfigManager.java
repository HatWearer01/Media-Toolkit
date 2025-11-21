package com.mediatoolkit.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages application configuration, including base paths for searching.
 * Configuration is stored in an INI-style file that can be easily edited externally.
 * 
 * Config file locations (checked in order):
 * 1. config.ini in the same directory as the executable (for portable builds)
 * 2. ~/.mediatoolkit/config.ini (user home directory)
 */
public class ConfigManager {
    private static final String CONFIG_DIR = ".mediatoolkit";
    private static final String CONFIG_FILE = "config.ini";
    private static ConfigManager instance;
    private static final Logger LOGGER = LoggerFactory.getLogger(ConfigManager.class);
    
    private List<String> basePaths;
    private int defaultAnalysisDepth = 2; // Default value
    private Path configFilePath;
    
    private ConfigManager() {
        // Determine config file location - check portable location first, then user home
        configFilePath = findConfigFile();
        
        // Load configuration
        loadConfig();
    }
    
    /**
     * Finds the config file location. For portable builds, uses the portable directory.
     * Checks in order:
     * 1. Portable directory (if running from jpackage build)
     * 2. config.ini next to the JAR/executable
     * 3. config.ini in current working directory
     * 4. ~/.mediatoolkit/config.ini (user home directory - for development/regular installs)
     */
    private Path findConfigFile() {
        // Detect portable build (jpackage creates app/ subdirectory)
        Path portableDir = detectPortableDirectory();
        if (portableDir != null) {
            Path portableConfig = portableDir.resolve(CONFIG_FILE);
            if (Files.exists(portableConfig)) {
                LOGGER.info("Using config file from portable directory: {}", portableConfig);
                return portableConfig;
            }
            // Even if file doesn't exist, use portable directory for new file
            LOGGER.info("Portable build detected, using portable directory: {}", portableDir);
            return portableConfig;
        }
        
        // Try next to JAR/executable
        try {
            Path codeSource = Paths.get(ConfigManager.class.getProtectionDomain()
                .getCodeSource().getLocation().toURI());
            
            Path executableDirConfig;
            if (codeSource.toString().endsWith(".jar")) {
                // Running from JAR - use JAR's directory
                executableDirConfig = codeSource.getParent().resolve(CONFIG_FILE);
            } else {
                // Running from IDE or class files - use class file's directory
                executableDirConfig = codeSource.resolve(CONFIG_FILE);
            }
            
            if (Files.exists(executableDirConfig)) {
                LOGGER.info("Using config file next to executable: {}", executableDirConfig);
                return executableDirConfig;
            }
        } catch (Exception e) {
            LOGGER.debug("Could not determine executable directory", e);
        }
        
        // Try current working directory
        Path currentDirConfig = Paths.get(System.getProperty("user.dir", ".")).resolve(CONFIG_FILE);
        if (Files.exists(currentDirConfig)) {
            LOGGER.info("Using config file from current directory: {}", currentDirConfig);
            return currentDirConfig;
        }
        
        // Fall back to user home directory (for development/regular installs)
        String userHome = System.getProperty("user.home");
        if (userHome == null || userHome.isEmpty() || userHome.contains("UNDEFINED")) {
            // Last resort: use current directory
            LOGGER.warn("user.home is not set or invalid, using current directory for config");
            return currentDirConfig;
        }
        
        Path configDir = Paths.get(userHome, CONFIG_DIR);
        Path userHomeConfig = configDir.resolve(CONFIG_FILE);
        LOGGER.info("Using config file from user home: {}", userHomeConfig);
        return userHomeConfig;
    }
    
    /**
     * Detects if we're running from a portable build (jpackage).
     * jpackage creates a structure like: MediaToolkit/MediaToolkit.exe and MediaToolkit/app/
     * Returns the portable directory (MediaToolkit/) if detected, null otherwise.
     */
    private Path detectPortableDirectory() {
        try {
            Path codeSource = Paths.get(ConfigManager.class.getProtectionDomain()
                .getCodeSource().getLocation().toURI());
            
            // Check if we're in an app/ subdirectory (jpackage structure)
            Path currentPath = codeSource.toAbsolutePath();
            if (currentPath.getFileName() != null && 
                currentPath.getParent() != null &&
                currentPath.getParent().getFileName() != null &&
                currentPath.getParent().getFileName().toString().equals("app")) {
                // We're in app/ subdirectory, go up one level to get portable directory
                Path portableDir = currentPath.getParent().getParent();
                if (portableDir != null && Files.exists(portableDir)) {
                    return portableDir;
                }
            }
            
            // Alternative: check if there's an app/ directory next to the JAR
            if (codeSource.toString().endsWith(".jar")) {
                Path jarDir = codeSource.getParent();
                Path appDir = jarDir.resolve("app");
                if (Files.exists(appDir) && Files.isDirectory(appDir)) {
                    // This looks like a jpackage structure, use the parent of app/
                    return jarDir;
                }
            }
        } catch (Exception e) {
            LOGGER.debug("Could not detect portable directory", e);
        }
        
        return null;
    }
    
    
    public static synchronized ConfigManager getInstance() {
        if (instance == null) {
            instance = new ConfigManager();
        }
        return instance;
    }
    
    /**
     * Gets the path to the config file (useful for showing users where to edit it).
     */
    public Path getConfigFilePath() {
        return configFilePath;
    }
    
    /**
     * Loads configuration from INI file, or creates default if file doesn't exist.
     */
    private void loadConfig() {
        if (Files.exists(configFilePath)) {
            try {
                List<String> lines = Files.readAllLines(configFilePath);
                parseIniFile(lines);
                LOGGER.info("Loaded {} base path(s) and defaultAnalysisDepth={} from {}", 
                    basePaths.size(), defaultAnalysisDepth, configFilePath);
            } catch (IOException e) {
                LOGGER.error("Error loading config from {}", configFilePath, e);
                basePaths = new ArrayList<>();
                defaultAnalysisDepth = 2;
            }
        } else {
            // Create default empty config file automatically
            basePaths = new ArrayList<>();
            defaultAnalysisDepth = 2;
            try {
                saveConfig(); // This will create the file with helpful comments
                LOGGER.info("Created default config file at {}", configFilePath);
            } catch (IOException e) {
                LOGGER.warn("Could not create default config file at {}", configFilePath, e);
            }
        }
    }
    
    /**
     * Parses INI-style config file. Supports:
     * - Comments (lines starting with #)
     * - Empty lines
     * - [section] headers (currently ignored, reserved for future use)
     * - key=value pairs
     * - Multi-line values for basePaths (one path per line after basePaths=)
     */
    private void parseIniFile(List<String> lines) {
        basePaths = new ArrayList<>();
        boolean inBasePathsSection = false;
        
        for (String line : lines) {
            // Remove leading/trailing whitespace
            line = line.trim();
            
            // Skip empty lines and comments
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            
            // Check for section headers
            if (line.startsWith("[") && line.endsWith("]")) {
                String section = line.substring(1, line.length() - 1).trim().toLowerCase();
                inBasePathsSection = section.equals("paths") || section.equals("basepaths");
                continue;
            }
            
            // Parse key=value pairs
            if (line.contains("=")) {
                int eqIndex = line.indexOf('=');
                String key = line.substring(0, eqIndex).trim().toLowerCase();
                String value = line.substring(eqIndex + 1).trim();
                
                // Check for defaultAnalysisDepth first (before checking inBasePathsSection)
                if (key.equals("defaultanalysisdepth") || key.equals("default_analysis_depth")) {
                    try {
                        int depth = Integer.parseInt(value);
                        if (depth >= 0) {
                            defaultAnalysisDepth = depth;
                        } else {
                            LOGGER.warn("Invalid defaultAnalysisDepth value: {} (must be >= 0), using default: 2", depth);
                        }
                    } catch (NumberFormatException e) {
                        LOGGER.warn("Invalid defaultAnalysisDepth value: '{}', using default: 2", value);
                    }
                } else if (key.equals("basepath") || key.equals("basepaths") || inBasePathsSection) {
                    if (!value.isEmpty()) {
                        basePaths.add(value);
                    }
                }
            } else if (inBasePathsSection) {
                // If we're in the basePaths section and line doesn't have =, treat as path
                if (!line.isEmpty() && !line.startsWith("#")) {
                    basePaths.add(line);
                }
            }
        }
    }
    
    /**
     * Saves current configuration to INI file with helpful comments.
     */
    public void saveConfig() throws IOException {
        // Ensure config directory exists
        Path configDir = configFilePath.getParent();
        if (configDir != null && !Files.exists(configDir)) {
            Files.createDirectories(configDir);
        }
        
        StringBuilder iniContent = new StringBuilder();
        iniContent.append("# Media Toolkit Configuration File\n");
        iniContent.append("# This file can be edited manually with any text editor.\n");
        iniContent.append("# Lines starting with # are comments and will be ignored.\n");
        iniContent.append("#\n");
        iniContent.append("# [Paths] section: Add one search path per line\n");
        iniContent.append("# You can use either format:\n");
        iniContent.append("#   basePath=C:/path/to/folder\n");
        iniContent.append("#   C:/path/to/folder\n");
        iniContent.append("#\n");
        iniContent.append("[Paths]\n");
        iniContent.append("\n");
        
        for (String path : basePaths) {
            iniContent.append(path).append("\n");
        }
        
        if (basePaths.isEmpty()) {
            iniContent.append("# Add your search paths here, one per line:\n");
            iniContent.append("# C:/Users/YourName/Documents/Media\n");
            iniContent.append("# D:/Media\n");
            iniContent.append("# E:/Backup/Media\n");
        }
        
        iniContent.append("\n");
        iniContent.append("# Default analysis depth (how many folder levels to analyze)\n");
        iniContent.append("defaultAnalysisDepth=").append(defaultAnalysisDepth).append("\n");
        
        Files.writeString(configFilePath, iniContent.toString());
        LOGGER.info("Configuration saved to {}", configFilePath);
    }
    
    /**
     * Gets the list of base paths.
     */
    public List<Path> getBasePaths() {
        List<Path> paths = new ArrayList<>();
        for (String pathStr : basePaths) {
            try {
                Path path = Paths.get(pathStr);
                if (Files.exists(path)) {
                    paths.add(path);
                }
            } catch (Exception e) {
                // Skip invalid paths
            }
        }
        return paths;
    }
    
    /**
     * Gets all base paths as strings (including non-existent ones).
     */
    public List<String> getBasePathStrings() {
        return new ArrayList<>(basePaths);
    }
    
    /**
     * Sets the base paths.
     */
    public void setBasePaths(List<String> paths) {
        this.basePaths = new ArrayList<>(paths);
    }
    
    /**
     * Adds a base path.
     */
    public void addBasePath(String path) {
        if (!basePaths.contains(path)) {
            basePaths.add(path);
        }
    }
    
    /**
     * Removes a base path.
     */
    public void removeBasePath(String path) {
        basePaths.remove(path);
    }
    
    /**
     * Gets the default analysis depth.
     */
    public int getDefaultAnalysisDepth() {
        return defaultAnalysisDepth;
    }
    
    /**
     * Sets the default analysis depth.
     */
    public void setDefaultAnalysisDepth(int depth) {
        if (depth >= 0) {
            this.defaultAnalysisDepth = depth;
        }
    }
}

