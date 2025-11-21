package com.mediatoolkit.ui.controllers;

import com.mediatoolkit.config.AppConfig;
import com.mediatoolkit.ui.components.ModernNotification;
import com.mediatoolkit.ui.util.SceneNavigator;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.control.cell.CheckBoxTreeCell;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import javafx.scene.control.TreeItem;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Controller for the folder selection screen.
 */
public class FolderSelectionController {
    
    @FXML
    private TreeView<Path> folderTree;
    
    @FXML
    private TextField depthInput;
    
    @FXML
    private Button analyzeButton;
    
    @FXML
    private Button backButton;
    
    @FXML
    private Label statusLabel;
    
    private final Set<Path> selectedPaths = new TreeSet<>();
    
    @FXML
    private void initialize() {
        depthInput.setText(String.valueOf(AppConfig.getDefaultAnalysisDepth()));
        
        // Find first existing base path, or use user's home directory
        Path startPath = AppConfig.getMediaBasePaths().stream()
            .filter(Files::exists)
            .findFirst()
            .orElse(Paths.get(System.getProperty("user.home")));
        
        // Build tree with checkboxes
        CheckBoxTreeItem<Path> root = buildCheckBoxTreeItem(startPath);
        root.setExpanded(true);
        folderTree.setRoot(root);
        
        // Customize tree cell display to show folder names properly
        folderTree.setCellFactory(tree -> new CheckBoxTreeCell<Path>() {
            @Override
            public void updateItem(Path path, boolean empty) {
                super.updateItem(path, empty);
                if (empty || path == null) {
                    setText(null);
                } else {
                    setText(path.getFileName() != null ? path.getFileName().toString() : path.toString());
                }
            }
        });
        
        // Handle keyboard shortcuts
        folderTree.setOnKeyPressed(this::handleKeyPress);
        folderTree.setEditable(false);
        
        // Update analyze button when selection changes
        folderTree.getSelectionModel().selectedItemProperty().addListener(
            (obs, oldVal, newVal) -> updateAnalyzeButton());
        
        // Listen to checkbox changes - use selectedProperty instead to avoid type issues
        root.selectedProperty().addListener((obs, wasSelected, isSelected) -> {
            Path path = root.getValue();
            if (path != null) {
                if (isSelected) {
                    selectedPaths.add(path);
                } else {
                    selectedPaths.remove(path);
                }
                updateAnalyzeButton();
            }
        });
        
        updateAnalyzeButton();
        folderTree.requestFocus();
        
        // Set tooltips
        depthInput.setTooltip(new Tooltip("Analysis depth (0 = current folder)"));
        analyzeButton.setTooltip(new Tooltip("Analyze selected folders"));
        backButton.setTooltip(new Tooltip("Back to menu (Esc)"));
    }
    
    private CheckBoxTreeItem<Path> buildCheckBoxTreeItem(Path path) {
        CheckBoxTreeItem<Path> item = new CheckBoxTreeItem<>(path);
        item.setExpanded(false);
        item.setIndependent(true); // Allow independent selection
        
        // Set display text
        item.setValue(path);
        
        // Lazy loading: only load children when expanded
        if (Files.isDirectory(path)) {
            // Add a dummy child to show the expand icon
            CheckBoxTreeItem<Path> dummy = new CheckBoxTreeItem<>(null);
            dummy.setValue(null);
            item.getChildren().add(dummy);
            
            item.expandedProperty().addListener((obs, wasExpanded, isExpanded) -> {
                if (isExpanded && item.getChildren().size() == 1 && item.getChildren().get(0).getValue() == null) {
                    // Remove dummy and load real children
                    item.getChildren().clear();
                    loadChildren(item, path);
                }
            });
        }
        
        return item;
    }
    
    private void loadChildren(CheckBoxTreeItem<Path> parent, Path parentPath) {
        if (!Files.isDirectory(parentPath)) {
            return;
        }
        
        try {
            Files.list(parentPath)
                .filter(Files::isDirectory)
                .sorted((p1, p2) -> p1.getFileName().toString().compareToIgnoreCase(p2.getFileName().toString()))
                .forEach(childPath -> {
                    CheckBoxTreeItem<Path> child = buildCheckBoxTreeItem(childPath);
                    parent.getChildren().add(child);
                    
                    // Listen to child checkbox changes - use selectedProperty instead
                    child.selectedProperty().addListener((obs, wasSelected, isSelected) -> {
                        Path pathValue = child.getValue();
                        if (pathValue != null) {
                            if (isSelected) {
                                selectedPaths.add(pathValue);
                            } else {
                                selectedPaths.remove(pathValue);
                            }
                            updateAnalyzeButton();
                        }
                    });
                });
        } catch (IOException e) {
            // Ignore errors
        }
    }
    
