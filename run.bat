@echo off
cd /d "%~dp0"
if not exist bin mkdir bin
echo ========================================================
echo  Compiling ExamEase (Pure Java Swing + SQLite)...
echo ========================================================
javac -cp "lib\sqlite-jdbc-3.46.1.3.jar" -d bin src\util\*.java src\Model\*.java src\db\*.java src\dao\*.java src\ui\*.java src\Main.java
if errorlevel 1 (
    echo.
    echo Compilation failed! Make sure Java JDK 17 or higher is installed and javac is on PATH.
    pause
    exit /b 1
)
echo Compilation successful! Launching ExamEase Desktop App...
java -cp "bin;lib\sqlite-jdbc-3.46.1.3.jar" Main
if errorlevel 1 pause
