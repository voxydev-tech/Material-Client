@echo off
setlocal
cd /d "%~dp0"
echo ============================================
echo  Material Client: compile check, then start
echo ============================================
echo.
echo Compiling, please wait (the first time up to 10 minutes: new Compose is downloading)...
call gradlew.bat :composeApp:compileKotlin --console=plain > compile-log.txt 2>&1
set RESULT=%errorlevel%
if not "%RESULT%"=="0" goto :fail
echo.
echo Compile OK. Starting the launcher...
echo.
call gradlew.bat :composeApp:run
echo.
echo Launcher closed.
pause
exit /b 0

:fail
echo.
type compile-log.txt
echo.
echo ============================================
echo  COMPILE ERROR. The full log is saved to the file compile-log.txt
echo  Send that file to Claude and it will be fixed.
echo ============================================
pause
exit /b 1
