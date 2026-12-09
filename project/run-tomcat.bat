@echo off
REM ============================================================
REM  DevLog — Run Tomcat in External Window & Open Website
REM ============================================================
TITLE DevLog Launcher

SET PROJECT_ROOT=%~dp0
cd /d "%PROJECT_ROOT%"

REM Detect Tomcat directory
IF NOT DEFINED CATALINA_HOME (
  IF EXIST "C:\tomcat" (
    SET CATALINA_HOME=C:\tomcat
  ) ELSE (
    echo [ERROR] CATALINA_HOME is not set and C:\tomcat was not found.
    pause
    exit /b 1
  )
)

echo ================================================================
echo   Starting Apache Tomcat in an External Window...
echo   Tomcat Location: %CATALINA_HOME%
echo ================================================================

REM 1. Build and copy latest war to webapps
echo [*] Building latest devlog.war...
call build-war.bat
echo [*] Deploying devlog.war to Tomcat webapps...
copy /y "dist\devlog.war" "%CATALINA_HOME%\webapps\devlog.war" >nul

SET PORT=8081

REM 2. Launch Tomcat using startup.bat (Official Tomcat command to open external window)
echo [*] Launching external Tomcat window...
call "%CATALINA_HOME%\bin\startup.bat"

REM 3. Wait 3 seconds and open browser
ping 127.0.0.1 -n 4 >nul
echo [*] Opening website: http://localhost:%PORT%/devlog/
start "" "http://localhost:%PORT%/devlog/"

echo.
echo ================================================================
echo   Tomcat is running in the external window!
echo   Website opened at: http://localhost:%PORT%/devlog/
echo   To stop Tomcat anytime, run: "%CATALINA_HOME%\bin\shutdown.bat"
echo ================================================================
echo.
