@REM Wrapper Maven minimal pour Windows (voir mvnw et .mvn\wrapper\install-maven.ps1)
@echo off
setlocal
set "MAVEN_HOME="
for /f "usebackq delims=" %%i in (`powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0.mvn\wrapper\install-maven.ps1"`) do set "MAVEN_HOME=%%i"
if not defined MAVEN_HOME exit /b 1
call "%MAVEN_HOME%\bin\mvn.cmd" %*
exit /b %ERRORLEVEL%
