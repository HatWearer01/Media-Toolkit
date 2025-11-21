# Media Toolkit

A modern, intuitive Java desktop application for searching media files and analyzing folder contents across multiple drives. Built with JavaFX, featuring a clean dark-themed UI and powerful file management capabilities.

## Features

### 🔍 File Searcher
- **Quick Search**: Find files or folders by name across multiple base paths
- **Pagination**: Results are paginated (50 per page) for better performance with large result sets
- **Page Jump Controls**: Skip directly to any page without mashing previous/next
- **Action Buttons**: 
  - Open location in Windows Explorer (with file selected)
  - Copy full path to clipboard
  - Analyze folder directly from search results
- **Real-time Status**: Shows total results and current page information

### 📊 Folder Analyzer
- **Tree Navigation**: Browse folder structure with an intuitive tree view
- **Configurable Depth**: Set analysis depth to control how many levels deep to analyze
- **Cross-Drive Analysis**: Automatically detects and analyzes counterpart folders across different drives
- **Text File Preview**: Preview contents of text files (`.txt`) in analysis reports
- **Display Options**: Customize which extra file details appear in reports:
  - **File Size**: Show human-readable file sizes (e.g., "1.5 MB", "250 KB")
  - **Date Created**: Display file creation timestamps
  - **Date Modified**: Display file modification timestamps
  - Options can be toggled on/off via the "Display Options" menu button in the analysis screen
  - Changes automatically trigger a re-analysis with the selected options
- **Styled Reports**: Modern, color-coded analysis reports with:
  - Color-coded folders (cyan) and files (white)
  - Visual separators for folder groups
  - Highlighted cross-drive counterparts
  - Preview boxes for text file contents
  - Section cards: Each analysis section (folder group, cross-drive counterpart) appears in its own card for better visual separation
  - Optional file metadata (size, dates) displayed below each file entry when enabled
- **Export Options**: Save reports to file or copy to clipboard

### ⚙️ Settings
- **Manage Base Paths**: Add, remove, or browse for search base paths
- **Persistent Configuration**: Settings saved to an INI-style config file that can be edited externally
- **Portable Config**: For portable builds, config file is located next to the executable (`config.ini`)
- **User Config**: For regular installs, config is in `~/.mediatoolkit/config.ini` (or `%USERPROFILE%\.mediatoolkit\config.ini` on Windows)
- **Path Validation**: Visual indicators for invalid or non-existent paths
- **Easy Management**: Add paths via text input, folder browser dialog, or edit the config file directly
- **Unified Canvas**: All settings live inside the same glass card with generous padding, so nothing hugs the window edges

### 🎨 Modern UI
- **Dark Theme**: Clean, modern dark mode interface
- **Responsive Design**: Intuitive navigation with clear visual feedback
- **Keyboard Shortcuts**: Efficient keyboard navigation throughout the app
- **Notifications**: Non-intrusive notifications for user actions
- **Window Polish**: Fixed-size transitions, generous default layout, and a bespoke vector app icon for a first-party feel
- **Fluent Glass Surfaces**: Hero cards, toolbar pills, and table chrome inspired by modern Microsoft/Apple tooling

### 🛡️ Enterprise-Grade Polish
- **Centralized Logging**: Structured SLF4J + Logback logging with rolling files
  - Portable builds: logs stored in `logs/` folder next to the executable
  - Regular installs: logs stored in `~/.mediatoolkit/logs`
- **Managed Background Tasks**: Unified executor ensures heavy work never blocks the UI thread
- **Automated Quality Gates**: JUnit 5 tests cover core utilities and folder analysis logic
- **Graceful Failure States**: Consistent user messaging backed by detailed log context for support teams

## Requirements

- **Java 17 or higher** (check with `java -version`)
- **Maven 3.6 or higher** (check with `mvn -version`)
- **JavaFX 21** (included via Maven dependencies)

## Quick Start

### Using Helper Scripts (Easiest)

**Windows:**
```batch
run.bat
```

**Linux/macOS:**
```bash
chmod +x run.sh
./run.sh
```

The scripts will check for prerequisites and launch the application automatically.

### Using Maven Directly

```bash
mvn javafx:run
```

This will automatically:
- Download dependencies if needed
- Compile the project
- Launch the application

## Building the Project

1. Clone or download this repository
2. Open a terminal in the project root directory
3. Build the project:

```bash
mvn clean compile
```

To create a JAR file:

```bash
mvn clean package
```

This creates `target/media-toolkit-1.0.0.jar` with all dependencies included.

To run the full quality gate (compile + unit tests + verification):

