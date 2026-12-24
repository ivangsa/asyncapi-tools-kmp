@echo off
setlocal
set "JAVA_EXE=java"
if defined JAVA_HOME set "JAVA_EXE=%JAVA_HOME%\bin\java"
"%JAVA_EXE%" %ASYNCAPI_OPTS% -jar "%~dp0..\lib\asyncapi-cli.jar" %*
