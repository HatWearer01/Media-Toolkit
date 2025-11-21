package com.mediatoolkit.service;

import com.mediatoolkit.config.AppConfig;
import com.mediatoolkit.util.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.FileTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.function.Supplier;

/**
 * Service for analyzing folder contents and generating reports.
 */
public class FolderAnalysisService {

    private static final Logger LOGGER = LoggerFactory.getLogger(FolderAnalysisService.class);
    private static final DateTimeFormatter FILE_TIME_FORMATTER =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String DETAIL_LINE_STYLE =
        "-fx-fill: #9cdcfe; -fx-font-size: 12px; -fx-font-family: 'Consolas', monospace;";

    private final Supplier<List<Path>> basePathSupplier;

    public FolderAnalysisService() {
        this(AppConfig::getMediaBasePaths);
    }

    public FolderAnalysisService(Supplier<List<Path>> basePathSupplier) {
        this.basePathSupplier = Objects.requireNonNull(basePathSupplier, "basePathSupplier");
    }

    /**
     * Generates an analysis report for the given paths.
     * Returns both HTML (for display) and plain (for saving/copying) versions.
     */
    public AnalysisReport generateAnalysisReport(List<Path> initialPaths, int maxDepth) {
        return generateAnalysisReport(initialPaths, maxDepth, AnalysisOptions.defaults());
    }

