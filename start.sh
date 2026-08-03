#!/bin/bash
# =========================================================================
#  Software Development Document Environment (SDDE) - Linux Launcher
# =========================================================================

echo "========================================================================="
echo " Software Development Document Environment (SDDE) - Linux Launcher"
echo "========================================================================="
echo ""

# Check Java Installation
if ! type java > /dev/null 2>&1; then
    echo "[ERROR] Java 21 or higher is required but not found in PATH."
    exit 1
fi

# Compile and Build Executable JAR
echo "[INFO] Running Maven build and packaging..."
mvn clean package -DskipTests

if [ $? -ne 0 ]; then
    echo "[ERROR] Maven build failed."
    exit 1
fi

# Run Jar File
echo "[INFO] Starting SDDE Application..."
java -jar target/software-development-document-environment-1.0-SNAPSHOT.jar
