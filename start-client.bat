@echo off
setlocal
set "jar=%~dp0dist\client.jar"
set "config=%~1"
if not defined config set "config=%~dp0config\client.properties"

if not exist "%jar%" (
    echo Client JAR is missing. Run build.ps1 first. 1>&2
    exit /b 1
)
if not exist "%config%" (
    echo Client configuration is missing. Copy config\client.properties.example to config\client.properties and edit it. 1>&2
    exit /b 1
)

java -jar "%jar%" "%config%"
exit /b %errorlevel%
