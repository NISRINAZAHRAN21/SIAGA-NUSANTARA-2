@echo off
cd /d "%~dp0"
if not exist gradle\wrapper\gradle-wrapper.jar powershell -NoProfile -ExecutionPolicy Bypass -File setup-gradle.ps1
if errorlevel 1 exit /b 1
set "JAVA_EXE=java.exe"
if defined JAVA_HOME set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
"%JAVA_EXE%" -classpath gradle\wrapper\gradle-wrapper.jar org.gradle.wrapper.GradleWrapperMain %*
