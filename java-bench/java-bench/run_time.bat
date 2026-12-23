@echo off
rem Временной контур: 8 alpha x 2 режима x 30 запусков JVM.
setlocal
set SRC=%~dp0src\main\java
if not exist "%SRC%" set SRC=%~dp0src
set BUILD=%~dp0build
set RES=C:\hash-course\data\results
set OUT=%RES%\java_time.csv
set FLAGS=-Xms512m -Xmx512m -XX:+AlwaysPreTouch -XX:+UseSerialGC
set RUN=java %FLAGS% -cp "%BUILD%" ru.ncfu.hash.TimeBench

if not exist "%BUILD%" mkdir "%BUILD%"
if not exist "%RES%" mkdir "%RES%"

echo Compiling...
javac -encoding UTF-8 -d "%BUILD%" "%SRC%\ru\ncfu\hash\*.java"
if errorlevel 1 goto :err

> "%OUT%" echo alpha,m,hash,mode,rep,seed,n,ns_med,ns_min,ns_max,hits

for /L %%R in (0,1,29) do (
  for %%A in (0.25 0.5 0.75 1.0 1.5 2.0 3.0 5.0) do (
    for %%M in (s u) do (
      start "" /b /affinity 1 /wait %RUN% %%A 65536 fmix64 %%M %%R
    )
  )
)
echo.
echo Done: %OUT%
pause
goto :eof

:err
echo Compilation failed.
pause