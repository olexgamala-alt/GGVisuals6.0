@rem
@rem Gradle startup script for Windows
@rem (Requires gradle\wrapper\gradle-wrapper.jar to be generated via: gradle wrapper)
@rem
@if "%DEBUG%"=="" @echo off
set DIRNAME=%~dp0
if "%DIRNAME%"=="" set DIRNAME=.
set CLASSPATH=%DIRNAME%gradle\wrapper\gradle-wrapper.jar

if not exist "%CLASSPATH%" (
    echo Error: gradle\wrapper\gradle-wrapper.jar is missing.
    echo Run "gradle wrapper --gradle-version 9.8.2" once with Gradle installed to generate it,
    echo or build directly using GitHub Actions ^(.github\workflows\build.yml^).
    exit /b 1
)

if defined JAVA_HOME (
    set JAVA_EXE=%JAVA_HOME%\bin\java.exe
) else (
    set JAVA_EXE=java.exe
)

"%JAVA_EXE%" -Xmx64m -Xms64m "-Dorg.gradle.appname=gradlew" -classpath "%CLASSPATH%" org.gradle.wrapper.GradleWrapperMain %*
