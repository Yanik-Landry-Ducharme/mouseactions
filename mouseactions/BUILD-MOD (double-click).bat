@echo off
setlocal enabledelayedexpansion
cd /d "%~dp0"

echo(
echo ==========================================================
echo    Mouse Actions - one-click builder (Windows)
echo ==========================================================
echo(

REM --- is java available? ---
where java >nul 2>nul
if errorlevel 1 goto NOJAVA

REM --- read the major version ---
set "RAWVER="
for /f "tokens=3" %%v in ('java -version 2^>^&1 ^| findstr /i "version"') do (
    if not defined RAWVER set "RAWVER=%%v"
)
set "RAWVER=!RAWVER:"=!"
for /f "tokens=1,2 delims=." %%a in ("!RAWVER!") do (
    set "MAJ=%%a"
    set "MIN=%%b"
)
if "!MAJ!"=="1" set "MAJ=!MIN!"

echo Found Java !RAWVER! (major !MAJ!).
if !MAJ! LSS 21 goto OLDJAVA

echo(
echo Building the mod. The FIRST run downloads Minecraft + Fabric
echo and can take 3-5 minutes. Later runs are fast. Please wait...
echo(

call gradlew.bat --no-daemon build
if errorlevel 1 goto BUILDFAIL

REM --- copy the finished jar next to this script (skip the -sources jar) ---
set "JAR="
for %%f in ("build\libs\mouseactions-*.jar") do (
    echo %%~nxf | findstr /i "sources" >nul || set "JAR=%%f"
)
if not defined JAR goto BUILDFAIL
copy /y "!JAR!" "%~dp0mouseactions-1.0.0.jar" >nul

echo(
echo ==========================================================
echo    DONE! Your mod is ready:
echo(
echo    mouseactions-1.0.0.jar
echo(
echo    Put it in your Fabric 1.21.11 "mods" folder, together
echo    with Fabric API. That's it.
echo ==========================================================
start "" "%~dp0"
echo(
pause
exit /b 0

:NOJAVA
echo Java isn't installed (or isn't on your PATH).
echo(
echo Install Java 21 - it's a normal one-click installer:
echo    https://adoptium.net/temurin/releases/?version^=21^&package^=jdk
echo(
echo Pick the Windows .msi, and during setup leave
echo "Add to PATH" / "Set JAVA_HOME" checked. Then run this again.
start "" "https://adoptium.net/temurin/releases/?version=21&package=jdk"
echo(
pause
exit /b 1

:OLDJAVA
echo Your Java is too old to build this (need 21).
echo Install Java 21 (Eclipse Temurin), then run this again:
echo    https://adoptium.net/temurin/releases/?version^=21^&package^=jdk
start "" "https://adoptium.net/temurin/releases/?version=21&package=jdk"
echo(
pause
exit /b 1

:BUILDFAIL
echo(
echo Build failed. Scroll up to read the error (or copy it to me
echo and I'll fix it). This window will stay open.
echo(
pause
exit /b 1
