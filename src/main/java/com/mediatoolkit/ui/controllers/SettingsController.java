package com.mediatoolkit.ui.controllers;

import com.mediatoolkit.config.ConfigManager;
import com.mediatoolkit.ui.components.ModernDialog;
import com.mediatoolkit.ui.components.ModernNotification;
import com.mediatoolkit.ui.util.SceneNavigator;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Controller for the settings screen.
 */
public class SettingsController {
    
    @FXML
    private ListView<String> pathsListView;
    
    @FXML
    private Button addButton;
    
    @FXML
    private Button removeButton;
    
    @FXML
    private Button browseButton;
    
    @FXML
    private Button saveButton;
    
    @FXML
    private Button cancelButton;
    
    private ConfigManager configManager;
    private List<String> originalPaths;
    
    @FXML
    private void initialize() {
        configManager = ConfigManager.getInstance();
        originalPaths = new ArrayList<>(configManager.getBasePathStrings());
        
        // Populate list view
        pathsListView.getItems().setAll(originalPaths);
        
        // Enable/disable remove button based on selection
        pathsListView.getSelectionModel().selectedItemProperty().addListener(
            (obs, oldVal, newVal) -> removeButton.setDisable(newVal == null)
        );
        
        // Setup list cell factory for validation and styling
        pathsListView.setCellFactory(lv -> new ListCell<String>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(item);
                if (item != null) {
                    if (!Files.exists(Paths.get(item))) {
                        setStyle("-fx-text-fill: #f85149;");
                        setTooltip(new Tooltip("Path does not exist"));
                    } else {
                        setStyle("-fx-text-fill: #c9d1d9;");
                        setTooltip(null);
                    }
                }
            }
        });
    }

    @FXML
    private void handleAddFolder() {
        Stage stage = (Stage) addButton.getScene().getWindow();
        String pathStr = ModernDialog.showTextInputDialog(stage, "Add Search Root", "Enter folder path:", "");

        if (pathStr != null && !pathStr.isEmpty()) {
            if (pathsListView.getItems().contains(pathStr)) {
                ModernNotification.show(stage, "Folder is already in list.", ModernNotification.NotificationType.WARNING);
            } else {
                pathsListView.getItems().add(pathStr);
            }
        }
    }

    @FXML
    private void handleBrowseFolder() {
        DirectoryChooser directoryChooser = new DirectoryChooser();
        directoryChooser.setTitle("Select Folder");
        directoryChooser.setInitialDirectory(new File(System.getProperty("user.home")));
        Stage stage = (Stage) browseButton.getScene().getWindow();
        File selectedDirectory = directoryChooser.showDialog(stage);

        if (selectedDirectory != null) {
            String pathStr = selectedDirectory.getAbsolutePath();
            if (pathsListView.getItems().contains(pathStr)) {
                ModernNotification.show(stage, "Folder is already in list.", ModernNotification.NotificationType.WARNING);
            } else {
                pathsListView.getItems().add(pathStr);
            }
        }
    }
    
    @FXML
    private void handleRemoveFolder() {
        String selected = pathsListView.getSelectionModel().getSelectedItem();
        if (selected != null) {
            pathsListView.getItems().remove(selected);
        }
    }
    
    @FXML
    private void handleSave() {
        try {
            List<String> currentPaths = new ArrayList<>(pathsListView.getItems());
            configManager.setBasePaths(currentPaths);
            configManager.saveConfig();
            Stage stage = (Stage) saveButton.getScene().getWindow();
            ModernNotification.show(stage, "Settings saved.", ModernNotification.NotificationType.SUCCESS);
            handleCancel();
        } catch (IOException e) {
            Stage stage = (Stage) saveButton.getScene().getWindow();
            ModernNotification.show(stage, "Failed to save: " + e.getMessage(), ModernNotification.NotificationType.ERROR);
        }
    }
    
    @FXML
    private void handleCancel() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/MainMenu.fxml"));
        Parent root = loader.load();
        
        Stage stage = (Stage) cancelButton.getScene().getWindow();
        SceneNavigator.attach(stage, root);
        stage.setTitle("Media Toolkit");
    }
    
}

