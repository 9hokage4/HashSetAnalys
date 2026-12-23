@echo off
rem Серии D и E: качество хеш-функций, атака, защита, HashMap.
setlocal
set SRC=%~dp0src\main\java
if not exist "%SRC%" set SRC=%~dp0src
set BUILD=%~dp0build
set RES=C:\hash-course\data\results
set FLAGS=-Xms512m -Xmx512m -XX:+AlwaysPreTouch -XX:+UseSerialGC
set RUN=java %FLAGS% -cp "%BUILD%" ru.ncfu.hash.QualityBench

if not exist "%BUILD%" mkdir "%BUILD%"
if not exist "%RES%" mkdir "%RES%"

echo Compiling...
javac -encoding UTF-8 -d "%BUILD%" "%SRC%\ru\ncfu\hash\*.java"
if errorlevel 1 goto :err

start "" /b /affinity 1 /wait %RUN%
echo.
echo Done.
pause
goto :eof

:err
echo Compilation failed.
pause