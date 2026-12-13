@echo off
cd /d "%~dp0"
call gradlew.bat build
if errorlevel 1 (echo. & echo BUILD FEHLGESCHLAGEN - kopiere die Fehlermeldung in den Chat.) else (echo. & echo Fertig: build\libs\milo-client-1.1.0.jar)
pause
