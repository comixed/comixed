@echo off
setlocal

rem Resolve the repository root.
set "ROOT=%~dp0.."
for %%I in ("%ROOT%") do set "ROOT=%%~fI"

rem Stage the Windows installer files using Gradle.
call "%ROOT%\gradlew.bat" :comixed-release:stageWindowsInstaller --console=plain
if errorlevel 1 exit /b 1

rem Ensure the release distribution directory exists.
if not exist "%ROOT%\build\distributions" (
    mkdir "%ROOT%\build\distributions"
    if errorlevel 1 exit /b 1
)

rem Compile the NSIS installer from the Gradle staging directory.
cd /d "%ROOT%\comixed-release\build\windows-installer"
if errorlevel 1 exit /b 1

where makensis.exe >nul 2>&1
if errorlevel 1 (
    echo ERROR: NSIS makensis.exe was not found in PATH.
    exit /b 1
)

makensis.exe comixed.nsi
if errorlevel 1 exit /b 1

echo.
echo Windows installer created in:
echo %ROOT%\build\distributions

endlocal
