@echo off
rem Масштабная серия: alpha = 0.75 постоянно, m растёт.
setlocal
set SRC=%~dp0src\main\java
if not exist "%SRC%" set SRC=%~dp0src
set BUILD=%~dp0build
set RES=C:\hash-course\data\results
set OUT=%RES%\java_time_scale.csv
set FLAGS=-Xms1g -Xmx1g -XX:+AlwaysPreTouch -XX:+UseSerialGC
set RUN=java %FLAGS% -cp "%BUILD%" ru.ncfu.hash.TimeBench

if not exist "%BUILD%" mkdir "%BUILD%"
if not exist "%RES%" mkdir "%RES%"

echo Compiling...
javac -encoding UTF-8 -d "%BUILD%" "%SRC%\ru\ncfu\hash\*.java"
if errorlevel 1 goto :err

> "%OUT%" echo alpha,m,hash,mode,rep,seed,n,ns_med,ns_min,ns_max,hits

for /L %%R in (0,1,29) do (
  call :one 4096 %%R
  call :one 16384 %%R
  call :one 65536 %%R
  call :one 262144 %%R
  call :one 1048576 %%R
  call :one 4194304 %%R
)
echo.
echo Done: %OUT%
pause
goto :eof

:one
for %%M in (s u) do (
  start "" /b /affinity 1 /wait %RUN% 0.75 %1 fmix64 %%M %2 java_time_scale
)
goto :eof

:err
echo Compilation failed.
pause