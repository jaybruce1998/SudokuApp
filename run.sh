#!/bin/bash
# Check if any .class files exist in the current directory
if ! ls *.class >/dev/null 2>&1; then
    echo "No class files found, compiling..."
    javac *.java
fi

# Run the main class (no .java extension)
java SudokuApp
