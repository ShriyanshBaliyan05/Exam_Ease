# Exam_Ease
Exam Ease simplifies exam preparation and management for students and educators. Organize study schedules, practice with timed mock tests, centralize notes, and track performance analytics—all in one stress-free workspace.

# ExamEase - Online Examination & Evaluation System (100% Pure Java Swing + SQLite)

A complete desktop application built exclusively with **Java 17+, Java Swing, Java2D charts, and SQLite JDBC** — no Node.js, no browser, no Maven/Gradle, and no external UI frameworks required.

## Project Structure
```
ExamEase-JavaSwing/
├── data/
│   └── online_exam.db              # Upgraded SQLite DB with 7 exams, 45 questions, 10 users, 16 results
├── lib/
│   └── sqlite-jdbc-3.46.1.3.jar    # Bundled SQLite JDBC Driver
├── src/
│   ├── Main.java                   # Desktop entry point
│   ├── db/DatabaseConnection.java  # SQLite connection + automatic schema verification
│   ├── Model/                      # OOP Entity Models (User, Exam, Question, Attempt, Result)
│   ├── util/                       # SecurityUtil (SHA-256), DateTimeUtil, ApiException
│   ├── dao/                        # Backend Data Access & Business Logic (UserDAO, ExamDAO, QuestionDAO, AttemptResultDAO)
│   └── ui/                         # Java Swing Frontend (Theme, Charts, Login, Admin/Teacher/Student Workspaces, LiveExamFrame, ScorecardDialog)
├── run.bat                         # One-click Windows compile & launch
└── run.sh                          # One-click macOS/Linux compile & launch
```

## Prerequisites
- **Java JDK 17 or higher** (nothing else! `sqlite-jdbc-3.46.1.3.jar` is already included in `lib/`).

## How to Run
### Option 1: One-Click Script
- **Windows:** Double-click `run.bat`
- **macOS / Linux:** Run `./run.sh` in Terminal

### Option 2: Command Prompt / Terminal
```bash
# Windows
cd ExamEase-JavaSwing
mkdir bin
javac -cp "lib\sqlite-jdbc-3.46.1.3.jar" -d bin src\util\*.java src\Model\*.java src\db\*.java src\dao\*.java src\ui\*.java src\Main.java
java -cp "bin;lib\sqlite-jdbc-3.46.1.3.jar" Main

# macOS / Linux
cd ExamEase-JavaSwing
mkdir -p bin
javac -cp "lib/sqlite-jdbc-3.46.1.3.jar" -d bin src/util/*.java src/Model/*.java src/db/*.java src/dao/*.java src/ui/*.java src/Main.java
java -cp "bin:lib/sqlite-jdbc-3.46.1.3.jar" Main
```

## Default Login Accounts (Password for all: `Demo@1234`)
- **Admin:** `admin@example.com`
- **Teacher:** `teacher@example.com` (also `rahul.mehta@examease.edu`, `sneha.kulkarni@examease.edu`)
- **Student:** `student@example.com` (also `aarav.sharma@student.edu`, `isha.patel@student.edu`, `rohan.desai@student.edu`, `ananya.iyer@student.edu`)