    @FXML
    private void handleKeyPress(KeyEvent event) {
        if (event.getCode() == KeyCode.S) {
            toggleSelection();
            event.consume();
        } else if (event.getCode() == KeyCode.ESCAPE) {
            try {
                handleBack();
            } catch (IOException e) {
                // Ignore
            }
            event.consume();
        }
    }
    
    private void toggleSelection() {
        TreeItem<Path> selected = folderTree.getSelectionModel().getSelectedItem();
        if (selected == null || !(selected instanceof CheckBoxTreeItem)) {
            return;
        }
        
        CheckBoxTreeItem<Path> checkBoxItem = (CheckBoxTreeItem<Path>) selected;
        Path path = checkBoxItem.getValue();
        
        if (path == null || !Files.isDirectory(path)) {
            showNotification("Only folders can be selected.", Alert.AlertType.WARNING);
            return;
        }
        
        // Toggle selection
        checkBoxItem.setSelected(!checkBoxItem.isSelected());
    }
    
    @FXML
    private void handleAnalyze() {
        List<Path> selectedFolders = getSelectedFolders();
        
        // If no folders are checked, try using the currently highlighted folder as fallback
        if (selectedFolders.isEmpty()) {
            TreeItem<Path> selectedItem = folderTree.getSelectionModel().getSelectedItem();
            if (selectedItem != null && selectedItem.getValue() != null && Files.isDirectory(selectedItem.getValue())) {
                selectedFolders.add(selectedItem.getValue());
            } else {
                showNotification("No folder selected.", Alert.AlertType.WARNING);
            return;
        }
        }
        
        try {
            int depth = Integer.parseInt(depthInput.getText());
            if (depth < 0) {
                showNotification("Depth must be a positive number.", Alert.AlertType.ERROR);
                return;
            }
            loadAnalysisScreen(selectedFolders, depth);
        } catch (NumberFormatException e) {
            showNotification("Invalid depth. Please enter a number.", Alert.AlertType.ERROR);
        }
        }
        
    private void loadAnalysisScreen(List<Path> folders, int depth) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/AnalysisScreen.fxml"));
            Parent root = loader.load();
            
            AnalysisController controller = loader.getController();
            controller.initializeAnalysis(folders, depth);
            
            Stage stage = (Stage) analyzeButton.getScene().getWindow();
            SceneNavigator.attach(stage, root);
            stage.setTitle("Media Toolkit - Analysis Report");

        } catch (IOException e) {
            // Print full stack trace to console
            System.err.println("ERROR: Failed to open analysis screen");
            e.printStackTrace();
            
            // Show detailed error dialog
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Error");
            alert.setHeaderText("Failed to open analysis screen");
            alert.setContentText("Error: " + e.getMessage() + "\n\nCheck console for full stack trace.");
            alert.showAndWait();
        }
    }
    
    @FXML
    private void handleBack() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/MainMenu.fxml"));
        Parent root = loader.load();
        Stage stage = (Stage) backButton.getScene().getWindow();
        SceneNavigator.attach(stage, root);
        stage.setTitle("Media Toolkit");
    }
    
    private List<Path> getSelectedFolders() {
        List<Path> selectedFolders = new ArrayList<>();
        for (Path path : selectedPaths) {
            if (Files.isDirectory(path)) {
                selectedFolders.add(path);
            }
        }
        return selectedFolders;
    }
    
    private void updateAnalyzeButton() {
        int selectedCount = selectedPaths.size();
        if (selectedCount > 0) {
            analyzeButton.setText("Analyze (" + selectedCount + ")");
        } else {
            analyzeButton.setText("Analyze");
        }
    }
    
    private void showNotification(String message, Alert.AlertType type) {
        ModernNotification.NotificationType notifType;
        switch (type) {
            case INFORMATION:
                notifType = ModernNotification.NotificationType.INFO;
                break;
            case WARNING:
                notifType = ModernNotification.NotificationType.WARNING;
                break;
            case ERROR:
                notifType = ModernNotification.NotificationType.ERROR;
                break;
            default:
                notifType = ModernNotification.NotificationType.INFO;
        }
        Stage stage = (Stage) backButton.getScene().getWindow();
        ModernNotification.show(stage, message, notifType);
    }
}
