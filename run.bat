@echo off
echo checking for Maven...
where mvn >nul 2>nul
if %errorlevel% neq 0 (
    echo Maven (mvn) is not in your PATH. Please install Maven or add it to your PATH.
    echo You can download it from https://maven.apache.org/download.cgi
    pause
    exit /b
)

echo Compiling...
call mvn clean compile

echo Running...
call mvn exec:java -Dexec.mainClass="com.antigravity.automation.Main"
pause
