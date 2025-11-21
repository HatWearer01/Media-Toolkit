@echo off
REM Debug script to run exe and see actual errors
echo ========================================
echo Debugging MediaToolkit.exe
echo ========================================
echo.

if not exist "MediaToolkit\MediaToolkit.exe" (
    echo ERROR: MediaToolkit.exe not found!
    echo Make sure you've run build-portable.bat first.
    pause
    exit /b 1
)

echo Running MediaToolkit.exe from command line...
echo This will show any error messages.
echo.
echo ========================================
echo.

cd MediaToolkit
MediaToolkit.exe

echo.
echo ========================================
echo Exit code: %ERRORLEVEL%
echo.
echo If you saw an error above, that's the problem!
echo.
echo Also check:
echo - MediaToolkit\logs\media-toolkit.log (if it exists)
echo - Windows Event Viewer for application errors
echo.
pause

