@echo off
REM ============================================================
REM  DevLog — Run Embedded Java Web Server
REM  Runs DevLog on port 8080 with all Servlets & Client-Server Flow
REM ============================================================

SET PROJECT_ROOT=%~dp0
SET CP=%PROJECT_ROOT%dist\classes;%PROJECT_ROOT%lib\javax.servlet-api-4.0.1.jar;%PROJECT_ROOT%lib\mysql-connector-j-8.3.0.jar;%PROJECT_ROOT%lib\sqlite-jdbc-3.45.1.0.jar

echo Compiling DevLog Java sources...
javac -encoding UTF-8 -cp "%CP%" -d "%PROJECT_ROOT%dist\classes" ^
  "%PROJECT_ROOT%phase2\common\DBConnection.java" ^
  "%PROJECT_ROOT%phase2\dao\PlatformLinkDAO.java" ^
  "%PROJECT_ROOT%phase2\dao\SessionDAO.java" ^
  "%PROJECT_ROOT%phase2\service\LeetCodeSyncService.java" ^
  "%PROJECT_ROOT%phase2\service\HackerRankSyncService.java" ^
  "%PROJECT_ROOT%phase2\servlet\ConnectPlatformServlet.java" ^
  "%PROJECT_ROOT%phase2\servlet\LogSessionServlet.java" ^
  "%PROJECT_ROOT%phase2\servlet\RefreshStatsServlet.java" ^
  "%PROJECT_ROOT%phase3\servlet\DashboardServlet.java" ^
  "%PROJECT_ROOT%phase3\servlet\LogoutServlet.java" ^
  "%PROJECT_ROOT%phase4\model\AggregatedStats.java" ^
  "%PROJECT_ROOT%phase4\service\DataProcessingService.java" ^
  "%PROJECT_ROOT%phase4\servlet\FilterSessionsServlet.java" ^
  "%PROJECT_ROOT%phase4\servlet\StatsServlet.java" ^
  "%PROJECT_ROOT%phase2\server\DevLogServer.java"

IF %ERRORLEVEL% NEQ 0 (
  echo Compilation failed.
  pause
  exit /b 1
)

echo Starting DevLog Java Web Server...
java -cp "%CP%" com.devlog.server.DevLogServer
pause
