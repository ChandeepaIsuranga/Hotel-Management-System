@echo off
echo ========================================================
echo   Starting Grand Horizon Hotel Standalone Server
echo   SE1020 - Object-Oriented Programming Final Project
echo ========================================================

rem Compile Java application classes
echo Compiling Java application classes...
if not exist "target\classes" mkdir "target\classes"
javac -cp "lib/*;src/main/java" -d "target\classes" src/main/java/com/hotel/model/*.java src/main/java/com/hotel/util/*.java src/main/java/com/hotel/service/*.java src/main/java/com/hotel/servlet/*.java src/main/java/com/hotel/StandaloneServer.java
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Compilation failed!
    pause
    exit /b %ERRORLEVEL%
)

if not exist "src\main\webapp\WEB-INF\classes" mkdir "src\main\webapp\WEB-INF\classes"
xcopy /s /e /y "target\classes\*" "src\main\webapp\WEB-INF\classes\" >nul

echo Starting Server on port 8080...
echo.
java -cp "target/classes;lib/*" com.hotel.StandaloneServer
pause
