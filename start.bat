@echo off
echo =========================================================================
echo  Software Development Document Environment (SDDE) - Windows Launcher
echo =========================================================================
echo.

:: Check Java Installation
java -version >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERROR] Java 21 or higher is required but not found in PATH.
    pause
    exit /b 1
)

:: Compile and Build Executable JAR
echo [INFO] Running Maven build and packaging...
call mvn clean package -DskipTests

if %errorlevel% neq 0 (
    echo [ERROR] Maven build failed.
    pause
    exit /b 1
)

:: Run Jar File
echo [INFO] Starting SDDE Application...
java -jar target/software-development-document-environment-1.0-SNAPSHOT.jar

pause