    public AnalysisReport generateAnalysisReport(List<Path> initialPaths, int maxDepth, AnalysisOptions options) {
        AnalysisOptions effectiveOptions = options == null ? AnalysisOptions.defaults() : options;
        List<StyledLine> styledLines = new ArrayList<>();
        List<String> plainLines = new ArrayList<>();
        
        // Group paths by their relative path across drives
        // Match Python: paths within base paths are grouped for cross-drive analysis
        // Paths outside base paths are analyzed individually (improvement over Python)
        Map<String, Set<Path>> groupedPaths = new TreeMap<>();
        List<Path> ungroupedPaths = new ArrayList<>();
        
        List<Path> configuredBases = basePathSupplier.get();
        LOGGER.info("Generating analysis report for {} folder(s) using {} configured base path(s)",
            initialPaths.size(), configuredBases.size());

        for (Path startPath : initialPaths) {
            // Skip if not a directory
            if (!Files.isDirectory(startPath)) {
                LOGGER.warn("Skipping '{}' because it is not a directory or is inaccessible", startPath);
                continue;
            }
            
            Path relativePath = null;
            Path baseOfStartPath = null;
            
            // Find which base path this belongs to
            // Match Python: base in start_path.parents or base == start_path
            for (Path base : configuredBases) {
                if (startPath.equals(base)) {
                    relativePath = base.relativize(startPath);
                    baseOfStartPath = base;
                    break;
                }
                // Check if base is in the parent chain (matches Python's "base in start_path.parents")
                Path current = startPath;
                boolean found = false;
                while (current != null && !current.equals(current.getRoot())) {
                    if (current.equals(base)) {
                        found = true;
                        break;
                    }
                    current = current.getParent();
                }
                if (found) {
                    relativePath = base.relativize(startPath);
                    baseOfStartPath = base;
                    break;
                }
            }
            
            // Match Python: if relative_path is not None, add to grouped_paths for cross-drive analysis
            if (relativePath != null) {
                // Match Python: group_key = relative_path.as_posix()
                String groupKey = relativePath.toString().replace('\\', '/');
                groupedPaths.computeIfAbsent(groupKey, k -> new HashSet<>()).add(startPath);
                
                // Find counterparts on other drives
                // Match Python: for other_base in MEDIA_BASE_PATHS
                for (Path otherBase : configuredBases) {
                    if (!otherBase.equals(baseOfStartPath)) {
                        Path counterpart = otherBase.resolve(relativePath);
                        // Match Python: if counterpart.is_dir()
                        if (Files.isDirectory(counterpart)) {
                            groupedPaths.get(groupKey).add(counterpart);
                        }
                    }
                }
            } else {
                // Paths outside base paths: analyze individually (improvement - Python skips these)
                ungroupedPaths.add(startPath);
            }
        }
        
        // Process grouped paths (within base paths - with cross-drive analysis)
        boolean isFirstGroup = true;
        for (Map.Entry<String, Set<Path>> entry : groupedPaths.entrySet()) {
            if (!isFirstGroup) {
                String separator = "*".repeat(35) + " NEW FOLDER GROUP " + "*".repeat(35);
                styledLines.add(new StyledLine(separator, "-fx-fill: #569cd6; -fx-font-weight: bold; -fx-font-size: 13px; -fx-padding: 16px 0;"));
                styledLines.add(new StyledLine("", "")); // Empty line
                plainLines.add("\n" + separator + "\n");
            }
            isFirstGroup = false;
            
            List<Path> sortedPaths = entry.getValue().stream()
                .sorted(Comparator.comparing(Path::toString))
                .collect(Collectors.toList());
            
            boolean isFirstInGroup = true;
            for (Path targetFolder : sortedPaths) {
                if (!isFirstInGroup) {
                    String counterpart = "=".repeat(30) + " (CROSS-DRIVE COUNTERPART) " + "=".repeat(30);
                    styledLines.add(new StyledLine(counterpart, "-fx-fill: #c586c0; -fx-font-weight: bold; -fx-font-size: 13px; -fx-padding: 12px 0;"));
                    styledLines.add(new StyledLine("", "")); // Empty line
                    plainLines.add("\n" + counterpart + "\n");
                }
                isFirstInGroup = false;
                
                String title = "Analyzing Contents of: " + targetFolder;
                styledLines.add(new StyledLine(title, "-fx-fill: #dcdcaa; -fx-font-weight: bold; -fx-font-size: 15px; -fx-padding: 16px 0 8px 0;"));
                styledLines.add(new StyledLine("", "")); // Empty line
                plainLines.add("\n--- " + title + " ---");
                plainLines.add("");
                
                try {
                    List<Path> topLevelItems = Files.list(targetFolder)
                        .sorted(Comparator
                            .comparing((Path p) -> !Files.isDirectory(p))
                            .thenComparing(p -> p.getFileName().toString().toLowerCase()))
                        .collect(Collectors.toList());
                    
                    for (int i = 0; i < topLevelItems.size(); i++) {
                        boolean isLast = (i == topLevelItems.size() - 1);
                        processPathEntryStyled(topLevelItems.get(i), 0, "", isLast,
                            styledLines, plainLines, maxDepth, effectiveOptions);
                    }
                } catch (Exception e) {
                    String msg = "ERROR: Cannot access '" + targetFolder + "'. Reason: " + e.getMessage();
                    styledLines.add(new StyledLine(msg, "-fx-fill: #f48771; -fx-font-style: italic; -fx-font-size: 13px;"));
                    plainLines.add(msg);
                }
            }
        }
        
        // Process ungrouped paths (outside base paths - analyze individually)
        for (Path ungroupedPath : ungroupedPaths) {
            if (!isFirstGroup) {
                String separator = "*".repeat(35) + " NEW FOLDER GROUP " + "*".repeat(35);
                styledLines.add(new StyledLine(separator, "-fx-fill: #569cd6; -fx-font-weight: bold; -fx-font-size: 13px; -fx-padding: 16px 0;"));
                styledLines.add(new StyledLine("", "")); // Empty line
                plainLines.add("\n" + separator + "\n");
            }
            isFirstGroup = false;
            
            String title = "Analyzing Contents of: " + ungroupedPath;
            styledLines.add(new StyledLine(title, "-fx-fill: #dcdcaa; -fx-font-weight: bold; -fx-font-size: 15px; -fx-padding: 16px 0 8px 0;"));
            styledLines.add(new StyledLine("", "")); // Empty line
            plainLines.add("\n--- " + title + " ---");
            plainLines.add("");
            
            try {
                List<Path> topLevelItems = Files.list(ungroupedPath)
                    .sorted(Comparator
                        .comparing((Path p) -> !Files.isDirectory(p))
                        .thenComparing(p -> p.getFileName().toString().toLowerCase()))
                    .collect(Collectors.toList());
                
                for (int i = 0; i < topLevelItems.size(); i++) {
                    boolean isLast = (i == topLevelItems.size() - 1);
                    processPathEntryStyled(topLevelItems.get(i), 0, "", isLast,
                        styledLines, plainLines, maxDepth, effectiveOptions);
                }
            } catch (Exception e) {
                String msg = "ERROR: Cannot access '" + ungroupedPath + "'. Reason: " + e.getMessage();
                styledLines.add(new StyledLine(msg, "-fx-fill: #f48771; -fx-font-style: italic; -fx-font-size: 13px;"));
                plainLines.add(msg);
            }
        }
        
        // If no content was generated, add a message
        if (groupedPaths.isEmpty() && ungroupedPaths.isEmpty()) {
            styledLines.add(new StyledLine("No Folders to Analyze", "-fx-fill: #dcdcaa; -fx-font-weight: bold; -fx-font-size: 16px; -fx-padding: 24px 0;"));
            styledLines.add(new StyledLine("No valid folders were found in the selected paths.", "-fx-fill: #858585; -fx-font-size: 13px;"));
        }
        
        return new AnalysisReport(styledLines, String.join("\n", plainLines));
    }
    
