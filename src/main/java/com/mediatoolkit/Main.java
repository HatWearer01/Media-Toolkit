package com.mediatoolkit;

/**
 * A separate launcher class to start the JavaFX application.
 * This is needed to create a runnable JAR with Maven Shade Plugin
 * that works with modern JavaFX.
 */
public class Main {
    public static void main(String[] args) {
        // This will call the main method in your actual JavaFX application class
        MediaToolkitApp.main(args);
    }
}