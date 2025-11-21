package com.mediatoolkit.model;

import java.nio.file.Path;

/**
 * Represents a search result item (file or folder).
 */
public class SearchResult {
    private final Path path;
    private final boolean isDirectory;
    private final String sizeString;
    private final String type;
    
    public SearchResult(Path path, boolean isDirectory, String sizeString, String type) {
        this.path = path;
        this.isDirectory = isDirectory;
        this.sizeString = sizeString;
        this.type = type;
    }
    
    public Path getPath() {
        return path;
    }
    
    public boolean isDirectory() {
        return isDirectory;
    }
    
    public String getSizeString() {
        return sizeString;
    }
    
    public String getType() {
        return type;
    }
    
    public String getName() {
        return path.getFileName().toString();
    }
    
    public String getLocation() {
        return path.getParent() != null ? path.getParent().toString() : "";
    }
}

