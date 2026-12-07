@echo off
REM Benötigt JDK 25 und Gradle 9.5.x im PATH
gradle build --no-daemon
echo Fertige Datei: build\libs\vivis-drop-schutz-1.0.0.jar
pause
