#!/bin/bash
# Simple shell script to run Media Toolkit on Linux/macOS

echo "Starting Media Toolkit..."
echo

# Check if Maven is available
if ! command -v mvn &> /dev/null; then
    echo "ERROR: Maven is not installed or not in PATH"
    echo "Please install Maven:"
    echo "  macOS: brew install maven"
    echo "  Linux: sudo apt install maven (Debian/Ubuntu) or sudo yum install maven (RHEL/CentOS)"
    exit 1
fi

# Check if Java is available
if ! command -v java &> /dev/null; then
    echo "ERROR: Java is not installed or not in PATH"
    echo "Please install Java 17 or higher from https://adoptium.net/"
    exit 1
fi

# Run the application
mvn javafx:run

