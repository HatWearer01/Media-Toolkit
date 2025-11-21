package com.mediatoolkit.ui.controllers;

import com.mediatoolkit.core.BackgroundTaskRunner;
import com.mediatoolkit.service.FolderAnalysisService;
import com.mediatoolkit.ui.components.ModernNotification;
import com.mediatoolkit.ui.util.SceneNavigator;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.geometry.Bounds;
import javafx.geometry.Orientation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import com.mediatoolkit.ui.components.ModernDialog;
import com.mediatoolkit.util.FileUtils;

/**
 * Controller for the analysis report screen.
 */
public class AnalysisController {

    private static final Logger LOGGER = LoggerFactory.getLogger(AnalysisController.class);
    
    @FXML
    private ScrollPane reportScrollPane;
    
    @FXML
    private VBox reportContainer;
    
    @FXML
    private ProgressIndicator progressIndicator;
    
    @FXML
    private Label statusLabel;
    
    @FXML
    private Button saveButton;
    
    @FXML
    private Button copyButton;
    
    @FXML
    private Button backButton;
    
    @FXML
    private Button openButton;
    
    @FXML
    private MenuButton displayOptionsMenu;
    
    @FXML
    private CheckMenuItem showSizeMenuItem;
    
    @FXML
    private CheckMenuItem showCreatedMenuItem;
    
    @FXML
    private CheckMenuItem showModifiedMenuItem;
    
    private final FolderAnalysisService analysisService = new FolderAnalysisService();
    private String fullReportPlain = "";
    private List<Path> pathsToAnalyze;
    private int maxDepth;
    private List<VBox> sectionCards = new ArrayList<>();
    private Text selectedTextNode = null; // Track selected item
    private Path selectedPath = null; // Track selected path
    private FolderAnalysisService.AnalysisOptions analysisOptions = FolderAnalysisService.AnalysisOptions.defaults();
    private long analysisRequestCounter = 0L;
    
    // Section info for markers
    private static class SectionInfo {
        final VBox card;
        final String type; // "CROSS_DRIVE", "NEW_FOLDER_GROUP", "ANALYZING"
        final String drive; // Drive letter if available
        
        SectionInfo(VBox card, String type, String drive) {
            this.card = card;
            this.type = type;
            this.drive = drive;
        }
    }
    private List<SectionInfo> sectionInfos = new ArrayList<>();
    
