@echo off
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
javac -encoding UTF-8 -d out @sources.txt
if errorlevel 1 goto fail
echo BUILD OK
goto end
:fail
echo BUILD FAILED
:end
