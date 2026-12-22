@echo off
echo ========================================================
echo   Building Grand Horizon Hotel Room Reservation System
echo   SE1020 - Object-Oriented Programming Final Project
echo ========================================================

rem 1. Clean previous build
echo [1/4] Cleaning target directory...
if exist "target" rd /s /q "target"
mkdir "target\classes"
mkdir "target\package\WEB-INF\classes"
mkdir "target\package\WEB-INF\lib"

rem 2. Compile Java classes
echo [2/4] Compiling Java classes with javac...
javac -cp "lib/*;src/main/java" -d "target\classes" src/main/java/com/hotel/model/*.java src/main/java/com/hotel/util/*.java src/main/java/com/hotel/service/*.java src/main/java/com/hotel/servlet/*.java src/main/java/com/hotel/*.java
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Compilation failed!
    exit /b %ERRORLEVEL%
)
if exist "src\main\resources" xcopy /s /e /y "src\main\resources\*" "target\classes\" >nul

rem 3. Copy compiled classes and web assets to package staging and webapp
echo [3/4] Assembling web application...
if not exist "src\main\webapp\WEB-INF\classes" mkdir "src\main\webapp\WEB-INF\classes"
if not exist "src\main\webapp\WEB-INF\lib" mkdir "src\main\webapp\WEB-INF\lib"
xcopy /s /e /y "target\classes\*" "src\main\webapp\WEB-INF\classes\" >nul
xcopy /s /e /y "lib\*" "src\main\webapp\WEB-INF\lib\" >nul
xcopy /s /e /y "src\main\webapp\*" "target\package\" >nul
xcopy /s /e /y "target\classes\*" "target\package\WEB-INF\classes\" >nul
xcopy /s /e /y "lib\*" "target\package\WEB-INF\lib\" >nul

rem 4. Package WAR file
echo [4/4] Creating WAR package target\hotel-reservation.war...
cd target\package
jar -cvf ..\hotel-reservation.war * >nul
cd ..\..

echo.
echo ========================================================
echo   BUILD SUCCESSFUL!
echo   WAR Package created: target\hotel-reservation.war
echo ========================================================
