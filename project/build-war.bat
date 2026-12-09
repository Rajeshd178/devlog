@echo off
REM ============================================================
REM  DevLog — build-war.bat
REM  Course: 26MDS1L211  |  Student Project
REM
REM  Compiles all Java phases and packages the full app into
REM  devlog.war ready to drop into Tomcat's webapps/ folder.
REM ============================================================

SET PROJECT_ROOT=%~dp0
SET OUT_DIR=%PROJECT_ROOT%dist\classes
SET WAR_STAGE=%PROJECT_ROOT%dist\war-stage
SET WAR_FILE=%PROJECT_ROOT%dist\devlog.war

REM Detect Java
SET JAVAC_CMD=javac
IF DEFINED JAVA_HOME (
  IF EXIST "%JAVA_HOME%\bin\javac.exe" SET JAVAC_CMD="%JAVA_HOME%\bin\javac"
)
SET JAR_CMD=jar
IF DEFINED JAVA_HOME (
  IF EXIST "%JAVA_HOME%\bin\jar.exe" SET JAR_CMD="%JAVA_HOME%\bin\jar"
)

SET SERVLET_JAR=%PROJECT_ROOT%lib\javax.servlet-api-4.0.1.jar
SET MYSQL_JAR=%PROJECT_ROOT%lib\mysql-connector-j-8.3.0.jar
SET SQLITE_JAR=%PROJECT_ROOT%lib\sqlite-jdbc-3.45.1.0.jar

echo.
echo ========================================
echo   DevLog WAR Builder — 26MDS1L211
echo ========================================
echo.

REM Clean previous build
IF EXIST "%OUT_DIR%" rmdir /s /q "%OUT_DIR%"
IF EXIST "%WAR_STAGE%" rmdir /s /q "%WAR_STAGE%"
IF EXIST "%WAR_FILE%" del /q "%WAR_FILE%"
mkdir "%OUT_DIR%"
mkdir "%WAR_STAGE%"

REM ---- Step 1: Compile all Java sources (all 4 phases) ----
echo [1/4] Compiling Java sources (Phases 2, 3, 4)...

%JAVAC_CMD% -encoding UTF-8 ^
  -cp "%SERVLET_JAR%;%MYSQL_JAR%;%SQLITE_JAR%" ^
  -d "%OUT_DIR%" ^
  "%PROJECT_ROOT%phase2\common\DBConnection.java" ^
  "%PROJECT_ROOT%phase2\dao\UserDAO.java" ^
  "%PROJECT_ROOT%phase2\dao\PlatformLinkDAO.java" ^
  "%PROJECT_ROOT%phase2\dao\SessionDAO.java" ^
  "%PROJECT_ROOT%phase2\service\LeetCodeSyncService.java" ^
  "%PROJECT_ROOT%phase2\service\HackerRankSyncService.java" ^
  "%PROJECT_ROOT%phase2\servlet\ConnectPlatformServlet.java" ^
  "%PROJECT_ROOT%phase2\servlet\LogSessionServlet.java" ^
  "%PROJECT_ROOT%phase2\servlet\RefreshStatsServlet.java" ^
  "%PROJECT_ROOT%phase3\model\PracticeSession.java" ^
  "%PROJECT_ROOT%phase3\model\SessionManager.java" ^
  "%PROJECT_ROOT%phase3\servlet\LoginServlet.java" ^
  "%PROJECT_ROOT%phase3\servlet\DashboardServlet.java" ^
  "%PROJECT_ROOT%phase3\servlet\LogoutServlet.java" ^
  "%PROJECT_ROOT%phase4\model\AggregatedStats.java" ^
  "%PROJECT_ROOT%phase4\service\DataProcessingService.java" ^
  "%PROJECT_ROOT%phase4\servlet\FilterSessionsServlet.java" ^
  "%PROJECT_ROOT%phase4\servlet\StatsServlet.java"

IF %ERRORLEVEL% NEQ 0 (
  echo.
  echo [ERROR] Java compilation failed. Check errors above.
  pause
  exit /b 1
)
echo    Compilation OK.

REM ---- Step 2: Build WAR staging directory ----
echo [2/4] Assembling WAR structure...