    private void processPathEntryStyled(Path itemPath, int indentLevel, String prefix,
                                        boolean isLast, List<StyledLine> styledLines,
                                        List<String> plainLines, int maxDepth,
                                        AnalysisOptions options) {
        String connector = isLast ? "└── " : "├── ";
        String indent = "    ".repeat(indentLevel);
        
        try {
            if (Files.isDirectory(itemPath)) {
                String folderText = indent + "📁 " + itemPath.getFileName() + "/";
                styledLines.add(new StyledLine(folderText, "-fx-fill: #4ec9b0; -fx-font-weight: 600; -fx-font-size: 13px; -fx-font-family: 'Consolas', monospace;", itemPath));
                plainLines.add(prefix + connector + itemPath.getFileName() + "/");
                
                if (indentLevel < maxDepth) {
                    String childPrefix = prefix + (isLast ? "    " : "│   ");
                    try (Stream<Path> children = Files.list(itemPath)) {
                        List<Path> childList = children
                            .sorted(Comparator
                                .comparing((Path p) -> !Files.isDirectory(p))
                                .thenComparing(p -> p.getFileName().toString().toLowerCase()))
                            .collect(Collectors.toList());
                        
                        for (int i = 0; i < childList.size(); i++) {
                            boolean isChildLast = (i == childList.size() - 1);
                            processPathEntryStyled(childList.get(i), indentLevel + 1,
                                childPrefix, isChildLast, styledLines, plainLines, maxDepth, options);
                        }
                    }
                }
            } else {
                String fileText = indent + "📄 " + itemPath.getFileName();
                styledLines.add(new StyledLine(fileText, "-fx-fill: #d4d4d4; -fx-font-size: 13px; -fx-font-family: 'Consolas', monospace;", itemPath));
                plainLines.add(prefix + connector + itemPath.getFileName());

                appendFileDetails(itemPath, indentLevel, prefix, isLast, styledLines, plainLines, options);
                
                // Preview text files
                String suffix = itemPath.getFileName().toString();
                int lastDot = suffix.lastIndexOf('.');
                if (lastDot >= 0) {
                    String ext = suffix.substring(lastDot).toUpperCase();
                    if (AppConfig.TEXT_EXTENSIONS.contains(ext)) {
                        try {
                            long size = Files.size(itemPath);
                            if (size > 0) {
                                previewTextFileStyled(itemPath, indentLevel + 1, 
                                    prefix + (isLast ? "    " : "│   "), 
                                    styledLines, plainLines);
                            }
                        } catch (IOException e) {
                            // Ignore preview errors
                        }
                    }
                }
            }
        } catch (Exception e) {
            String errorMsg = "<Could not read content: " + e.getMessage() + ">";
            String errorText = indent + "    " + errorMsg;
            styledLines.add(new StyledLine(errorText, "-fx-fill: #f48771; -fx-font-style: italic; -fx-font-size: 13px;"));
            plainLines.add(prefix + (isLast ? "    " : "│   ") + "    " + errorMsg);
        }
    }
    
