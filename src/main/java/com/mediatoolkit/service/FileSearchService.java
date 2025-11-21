package com.mediatoolkit.service;

import com.mediatoolkit.model.SearchResult;
import com.mediatoolkit.util.FileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * Service for searching files and folders.
 */
public class FileSearchService {

    private static final Logger LOGGER = LoggerFactory.getLogger(FileSearchService.class);

    private final Supplier<List<Path>> basePathSupplier;

    public FileSearchService() {
        this(com.mediatoolkit.config.AppConfig::getMediaBasePaths);
    }

    public FileSearchService(Supplier<List<Path>> basePathSupplier) {
        this.basePathSupplier = Objects.requireNonNull(basePathSupplier, "basePathSupplier");
    }

    /**
     * Searches for files and folders matching the search term across all base paths.
     */
    public List<SearchResult> performSearch(String searchTerm) {
        if (searchTerm == null) {
            return Collections.emptyList();
        }

        String normalizedTerm = searchTerm.trim();
        if (normalizedTerm.isEmpty()) {
            return Collections.emptyList();
        }

        long start = System.currentTimeMillis();
        List<SearchResult> foundItems = new ArrayList<>();
        String[] searchWords = normalizedTerm.toLowerCase().split("\\s+");

        List<Path> basePaths = basePathSupplier.get();
        LOGGER.info("Executing search across {} base path(s) for query '{}'", basePaths.size(), normalizedTerm);

        for (Path basePath : basePaths) {
            if (!Files.exists(basePath)) {
                LOGGER.warn("Base path '{}' is not accessible. Skipping.", basePath);
                continue;
            }

            try (Stream<Path> paths = Files.walk(basePath)) {
                paths.forEach(itemPath -> {
                    try {
                        // Skip if path doesn't exist
                        if (!Files.exists(itemPath)) {
                            return;
                        }
                        
                        String name = itemPath.getFileName().toString();
                        String nameLower = name.toLowerCase();
                        
                        // Check if all search words are in the name
                        boolean matches = true;
                        for (String word : searchWords) {
                            if (!nameLower.contains(word)) {
                                matches = false;
                                break;
                            }
                        }
                        
                        if (matches) {
                            boolean isDir = Files.isDirectory(itemPath);
                            String sizeStr = "";
                            String type = isDir ? "[FOLDER]" : "File";
                            
                            if (!isDir) {
                                try {
                                    long size = Files.size(itemPath);
                                    sizeStr = FileUtils.formatFileSize(size);
                                } catch (IOException e) {
                                    // Ignore size errors
                                }
                            }
                            
                            foundItems.add(new SearchResult(itemPath, isDir, sizeStr, type));
                        }
                    } catch (Exception e) {
                        // Skip files we can't access (permissions, etc.)
                    }
                });
            } catch (IOException | SecurityException e) {
                LOGGER.warn("Skipping base path '{}' due to error: {}", basePath, e.getMessage());
            }
        }

        // Sort: directories first, then by parent path, then by name
        foundItems.sort(Comparator
            .comparing((SearchResult r) -> !r.isDirectory())
            .thenComparing(r -> r.getPath().getParent() != null ? 
                r.getPath().getParent().toString().toLowerCase() : "")
            .thenComparing(r -> r.getName().toLowerCase()));

        LOGGER.info("Search for '{}' completed with {} result(s) in {} ms",
            normalizedTerm, foundItems.size(), System.currentTimeMillis() - start);
        return foundItems;
    }
}

