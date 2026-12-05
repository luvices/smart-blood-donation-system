@echo off
setlocal enabledelayedexpansion
if not exist out mkdir out
(for /r src %%f in (*.java) do (
    set "p=%%f"
    set "p=!p:\=/!"
    echo "!p!"
)) > sources.txt
javac -encoding UTF-8 -d out @sources.txt
set RC=%ERRORLEVEL%
del sources.txt
if %RC% neq 0 exit /b %RC%
echo Kompilasi selesai.
echo Konsol: java -cp out bloodbank.ui.ConsoleApp
echo Grafis: java -cp out bloodbank.ui.GuiApp
