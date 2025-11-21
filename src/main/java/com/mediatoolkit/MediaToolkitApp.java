package com.mediatoolkit;

import com.mediatoolkit.config.AppConfig;
import com.mediatoolkit.ui.util.AppIcons;
import com.mediatoolkit.ui.util.SceneNavigator;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.stage.Stage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Main application class for Media Toolkit.
 */
public class MediaToolkitApp extends Application {
    
    private static final Logger LOGGER = LoggerFactory.getLogger(MediaToolkitApp.class);
    
    static {
        // Set log directory system property before logback initializes
        // This ensures logs go to the portable directory for portable builds
        try {
            Path dataDir = detectDataDirectory();
            Path logDir = dataDir.resolve("logs");
            
            // Ensure log directory exists
            if (!Files.exists(logDir)) {
                Files.createDirectories(logDir);
            }
            
            // Set system property for logback to use
            System.setProperty("LOG_DIR", logDir.toAbsolutePath().toString());
        } catch (Exception e) {
            // Fallback to user home if we can't determine portable directory
            String userHome = System.getProperty("user.home");
            if (userHome != null && !userHome.isEmpty() && !userHome.contains("UNDEFINED")) {
                System.setProperty("LOG_DIR", Paths.get(userHome, ".mediatoolkit", "logs").toString());
            } else {
                // Use current directory as last resort
                String currentDir = System.getProperty("user.dir", ".");
                System.setProperty("LOG_DIR", Paths.get(currentDir, "logs").toString());
            }
        }
    }
    
    /**
     * Detects the data directory for the app (where config and logs should go).
     * For portable builds, returns the portable directory. Otherwise returns user home.
     */
    private static Path detectDataDirectory() {
        try {
            Path codeSource = Paths.get(MediaToolkitApp.class.getProtectionDomain()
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
            // Fall through to user home
        }
        
        // Fall back to user home directory (but check it's valid)
        String userHome = System.getProperty("user.home");
        if (userHome != null && !userHome.isEmpty() && !userHome.contains("UNDEFINED")) {
            return Paths.get(userHome, ".mediatoolkit");
        }
        
        // Last resort: use current directory
        return Paths.get(System.getProperty("user.dir", "."));
    }
    
    @Override
    public void start(Stage primaryStage) throws IOException {
        // Check for command line argument (path to analyze)
        var parameters = getParameters();
        LOGGER.info("Launching Media Toolkit");
        if (parameters.getRaw().size() > 0) {
            String pathArg = parameters.getRaw().get(0);
            Path targetPath = Paths.get(pathArg);
            if (Files.isDirectory(targetPath)) {
                LOGGER.info("Auto-launching analysis for {}", targetPath);
                // Open analysis screen directly
                openAnalysisScreen(primaryStage, targetPath);
                return;
            } else {
                LOGGER.error("Command line path '{}' is not a valid directory", targetPath);
                System.exit(1);
            }
        }
        
        // Open main menu
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/MainMenu.fxml"));
        Parent root = loader.load();
        SceneNavigator.attach(primaryStage, root);
        AppIcons.apply(primaryStage);
        
        primaryStage.setTitle(AppConfig.APP_TITLE);
        primaryStage.setWidth(AppConfig.DEFAULT_WINDOW_WIDTH);
        primaryStage.setHeight(AppConfig.DEFAULT_WINDOW_HEIGHT);
        primaryStage.setMinWidth(AppConfig.MIN_WINDOW_WIDTH);
        primaryStage.setMinHeight(AppConfig.MIN_WINDOW_HEIGHT);
        
        Scene scene = primaryStage.getScene();
        
        // Add Ctrl+Q shortcut to quit
        scene.getAccelerators().put(
            new KeyCodeCombination(KeyCode.Q, KeyCombination.CONTROL_DOWN),
            Platform::exit
        );
        
        primaryStage.show();
        LOGGER.info("Primary stage presented");
    }
    
    private void openAnalysisScreen(Stage stage, Path targetPath) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/AnalysisScreen.fxml"));
        Parent root = loader.load();
        
        var controller = loader.getController();
        if (controller instanceof com.mediatoolkit.ui.controllers.AnalysisController analysisController) {
            analysisController.initializeAnalysis(java.util.List.of(targetPath), AppConfig.getDefaultAnalysisDepth());
        }
        
        SceneNavigator.attach(stage, root);
        AppIcons.apply(stage);
        stage.setTitle(AppConfig.APP_TITLE + " - Analysis");
        stage.show();
        LOGGER.info("Analysis stage opened for {}", targetPath);
    }
    
    public static void main(String[] args) {
        launch(args);
    }
}

