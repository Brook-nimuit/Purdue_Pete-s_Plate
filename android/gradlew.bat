@echo off
setlocal
set "ROOT=%~dp0"
set "WRAPPER_JAR=%ROOT%gradle\wrapper\gradle-wrapper.jar"
pushd "%ROOT%"
if defined JAVA_HOME (
  set "JAVA_EXE=%JAVA_HOME%\bin\java.exe"
) else (
  set "JAVA_EXE=java"
)
if not exist "%WRAPPER_JAR%" (
  echo Gradle wrapper JAR is missing. Downloading the official Gradle wrapper bootstrap...
  powershell -NoProfile -ExecutionPolicy Bypass -Command "$p='%WRAPPER_JAR%'; [Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -Uri 'https://raw.githubusercontent.com/gradle/gradle/v8.9.0/gradle/wrapper/gradle-wrapper.jar' -OutFile $p"
)
if not exist "%WRAPPER_JAR%" (
  echo Unable to bootstrap Gradle wrapper. Install Gradle 8.9 or Android Studio.
  exit /b 1
)
"%JAVA_EXE%" -classpath "gradle\wrapper\gradle-wrapper.jar" org.gradle.wrapper.GradleWrapperMain %*
