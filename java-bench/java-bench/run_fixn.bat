@echo off
rem Контрольная серия: n = 65536 постоянно, меняется m.
setlocal
set SRC=%~dp0src\main\java
if not exist "%SRC%" set SRC=%~dp0src
set BUILD=%~dp0build
set RES=C:\hash-course\data\results
set OUT=%RES%\java_time_fixn.csv
set FLAGS=-Xms512m -Xmx512m -XX:+AlwaysPreTouch -XX:+UseSerialGC
set RUN=java %FLAGS% -cp "%BUILD%" ru.ncfu.hash.TimeBench

if not exist "%BUILD%" mkdir "%BUILD%"
if not exist "%RES%" mkdir "%RES%"

echo Compiling...
javac -encoding UTF-8 -d "%BUILD%" "%SRC%\ru\ncfu\hash\*.java"
if errorlevel 1 goto :err

> "%OUT%" echo alpha,m,hash,mode,rep,seed,n,ns_med,ns_min,ns_max,hits

for /L %%R in (0,1,29) do (
  call :one 0.25 262144 %%R
  call :one 0.50 131072 %%R
  call :one 1.00 65536 %%R
  call :one 2.00 32768 %%R
  call :one 4.00 16384 %%R
)
echo.
echo Done: %OUT%
pause
goto :eof

:one
for %%M in (s u) do (
  start "" /b /affinity 1 /wait %RUN% %1 %2 fmix64 %%M %3 java_time_fixn
)
goto :eof

:err
echo Compilation failed.
pause