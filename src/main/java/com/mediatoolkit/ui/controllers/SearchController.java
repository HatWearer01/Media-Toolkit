package com.mediatoolkit.ui.controllers;

import com.mediatoolkit.core.BackgroundTaskRunner;
import com.mediatoolkit.model.SearchResult;
import com.mediatoolkit.service.FileSearchService;
import com.mediatoolkit.ui.components.ModernDialog;
import com.mediatoolkit.ui.components.ModernNotification;
import com.mediatoolkit.ui.util.SceneNavigator;
import com.mediatoolkit.util.FileUtils;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

/**
 * Controller for the file search screen.
 */
public class SearchController {

    private static final Logger LOGGER = LoggerFactory.getLogger(SearchController.class);

    @FXML
    private TextField searchInput;
    
    @FXML
    private TableView<SearchResult> resultsTable;
    
    @FXML
    private TableColumn<SearchResult, String> sizeColumn;
    
    @FXML
    private TableColumn<SearchResult, String> typeColumn;
    
    @FXML
    private TableColumn<SearchResult, String> nameColumn;
    
    @FXML
    private TableColumn<SearchResult, String> locationColumn;
    
    @FXML
    private Label statusLabel;
    
    @FXML
    private ProgressIndicator progressIndicator;

    @FXML
    private Button searchButtonControl;
    
    @FXML
    private Button openButton;
    
    @FXML
    private Button copyButton;
    
    @FXML
    private Button analyzeButton;
    
    @FXML
    private Button backButton;
    
    @FXML
    private Label pageInfoLabel;
    
    @FXML
    private Label pageNumberLabel;
    
    @FXML
    private Button prevPageButton;
    
    @FXML
    private Button nextPageButton;

    @FXML
    private TextField pageJumpField;

    @FXML
    private Button pageJumpButton;
    
    private final FileSearchService searchService = new FileSearchService();
    private final ObservableList<SearchResult> searchResults = FXCollections.observableArrayList();
    private List<SearchResult> allResults = new java.util.ArrayList<>();
    private static final int RESULTS_PER_PAGE = 50;
    private int currentPage = 1;
    private int totalPages = 1;
    
    @FXML
    private void initialize() {
        // Setup table columns
        sizeColumn.setCellValueFactory(new PropertyValueFactory<>("sizeString"));
        typeColumn.setCellValueFactory(new PropertyValueFactory<>("type"));
        nameColumn.setCellValueFactory(new PropertyValueFactory<>("name"));
        locationColumn.setCellValueFactory(new PropertyValueFactory<>("location"));
        
        // Setup custom cell factory for type column with color coding
        typeColumn.setCellFactory(column -> new TableCell<SearchResult, String>() {
            @Override
            protected void updateItem(String type, boolean empty) {
                super.updateItem(type, empty);
                
                if (empty || type == null) {
                    setText(null);
                    setStyle("");
                    getStyleClass().removeAll("type-folder", "type-file");
                } else {
                    setText(type);
                    
                    // Apply color coding via CSS classes
                    getStyleClass().removeAll("type-folder", "type-file");
                    if (type.equals("[FOLDER]")) {
                        getStyleClass().add("type-folder");
                    } else if (type.equals("File")) {
                        getStyleClass().add("type-file");
                    }
                }
            }
        });
        
        resultsTable.setItems(searchResults);
        resultsTable.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);
        
        // Setup button states
        updateButtonStates();
        resultsTable.getSelectionModel().selectedItemProperty().addListener(
            (obs, oldVal, newVal) -> updateButtonStates());
        
        // Initialize pagination controls (disabled until search is performed)
        updatePagination();
        
        // Setup tooltips for controls
        searchInput.setTooltip(new Tooltip("Enter search terms and press Enter"));
        openButton.setTooltip(new Tooltip("Open selected in file explorer (O)"));
        copyButton.setTooltip(new Tooltip("Copy path to clipboard (C)"));
        analyzeButton.setTooltip(new Tooltip("Analyze selected folder (A)"));
        backButton.setTooltip(new Tooltip("Back to menu (Esc)"));
        prevPageButton.setTooltip(new Tooltip("Previous page"));
        nextPageButton.setTooltip(new Tooltip("Next page"));
        
