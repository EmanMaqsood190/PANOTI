@echo off
setlocal
set VERSION=8.9
if "%GRADLE_USER_HOME%"=="" set GRADLE_USER_HOME=%USERPROFILE%\.gradle
set DIST=%GRADLE_USER_HOME%\panoti-bootstrap\gradle-%VERSION%
if not exist "%DIST%\bin\gradle.bat" (
  if not exist "%GRADLE_USER_HOME%\panoti-bootstrap" mkdir "%GRADLE_USER_HOME%\panoti-bootstrap"
  powershell -NoProfile -ExecutionPolicy Bypass -Command "Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-%VERSION%-bin.zip' -OutFile '%GRADLE_USER_HOME%\panoti-bootstrap\gradle-%VERSION%-bin.zip'; Expand-Archive -Force '%GRADLE_USER_HOME%\panoti-bootstrap\gradle-%VERSION%-bin.zip' '%GRADLE_USER_HOME%\panoti-bootstrap'"
  if errorlevel 1 exit /b 1
)
call "%DIST%\bin\gradle.bat" %*
