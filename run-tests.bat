@echo off
echo Running SE1020 Automated Verification Test Suite...
if not exist "target\classes" mkdir "target\classes"
javac -cp "lib/*;src/main/java;target/classes" -d "target/classes" src/test/java/com/hotel/SystemIntegrationTest.java
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Test compilation failed!
    exit /b %ERRORLEVEL%
)
java -cp "target/classes;lib/*" com.hotel.SystemIntegrationTest