    private void previewTextFileStyled(Path filePath, int indentLevel, String prefixPlain,
                                       List<StyledLine> styledLines, List<String> plainLines) {
        try {
            // Match Python: lines = [line.strip() for line in f][:MAX_PREVIEW_LINES]
            // Try multiple encodings to handle files that aren't UTF-8
            // Python uses: encoding='utf-8', errors='ignore'
            List<String> lines = readTextFileWithFallback(filePath);
            
            // Check if any line is non-empty (matches Python's any(lines))
            boolean hasNonEmpty = lines.stream().anyMatch(line -> !line.isEmpty());
            if (!lines.isEmpty() && hasNonEmpty) {
                String indent = "    ".repeat(indentLevel);
                styledLines.add(new StyledLine(indent + "╭─ Content Preview ─╮", "-fx-fill: #569cd6; -fx-font-weight: bold; -fx-font-size: 13px; -fx-font-family: 'Consolas', monospace;"));
                for (String line : lines) {
                    styledLines.add(new StyledLine(indent + "│ " + line, "-fx-fill: #858585; -fx-font-size: 13px; -fx-font-family: 'Consolas', monospace;"));
                }
                styledLines.add(new StyledLine(indent + "╰───────────────────╯", "-fx-fill: #569cd6; -fx-font-weight: bold; -fx-font-size: 13px; -fx-font-family: 'Consolas', monospace;"));
                
                plainLines.add(prefixPlain + "╭─ Content Preview ─╮");
                for (String line : lines) {
                    plainLines.add(prefixPlain + "│ " + line);
                }
                plainLines.add(prefixPlain + "╰───────────────────╯");
            }
        } catch (IOException e) {
            String msg = "<Preview failed: " + e.getMessage() + ">";
            String indent = "    ".repeat(indentLevel);
            styledLines.add(new StyledLine(indent + msg, "-fx-fill: #f48771; -fx-font-style: italic; -fx-font-size: 13px;"));
            plainLines.add(prefixPlain + msg);
        }
    }

    private void appendFileDetails(Path itemPath, int indentLevel, String prefix, boolean isLast,
                                   List<StyledLine> styledLines, List<String> plainLines,
                                   AnalysisOptions options) {
        if (options == null || !options.shouldShowAnyDetails()) {
            return;
        }

        String detailIndent = "    ".repeat(indentLevel + 1);
        String plainDetailPrefix = prefix + (isLast ? "    " : "│   ");
        BasicFileAttributes attrs = null;

        if (options.requiresFileAttributes()) {
            try {
                attrs = Files.readAttributes(itemPath, BasicFileAttributes.class);
            } catch (IOException e) {
                LOGGER.debug("Could not read file attributes for {}: {}", itemPath, e.getMessage());
            }
        }

        if (options.isShowFileSize()) {
            String sizeText = resolveFileSize(itemPath, attrs);
            String detailLine = detailIndent + "• Size: " + sizeText;
            styledLines.add(new StyledLine(detailLine, DETAIL_LINE_STYLE));
            plainLines.add(plainDetailPrefix + "   • Size: " + sizeText);
        }

        if (options.isShowCreatedDate()) {
            String createdText = attrs != null ? formatFileTime(attrs.creationTime()) : "Unknown";
            String detailLine = detailIndent + "• Created: " + createdText;
            styledLines.add(new StyledLine(detailLine, DETAIL_LINE_STYLE));
            plainLines.add(plainDetailPrefix + "   • Created: " + createdText);
        }

        if (options.isShowModifiedDate()) {
            String modifiedText = attrs != null ? formatFileTime(attrs.lastModifiedTime()) : "Unknown";
            String detailLine = detailIndent + "• Modified: " + modifiedText;
            styledLines.add(new StyledLine(detailLine, DETAIL_LINE_STYLE));
            plainLines.add(plainDetailPrefix + "   • Modified: " + modifiedText);
        }
    }

