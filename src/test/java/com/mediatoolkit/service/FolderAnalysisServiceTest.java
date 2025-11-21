package com.mediatoolkit.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class FolderAnalysisServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void detectsCrossDriveCounterparts() throws IOException {
        Path driveA = Files.createDirectories(tempDir.resolve("driveA/media"));
        Path driveB = Files.createDirectories(tempDir.resolve("driveB/media"));

        Path projectA = Files.createDirectories(driveA.resolve("projects/sample"));
        Path counterpartB = Files.createDirectories(driveB.resolve("projects/sample"));
        Files.writeString(projectA.resolve("notes.txt"), "line one\nline two");

        FolderAnalysisService service = new FolderAnalysisService(() -> List.of(driveA, driveB));
        FolderAnalysisService.AnalysisReport report =
            service.generateAnalysisReport(List.of(projectA), 1);

        String plainText = report.getPlainText();
        assertTrue(plainText.contains(projectA.toString()), "Primary folder should be listed");
        assertTrue(plainText.contains(counterpartB.toString()), "Counterpart folder should be listed");
        assertTrue(plainText.contains("CROSS-DRIVE COUNTERPART"), "Cross-drive markers should be present");
    }
}

