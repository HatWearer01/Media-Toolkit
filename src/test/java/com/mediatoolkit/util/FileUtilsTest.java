package com.mediatoolkit.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FileUtilsTest {

    @Test
    void formatsHumanReadableSizes() {
        assertEquals("0 B", FileUtils.formatFileSize(0));
        assertEquals("1.00 KB", FileUtils.formatFileSize(1024));
        assertEquals("1.00 MB", FileUtils.formatFileSize(1024 * 1024));
        assertEquals("1.00 GB", FileUtils.formatFileSize(1024L * 1024L * 1024L));
    }
}

