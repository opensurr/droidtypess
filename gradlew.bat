@echo off
where gradle >nul 2>nul
if %ERRORLEVEL%==0 (
  gradle %*
  exit /b %ERRORLEVEL%
)
echo Please install Gradle 8.9 or run this project from GitHub Actions.
exit /b 1
