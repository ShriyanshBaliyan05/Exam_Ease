#!/usr/bin/env bash
set -e
cd "$(dirname "$0")"
mkdir -p bin
echo "Compiling ExamEase (Pure Java Swing + SQLite)..."
javac -cp "lib/sqlite-jdbc-3.46.1.3.jar" -d bin src/util/*.java src/Model/*.java src/db/*.java src/dao/*.java src/ui/*.java src/Main.java
echo "Launching ExamEase Desktop App..."
java -cp "bin:lib/sqlite-jdbc-3.46.1.3.jar" Main