REM Static web assets across all phases
xcopy /e /q /y "%PROJECT_ROOT%phase1\*" "%WAR_STAGE%\phase1\"
xcopy /e /q /y "%PROJECT_ROOT%phase1\html\*" "%WAR_STAGE%\phase1\" 2>nul
xcopy /e /q /y "%PROJECT_ROOT%phase2\client-server-flow.html" "%WAR_STAGE%\phase2\" 2>nul
xcopy /e /q /y "%PROJECT_ROOT%phase3\js\*" "%WAR_STAGE%\phase3\js\" 2>nul
xcopy /e /q /y "%PROJECT_ROOT%phase3\data-handling-flow.html" "%WAR_STAGE%\phase3\" 2>nul
xcopy /e /q /y "%PROJECT_ROOT%phase4\js\*" "%WAR_STAGE%\phase4\js\" 2>nul
xcopy /e /q /y "%PROJECT_ROOT%phase4\data-processing-flow.html" "%WAR_STAGE%\phase4\" 2>nul

REM Config and JSPs
xcopy /e /q /y "%PROJECT_ROOT%phase3\config\web.xml" "%WAR_STAGE%\WEB-INF\"
xcopy /e /q /y "%PROJECT_ROOT%phase3\jsp\*" "%WAR_STAGE%\WEB-INF\jsp\"
xcopy /e /q /y "%PROJECT_ROOT%phase4\jsp\*" "%WAR_STAGE%\WEB-INF\jsp\" 2>nul

REM Root landing files & PWA assets
copy /y "%PROJECT_ROOT%index.html" "%WAR_STAGE%\index.html" >nul
copy /y "%PROJECT_ROOT%phases.html" "%WAR_STAGE%\phases.html" >nul
copy /y "%PROJECT_ROOT%database-viewer.html" "%WAR_STAGE%\database-viewer.html" >nul
xcopy /e /q /y "%PROJECT_ROOT%assets\*" "%WAR_STAGE%\assets\" >nul 2>&1
copy /y "%PROJECT_ROOT%assets\*" "%WAR_STAGE%\" >nul 2>&1

REM Compiled classes
xcopy /e /q /y "%OUT_DIR%\*" "%WAR_STAGE%\WEB-INF\classes\"

REM Lib jars
mkdir "%WAR_STAGE%\WEB-INF\lib" 2>nul
copy /y "%PROJECT_ROOT%lib\*.jar" "%WAR_STAGE%\WEB-INF\lib\" >nul 2>&1
copy /y "%PROJECT_ROOT%devlog.db" "%WAR_STAGE%\WEB-INF\devlog.db" >nul 2>&1

echo    Assembly OK.

REM ---- Step 3: Package into .war ----
echo [3/4] Packaging devlog.war...
cd /d "%WAR_STAGE%"
%JAR_CMD% -cf "%WAR_FILE%" .
cd /d "%PROJECT_ROOT%"
IF EXIST "%WAR_STAGE%" rmdir /s /q "%WAR_STAGE%"
echo    Package OK.

REM ---- Step 4: Jakarta EE Migration for Tomcat 10 ----
SET MIGRATION_JAR=C:\tomcat\lib\jakartaee-migration-1.0.12-shaded.jar
IF NOT EXIST "%MIGRATION_JAR%" GOTO :skip_migration
echo [4/4] Migrating to Jakarta EE 10 for Apache Tomcat 10...
java -jar "%MIGRATION_JAR%" "%WAR_FILE%" "%PROJECT_ROOT%dist\devlog-migrated.war" >nul 2>&1
IF EXIST "%PROJECT_ROOT%dist\devlog-migrated.war" (
  move /y "%PROJECT_ROOT%dist\devlog-migrated.war" "%WAR_FILE%" >nul
  echo    Jakarta EE 10 Migration OK.
)
GOTO :migration_done

:skip_migration
echo [4/4] Skipping Jakarta EE migration (migration tool not found).

:migration_done

echo.
echo ==========================================
echo   WAR created: dist\devlog.war
echo ==========================================
echo.
echo  DEPLOY STEPS:
echo   1. Stop Tomcat if running
echo   2. Copy dist\devlog.war  --^>  %%TOMCAT_HOME%%\webapps\
echo   3. Start Tomcat
echo   4. Open: http://localhost:8081/devlog/
echo.
