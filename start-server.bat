@echo off
setlocal
set "jar=%~dp0dist\server.jar"
set "config=%~1"
if not defined config set "config=%~dp0config\server.properties"

if not exist "%jar%" (
    echo Server JAR is missing. Run build.ps1 first. 1>&2
    exit /b 1
)
if not exist "%config%" (
    echo Server configuration is missing. Copy config\server.properties.example to config\server.properties and edit it. 1>&2
    exit /b 1
)

java -jar "%jar%" "%config%"
exit /b %errorlevel%
