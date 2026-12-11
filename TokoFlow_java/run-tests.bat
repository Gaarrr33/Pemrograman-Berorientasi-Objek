@echo off
echo ==============================================================
echo [TEST] Menjalankan Automated Test Suite Tegar CopyFlow Java...
echo ==============================================================

if not exist bin (
    echo Menjalankan build terlebih dahulu...
    call build.bat
    if %ERRORLEVEL% neq 0 exit /b 1
)

java -cp "bin;lib\sqlite-jdbc.jar" com.tegarcopyflow.test.AppTestSuite
