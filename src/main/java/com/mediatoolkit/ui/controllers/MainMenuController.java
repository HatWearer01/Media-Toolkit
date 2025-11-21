package com.mediatoolkit.ui.controllers;

import com.mediatoolkit.ui.util.AppIcons;
import com.mediatoolkit.ui.util.SceneNavigator;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Controller for the main menu screen.
 */
public class MainMenuController {
    
    @FXML
    private Button searchButton;
    
    @FXML
    private Button analyzeButton;
    
    @FXML
    private Button settingsButton;
    
    @FXML
    private ImageView appIcon;
    
    @FXML
    private void initialize() {
        // Set the app icon
        Image icon = AppIcons.getDefault();
        appIcon.setImage(icon);
        
        // Set tooltips with explicit white text for primary buttons
        Tooltip searchTooltip = createWhiteTooltip("Quickly find files or folders by name across multiple drives");
        searchButton.setTooltip(searchTooltip);
        
        Tooltip analyzeTooltip = createWhiteTooltip("Generate detailed reports of folder contents with configurable depth");
        analyzeButton.setTooltip(analyzeTooltip);
        
        settingsButton.setTooltip(new Tooltip("Configure search folders and application settings"));
    }
    
    /**
     * Creates a tooltip with white text that works on primary buttons.
     * Uses a listener to style the internal label when the tooltip is shown.
     */
    private Tooltip createWhiteTooltip(String text) {
        Tooltip tooltip = new Tooltip(text);
        tooltip.setStyle("-fx-text-fill: #f4f6fb; -fx-background-color: rgba(20, 25, 40, 0.98);");
        tooltip.getStyleClass().add("tooltip-white-text");
        
        // When tooltip is shown, find and style the internal label
        tooltip.setOnShown(e -> {
            Platform.runLater(() -> {
                // Tooltip is shown in a PopupWindow, need to lookup in its scene
                if (tooltip.getScene() != null && tooltip.getScene().getRoot() != null) {
                    // Find all Label nodes in the tooltip's scene
                    tooltip.getScene().getRoot().lookupAll(".label").forEach(node -> {
                        if (node instanceof Label) {
                            ((Label) node).setStyle("-fx-text-fill: #f4f6fb;");
                        }
                    });
                    // Also try to find text nodes directly
                    tooltip.getScene().getRoot().lookupAll(".text").forEach(node -> {
                        node.setStyle("-fx-fill: #f4f6fb;");
                    });
                }
            });
        });
        
        return tooltip;
    }
    
    @FXML
    private void handleSettings() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/SettingsScreen.fxml"));
        Parent root = loader.load();
        Stage stage = (Stage) settingsButton.getScene().getWindow();
        SceneNavigator.attach(stage, root);
        stage.setTitle("Media Toolkit - Settings");
    }
    
    @FXML
    private void handleSearchFiles() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/SearchScreen.fxml"));
        Parent root = loader.load();
        
        Stage stage = (Stage) searchButton.getScene().getWindow();
        SceneNavigator.attach(stage, root);
        stage.setTitle("Media Toolkit - File Searcher");
    }
    
    @FXML
    private void handleAnalyzeFolders() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/FolderSelectionScreen.fxml"));
        Parent root = loader.load();
        
        Stage stage = (Stage) analyzeButton.getScene().getWindow();
        SceneNavigator.attach(stage, root);
        stage.setTitle("Media Toolkit - Folder Analyzer");
    }
}

