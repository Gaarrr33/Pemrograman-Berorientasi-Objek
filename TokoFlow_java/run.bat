@echo off
echo ==============================================================
echo [RUN] Menjalankan Tegar CopyFlow Java Desktop POS...
echo ==============================================================

if not exist bin (
    echo Folder bin belum ditemukan. Menjalankan build terlebih dahulu...
    call build.bat
    if %ERRORLEVEL% neq 0 exit /b 1
)

java -cp "bin;lib\sqlite-jdbc.jar" com.tegarcopyflow.Main %*
