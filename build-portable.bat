@echo off
REM Build script to create a portable Windows application using jpackage
echo ========================================
echo Building Media Toolkit Portable App
echo ========================================
echo.

REM Check if Java is available
where java >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: Java is not installed or not in PATH
    echo Please install Java 17 or higher from https://adoptium.net/
    pause
    exit /b 1
)

REM Check Java version (need JDK 17+ with jpackage)
java -version 2>&1 | findstr /i "version" | findstr /i "17\|18\|19\|20\|21\|22\|23" >nul
if %ERRORLEVEL% NEQ 0 (
    echo WARNING: Java 17+ is recommended for jpackage
)

REM Check if jpackage is available (comes with JDK 14+)
where jpackage >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: jpackage is not available
    echo jpackage comes with JDK 14+. Make sure you're using a JDK, not just JRE.
    echo Download JDK from: https://adoptium.net/
    pause
    exit /b 1
)

REM Check if Maven is available
where mvn >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: Maven is not installed or not in PATH
    echo Please install Maven from https://maven.apache.org/download.cgi
    pause
    exit /b 1
)

echo Step 1: Cleaning previous build...
call mvn clean
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: Maven clean failed
    pause
    exit /b 1
)

echo.
echo Step 2: Building JAR with all dependencies...
call mvn package
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: Maven package failed
    pause
    exit /b 1
)

echo.
echo Step 3: Creating portable app image with jpackage...
echo This may take a few minutes...

REM Remove old app image if it exists
if exist "MediaToolkit" (
    echo Removing old app image...
    rmdir /s /q "MediaToolkit"
)

echo Step 3a: Preparing JavaFX modules for jpackage...
REM Download JavaFX modules to a directory jpackage can use
if not exist "target\javafx-modules" (
    echo Downloading JavaFX SDK modules...
    call mvn dependency:copy-dependencies -DoutputDirectory=target\javafx-modules -DincludeArtifactIds=javafx-controls,javafx-fxml,javafx-base,javafx-graphics
    if %ERRORLEVEL% NEQ 0 (
        echo ERROR: Failed to download JavaFX modules
        pause
        exit /b 1
    )
)

echo.
echo Step 3b: Creating portable app image with jpackage...
echo This may take a few minutes...

REM Check if icon exists, use it if available
set ICON_OPTION=
if exist "icon.ico" (
    set ICON_OPTION=--icon icon.ico
    echo Using custom icon: icon.ico
) else (
    echo No icon.ico found - using default icon
    echo To add a custom icon, create icon.ico and place it in the project root
)

REM Create app image (portable folder)
REM jpackage needs the module path to find JavaFX modules
REM JavaFX modules cannot be shaded into JAR, so they must be on module path
REM Note: jpackage will automatically bundle modules from --module-path into the runtime
echo Running jpackage command...
echo.
echo NOTE: This will show jpackage output. If it fails, you'll see the error here.
echo.
jpackage ^
    --input target ^
    --name MediaToolkit ^
    --main-jar media-toolkit-1.0.0.jar ^
    --main-class com.mediatoolkit.Main ^
    --type app-image ^
    --dest . ^
    --app-version 1.0.0 ^
    --description "Modern media file search and folder analysis tool" ^
    --vendor "Media Toolkit" ^
    --copyright "Copyright 2024" ^
    %ICON_OPTION% ^
    --module-path "target\javafx-modules" ^
    --add-modules javafx.controls,javafx.fxml,java.naming ^
    --java-options "-Dfile.encoding=UTF-8" ^
    --java-options "--add-modules=javafx.controls,javafx.fxml,java.naming"

set JPACKAGE_EXIT=%ERRORLEVEL%
if %JPACKAGE_EXIT% NEQ 0 (
    echo.
    echo ERROR: jpackage command failed with exit code %JPACKAGE_EXIT%
    echo.
    echo ERROR: jpackage failed
    echo.
    echo Common issues:
    echo - Make sure you have JDK 17+ installed (not just JRE)
    echo - Check that all dependencies are in the JAR
    echo - Try running as administrator if permission errors occur
    pause
    exit /b 1
)

echo.
echo ========================================
echo Build Complete!
echo ========================================
echo.
echo Your portable app is in: MediaToolkit\
echo.
echo You can:
echo 1. Double-click MediaToolkit\MediaToolkit.exe to run
echo 2. Create a shortcut to MediaToolkit.exe
echo 3. Copy the entire MediaToolkit folder anywhere you want
echo.
echo The app is portable - no installation needed!
echo.
pause