    private String resolveFileSize(Path itemPath, BasicFileAttributes attrs) {
        try {
            long size = attrs != null ? attrs.size() : Files.size(itemPath);
            return FileUtils.formatFileSize(size);
        } catch (IOException e) {
            LOGGER.debug("Unable to determine size for {}: {}", itemPath, e.getMessage());
            return "Unknown";
        }
    }

    private String formatFileTime(FileTime time) {
        if (time == null) {
            return "Unknown";
        }
        return FILE_TIME_FORMATTER.format(time.toInstant().atZone(ZoneId.systemDefault()));
    }
    
    /**
     * Reads a text file trying multiple encodings in order of likelihood.
     * Matches Python's behavior: encoding='utf-8', errors='ignore'
     */
    private List<String> readTextFileWithFallback(Path filePath) throws IOException {
        // Try encodings in order: UTF-8, Windows-1252, ISO-8859-1, US-ASCII
        Charset[] encodings = {
            StandardCharsets.UTF_8,
            Charset.forName("Windows-1252"),
            StandardCharsets.ISO_8859_1,
            StandardCharsets.US_ASCII
        };
        
        for (Charset charset : encodings) {
            try {
                return Files.lines(filePath, charset)
                    .limit(AppConfig.MAX_PREVIEW_LINES)
                    .map(String::trim)
                    .collect(Collectors.toList());
            } catch (java.nio.charset.MalformedInputException e) {
                // Try next encoding
                continue;
            }
        }
        
        // If all encodings fail, try UTF-8 with replacement character for malformed input
        // This matches Python's errors='ignore' behavior
        try {
            CharsetDecoder decoder = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPLACE)
                .onUnmappableCharacter(CodingErrorAction.REPLACE);
            
            List<String> lines = new ArrayList<>();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(Files.newInputStream(filePath), decoder))) {
                String line;
                int count = 0;
                while ((line = reader.readLine()) != null && count < AppConfig.MAX_PREVIEW_LINES) {
                    lines.add(line.trim());
                    count++;
                }
            }
            return lines;
        } catch (Exception e) {
            // Last resort: return empty list
            return Collections.emptyList();
        }
    }
    
    /**
     * Represents a styled line in the report.
     */
    public static class StyledLine {
        private final String text;
        private final String style; // CSS style string for JavaFX
        private final Path path; // Optional path for file/folder items
        
        public StyledLine(String text, String style) {
            this.text = text;
            this.style = style;
            this.path = null;
        }
        
        public StyledLine(String text, String style, Path path) {
            this.text = text;
            this.style = style;
            this.path = path;
        }
        
        public String getText() { return text; }
        public String getStyle() { return style; }
        public Path getPath() { return path; }
        public boolean hasPath() { return path != null; }
    }
    
    /**
     * Container for analysis report data.
     */
    public static class AnalysisReport {
        private final List<StyledLine> styledLines;
        private final String plainText;
        
        public AnalysisReport(List<StyledLine> styledLines, String plainText) {
            this.styledLines = styledLines;
            this.plainText = plainText;
        }
        
        public List<StyledLine> getStyledLines() {
            return styledLines;
        }
        
        public String getPlainText() {
            return plainText;
        }
    }

    /**
     * Options that control which extra details are shown for each file.
     */
    public static class AnalysisOptions {
        private final boolean showFileSize;
        private final boolean showCreatedDate;
        private final boolean showModifiedDate;

        public AnalysisOptions(boolean showFileSize, boolean showCreatedDate, boolean showModifiedDate) {
            this.showFileSize = showFileSize;
            this.showCreatedDate = showCreatedDate;
            this.showModifiedDate = showModifiedDate;
        }

        public static AnalysisOptions defaults() {
            return new AnalysisOptions(false, false, false);
        }

        public boolean isShowFileSize() {
            return showFileSize;
        }

        public boolean isShowCreatedDate() {
            return showCreatedDate;
        }

        public boolean isShowModifiedDate() {
            return showModifiedDate;
        }

        public boolean shouldShowAnyDetails() {
            return showFileSize || showCreatedDate || showModifiedDate;
        }

        public boolean requiresFileAttributes() {
            return showFileSize || showCreatedDate || showModifiedDate;
        }
    }
}

