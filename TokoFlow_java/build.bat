@echo off
echo ==============================================================
echo [BUILD] Mengompilasi Tegar CopyFlow Java...
echo ==============================================================

if not exist bin mkdir bin

echo Mengompilasi source code dengan javac...
javac -encoding UTF-8 -cp "lib\sqlite-jdbc.jar" -d bin src\com\tegarcopyflow\model\*.java src\com\tegarcopyflow\database\*.java src\com\tegarcopyflow\service\*.java src\com\tegarcopyflow\ui\*.java src\com\tegarcopyflow\test\*.java src\com\tegarcopyflow\Main.java

if %ERRORLEVEL% equ 0 (
    echo [SUKSES] Kompilasi berhasil! Seluruh file class tersimpan di folder bin/
    exit /b 0
) else (
    echo [GAGAL] Kompilasi gagal! Periksa pesan error di atas.
    exit /b 1
)