        // Setup keyboard shortcuts
        searchInput.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                handleSearch();
            } else if (e.getCode() == KeyCode.ESCAPE) {
                try {
                    handleBack();
                } catch (IOException ex) {
                    // Ignore
                }
            }
        });
        
        resultsTable.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.O) {
                handleOpenLocation();
                e.consume();
            } else if (e.getCode() == KeyCode.C) {
                handleCopyPath();
                e.consume();
            } else if (e.getCode() == KeyCode.A) {
                handleAnalyzeFolder();
                e.consume();
            } else if (e.getCode() == KeyCode.ESCAPE) {
                try {
                    handleBack();
                } catch (IOException ex) {
                    // Ignore
                }
                e.consume();
            }
        });
        
        // Focus search input
        Platform.runLater(() -> searchInput.requestFocus());
    }
    
    @FXML
    private void handleSearch() {
        String searchTerm = searchInput.getText().trim();
        if (searchTerm.isEmpty()) {
            return;
        }
        
        // Clear previous results
        searchResults.clear();
        allResults.clear();
        currentPage = 1;
        totalPages = 1;
        updatePagination();
        statusLabel.setText("Searching for '" + searchTerm + "'...");
        setStatusState("warning");
        progressIndicator.setVisible(true);
        progressIndicator.setProgress(-1); // Indeterminate
        searchButtonControl.setDisable(true);

        BackgroundTaskRunner.submit(
            "Search [" + searchTerm + "]",
            () -> searchService.performSearch(searchTerm),
            results -> handleSearchSuccess(searchTerm, results),
            this::handleSearchFailure
        );
    }

    private void handleSearchSuccess(String searchTerm, List<SearchResult> results) {
        if (results.isEmpty()) {
            LOGGER.info("No matches for '{}'", searchTerm);
            statusLabel.setText("No matches found.");
            setStatusState("warning");
            updateTable(Collections.emptyList());
            // Reset pagination
            allResults.clear();
            currentPage = 1;
            totalPages = 1;
            updatePagination();
        } else {
            LOGGER.info("Found {} result(s) for '{}'", results.size(), searchTerm);
            allResults = results;
            totalPages = (int) Math.ceil((double) allResults.size() / RESULTS_PER_PAGE);
            currentPage = 1;
            displayCurrentPage();
            updatePagination();
            statusLabel.setText(results.size() + " results - Page " + currentPage + "/" + totalPages);
            setStatusState("success");
        }
        progressIndicator.setVisible(false);
        searchButtonControl.setDisable(false);
    }

    private void handleSearchFailure(Throwable throwable) {
        LOGGER.error("Search failed", throwable);
        progressIndicator.setVisible(false);
        searchButtonControl.setDisable(false);
        statusLabel.setText("Search failed: " + throwable.getMessage());
        setStatusState("error");
        updateTable(Collections.emptyList());
        // Reset pagination
        allResults.clear();
        currentPage = 1;
        totalPages = 1;
        updatePagination();
    }
    
    @FXML
    private void handleOpenLocation() {
        SearchResult selected = resultsTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            try {
                FileUtils.openFileLocation(selected.getPath());
                showNotification("Opening: " + selected.getName(), Alert.AlertType.INFORMATION);
            } catch (IOException e) {
                showNotification("Failed to open location: " + e.getMessage(), Alert.AlertType.ERROR);
            }
        } else {
            showNotification("No item selected.", Alert.AlertType.WARNING);
        }
    }

    @FXML
    private void handleCopyPath() {
        SearchResult selected = resultsTable.getSelectionModel().getSelectedItem();
        if (selected != null) {
            try {
                FileUtils.copyToClipboard(selected.getPath().toString());
                showNotification("Copied: " + selected.getName(), Alert.AlertType.INFORMATION);
            } catch (Exception e) {
                showNotification("Failed to copy: " + e.getMessage(), Alert.AlertType.ERROR);
            }
        } else {
            showNotification("No item selected.", Alert.AlertType.WARNING);
        }
    }

    @FXML
    private void handleAnalyzeFolder() {
        SearchResult selected = resultsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showNotification("No item highlighted.", Alert.AlertType.WARNING);
            return;
        }

        if (!"Folder".equals(selected.getType())) {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Selection Error");
            alert.setHeaderText(null);
            alert.setContentText("Only folders can be analyzed.");
            alert.showAndWait();
            return;
        }

        Path folderPath = selected.getPath();
        loadAnalysisScreen(folderPath);
    }
    
    @FXML
    private void handleBack() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/MainMenu.fxml"));
        Parent root = loader.load();
        Stage stage = (Stage) backButton.getScene().getWindow();
        SceneNavigator.attach(stage, root);
        stage.setTitle("Media Toolkit");
    }
    
    private void updateButtonStates() {
        SearchResult selected = resultsTable.getSelectionModel().getSelectedItem();
        boolean hasSelection = selected != null;
        openButton.setDisable(!hasSelection);
        copyButton.setDisable(!hasSelection);
        analyzeButton.setDisable(!hasSelection || (selected != null && !selected.isDirectory()));
    }
    
    private void loadAnalysisScreen(Path folderPath) {
        Stage stage = (Stage) analyzeButton.getScene().getWindow();
        String depthStr = ModernDialog.showTextInputDialog(stage, "Analysis Depth", "Enter depth:", 
            String.valueOf(com.mediatoolkit.config.AppConfig.getDefaultAnalysisDepth()));

        if (depthStr != null) {
            try {
                int depth = Integer.parseInt(depthStr);
                if (depth < 0) {
                    showNotification("Depth must be a positive number.", Alert.AlertType.ERROR);
                    return;
                }
                
                showNotification("Analyzing '" + folderPath.getFileName() + "' (depth " + depth + ")...", 
                                 Alert.AlertType.INFORMATION);

                Platform.runLater(() -> {
                    try {
                        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/AnalysisScreen.fxml"));
                        Parent root = loader.load();

                        AnalysisController controller = loader.getController();
                        controller.initializeAnalysis(Collections.singletonList(folderPath), depth);

                        SceneNavigator.attach(stage, root);
                        stage.setTitle("Media Toolkit - Analysis Report");

                    } catch (IOException e) {
                        LOGGER.error("Failed to open analysis screen", e);
                        Alert alert = new Alert(Alert.AlertType.ERROR);
                        alert.setTitle("Error");
                        alert.setHeaderText("Failed to open analysis screen");
                        alert.setContentText("Error: " + e.getMessage() + "\n\nCheck console for full stack trace.");
                        alert.showAndWait();
                    }
                });

            } catch (NumberFormatException e) {
                showNotification("Invalid depth. Please enter a number.", Alert.AlertType.ERROR);
            }
        }
    }
    
    @FXML
    private void handlePreviousPage() {
        if (currentPage > 1) {
            currentPage--;
            displayCurrentPage();
            updatePagination();
            resultsTable.requestFocus();
        }
    }
    
    @FXML
    private void handleNextPage() {
        if (currentPage < totalPages) {
            currentPage++;
            displayCurrentPage();
            updatePagination();
            resultsTable.requestFocus();
        }
    }

    @FXML
    private void handleJumpToPage() {
        if (totalPages <= 1) {
            return;
        }
        String text = pageJumpField.getText();
        if (text == null || text.isBlank()) {
            return;
        }
        try {
            int requested = Integer.parseInt(text.trim());
            if (requested < 1 || requested > totalPages) {
                showNotification("Page must be between 1 and " + totalPages, Alert.AlertType.WARNING);
                return;
            }
            currentPage = requested;
            displayCurrentPage();
            updatePagination();
            resultsTable.requestFocus();
        } catch (NumberFormatException ex) {
            showNotification("Enter a valid page number.", Alert.AlertType.ERROR);
        }
    }
    
    private void displayCurrentPage() {
        int startIndex = (currentPage - 1) * RESULTS_PER_PAGE;
        int endIndex = Math.min(startIndex + RESULTS_PER_PAGE, allResults.size());
        
        List<SearchResult> pageResults = allResults.subList(startIndex, endIndex);
        searchResults.setAll(pageResults);
        
        // Update status label
        if (!allResults.isEmpty()) {
            statusLabel.setText("Found " + allResults.size() + " result(s) - Showing " + 
                (startIndex + 1) + "-" + endIndex + " (page " + currentPage + " of " + totalPages + ")");
        }

        if (pageJumpField != null) {
            pageJumpField.clear();
        }
    }
    
    private void updatePagination() {
        pageInfoLabel.setText("Page " + currentPage + "/" + totalPages);
        pageNumberLabel.setText(String.valueOf(currentPage));

        // Enable/disable pagination buttons based on current page and total pages
        boolean hasMultiplePages = totalPages > 1;
        prevPageButton.setDisable(!hasMultiplePages || currentPage <= 1);
        nextPageButton.setDisable(!hasMultiplePages || currentPage >= totalPages);
        
        // Enable/disable page jump controls only if there are multiple pages
        pageJumpField.setDisable(!hasMultiplePages);
        pageJumpButton.setDisable(!hasMultiplePages);
    }
    
    private void updateTable(List<SearchResult> newResults) {
        resultsTable.getItems().setAll(newResults);
        resultsTable.refresh();
        if (newResults.isEmpty()) {
            resultsTable.setPlaceholder(new Label("No results to display."));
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
        Stage stage = (Stage) searchInput.getScene().getWindow();
        ModernNotification.show(stage, message, notifType);
    }

    private void setSearchControlsDisabled(boolean disabled) {
        if (searchInput != null) {
            searchInput.setDisable(disabled);
        }
        if (searchButtonControl != null) {
            searchButtonControl.setDisable(disabled);
        }
    }

    private void setStatusState(String state) {
        statusLabel.getStyleClass().removeAll("success", "error", "warning");
        if (state != null && !state.isBlank()) {
            statusLabel.getStyleClass().add(state);
        }
    }
}

