@echo off
REM ============================================================
REM  DevLog — Desktop Application Launcher
REM  Launches DevLog as a standalone native Desktop App
REM ============================================================
TITLE DevLog Desktop Application

SET PROJECT_ROOT=%~dp0
cd /d "%PROJECT_ROOT%"

REM Check if server is already running on port 8080
netstat -ano | findstr 8080 >nul
IF %ERRORLEVEL% EQU 0 (
  echo [DevLog App] Web server is already active on port 8080.
) ELSE (
  echo [DevLog App] Starting DevLog Backend Server...
  start /b python server.py >nul 2>&1
  timeout /t 2 /nobreak >nul
)

REM Find Chrome or Edge to launch in standalone App Window mode
SET BROWSER_EXE=

IF EXIST "C:\Program Files\Google\Chrome\Application\chrome.exe" (
  SET BROWSER_EXE="C:\Program Files\Google\Chrome\Application\chrome.exe"
) ELSE IF EXIST "C:\Program Files (x86)\Google\Chrome\Application\chrome.exe" (
  SET BROWSER_EXE="C:\Program Files (x86)\Google\Chrome\Application\chrome.exe"
) ELSE IF EXIST "C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe" (
  SET BROWSER_EXE="C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
) ELSE IF EXIST "C:\Program Files\Microsoft\Edge\Application\msedge.exe" (
  SET BROWSER_EXE="C:\Program Files\Microsoft\Edge\Application\msedge.exe"
)

IF DEFINED BROWSER_EXE (
  echo [DevLog App] Launching DevLog in standalone App Window...
  start "" %BROWSER_EXE% --app="http://localhost:8080/index.html"
) ELSE (
  echo [DevLog App] Launching default browser...
  start "" "http://localhost:8080/index.html"
)

exit
