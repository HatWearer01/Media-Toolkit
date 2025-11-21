#!/bin/bash
# Build script to create a portable application using jpackage (Linux/macOS)

echo "========================================"
echo "Building Media Toolkit Portable App"
echo "========================================"
echo

# Check if Java is available
if ! command -v java &> /dev/null; then
    echo "ERROR: Java is not installed or not in PATH"
    echo "Please install Java 17 or higher from https://adoptium.net/"
    exit 1
fi

# Check if jpackage is available
if ! command -v jpackage &> /dev/null; then
    echo "ERROR: jpackage is not available"
    echo "jpackage comes with JDK 14+. Make sure you're using a JDK, not just JRE."
    echo "Download JDK from: https://adoptium.net/"
    exit 1
fi

# Check if Maven is available
if ! command -v mvn &> /dev/null; then
    echo "ERROR: Maven is not installed or not in PATH"
    echo "Please install Maven:"
    echo "  macOS: brew install maven"
    echo "  Linux: sudo apt install maven (Debian/Ubuntu) or sudo yum install maven (RHEL/CentOS)"
    exit 1
fi

echo "Step 1: Cleaning previous build..."
mvn clean
if [ $? -ne 0 ]; then
    echo "ERROR: Maven clean failed"
    exit 1
fi

echo
echo "Step 2: Building JAR with all dependencies..."
mvn package
if [ $? -ne 0 ]; then
    echo "ERROR: Maven package failed"
    exit 1
fi

echo
echo "Step 3a: Preparing JavaFX modules for jpackage..."
# Download JavaFX modules to a directory jpackage can use
if [ ! -d "target/javafx-modules" ]; then
    echo "Downloading JavaFX SDK modules..."
    mvn dependency:copy-dependencies -DoutputDirectory=target/javafx-modules -DincludeArtifactIds=javafx-controls,javafx-fxml,javafx-base,javafx-graphics
    if [ $? -ne 0 ]; then
        echo "ERROR: Failed to download JavaFX modules"
        exit 1
    fi
fi

echo
echo "Step 3b: Creating portable app image with jpackage..."
echo "This may take a few minutes..."

# Remove old app image if it exists
if [ -d "MediaToolkit" ]; then
    echo "Removing old app image..."
    rm -rf "MediaToolkit"
fi

# Detect OS
OS="$(uname -s)"
case "${OS}" in
    Linux*)     TYPE="app-image" ;;
    Darwin*)    TYPE="app-image" ;;
    *)          echo "Unsupported OS: ${OS}"; exit 1 ;;
esac

# Create app image (portable folder)
jpackage \
    --input target \
    --name MediaToolkit \
    --main-jar media-toolkit-1.0.0.jar \
    --main-class com.mediatoolkit.Main \
    --type ${TYPE} \
    --dest . \
    --app-version 1.0.0 \
    --description "Modern media file search and folder analysis tool" \
    --vendor "Media Toolkit" \
    --copyright "Copyright 2024" \
    --module-path "target/javafx-modules" \
    --add-modules javafx.controls,javafx.fxml \
    --java-options "--add-modules javafx.controls,javafx.fxml" \
    --java-options "-Dfile.encoding=UTF-8"

if [ $? -ne 0 ]; then
    echo
    echo "ERROR: jpackage failed"
    echo
    echo "Common issues:"
    echo "- Make sure you have JDK 17+ installed (not just JRE)"
    echo "- Check that all dependencies are in the JAR"
    echo "- On Linux, you may need additional packages (see jpackage documentation)"
    exit 1
fi

echo
echo "========================================"
echo "Build Complete!"
echo "========================================"
echo
echo "Your portable app is in: MediaToolkit/"
echo
if [[ "$OS" == "Linux"* ]]; then
    echo "You can:"
    echo "1. Run: ./MediaToolkit/bin/MediaToolkit"
    echo "2. Create a shortcut/desktop entry"
    echo "3. Copy the entire MediaToolkit folder anywhere you want"
elif [[ "$OS" == "Darwin"* ]]; then
    echo "You can:"
    echo "1. Double-click MediaToolkit.app to run"
    echo "2. Copy the entire MediaToolkit.app anywhere you want"
fi
echo
echo "The app is portable - no installation needed!"
echo