    @FXML
    private void initialize() {
        saveButton.setDisable(true);
        copyButton.setDisable(true);
        openButton.setDisable(true);
        
        // Configure ScrollPane
        reportScrollPane.setFitToWidth(true);
        reportScrollPane.setFitToHeight(true);
        reportScrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        reportScrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        reportScrollPane.setFocusTraversable(true); // Enable keyboard focus for shortcuts
        
        // Add style class for wider scrollbar
        reportScrollPane.getStyleClass().add("report-scroll-pane-wide");
        
        // Set tooltips
        saveButton.setTooltip(new Tooltip("Save report to a text file"));
        copyButton.setTooltip(new Tooltip("Copy report to clipboard"));
        openButton.setTooltip(new Tooltip("Open selected in file explorer (O)"));
        backButton.setTooltip(new Tooltip("Back (Esc)"));
        
        // Setup keyboard shortcuts
        reportScrollPane.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                try {
                    handleBack();
                } catch (IOException ex) {
                    // Ignore
                }
                e.consume();
            } else if (e.getCode() == KeyCode.O) {
                handleOpenLocation();
                e.consume();
            }
        });
        
        setupDisplayOptionsMenu();
    }
    
    public void initializeAnalysis(List<Path> paths, int depth) {
        this.pathsToAnalyze = (paths == null) ? Collections.emptyList() : new ArrayList<>(paths);
        this.maxDepth = depth;
        final long requestId = ++analysisRequestCounter;
        final List<Path> pathsSnapshot = new ArrayList<>(this.pathsToAnalyze);
        final int depthSnapshot = this.maxDepth;
        final FolderAnalysisService.AnalysisOptions optionsSnapshot = this.analysisOptions;
        
        statusLabel.setText("Analyzing folder(s), please wait...");
        progressIndicator.setVisible(true);
        reportContainer.getChildren().clear();
        Text loadingText = new Text("Loading...");
        loadingText.setStyle("-fx-fill: #d4d4d4; -fx-font-family: 'Consolas', monospace; -fx-font-size: 13px;");
        reportContainer.getChildren().add(loadingText);
        saveButton.setDisable(true);
        copyButton.setDisable(true);
        
        BackgroundTaskRunner.submit(
            "Folder analysis",
            () -> analysisService.generateAnalysisReport(pathsSnapshot, depthSnapshot, optionsSnapshot),
            report -> handleAnalysisSuccess(report, requestId),
            error -> handleAnalysisFailure(error, requestId)
        );
    }

    private void handleAnalysisSuccess(FolderAnalysisService.AnalysisReport report, long requestId) {
        if (requestId != analysisRequestCounter) {
            LOGGER.debug("Discarded stale analysis result (request {})", requestId);
            return;
        }
        progressIndicator.setVisible(false);

        // Clear container
        reportContainer.getChildren().clear();
        reportContainer.setSpacing(4);

        // Render the styled report
        renderStyledReport(report);
        fullReportPlain = report.getPlainText();

        statusLabel.setText("Analysis complete");
        statusLabel.getStyleClass().removeAll("success", "error", "warning");
        statusLabel.getStyleClass().add("success");
        saveButton.setDisable(false);
        copyButton.setDisable(false);
        // Reset selection when new report is loaded
        selectedTextNode = null;
        selectedPath = null;
        openButton.setDisable(true);
        reportScrollPane.requestFocus();
    }

    private void handleAnalysisFailure(Throwable exception, long requestId) {
        if (requestId != analysisRequestCounter) {
            LOGGER.debug("Discarded stale analysis failure (request {})", requestId);
            return;
        }
        progressIndicator.setVisible(false);

        LOGGER.error("Folder analysis failed", exception);
        String errorMessage = exception.getMessage();
        if (errorMessage == null || errorMessage.isEmpty()) {
            errorMessage = exception.getClass().getSimpleName();
        }

        statusLabel.setText("Analysis failed: " + errorMessage);
        statusLabel.getStyleClass().removeAll("success", "error", "warning");
        statusLabel.getStyleClass().add("error");

        StringBuilder errorDetails = new StringBuilder();
        errorDetails.append(escapeHtml(errorMessage));
        if (exception.getCause() != null) {
            errorDetails.append("\n\nCause: ").append(escapeHtml(exception.getCause().getMessage()));
        }

        reportContainer.getChildren().clear();
        Text errorTitle = new Text("Analysis Error");
        errorTitle.setStyle("-fx-fill: #f48771; -fx-font-size: 16px; -fx-font-weight: bold;");
        Text errorText = new Text(errorDetails.toString());
        errorText.setStyle("-fx-fill: #f48771; -fx-font-family: 'Consolas', monospace; -fx-font-size: 13px;");
        Text errorNote = new Text("\n\nCheck console for full stack trace.");
        errorNote.setStyle("-fx-fill: #858585; -fx-font-size: 11px;");
        reportContainer.getChildren().addAll(errorTitle, errorText, errorNote);
    }
    
    @FXML
    private void handleSaveReport() {
        if (fullReportPlain.isEmpty()) {
            showNotification("Report is empty.", Alert.AlertType.WARNING);
            return;
        }
        
        try {
            // Match Python: auto-save to current working directory with timestamp
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String reportFilename = "analysis_report_" + timestamp + ".txt";
            Path reportPath = Paths.get(System.getProperty("user.dir")).resolve(reportFilename);
            
            // Write file directly (no FileChooser - matches Python behavior)
            Files.writeString(reportPath, fullReportPlain, StandardCharsets.UTF_8);
            
            // Notify the user of success and the exact file path (matches Python)
            Stage stage = (Stage) saveButton.getScene().getWindow();
            ModernNotification.show(stage, "Report saved:\n" + reportPath, ModernNotification.NotificationType.SUCCESS, 5000);
            LOGGER.info("Analysis report saved to {}", reportPath);
        } catch (IOException e) {
            LOGGER.error("Failed to save report", e);
            showNotification("Failed to save report: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }
    
    @FXML
    private void handleCopyReport() {
        if (fullReportPlain.isEmpty()) {
            showNotification("Report is empty.", Alert.AlertType.WARNING);
            return;
        }
        
        try {
            Clipboard clipboard = Clipboard.getSystemClipboard();
            ClipboardContent content = new ClipboardContent();
            content.putString(fullReportPlain);
            clipboard.setContent(content);
            
            // Match Python: show non-blocking notifications with timeouts
            Stage stage = (Stage) copyButton.getScene().getWindow();
            ModernNotification.show(stage, "Copied to clipboard!", ModernNotification.NotificationType.SUCCESS, 4000);

            if (fullReportPlain.length() > 500_000) {
                ModernDialog.showInfoDialog((Stage) copyButton.getScene().getWindow(),
                    "Note: Large reports may be truncated.",
                    "The report is very large and might exceed the clipboard limit of some applications."
                );
            }
        } catch (Exception e) {
            LOGGER.error("Failed to copy report to clipboard", e);
            showNotification("Failed to copy: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }
    
    @FXML
    private void handleOpenLocation() {
        if (selectedPath != null) {
            try {
                FileUtils.openFileLocation(selectedPath);
                String name = selectedPath.getFileName() != null ? selectedPath.getFileName().toString() : selectedPath.toString();
                showNotification("Opening: " + name, Alert.AlertType.INFORMATION);
            } catch (IOException e) {
                showNotification("Failed to open location: " + e.getMessage(), Alert.AlertType.ERROR);
            }
        } else {
            showNotification("No item selected.", Alert.AlertType.WARNING);
        }
    }
    
    private void selectItem(Text textNode, Path path) {
        // Deselect previous item
        if (selectedTextNode != null) {
            selectedTextNode.setUnderline(false);
            selectedTextNode.getStyleClass().remove("selected-report-item");
        }
        
        // Select new item
        selectedTextNode = textNode;
        selectedPath = path;
        textNode.setUnderline(true);
        textNode.getStyleClass().add("selected-report-item");
        
        // Update button state
        openButton.setDisable(false);
    }
    
    @FXML
    private void handleBack() throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/MainMenu.fxml"));
        Parent root = loader.load();
        
        Stage stage = (Stage) backButton.getScene().getWindow();
        SceneNavigator.attach(stage, root);
        stage.setTitle("Media Toolkit");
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
    
    private void renderStyledReport(FolderAnalysisService.AnalysisReport report) {
        reportContainer.getChildren().clear();
        reportContainer.setSpacing(16);
        
        List<FolderAnalysisService.StyledLine> lines = report.getStyledLines();
        if (lines.isEmpty()) {
            return;
        }
        
        // Split report into sections with type information:
        // - "NEW FOLDER GROUP" starts a new card
        // - "CROSS-DRIVE COUNTERPART" starts a new card
        // - "Analyzing Contents of:" after the first one starts a new card
        List<SectionData> sectionDataList = new ArrayList<>();
        List<FolderAnalysisService.StyledLine> currentSection = new ArrayList<>();
        String currentSectionType = "ANALYZING";
        String currentDrive = "";
        
        for (FolderAnalysisService.StyledLine line : lines) {
            String text = line.getText();
            
            // Check if this line starts a new section
            boolean isNewSection = false;
            String sectionType = currentSectionType;
            String drive = currentDrive;
            
            if (text.contains("CROSS-DRIVE COUNTERPART")) {
                isNewSection = true;
                sectionType = "CROSS_DRIVE";
                // Try to extract drive from the line (e.g., "C:\" or "D:\")
                if (text.contains(":\\")) {
                    int driveIndex = text.indexOf(":\\");
                    if (driveIndex > 0) {
                        drive = text.substring(driveIndex - 1, driveIndex + 1);
                    }
                }
            } else if (text.contains("NEW FOLDER GROUP")) {
                isNewSection = true;
                sectionType = "NEW_FOLDER_GROUP";
                // Try to extract drive
                if (text.contains(":\\")) {
                    int driveIndex = text.indexOf(":\\");
                    if (driveIndex > 0) {
                        drive = text.substring(driveIndex - 1, driveIndex + 1);
                    }
                }
            } else if (text.contains("Analyzing Contents of:") && !currentSection.isEmpty()) {
                isNewSection = true;
                sectionType = "ANALYZING";
                // Try to extract drive
                if (text.contains(":\\")) {
                    int driveIndex = text.indexOf(":\\");
                    if (driveIndex > 0) {
                        drive = text.substring(driveIndex - 1, driveIndex + 1);
                    }
                }
            }
            
            if (isNewSection && !currentSection.isEmpty()) {
                // Save current section and start a new one
                sectionDataList.add(new SectionData(new ArrayList<>(currentSection), currentSectionType, currentDrive));
                currentSection.clear();
            }
            
            // Update current section type and drive
            if (isNewSection) {
                currentSectionType = sectionType;
                currentDrive = drive;
            }
            
            // Add line to current section (including the section marker itself)
            currentSection.add(line);
        }
        
        // Add the last section
        if (!currentSection.isEmpty()) {
            sectionDataList.add(new SectionData(currentSection, currentSectionType, currentDrive));
        }
        
        // Clear previous section cards
        sectionCards.clear();
        sectionInfos.clear();
        
        // Render each section in its own card
        for (SectionData sectionData : sectionDataList) {
            VBox sectionCard = new VBox(2);
            sectionCard.getStyleClass().add("report-section-card");
            sectionCard.setPadding(new javafx.geometry.Insets(20));
            
            for (FolderAnalysisService.StyledLine line : sectionData.lines) {
                if (line.getText().isEmpty()) {
                    // Add spacing for empty lines
                    Text emptyLine = new Text(" ");
                    emptyLine.setStyle("-fx-font-size: 4px;");
                    sectionCard.getChildren().add(emptyLine);
                } else {
                    Text textNode = new Text(line.getText());
                    String baseStyle = "-fx-font-family: 'SF Mono', 'Monaco', 'Menlo', 'Consolas', monospace;";
                    textNode.setStyle(line.getStyle() + " " + baseStyle);
                    
                    // Make file/folder items clickable and selectable
                    if (line.hasPath()) {
                        textNode.getStyleClass().add("clickable-report-item");
                        textNode.setCursor(javafx.scene.Cursor.HAND);
                        
                        // Store path as user data
                        textNode.getProperties().put("path", line.getPath());
                        
                        // Add click handler
                        textNode.setOnMouseClicked(e -> {
                            selectItem(textNode, line.getPath());
                            e.consume();
                        });
                        
                        // Add hover effect
                        textNode.setOnMouseEntered(e -> {
                            if (textNode != selectedTextNode) {
                                textNode.setUnderline(true);
                            }
                        });
                        textNode.setOnMouseExited(e -> {
                            if (textNode != selectedTextNode) {
                                textNode.setUnderline(false);
                            }
                        });
                    }
                    
                    sectionCard.getChildren().add(textNode);
                }
            }
            
            reportContainer.getChildren().add(sectionCard);
            sectionCards.add(sectionCard);
            sectionInfos.add(new SectionInfo(sectionCard, sectionData.type, sectionData.drive));
        }
        
        // After layout, add scrollbar markers
        Platform.runLater(() -> addScrollbarMarkers());
    }
    
    private void addScrollbarMarkers() {
        // Wait a bit more for layout to complete - need multiple passes for scrollbar to be ready
        Platform.runLater(() -> {
            Platform.runLater(() -> {
                // Find the vertical scrollbar
                ScrollBar vScrollBar = null;
                for (javafx.scene.Node node : reportScrollPane.lookupAll(".scroll-bar")) {
                    if (node instanceof ScrollBar) {
                        ScrollBar sb = (ScrollBar) node;
                        if (sb.getOrientation() == Orientation.VERTICAL) {
                            vScrollBar = sb;
                            break;
                        }
                    }
                }
                
                if (vScrollBar == null || sectionCards.size() <= 1) {
                    return; // No scrollbar or only one section, no markers needed
                }
                
                final ScrollBar scrollBar = vScrollBar; // Make effectively final for lambdas
                
                // Get content bounds
                Bounds contentBounds = reportContainer.getBoundsInLocal();
                double contentHeight = contentBounds.getHeight();
                double viewportHeight = reportScrollPane.getViewportBounds().getHeight();
                
                if (contentHeight <= viewportHeight) {
                    return; // Content fits, no scrolling needed
                }
                
            // Calculate marker positions for each section (skip first section)
            List<MarkerData> markerDataList = new ArrayList<>();
            for (int i = 1; i < sectionInfos.size(); i++) {
                SectionInfo sectionInfo = sectionInfos.get(i);
                Bounds cardBounds = sectionInfo.card.getBoundsInParent();
                double relativeY = cardBounds.getMinY() / contentHeight;
                if (relativeY > 0 && relativeY < 1) {
                    markerDataList.add(new MarkerData(relativeY, sectionInfo.type, sectionInfo.drive));
                }
            }
            
            if (markerDataList.isEmpty()) {
                return;
            }
                
                // Find the track node
                Region track = (Region) scrollBar.lookup(".track");
                if (track == null) {
                    return;
                }
                
                // Get the ScrollPane's parent (should be a StackPane based on FXML)
                javafx.scene.Node scrollPaneParent = reportScrollPane.getParent();
                if (!(scrollPaneParent instanceof Pane)) {
                    return;
                }
                
                Pane scrollPaneContainer = (Pane) scrollPaneParent;
                
                // Remove any existing marker container
                scrollPaneContainer.getChildren().removeIf(node -> 
                    node.getStyleClass().contains("scrollbar-marker-container"));
                
                // Create a container for markers - overlay on the ScrollPane
                Pane markerContainer = new Pane();
                markerContainer.getStyleClass().add("scrollbar-marker-container");
                markerContainer.setMouseTransparent(true);
                markerContainer.setPickOnBounds(false);
                
                // Add markers with simple, clear colors based on section type
                for (MarkerData markerData : markerDataList) {
                    Rectangle marker = new Rectangle(6, 5);
                    
                    // Simple, distinct colors for each section type
                    Color markerColor;
                    if ("CROSS_DRIVE".equals(markerData.type)) {
                        // Cross-drive: bright cyan (easy to spot)
                        markerColor = Color.rgb(0, 255, 255, 0.85);
                    } else if ("NEW_FOLDER_GROUP".equals(markerData.type)) {
                        // New folder group: bright orange (distinct from cyan)
                        markerColor = Color.rgb(255, 140, 0, 0.85);
                    } else {
                        // Analyzing: bright green (third distinct color)
                        markerColor = Color.rgb(0, 255, 127, 0.85);
                    }
                    
                    marker.setFill(markerColor);
                    marker.setStroke(Color.WHITE);
                    marker.setStrokeWidth(0.5);
                    marker.setArcWidth(2);
                    marker.setArcHeight(2);
                    
                    final Double markerPos = markerData.position; // Make effectively final
                    
                    // Function to update marker position
                    Runnable updatePosition = () -> {
                        try {
                            // Get bounds relative to the StackPane container
                            Bounds scrollPaneBounds = reportScrollPane.getBoundsInParent();
                            Bounds trackBounds = track.getBoundsInLocal();
                            double trackHeight = trackBounds.getHeight();
                            
                            if (trackHeight <= 0) return;
                            
                            // Convert track position: track (local) -> scrollbar (parent) -> StackPane
                            Bounds trackInScrollBar = track.localToParent(trackBounds);
                            Bounds scrollBarInStackPane = scrollBar.localToParent(scrollBar.getBoundsInLocal());
                            
                            // Calculate marker Y position on track
                            // markerPos is 0.0 to 1.0 representing content position
                            // We want the marker to align with the CENTER of the thumb
                            // So position marker at: markerPos * trackHeight (center position)
                            double markerCenterYOnTrack = markerPos * trackHeight;
                            
                            // Convert to StackPane coordinates
                            // Position marker center at the calculated position
                            double markerY = scrollBarInStackPane.getMinY() + trackInScrollBar.getMinY() + markerCenterYOnTrack - marker.getHeight() / 2;
                            
                            // Position marker on the right edge, aligned with scrollbar
                            double markerX = scrollPaneBounds.getWidth() - 18 + 2; // 18px scrollbar width, offset 2px
                            
                            marker.setLayoutX(markerX);
                            marker.setLayoutY(markerY);
                        } catch (Exception e) {
                            // Ignore layout errors
                        }
                    };
                    
                    // Initial position
                    updatePosition.run();
                    
                    // Update position when scrollbar or track changes
                    scrollBar.boundsInLocalProperty().addListener((obs, oldVal, newVal) -> updatePosition.run());
                    track.boundsInLocalProperty().addListener((obs, oldVal, newVal) -> updatePosition.run());
                    reportScrollPane.boundsInLocalProperty().addListener((obs, oldVal, newVal) -> updatePosition.run());
                    
                    markerContainer.getChildren().add(marker);
                }
                
                // Add marker container to ScrollPane's parent (overlay)
                scrollPaneContainer.getChildren().add(markerContainer);
            });
        });
    }
    
    private String escapeHtml(String text) {
        return text.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#39;");
    }
    
    // Helper class to hold section data
    private static class SectionData {
        final List<FolderAnalysisService.StyledLine> lines;
        final String type;
        final String drive;
        
        SectionData(List<FolderAnalysisService.StyledLine> lines, String type, String drive) {
            this.lines = lines;
            this.type = type;
            this.drive = drive;
        }
    }
    
    // Helper class to hold marker data
    private static class MarkerData {
        final double position;
        final String type;
        @SuppressWarnings("unused")
        final String drive; // Kept for potential future use
        
        MarkerData(double position, String type, String drive) {
            this.position = position;
            this.type = type;
            this.drive = drive;
        }
    }

    private void setupDisplayOptionsMenu() {
        if (displayOptionsMenu == null) {
            return;
        }

        Tooltip optionsTooltip = new Tooltip("Choose which extra file details appear in the report");
        displayOptionsMenu.setTooltip(optionsTooltip);

        showSizeMenuItem.setOnAction(e -> handleDisplayOptionsChanged());
        showCreatedMenuItem.setOnAction(e -> handleDisplayOptionsChanged());
        showModifiedMenuItem.setOnAction(e -> handleDisplayOptionsChanged());

        updateDisplayOptionsLabel();
    }

    private void handleDisplayOptionsChanged() {
        analysisOptions = new FolderAnalysisService.AnalysisOptions(
            showSizeMenuItem.isSelected(),
            showCreatedMenuItem.isSelected(),
            showModifiedMenuItem.isSelected()
        );
        updateDisplayOptionsLabel();

        if (pathsToAnalyze != null && !pathsToAnalyze.isEmpty()) {
            initializeAnalysis(pathsToAnalyze, maxDepth);
        }
    }

    private void updateDisplayOptionsLabel() {
        if (displayOptionsMenu == null) {
            return;
        }
        int selectedCount = 0;
        if (showSizeMenuItem != null && showSizeMenuItem.isSelected()) selectedCount++;
        if (showCreatedMenuItem != null && showCreatedMenuItem.isSelected()) selectedCount++;
        if (showModifiedMenuItem != null && showModifiedMenuItem.isSelected()) selectedCount++;

        String baseText = "Display Options";
        displayOptionsMenu.setText(selectedCount > 0 ? baseText + " (" + selectedCount + ")" : baseText);
    }
}

