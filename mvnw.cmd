@REM Maven Wrapper script for Windows
@echo off
setlocal enabledelayedexpansion

where mvn >nul 2>nul
if %ERRORLEVEL% EQU 0 (
    call mvn %*
    exit /b %ERRORLEVEL%
)

set "MVN_VERSION=3.9.9"
set "DIST_URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MVN_VERSION%/apache-maven-%MVN_VERSION%-bin.zip"
set "WRAPPER_HOME=%USERPROFILE%\.m2\wrapper\dists\apache-maven-%MVN_VERSION%"
set "MVN_CMD=%WRAPPER_HOME%\apache-maven-%MVN_VERSION%\bin\mvn.cmd"

if not exist "%MVN_CMD%" (
    mkdir "%WRAPPER_HOME%" 2>nul
    set "TMP_ZIP=%WRAPPER_HOME%\apache-maven-%MVN_VERSION%-bin.zip"
    powershell -NoProfile -ExecutionPolicy Bypass -Command "Invoke-WebRequest -Uri '%DIST_URL%' -OutFile '!TMP_ZIP!'; Expand-Archive -Path '!TMP_ZIP!' -DestinationPath '%WRAPPER_HOME%' -Force; Remove-Item '!TMP_ZIP!' -Force"
    if %ERRORLEVEL% NEQ 0 (
        echo Error downloading Maven %MVN_VERSION%.
        exit /b %ERRORLEVEL%
    )
)

call "%MVN_CMD%" %*
exit /b %ERRORLEVEL%
