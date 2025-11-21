@echo off
REM Test the exe and capture error output
echo Testing MediaToolkit.exe...
echo.
echo Running from: %CD%
echo.

REM Run the exe and capture output
cd MediaToolkit
MediaToolkit.exe 2>&1

echo.
echo Exit code: %ERRORLEVEL%
echo.
echo If you see errors above, that's the problem!
echo.
pause

