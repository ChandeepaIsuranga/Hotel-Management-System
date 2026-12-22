@echo off
echo ========================================================
echo   Deploying to Local Apache Tomcat 9.0
echo ========================================================

set "TOMCAT_HOME=C:\Program Files\Apache Software Foundation\Tomcat 9.0"
if not exist "%TOMCAT_HOME%" (
    echo [WARNING] Default Tomcat path not found: %TOMCAT_HOME%
    echo Please set TOMCAT_HOME manually in this script if installed elsewhere.
    pause
    exit /b 1
)

rem 1. Build project first
call build.bat
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Build failed!
    pause
    exit /b %ERRORLEVEL%
)

rem 2. Check Administrator Privileges
net session >nul 2>&1
if %errorlevel% neq 0 (
    if "%1"=="admin" (
        echo [ERROR] Failed to obtain administrative privileges.
        echo Please right-click deploy-to-tomcat.bat and select 'Run as administrator'.
        pause
        exit /b 1
    )
    echo.
    echo [INFO] Writing to '%TOMCAT_HOME%\webapps' requires administrator rights.
    echo Requesting Windows Administrator permission...
    powershell -Command "Start-Process cmd -ArgumentList '/c \"\"%~dp0deploy-to-tomcat.bat\" admin\"' -Verb RunAs"
    exit /b 0
)

echo.
echo Deploying WAR package to %TOMCAT_HOME%\webapps...
copy /y "target\hotel-reservation.war" "%TOMCAT_HOME%\webapps\hotel-reservation.war" >nul

echo Deploying exploded assets to %TOMCAT_HOME%\webapps\hotel-reservation...
if not exist "%TOMCAT_HOME%\webapps\hotel-reservation" mkdir "%TOMCAT_HOME%\webapps\hotel-reservation"
xcopy /s /e /y "target\package\*" "%TOMCAT_HOME%\webapps\hotel-reservation\" >nul

if not exist "%TOMCAT_HOME%\webapps\hotel-reservation\data" mkdir "%TOMCAT_HOME%\webapps\hotel-reservation\data"
xcopy /s /e /y "data\*" "%TOMCAT_HOME%\webapps\hotel-reservation\data\" >nul

echo.
echo ========================================================
echo   DEPLOYMENT SUCCESSFUL!
echo   Application is deployed at:
echo   http://localhost:8080/hotel-reservation/dashboard
echo ========================================================
if "%1"=="admin" pause
