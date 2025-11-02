@echo off
REM Check if any .class files exist in current directory
dir /b *.class >nul 2>&1
if errorlevel 1 (
    echo No class files found, compiling...
    javac *.java
)

REM Run the main class (without .java extension)
java SudokuApp
