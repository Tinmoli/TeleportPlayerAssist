@echo off
rem Forge build runner. All toolchains and temp files stay inside the project.
rem JAVA_TOOL_OPTIONS gives the mavenizer forks (decompiler, javac) a heap large enough for the
rem whole game; Gradle itself gets its own -Xmx below.
rem The Forge target builds from the root project, so it shares the root wrapper, the root
rem Gradle user home and the root toolchain list instead of a private Gradle copy.
set "ROOT=%~dp0.."
set "GRADLE_USER_HOME=%ROOT%\.tools\gradle-home"
if not exist "%ROOT%\.tools\tmp" mkdir "%ROOT%\.tools\tmp"
set "TMP=%ROOT%\.tools\tmp"
set "TEMP=%ROOT%\.tools\tmp"
set "JAVA_TOOL_OPTIONS=-Xmx6G"
cd /d "%ROOT%"
call gradlew.bat -Dorg.gradle.jvmargs=-Xmx4G :platform-forge:build %*