```bash
mvn verify
```

## Running the Application

### Option 1: Using Maven (Recommended)

```bash
mvn javafx:run
```

### Option 2: Using Helper Scripts

**Windows:**
```batch
run.bat
```

**Linux/macOS:**
```bash
./run.sh
```

### Option 3: Create Portable Application (Recommended for Distribution)

To create a portable application folder with an executable (like Calibre - just double-click to run):

**Windows:**
```batch
build-portable.bat
```

**Linux/macOS:**
```bash
chmod +x build-portable.sh
./build-portable.sh
```

This will:
1. Build the JAR with all dependencies
2. Use `jpackage` to create a `MediaToolkit` folder containing:
   - `MediaToolkit.exe` (Windows) or `MediaToolkit` binary (Linux/macOS)
   - All required libraries and dependencies
   - Java runtime (bundled)

**Requirements:**
- JDK 17 or higher (not just JRE - jpackage comes with JDK)
- Maven installed

**Result:**
- A portable `MediaToolkit` folder you can:
  - Copy anywhere (USB drive, different computer, etc.)
  - Double-click the `.exe` to run (no installation needed)
  - Create shortcuts to the executable
  - Share with others (they don't need Java installed!)

**Note:** The first build may take several minutes as it bundles the Java runtime. Subsequent builds are faster.

### Option 4: Command Line with Arguments

You can analyze a folder directly from the command line:

```bash
mvn javafx:run -Djavafx.args="C:/path/to/folder"
```

Or on Windows with the batch script:
```batch
run.bat "C:\path\to\folder"
```

Or with the portable app:
```batch
MediaToolkit\MediaToolkit.exe "C:\path\to\folder"
```

## Configuration

### Settings Screen

The easiest way to configure the application is through the Settings screen:
1. Launch the application
2. Click "Settings" from the main menu
3. Add, remove, or browse for base paths
4. Click "Save" to persist your changes

### Configuration File

Settings are stored in an INI-style config file that's easy to edit with any text editor. The config file is **automatically created** on first launch:

**For portable builds:** `config.ini` (in the current directory or next to the executable)  
**For regular installs:** `~/.mediatoolkit/config.ini` (or `%USERPROFILE%\.mediatoolkit\config.ini` on Windows)

The file is created automatically when you first run the app, so you can immediately edit it with any text editor. You can manually edit this file:

```ini
# Media Toolkit Configuration File
# This file can be edited manually with any text editor.
# Lines starting with # are comments and will be ignored.

[Paths]

C:/Users/YourName/Documents/Media
D:/Media
E:/Backup/Media
```

The config file supports:
- Comments (lines starting with `#`)
- One path per line in the `[Paths]` section
- Alternative format: `basePath=C:/path/to/folder`
- Empty lines are ignored

### Code Configuration

You can also modify default settings in `src/main/java/com/mediatoolkit/config/AppConfig.java`:

- **Text Extensions**: Add file extensions to preview in `TEXT_EXTENSIONS`
- **Preview Lines**: Adjust `MAX_PREVIEW_LINES` to change how many lines of text files are previewed
- **Default Depth**: Change `DEFAULT_ANALYSIS_DEPTH` for the default folder analysis depth

## Usage

### Main Menu

The main menu provides three options:
- **Search for Files**: Open the file search interface
- **Analyze Folders**: Open the folder selection and analysis interface
- **Settings**: Manage base paths and configuration

### File Search

1. Enter search terms in the search box
2. Press Enter or click "Search"
3. Results appear in a paginated table showing:
   - File size
   - Type (File/Folder)
   - Name
   - Location
4. Navigate pages using Previous/Next buttons
5. Select a result and use action buttons:
   - **Open Location** (O): Opens Windows Explorer with the file/folder selected
   - **Copy Path** (C): Copies the full path to clipboard
   - **Analyze Folder** (A): Opens analysis screen for the selected folder

### Folder Analysis

1. Navigate the folder tree using the tree view (arrow keys)
2. Select folders by pressing [S] to toggle checkboxes, or click the checkboxes directly
3. Set the analysis depth (how many levels deep to analyze)
4. Click "Analyze" or press Enter
5. View the styled analysis report with:
   - Folder structure with icons
   - Text file previews
   - Cross-drive counterpart indicators
   - Color-coded output
6. **Customize Display Options** (optional):
   - Click the "Display Options" menu button in the top toolbar
   - Toggle checkboxes to show/hide file size, date created, or date modified
   - The report will automatically refresh with your selected options
7. Use action buttons:
   - **Save**: Save the report to a text file
   - **Copy**: Copy the report to clipboard
   - **Open**: Open the selected file/folder in Windows Explorer (O key)
   - **Back**: Return to main menu

## Keyboard Shortcuts

### Global
- **Ctrl+Q**: Quit application (main menu)

### File Search Screen
- **Enter**: Submit search
- **O**: Open location of selected result
- **C**: Copy path of selected result
- **A**: Analyze selected folder
- **Escape**: Return to main menu

### Folder Selection Screen
- **S**: Toggle selection of highlighted folder (check/uncheck)
- **Escape**: Return to main menu

### Analysis Screen
- **O**: Open selected file/folder location in Windows Explorer
- **Escape**: Return to main menu

## Project Structure

```
media-toolkit/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/
│   │   │       └── mediatoolkit/
│   │   │           ├── config/          # Configuration classes
│   │   │           │   ├── AppConfig.java
│   │   │           │   └── ConfigManager.java
│   │   │           ├── core/            # Core infrastructure
│   │   │           │   └── BackgroundTaskRunner.java
│   │   │           ├── model/           # Data models
│   │   │           │   └── SearchResult.java
│   │   │           ├── service/         # Business logic
│   │   │           │   ├── FileSearchService.java
│   │   │           │   └── FolderAnalysisService.java
│   │   │           ├── ui/
│   │   │           │   ├── components/  # Reusable UI components
│   │   │           │   │   ├── ModernDialog.java
│   │   │           │   │   └── ModernNotification.java
│   │   │           │   ├── controllers/ # UI controllers
│   │   │           │   │   ├── MainMenuController.java
│   │   │           │   │   ├── SearchController.java
│   │   │           │   │   ├── FolderSelectionController.java
│   │   │           │   │   ├── AnalysisController.java
│   │   │           │   │   └── SettingsController.java
│   │   │           │   └── util/        # UI utilities
│   │   │           │       ├── AppIcons.java
│   │   │           │       └── SceneNavigator.java
│   │   │           └── util/            # General utilities
│   │   │               └── FileUtils.java
│   │   └── resources/
│   │       ├── css/                     # Stylesheets
│   │       │   └── styles.css
│   │       └── fxml/                    # FXML UI definitions
│   │           ├── MainMenu.fxml
│   │           ├── SearchScreen.fxml
│   │           ├── FolderSelectionScreen.fxml
│   │           ├── AnalysisScreen.fxml
│   │           └── SettingsScreen.fxml
│   └── test/                            # Test files (if any)
├── pom.xml                              # Maven configuration
├── run.bat                              # Windows launcher script
├── run.sh                               # Linux/macOS launcher script
└── README.md                            # This file
```

## Troubleshooting

### JavaFX Module Issues

If you encounter module-related errors, ensure you're using Java 17+ and that JavaFX dependencies are properly included in your `pom.xml`. The project is configured to use JavaFX 21.

### File Access Errors

Some files or folders may not be accessible due to permissions. The application will skip these and continue processing, showing error messages in the analysis report where applicable.

### Large Directories

Analyzing very large directories may take some time. The progress indicator will show that analysis is in progress. For very large result sets, the search feature uses pagination to improve performance.

### Explorer Not Opening with File Selected

If Windows Explorer opens but doesn't select the file, ensure:
- The file path doesn't contain invalid characters
- You have proper permissions to access the file
- The file still exists at that location

### Configuration Not Saving

If settings aren't persisting:
- Check that you have write permissions in your home directory
- Verify the `~/.mediatoolkit/` directory can be created
- Check the console for error messages

## Dependencies

- **JavaFX 21**: Modern UI framework
- **SLF4J 2.0.9**: Logging API
- **Logback 1.4.14**: Logging implementation
- **JUnit 5.10.1**: Testing framework

### 🧹 Lean Runtime
- Only essential dependencies are included, keeping the download size and cold-start time minimal.

## License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

## Contributing

Feel free to fork and modify this project for your own needs. The codebase is organized with clear separation of concerns to make it easy to extend and maintain.

## Notes

- The application uses an INI-style configuration file that can be easily edited externally
- For portable builds, both config and logs are stored in the portable folder (next to the executable), making the entire app self-contained
- For regular installs, config and logs are stored in the user home directory
- Base paths are used for both searching and cross-drive analysis
- Text file previews are limited to the first 20 lines by default
- Analysis reports use styled text output with color coding for better readability
- Analysis reports are split into separate cards for each section (folder group, cross-drive counterpart) for visual clarity
- Search results are paginated to handle large result sets efficiently
- The UI uses minimalistic, modern text throughout for a sleek professional appearance
